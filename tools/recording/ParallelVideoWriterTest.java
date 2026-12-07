package dev.icevisuals;
import java.nio.file.*;
import java.io.*;
public final class ParallelVideoWriterTest {
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("ice-parallel-video");try{
   int w=960,h=540;var writer=new ParallelVideoWriter(dir,w,h,120,4);long start=System.nanoTime();int count=72;
   for(int i=0;i<count;i++){int[] pixels;while((pixels=writer.acquire())==null){if(!writer.failure().isEmpty()||System.nanoTime()-start>30_000_000_000L)throw new AssertionError("encoder stalled");Thread.sleep(1);}for(int y=0;y<h;y++)for(int x=0;x<w;x++){pixels[y*w+x]=0xff000000|(((x+i*5)&255)<<16)|(((y+i*3)&255)<<8)|((x+y+i)&255);}if(!writer.submit(pixels,start+i*8_333_333L))throw new AssertionError("submit");}
   writer.finish();writer.await(30000);if(writer.result()==null||writer.frames()!=count)throw new AssertionError("parallel pipeline lost frames: "+writer.failure());
   try(var f=new RandomAccessFile(writer.result().toFile(),"r")){f.seek(128);int scale=Integer.reverseBytes(f.readInt()),rate=Integer.reverseBytes(f.readInt());if(Math.abs(rate/(double)scale-120)>1)throw new AssertionError("incorrect measured rate");}
   System.out.printf("Parallel JPEG test: %d real 960x540 frames, %.1f encoded FPS on this runner%n",count,count*1e9/(System.nanoTime()-start));
  }finally{try(var files=Files.list(dir)){for(var file:files.toList())Files.deleteIfExists(file);}Files.deleteIfExists(dir);}
 }
}
