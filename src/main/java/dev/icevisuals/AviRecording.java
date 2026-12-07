package dev.icevisuals;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;

/** Small streaming RIFF AVI/MJPEG muxer. No external executable or codec download. */
final class AviRecording implements Closeable {
    static final long MAX_BYTES=1_800_000_000L;
    private final RandomAccessFile file;
    private final int width,height;
    private int rate,scale=1;
    private final long totalFrames,streamLength,moviSize,moviBase,microseconds,streamScale,streamRate;
    private final ArrayList<Index> entries=new ArrayList<>();
    private record Index(int offset,int size){}
    private boolean closed;
    AviRecording(Path path,int w,int h,int fps)throws IOException{
        if(w<1||h<1||w>1920||h>1080||fps<1)throw new IllegalArgumentException("video format");
        width=w;height=h;rate=fps;
        file=new RandomAccessFile(path.toFile(),"rw");
        try{
            file.setLength(0);
            tag("RIFF");le(0);tag("AVI ");
            tag("LIST");long hdrl=file.getFilePointer();le(0);tag("hdrl");
            tag("avih");le(56);microseconds=file.getFilePointer();le(1_000_000/fps);le(0);le(0);le(0x10);
            totalFrames=file.getFilePointer();le(0);
            le(0);le(1);le(w*h*3);le(w);le(h);
            for(int i=0;i<4;i++)le(0);
            tag("LIST");long strl=file.getFilePointer();le(0);tag("strl");
            tag("strh");le(56);tag("vids");tag("MJPG");le(0);shortLe(0);shortLe(0);
            le(0);streamScale=file.getFilePointer();le(1);streamRate=file.getFilePointer();le(fps);le(0);streamLength=file.getFilePointer();le(0);
            le(w*h*3);le(-1);le(0);shortLe(0);shortLe(0);shortLe(w);shortLe(h);
            tag("strf");le(40);le(40);le(w);le(h);shortLe(1);shortLe(24);tag("MJPG");
            le(w*h*3);le(0);le(0);le(0);le(0);
            long end=file.getFilePointer();patch(strl,end-strl-4);patch(hdrl,end-hdrl-4);
            tag("LIST");moviSize=file.getFilePointer();le(0);moviBase=file.getFilePointer();tag("movi");
        }catch(IOException e){file.close();throw e;}
    }
    /** AVI uses a constant timebase; measure the real average frame interval at close. */
    void setMeasuredRate(long spanNanos){
        if(entries.size()<2||spanNanos<=0)return;
        scale=1000;rate=(int)Math.max(1,Math.min(Integer.MAX_VALUE,Math.round((entries.size()-1)*1e12/spanNanos)));
    }
    int frames(){return entries.size();}
    boolean append(byte[] jpeg)throws IOException{
        if(closed)throw new IOException("AVI closed");
        if(jpeg.length<4||jpeg[0]!=(byte)0xff||jpeg[1]!=(byte)0xd8)throw new IOException("Invalid JPEG");
        long at=file.getFilePointer();
        // Include the eventual idx1 table and padding in the limit.
        if(at+8+jpeg.length+(jpeg.length&1)+8+16L*(entries.size()+1)>MAX_BYTES)return false;
        tag("00dc");le(jpeg.length);file.write(jpeg);if((jpeg.length&1)!=0)file.write(0);
        entries.add(new Index((int)(at-moviBase),jpeg.length));return true;
    }
    private void tag(String value)throws IOException{file.writeBytes(value);}
    private void shortLe(int n)throws IOException{file.write(n&255);file.write((n>>>8)&255);}
    private void le(int n)throws IOException{shortLe(n);shortLe(n>>>16);}
    private void patch(long offset,long value)throws IOException{
        long old=file.getFilePointer();file.seek(offset);le((int)value);file.seek(old);
    }
    @Override public void close()throws IOException{
        if(closed)return;closed=true;
        try{
            // Discard any incomplete tail before building the index.
            long end=entries.isEmpty()?moviBase+4:moviBase+entries.getLast().offset+8L+entries.getLast().size+(entries.getLast().size&1);
            file.setLength(end);file.seek(end);patch(moviSize,end-moviSize-4);
            tag("idx1");le(entries.size()*16);
            for(Index i:entries){tag("00dc");le(0x10);le(i.offset);le(i.size);}
            long full=file.getFilePointer();patch(4,full-8);patch(totalFrames,entries.size());patch(streamLength,entries.size());
            patch(microseconds,Math.max(1,Math.round(1_000_000.0*scale/rate)));patch(streamScale,scale);patch(streamRate,rate);
            file.getFD().sync();
        }finally{file.close();}
    }
}
