package dev.icevisuals;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Validates the standalone video muxer without starting the game. */
public final class AviRecordingTest {
    public static void main(String[] args)throws Exception{
        Path path=Files.createTempFile("icevisuals-recorder-", ".avi");
        try{
            var image=new BufferedImage(320,180,BufferedImage.TYPE_INT_RGB);
            var g=image.createGraphics();
            try(var video=new AviRecording(path,320,180,20)){
                for(int i=0;i<60;i++){
                    g.setColor(Color.DARK_GRAY);g.fillRect(0,0,320,180);
                    g.setColor(Color.RED);g.fillRect(i*4,40,32,32);
                    var bytes=new ByteArrayOutputStream();ImageIO.write(image,"jpeg",bytes);
                    if(!video.append(bytes.toByteArray()))throw new AssertionError("unexpected limit");
                }
                if(video.frames()!=60)throw new AssertionError("frame count");
                video.setMeasuredRate(590_000_000L); // 100 actual FPS, above the former limits.
            }finally{g.dispose();}
            try(var file=new RandomAccessFile(path.toFile(),"r")){
                if(file.readInt()!=0x52494646||Integer.toUnsignedLong(Integer.reverseBytes(file.readInt()))!=file.length()-8||file.readInt()!=0x41564920)throw new AssertionError("RIFF header");
                file.seek(32);if(Integer.reverseBytes(file.readInt())!=10000)throw new AssertionError("measured FPS");
                file.seek(128);if(Integer.reverseBytes(file.readInt())!=1000||Integer.reverseBytes(file.readInt())!=100000)throw new AssertionError("AVI rate/scale");
                file.seek(file.length()-8-60*16);
                if(file.readInt()!=0x69647831||Integer.reverseBytes(file.readInt())!=60*16)throw new AssertionError("seek index");
            }
            System.out.println("AVI recording muxer test passed");
        }finally{Files.deleteIfExists(path);}
    }
}
