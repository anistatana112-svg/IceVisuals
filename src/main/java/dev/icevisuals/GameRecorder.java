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
    private static final class Session {
        final long start=System.nanoTime();
        final int rate,mode;
        final RecordingPacer pacer;
        long firstStamp,lastStamp;
        volatile long pendingSince;
        volatile int pending,frames,captured;
        volatile boolean stopping;
        AviRecording video;
        Path partial,target;
        int width,height;
        BufferedImage source,scaled;
        byte[] lastJpeg;
        Session(int mode,int gameFps){this.mode=mode;rate=RecordingPacer.rate(mode,gameFps);pacer=new RecordingPacer(rate);}
    }
    private GameRecorder(){}
    static boolean recording(){Session s=current;return s!=null&&!s.stopping;}
    static String status(){Session s=current;return s!=null&&!s.stopping?"REC  "+elapsed(s)+" • "+fps(s)+" FPS":s!=null?"Сохранение видео…":status;}
    static void init(){
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{
            stop("Выход из игры");
            WORK.shutdown();
            try{WORK.awaitTermination(8,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}
        });
    }
    static void tick(MinecraftClient mc,IceSettings settings){
        boolean pressed=GLFW.glfwGetKey(mc.getWindow().getHandle(),GLFW.GLFW_KEY_F9)==GLFW.GLFW_PRESS;
        boolean edge=pressed&&!down;down=pressed;
        boolean available=IceVisualsClient.modulesEnabled()&&settings.recordingEnabled&&mc.world!=null&&mc.player!=null;
        if(!available){if(recording())stop("Запись остановлена");return;}
        Session active=current;if(active!=null&&!active.stopping&&active.pending!=0&&System.nanoTime()-active.pendingSince>6_000_000_000L)stop("Тайм-аут записи");
        if(edge){
            if(recording())stop("Запись остановлена");
            else if(current==null&&mc.currentScreen==null){
                current=new Session(settings.recordingMode,mc.getCurrentFps());notice("Запись началась • F9 — остановить");
            }
        }
    }
    static void stop(String reason){
        Session s=current;if(s==null)return;
        synchronized(s){
            if(s.stopping)return;
            s.stopping=true;notice("Сохранение видео…");
            try{WORK.execute(()->finish(s,reason));}catch(RejectedExecutionException ignored){}
        }
    }
    /** Called once after rendering. Capture is paced and drops work before allocating an image. */
    public static void capture(){
        Session s=current;if(s==null||s.stopping||s.pending!=0)return;
        long now=System.nanoTime();if(!s.pacer.ready(now))return;
        var m=MinecraftClient.getInstance();if(m.world==null||m.player==null||!m.isWindowFocused())return;
        var fb=m.getFramebuffer();
        if(fb.textureWidth<2||fb.textureHeight<2||fb.getColorAttachment()==null)return;
        int maxW=s.mode==1||s.mode==0&&(m.getCurrentFps()<45||FrameBudget.level()>=2)?960:1280;
        int maxH=maxW==960?540:720;
        int divisor=Math.max(1,Math.max((fb.textureWidth+maxW-1)/maxW,(fb.textureHeight+maxH-1)/maxH));
        synchronized(s){if(s.stopping||s.pending!=0)return;s.pending=1;s.pendingSince=now;s.pacer.launched(now);}
        try{ScreenshotRecorder.takeScreenshot(fb,divisor,image->queue(s,image,now));}
        catch(RuntimeException e){done(s);LoggerFactory.getLogger("IceVisuals").warn("Recording capture failed",e);stop("Ошибка захвата");}
        finally{s.pacer.cost(System.nanoTime()-now);}
    }
    private static void done(Session s){synchronized(s){s.pending=0;}}
    private static void queue(Session s,NativeImage image,long stamp){
        synchronized(s){
            if(s.stopping||current!=s){image.close();done(s);return;}
            if(s.width==0){s.width=Math.max(2,(Math.min(image.getWidth(),1280)&~1));s.height=Math.max(2,(Math.min(image.getHeight(),720)&~1));}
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
        }catch(Exception e){LoggerFactory.getLogger("IceVisuals").warn("Recording encode failed",e);stop("Ошибка записи");}
        finally{done(s);}
    }
    private static int fps(Session s){return (int)Math.round(s.captured*1e9/Math.max(1_000_000_000L,System.nanoTime()-s.start));}
    private static byte[] jpeg(BufferedImage frame,float quality)throws IOException{
        var writer=ImageIO.getImageWritersByFormatName("jpeg").next();
        try(var bytes=new ByteArrayOutputStream();var out=new MemoryCacheImageOutputStream(bytes)){
            writer.setOutput(out);var p=writer.getDefaultWriteParam();p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);p.setCompressionQuality(quality);
            writer.write(null,new IIOImage(frame,null,null),p);out.flush();return bytes.toByteArray();
        }finally{writer.dispose();}
    }
    private static void finish(Session s,String reason){
        try{
            if(s.video==null){if(s.partial!=null)Files.deleteIfExists(s.partial);notice("Запись не содержит кадров");return;}
            int frames=s.video.frames();
            s.video.close();
            if(frames==0){Files.deleteIfExists(s.partial);notice("Запись не содержит кадров");return;}
            try{Files.move(s.partial,s.target,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(s.partial,s.target);}
            notice("Сохранено: "+s.target.getFileName());
            LoggerFactory.getLogger("IceVisuals").info("{}: {}",reason,s.target.toAbsolutePath());
        }catch(Exception e){notice("Не удалось сохранить видео • проверьте папку");LoggerFactory.getLogger("IceVisuals").warn("Recording save failed",e);}
        finally{s.source=null;s.scaled=null;s.lastJpeg=null;if(current==s)current=null;}
    }
    private static void notice(String text){status=text;noticeUntil=System.nanoTime()+5_000_000_000L;}
    private static String elapsed(Session s){long t=Math.max(0,(System.nanoTime()-s.start)/1_000_000_000L);return String.format(java.util.Locale.ROOT,"%02d:%02d",t/60,t%60);}
    static void render(DrawContext c,MinecraftClient m){
        Session s=current;
        if(s!=null&&!s.stopping){
            String label="REC "+elapsed(s)+"  •  "+fps(s)+" FPS  •  F9";int w=m.textRenderer.getWidth(label)+28;int x=8,y=8;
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
