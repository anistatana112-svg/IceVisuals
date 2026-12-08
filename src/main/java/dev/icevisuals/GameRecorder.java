package dev.icevisuals;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.*;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

/** Records only Minecraft's own framebuffer; no microphone, desktop capture or network upload. */
public final class GameRecorder {
    static final Path DIR=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("recordings");
    // One outstanding GPU readback/encode at a time; no unbounded image queue.
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"IceVisuals-recorder");t.setDaemon(true);t.setPriority(Thread.MIN_PRIORITY+1);return t;});
    private static volatile Session current;
    private static volatile String status="F9 — начать запись";
    private static volatile long noticeUntil;
    private static boolean down;
    private static long lastPrimary;
    private static final class Session {
        final long start=System.nanoTime();
        final int rate,mode;
        final RecordingPacer pacer;
        long firstStamp,lastStamp;
        final CaptureGate gate=new CaptureGate();
        volatile int frames,captured;
        boolean fallback,fastAttempted,fastFallbackRequested;
        HighFpsRecorder fast;
        long lastFallbackRequest;
        String reason="Запись остановлена";
        String failure="";
        AviRecording video;
        Path partial,target;
        int width,height;
        BufferedImage source,scaled;
        byte[] lastJpeg;
        Session(int mode,int gameFps){this.mode=mode;rate=RecordingPacer.rate(mode,gameFps);pacer=new RecordingPacer(rate);}
    }
    private GameRecorder(){}
    static boolean recording(){Session s=current;return s!=null&&!s.gate.stopping;}
    static String status(){Session s=current;return s!=null&&!s.gate.stopping?(s.captured==0?"Ожидание первого кадра…":"REC  "+elapsed(s)+" • "+fps(s)+" FPS • "+(s.fast!=null?"GPU":"совм.")):s!=null?"Сохранение видео…":status;}
    static void init(){
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{
            Session s=current;
            if(s!=null)synchronized(s){s.reason="Выход из игры";s.gate.stop(System.nanoTime(),false);if(s.fast!=null){s.fast.closeNow();s.fast.await(8000);completeFast(s);}else{s.gate.abandon();scheduleFinish(s);}}
            WORK.shutdown();
            try{WORK.awaitTermination(8,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}
        });
    }
    static void tick(MinecraftClient mc,IceSettings settings){
        boolean pressed=GLFW.glfwGetKey(mc.getWindow().getHandle(),GLFW.GLFW_KEY_F9)==GLFW.GLFW_PRESS;
        boolean edge=pressed&&!down;down=pressed;
        boolean available=IceVisualsClient.modulesEnabled()&&settings.recordingEnabled&&mc.world!=null&&mc.player!=null;
        Session active=current;long now=System.nanoTime();
        if(active!=null)synchronized(active){
            var g=active.gate;
            if(active.fast!=null){
                if(!available)g.stop(now,false);
                if(g.stopping&&now-g.stopAt>2_000_000_000L)active.fast.closeNow();
                if(active.fast.done())completeFast(active);
            }else{
            if(!available){active.reason="Выход из мира или отключение модуля";g.stop(now,false);}
            if(g.stage==CaptureGate.GPU&&now-g.requestAt>2_500_000_000L){
                if(active.captured==0&&!active.fallback&&available){active.fallback=true;g.retry();LoggerFactory.getLogger("IceVisuals").warn("Recording readback timed out; retrying without downscaling");}
                else {active.failure="Графический драйвер не вернул кадр";g.stop(now,false);g.abandon();}
            }
            if(g.stage==CaptureGate.IDLE&&active.captured==0&&now-active.start>7_000_000_000L){active.failure="Не получен первый кадр от рендера";g.stop(now,false);g.abandon();}
            if(g.stopping&&now-g.stopAt>6_000_000_000L&&g.stage!=CaptureGate.ENCODE){g.abandon();if(active.captured==0&&active.failure.isEmpty())active.failure="Не получен первый кадр";}
            if(g.needsFinish())scheduleFinish(active);
            }
        }
        if(!available)return;
        if(edge){
            if(recording())requestStop("Запись остановлена",true);
            else if(current==null&&mc.currentScreen==null){
                current=new Session(settings.recordingMode,mc.getCurrentFps());notice("Запуск записи • ожидание первого кадра");
            }
        }
    }
    static void stop(String reason){requestStop(reason,false);}
    private static void requestStop(String reason,boolean keepFirst){
        Session s=current;if(s==null)return;
        synchronized(s){
            if(!s.gate.stopping){s.reason=reason;notice("Сохранение видео…");}
            s.gate.stop(System.nanoTime(),keepFirst&&s.captured==0);
            if(s.fast==null&&s.gate.needsFinish())scheduleFinish(s);
        }
    }
    private static void scheduleFinish(Session s){
        if(!s.gate.finish())return;
        try{WORK.execute(()->finish(s,s.reason));}catch(RejectedExecutionException ignored){}
    }
    /** Primary render hook. The backup path is only used when this hook is absent. */
    public static void capture(){lastPrimary=System.nanoTime();captureFrame(lastPrimary);}
    public static void captureFallback(){long now=System.nanoTime();if(now-lastPrimary>250_000_000L)captureFrame(now);}
    private static void captureFrame(long now){
        Session s=current;if(s==null)return;
        var m=MinecraftClient.getInstance();
        var fb=m.getFramebuffer();
        if(s.fast!=null){
            try{s.fast.service(fb,now,s.gate.stopping);s.captured=s.fast.frames();if(s.fast.done())completeFast(s);}
            catch(RuntimeException e){s.failure="Ошибка GPU-захвата: "+e.getClass().getSimpleName();LoggerFactory.getLogger("IceVisuals").warn("GPU recording failed",e);s.fastFallbackRequested=!s.gate.stopping&&s.fast.frames()==0;if(!s.fastFallbackRequested)s.gate.stop(now,false);s.fast.closeNow();}
            return;
        }
        if(s.mode==2&&!s.fastAttempted&&!s.gate.stopping&&m.world!=null&&m.player!=null&&fb.textureWidth>1&&fb.textureHeight>1&&fb.getColorAttachment()!=null){
            s.fastAttempted=true;
            try{s.fast=new HighFpsRecorder(fb,DIR,s.rate);LoggerFactory.getLogger("IceVisuals").info("Max FPS GPU capture initialized: {} target {} FPS",s.fast.resolution(),s.rate);s.fast.service(fb,now,false);return;}
            catch(RuntimeException|LinkageError e){if(s.fast!=null){s.failure="Ошибка GPU-захвата";s.fastFallbackRequested=true;s.fast.closeNow();return;}LoggerFactory.getLogger("IceVisuals").warn("GPU recording unavailable; using compatibility capture",e);notice("GPU-захват недоступен • совместимый режим");}
        }
        if(s.gate.stage!=CaptureGate.IDLE||!s.pacer.ready(now))return;
        // Compatibility fallback keeps a conservative pace in Auto/PvP only.
        if(s.fallback&&s.mode!=2&&now-s.lastFallbackRequest<80_000_000L)return;
        if(m.world==null||m.player==null)return;
        if(fb.textureWidth<2||fb.textureHeight<2||fb.getColorAttachment()==null)return;
        int maxW=s.mode==1||s.mode==0&&(m.getCurrentFps()<45||FrameBudget.level()>=2)?960:1280;
        int maxH=maxW==960?540:720;
        int divisor=Math.max(1,Math.max((fb.textureWidth+maxW-1)/maxW,(fb.textureHeight+maxH-1)/maxH));
        int ticket;boolean fallback;
        synchronized(s){ticket=s.gate.begin(now);if(ticket==0)return;fallback=s.fallback;if(fallback)s.lastFallbackRequest=now;s.pacer.launched(now);}
        try{
            if(fallback)ScreenshotRecorder.takeScreenshot(fb,image->queue(s,image,now,ticket));
            else ScreenshotRecorder.takeScreenshot(fb,divisor,image->queue(s,image,now,ticket));
        }catch(RuntimeException e){
            LoggerFactory.getLogger("IceVisuals").warn("Recording capture failed",e);
            synchronized(s){if(s.gate.reject(ticket)){
                if(s.captured==0&&!s.fallback){s.fallback=true;if(s.gate.stopping)s.gate.retry();}
                else {s.failure="Ошибка графического захвата: "+e.getClass().getSimpleName();s.gate.stop(now,false);}
                if(s.gate.needsFinish())scheduleFinish(s);
            }}
        }finally{s.pacer.cost(System.nanoTime()-now);}
    }
    private static void done(Session s){synchronized(s){s.gate.done();if(s.gate.needsFinish())scheduleFinish(s);}}
    private static void queue(Session s,NativeImage image,long stamp,int ticket){
        synchronized(s){
            // A stop request does not discard an already submitted GPU frame.
            if(current!=s||!s.gate.accept(ticket)){image.close();return;}
            if(s.width==0){double scale=Math.min(1,Math.min(1280.0/image.getWidth(),720.0/image.getHeight()));s.width=Math.max(2,((int)(image.getWidth()*scale))&~1);s.height=Math.max(2,((int)(image.getHeight()*scale))&~1); }
            try{WORK.execute(()->write(s,image,stamp));}
            catch(RejectedExecutionException e){image.close();done(s);}
        }
    }
    private static byte[] encode(Session s,NativeImage image)throws IOException{
        try(image){
            int w=image.getWidth(),h=image.getHeight();
            if(w<1||h<1||w>8192||h>8192)throw new IOException("Invalid frame size");
            if(s.source==null||s.source.getWidth()!=w||s.source.getHeight()!=h)s.source=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
            int[] pixels=image.copyPixelsArgb();
            System.arraycopy(pixels,0,((DataBufferInt)s.source.getRaster().getDataBuffer()).getData(),0,w*h);
            BufferedImage frame=s.source;
            if(w!=s.width||h!=s.height){
                if(s.scaled==null)s.scaled=new BufferedImage(s.width,s.height,BufferedImage.TYPE_INT_RGB);
                frame=s.scaled;Graphics2D g=frame.createGraphics();
                try{g.setColor(Color.BLACK);g.fillRect(0,0,s.width,s.height);
                    double scale=Math.min(s.width/(double)w,s.height/(double)h);int nw=(int)(w*scale),nh=(int)(h*scale);
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(s.source,(s.width-nw)/2,(s.height-nh)/2,nw,nh,null);
                }finally{g.dispose();}
            }
            return jpeg(frame,s.mode==2?.78f:.67f);
        }
    }
    private static void write(Session s,NativeImage image,long stamp){
        try{
            byte[] jpeg=encode(s,image);
            if(s.video==null){
                Files.createDirectories(DIR);
                String name="IceVisuals-"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"));
                s.partial=Files.createTempFile(DIR,name+"-",".avi.part");
                s.target=s.partial.resolveSibling(s.partial.getFileName().toString().replaceFirst("\\.part$",""));
                s.video=new AviRecording(s.partial,s.width,s.height,s.rate);s.firstStamp=stamp;
            }
            // Constant timebase: fill short gaps, rather than speeding the entire recording up.
            long slot=RecordingPacer.slot(s.firstStamp,stamp,s.rate);
            if(slot-s.video.frames()>2L*s.rate){stop("Длительная пауза захвата");return;}
            while(s.lastJpeg!=null&&s.video.frames()<slot){if(!s.video.append(s.lastJpeg)){stop("Достигнут лимит размера");return;}}
            if(s.video.frames()>slot)return;
            if(!s.video.append(jpeg)){stop("Достигнут лимит размера");return;}
            s.lastJpeg=jpeg;s.lastStamp=stamp;s.frames=s.video.frames();s.captured++;
        }catch(Exception e){s.failure="Не удалось записать кадр: "+e.getClass().getSimpleName();LoggerFactory.getLogger("IceVisuals").warn("Recording encode failed",e);stop("Ошибка записи");}
        finally{done(s);}
    }
    private static int fps(Session s){return (int)Math.round((s.fast!=null?s.fast.frames():s.captured)*1e9/Math.max(1_000_000_000L,System.nanoTime()-s.start));}
    private static byte[] jpeg(BufferedImage frame,float quality)throws IOException{
        var writer=ImageIO.getImageWritersByFormatName("jpeg").next();
        try(var bytes=new ByteArrayOutputStream();var out=new MemoryCacheImageOutputStream(bytes)){
            writer.setOutput(out);var p=writer.getDefaultWriteParam();p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);p.setCompressionQuality(quality);
            writer.write(null,new IIOImage(frame,null,null),p);out.flush();return bytes.toByteArray();
        }finally{writer.dispose();}
    }
    private static void finish(Session s,String reason){
        try{
            if(s.video==null){if(s.partial!=null)Files.deleteIfExists(s.partial);empty(s);return;}
            int frames=s.video.frames();
            s.video.close();
            if(frames==0){Files.deleteIfExists(s.partial);empty(s);return;}
            try{Files.move(s.partial,s.target,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(s.partial,s.target);}
            notice("Сохранено: "+s.target.getFileName());
            LoggerFactory.getLogger("IceVisuals").info("{}: {}",reason,s.target.toAbsolutePath());
        }catch(Exception e){notice("Не удалось сохранить видео • проверьте папку");LoggerFactory.getLogger("IceVisuals").warn("Recording save failed",e);}
        finally{s.source=null;s.scaled=null;s.lastJpeg=null;if(current==s)current=null;}
    }
    private static void completeFast(Session s){
        if(!s.fast.done())return;
        String failure=s.failure.isEmpty()?s.fast.failure():s.failure;
        Path path=s.fast.result();
        if(path==null&&s.fastFallbackRequested&&!s.gate.stopping){s.fast=null;s.failure="";s.captured=0;notice("GPU-захват недоступен • совместимый режим");return;}
        if(path!=null){notice("Сохранено: "+path.getFileName());LoggerFactory.getLogger("IceVisuals").info("GPU recording saved: {} ({} actual frames, {})",path,s.fast.frames(),failure);}
        else {s.failure=failure.isEmpty()?"GPU не передал кадры":failure;empty(s);}
        if(current==s)current=null;
    }
    private static void empty(Session s){String message=s.failure.isEmpty()?"Первый кадр не получен — попробуйте в открытом мире":s.failure;notice(message);LoggerFactory.getLogger("IceVisuals").warn("No recording frames: {} (fallback={})",message,s.fallback);}
    private static void notice(String text){status=text;noticeUntil=System.nanoTime()+5_000_000_000L;}
    private static String elapsed(Session s){long t=Math.max(0,(System.nanoTime()-s.start)/1_000_000_000L);return String.format(java.util.Locale.ROOT,"%02d:%02d",t/60,t%60);}
    static void render(DrawContext c,MinecraftClient m){
        Session s=current;
        if(s!=null&&!s.gate.stopping){
            String label=s.captured==0?"Ожидание первого кадра • F9": "REC "+elapsed(s)+"  •  "+fps(s)+" FPS  •  "+(s.fast!=null?"GPU":"F9");int w=m.textRenderer.getWidth(label)+28;int x=8,y=8;
            IceUi.hud(c,x,y,w,18);FrostShape.round(c,x+7,y+6,7,7,4,0xFFFF4D61);
            c.drawText(m.textRenderer,label,x+19,y+5,0xFFF4F8FF,false);
        }else if(System.nanoTime()<noticeUntil){
            String label=m.textRenderer.trimToWidth(status,Math.max(20,m.getWindow().getScaledWidth()-36));
            int w=m.textRenderer.getWidth(label)+18,x=(m.getWindow().getScaledWidth()-w)/2,y=36;
            IceUi.hud(c,x,y,w,18);c.drawText(m.textRenderer,label,x+9,y+5,IceUi.TEXT,false);
        }
    }
    static void openFolder(){try{Files.createDirectories(DIR);net.minecraft.util.Util.getOperatingSystem().open(DIR.toUri());}catch(Exception e){notice("Не удалось открыть папку");}}
}
