package dev.icevisuals;

import java.nio.ByteOrder;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL15C.*;
import static org.lwjgl.opengl.GL21C.*;
import static org.lwjgl.opengl.GL30C.*;
import static org.lwjgl.opengl.GL32C.*;

/** Render-thread-only ring of asynchronous pixel buffer objects (one fence per slot). */
final class GpuFrameCapture implements AutoCloseable {
    private static final int COUNT=4;
    private final int width,height,bytes;
    private final int[] buffers=new int[COUNT];
    private final long[] fences=new long[COUNT],stamps=new long[COUNT];
    private int readFbo,drawFbo,color,head,count;
    private boolean closed;
    GpuFrameCapture(int w,int h){
        if(!GL.getCapabilities().OpenGL32)throw new IllegalStateException("OpenGL 3.2 required");
        width=w;height=h;bytes=w*h*4;
        int oldRead=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),oldDraw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),oldPack=glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING),oldRender=glGetInteger(GL_RENDERBUFFER_BINDING);
        try{
            readFbo=glGenFramebuffers();drawFbo=glGenFramebuffers();color=glGenRenderbuffers();
            glBindRenderbuffer(GL_RENDERBUFFER,color);glRenderbufferStorage(GL_RENDERBUFFER,GL_RGBA8,w,h);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,drawFbo);glFramebufferRenderbuffer(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_RENDERBUFFER,color);glDrawBuffer(GL_COLOR_ATTACHMENT0);
            if(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IllegalStateException("Capture framebuffer incomplete");
            for(int i=0;i<COUNT;i++){buffers[i]=glGenBuffers();glBindBuffer(GL_PIXEL_PACK_BUFFER,buffers[i]);glBufferData(GL_PIXEL_PACK_BUFFER,bytes,GL_STREAM_READ);}
        }catch(RuntimeException e){close();throw e;}
        finally{glBindBuffer(GL_PIXEL_PACK_BUFFER,oldPack);glBindFramebuffer(GL_READ_FRAMEBUFFER,oldRead);glBindFramebuffer(GL_DRAW_FRAMEBUFFER,oldDraw);glBindRenderbuffer(GL_RENDERBUFFER,oldRender);}
    }
    boolean hasSpace(){return !closed&&count<COUNT;}
    int pending(){return count;}
    boolean submit(int texture,int sourceW,int sourceH,long stamp){
        if(!hasSpace())return false;
        int slot=(head+count)%COUNT;
        int oldRead=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),oldDraw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),oldPack=glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING);
        int align=glGetInteger(GL_PACK_ALIGNMENT),row=glGetInteger(GL_PACK_ROW_LENGTH),skipRows=glGetInteger(GL_PACK_SKIP_ROWS),skipPixels=glGetInteger(GL_PACK_SKIP_PIXELS),swap=glGetInteger(GL_PACK_SWAP_BYTES);
        boolean scissor=glIsEnabled(GL_SCISSOR_TEST);
        try{
            glBindFramebuffer(GL_READ_FRAMEBUFFER,readFbo);glFramebufferTexture2D(GL_READ_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,texture,0);glReadBuffer(GL_COLOR_ATTACHMENT0);
            if(glCheckFramebufferStatus(GL_READ_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IllegalStateException("Source framebuffer incomplete");
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,drawFbo);if(scissor)glDisable(GL_SCISSOR_TEST);
            glBlitFramebuffer(0,0,sourceW,sourceH,0,0,width,height,GL_COLOR_BUFFER_BIT,GL_LINEAR);
            glBindFramebuffer(GL_READ_FRAMEBUFFER,drawFbo);glReadBuffer(GL_COLOR_ATTACHMENT0);
            glPixelStorei(GL_PACK_ALIGNMENT,4);glPixelStorei(GL_PACK_ROW_LENGTH,0);glPixelStorei(GL_PACK_SKIP_ROWS,0);glPixelStorei(GL_PACK_SKIP_PIXELS,0);glPixelStorei(GL_PACK_SWAP_BYTES,0);
            glBindBuffer(GL_PIXEL_PACK_BUFFER,buffers[slot]);glReadPixels(0,0,width,height,GL_BGRA,GL_UNSIGNED_INT_8_8_8_8_REV,0L);
            long fence=glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE,0);if(fence==0)throw new IllegalStateException("GPU fence unavailable");
            fences[slot]=fence;stamps[slot]=stamp;count++;return true;
        }finally{
            glBindBuffer(GL_PIXEL_PACK_BUFFER,oldPack);glBindFramebuffer(GL_READ_FRAMEBUFFER,oldRead);glBindFramebuffer(GL_DRAW_FRAMEBUFFER,oldDraw);
            glPixelStorei(GL_PACK_ALIGNMENT,align);glPixelStorei(GL_PACK_ROW_LENGTH,row);glPixelStorei(GL_PACK_SKIP_ROWS,skipRows);glPixelStorei(GL_PACK_SKIP_PIXELS,skipPixels);glPixelStorei(GL_PACK_SWAP_BYTES,swap);
            if(scissor)glEnable(GL_SCISSOR_TEST);
        }
    }
    /** Never waits on GPU. If the encoder queue is full, the already completed frame is dropped. */
    void drain(ParallelVideoWriter writer){drain(writer,false);}
    void drain(ParallelVideoWriter writer,boolean preservePending){
        while(count>0){
            int slot=head;int state=glClientWaitSync(fences[slot],GL_SYNC_FLUSH_COMMANDS_BIT,0L);
            if(state==GL_TIMEOUT_EXPIRED)return;
            if(state==GL_WAIT_FAILED)throw new IllegalStateException("GPU fence failed");
            int[] pixels=writer.acquire();
            if(pixels==null&&preservePending)return;
            if(pixels!=null){
                int oldPack=glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING);boolean transferred=false;
                try{
                    glBindBuffer(GL_PIXEL_PACK_BUFFER,buffers[slot]);var mapped=glMapBufferRange(GL_PIXEL_PACK_BUFFER,0,bytes,GL_MAP_READ_BIT);
                    if(mapped==null)throw new IllegalStateException("GPU buffer map failed");
                    try{mapped.order(ByteOrder.nativeOrder()).asIntBuffer().get(pixels);}finally{if(!glUnmapBuffer(GL_PIXEL_PACK_BUFFER))throw new IllegalStateException("GPU buffer invalidated");}
                    writer.submit(pixels,stamps[slot]);transferred=true;
                }finally{if(!transferred)writer.release(pixels);glBindBuffer(GL_PIXEL_PACK_BUFFER,oldPack);}
            }
            glDeleteSync(fences[slot]);fences[slot]=0;head=(head+1)%COUNT;count--;
        }
    }
    @Override public void close(){if(closed)return;closed=true;for(int i=0;i<COUNT;i++){if(fences[i]!=0)glDeleteSync(fences[i]);if(buffers[i]!=0)glDeleteBuffers(buffers[i]);}if(readFbo!=0)glDeleteFramebuffers(readFbo);if(drawFbo!=0)glDeleteFramebuffers(drawFbo);if(color!=0)glDeleteRenderbuffers(color);count=0;}
}
