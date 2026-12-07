package dev.icevisuals;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.*;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/** Bounded parallel JPEG compression. Only the muxer thread touches the AVI file. */
final class ParallelVideoWriter {
    final int width,height;
    private final ArrayBlockingQueue<int[]> free;
    private final ArrayBlockingQueue<Job> ordered;
    private final ExecutorService encoders;
    private final ThreadLocal<BufferedImage> images;
    private final CountDownLatch ended=new CountDownLatch(1);
    private volatile boolean finishing;
    private volatile String failure="";
    private volatile Path result;
    private volatile int frames;
    private final Path directory;
    private final int initialRate;
    private record Job(int[] pixels,long stamp,Future<byte[]> jpeg){}
    ParallelVideoWriter(Path directory,int w,int h,int rate,int threads){
        this.directory=directory;width=w;height=h;initialRate=rate;
        int capacity=Math.max(4,threads*3);free=new ArrayBlockingQueue<>(capacity);ordered=new ArrayBlockingQueue<>(capacity);
        for(int i=0;i<capacity;i++)free.add(new int[w*h]);
        images=ThreadLocal.withInitial(()->new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB));
        encoders=Executors.newFixedThreadPool(threads,r->{Thread t=new Thread(r,"IceVisuals-video-encode");t.setDaemon(true);t.setPriority(Thread.NORM_PRIORITY-1);return t;});
        Thread writer=new Thread(this::run,"IceVisuals-video-mux");writer.setDaemon(true);writer.start();
    }
    int[] acquire(){return finishing||!failure.isEmpty()?null:free.poll();}
    void release(int[] pixels){if(pixels!=null)free.offer(pixels);}
    synchronized boolean submit(int[] pixels,long stamp){
        if(finishing||!failure.isEmpty()){release(pixels);return false;}
        try{Future<byte[]> future=encoders.submit(()->encode(pixels));ordered.add(new Job(pixels,stamp,future));return true;}
        catch(RejectedExecutionException e){release(pixels);return false;}
    }
    static void flipInto(int[] src,int[] dst,int w,int h){for(int y=0;y<h;y++)System.arraycopy(src,(h-1-y)*w,dst,y*w,w);}
    private byte[] encode(int[] pixels)throws IOException{
        BufferedImage image=images.get();int[] target=((DataBufferInt)image.getRaster().getDataBuffer()).getData();flipInto(pixels,target,width,height);
        var codec=ImageIO.getImageWritersByFormatName("jpeg").next();
        try(var bytes=new ByteArrayOutputStream(64*1024);var output=new MemoryCacheImageOutputStream(bytes)){
            codec.setOutput(output);var p=codec.getDefaultWriteParam();p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);p.setCompressionQuality(.65f);
            codec.write(null,new IIOImage(image,null,null),p);output.flush();return bytes.toByteArray();
        }finally{codec.dispose();}
    }
    private void run(){
        Path part=null;AviRecording video=null;long first=0,last=0;
        try{
            while(!finishing||!ordered.isEmpty()){
                Job job=ordered.poll(50,TimeUnit.MILLISECONDS);if(job==null)continue;
                try{
                    byte[] jpeg=job.jpeg.get();
                    if(!failure.isEmpty())continue;
                    if(video==null){Files.createDirectories(directory);part=Files.createTempFile(directory,"IceVisuals-"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"))+"-",".avi.part");video=new AviRecording(part,width,height,initialRate);first=job.stamp;}
                    if(!video.append(jpeg)){failure="Достигнут лимит размера AVI";finish();continue;}
                    last=job.stamp;frames=video.frames();
                }catch(Exception e){failure="Ошибка кодирования: "+e.getClass().getSimpleName();finish();}
                finally{release(job.pixels);}
            }
            if(video!=null){if(frames>1&&last>first)video.setMeasuredRate(last-first);video.close();video=null;}
            if(part!=null){if(frames>0){Path path=part.resolveSibling(part.getFileName().toString().replaceFirst("\\.part$",""));try{Files.move(part,path,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(part,path);}result=path;}else Files.deleteIfExists(part);}
        }catch(Exception e){failure="Ошибка сохранения: "+e.getClass().getSimpleName();}
        finally{if(video!=null)try{video.close();}catch(IOException ignored){}finish();ended.countDown();}
    }
    synchronized void finish(){if(!finishing){finishing=true;encoders.shutdown();}}
    boolean done(){return ended.getCount()==0;}
    void await(long millis){try{ended.await(millis,TimeUnit.MILLISECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
    Path result(){return result;}
    String failure(){return failure;}
    int frames(){return frames;}
}
