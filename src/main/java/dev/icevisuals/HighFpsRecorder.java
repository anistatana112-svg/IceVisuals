package dev.icevisuals;

import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.texture.GlTexture;
import java.nio.file.Path;

/** GPU downscaling/readback and independent video compression for Max FPS. */
final class HighFpsRecorder {
    private final GpuFrameCapture gpu;
    private final ParallelVideoWriter writer;
    private final int rate;
    private long next,stopAt,lastProgress;
    private int observedFrames;
    private boolean closing,finished;
    HighFpsRecorder(Framebuffer fb,Path directory,int rate){
        if(!(fb.getColorAttachment() instanceof GlTexture))throw new IllegalStateException("Unsupported graphics backend");
        // Max FPS prioritizes real frames over resolution; preserve source aspect ratio.
        double scale=Math.min(1,Math.min(960.0/fb.textureWidth,540.0/fb.textureHeight));
        int w=Math.max(2,((int)(fb.textureWidth*scale))&~1),h=Math.max(2,((int)(fb.textureHeight*scale))&~1);
        this.rate=rate;gpu=new GpuFrameCapture(w,h);
        try{writer=new ParallelVideoWriter(directory,w,h,rate,Math.max(2,Math.min(6,Runtime.getRuntime().availableProcessors()/2)));}
        catch(RuntimeException ex){gpu.close();throw ex;}
    }
    int frames(){return writer.frames();}
    boolean done(){return writer.done();}
    String failure(){return writer.failure();}
    Path result(){return writer.result();}
    String resolution(){return writer.width+"×"+writer.height;}
    void service(Framebuffer fb,long now,boolean stop){
        if(finished)return;
        if(stop&&!closing){closing=true;stopAt=now;}
        int priorPending=gpu.pending();gpu.drain(writer,closing);
        if(lastProgress==0||gpu.pending()<priorPending||writer.frames()!=observedFrames){lastProgress=now;observedFrames=writer.frames();}
        if(!closing&&gpu.pending()>0&&now-lastProgress>3_000_000_000L)throw new IllegalStateException("GPU readback stalled");
        if(!writer.failure().isEmpty()){closeNow();return;}
        if(closing){if(gpu.pending()==0||now-stopAt>2_000_000_000L)closeNow();return;}
        if(now<next||!gpu.hasSpace())return;
        if(fb.getColorAttachment() instanceof GlTexture tex&&fb.textureWidth>1&&fb.textureHeight>1){
            if(gpu.submit(tex.getGlId(),fb.textureWidth,fb.textureHeight,now)){
                // Keep phase rather than resetting to now every frame (avoids halving rate at 240 Hz).
                long interval=1_000_000_000L/rate;
                next=next==0||now-next>interval*2?now+interval:next+interval;
            }
        }
    }
    void closeNow(){if(finished)return;finished=true;try{gpu.close();}catch(RuntimeException ex){org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Unable to dispose GPU capture",ex);}finally{writer.finish();}}
    void await(long millis){writer.await(millis);}
}
