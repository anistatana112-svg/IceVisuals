package dev.icevisuals;
import java.nio.*;
import java.nio.file.*;
import java.io.*;
import javax.imageio.ImageIO;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL15C.*;
import static org.lwjgl.opengl.GL21C.*;
import static org.lwjgl.opengl.GL30C.*;
public final class GpuFrameCaptureTest {
    public static void main(String[] args)throws Exception{
        if(!GLFW.glfwInit())throw new AssertionError("GLFW init");
        long window=0;Path dir=Files.createTempDirectory("ice-gpu-test");
        try{
            GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,3);GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,2);GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE,GLFW.GLFW_OPENGL_CORE_PROFILE);
            window=GLFW.glfwCreateWindow(64,64,"capture test",0,0);if(window==0)throw new AssertionError("GL context");GLFW.glfwMakeContextCurrent(window);GL.createCapabilities();
            int w=192,h=108,tex=glGenTextures();glBindTexture(GL_TEXTURE_2D,tex);ByteBuffer src=ByteBuffer.allocateDirect(w*h*4);
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){src.put((byte)(y<h/2?0:255)).put((byte)0).put((byte)(y<h/2?255:0)).put((byte)255);}src.flip();
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,src);
            int pack=glGenBuffers();glBindBuffer(GL_PIXEL_PACK_BUFFER,pack);glBufferData(GL_PIXEL_PACK_BUFFER,64,GL_STREAM_READ);glPixelStorei(GL_PACK_ALIGNMENT,8);glEnable(GL_SCISSOR_TEST);glScissor(0,0,1,1);
            var writer=new ParallelVideoWriter(dir,96,54,120,3);
            long start=System.nanoTime();int submitted=0;
            try(var capture=new GpuFrameCapture(96,54)){
                while(submitted<72&&System.nanoTime()-start<5_000_000_000L){
                    capture.drain(writer);
                    if(capture.hasSpace()&&capture.submit(tex,w,h,start+submitted*8_333_333L))submitted++;
                    if(glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING)!=pack||glGetInteger(GL_PACK_ALIGNMENT)!=8||!glIsEnabled(GL_SCISSOR_TEST)||glGetInteger(GL_READ_FRAMEBUFFER_BINDING)!=0||glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING)!=0)throw new AssertionError("GL state leak");
                    Thread.sleep(2);
                }
                long deadline=System.nanoTime()+2_000_000_000L;while(capture.pending()>0&&System.nanoTime()<deadline){capture.drain(writer);Thread.sleep(2);}
                if(capture.pending()!=0)throw new AssertionError("GPU readback stalled");
            }finally{writer.finish();writer.await(10000);glBindBuffer(GL_PIXEL_PACK_BUFFER,0);glDeleteBuffers(pack);glDeleteTextures(tex);}
            if(writer.result()==null||writer.frames()<20||!writer.failure().isEmpty())throw new AssertionError("No real frames: "+writer.frames()+" "+writer.failure());
            try(var f=new RandomAccessFile(writer.result().toFile(),"r")){
                int marker=0;while(f.getFilePointer()<f.length()&&marker!=0x30306463)marker=(marker<<8)|f.readUnsignedByte();if(marker!=0x30306463)throw new AssertionError("JPEG chunk absent");
                int len=Integer.reverseBytes(f.readInt());byte[] jpeg=new byte[len];f.readFully(jpeg);var image=ImageIO.read(new ByteArrayInputStream(jpeg));int top=image.getRGB(48,10),bottom=image.getRGB(48,44);
                if(((top>>16)&255)<200||(top&255)>40||(bottom&255)<200||((bottom>>16)&255)>40)throw new AssertionError("Incorrect colors/vertical orientation");
            }
            System.out.println("Real OpenGL asynchronous capture passed: "+writer.frames()+" frames, state restored, JPEG orientation verified.");
        }finally{if(window!=0)GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();try(var files=Files.list(dir)){for(var file:files.toList())Files.deleteIfExists(file);}Files.deleteIfExists(dir);}
    }
}
