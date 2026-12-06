package dev.icevisuals;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sound.sampled.*;
import javazoom.jl.decoder.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import org.slf4j.LoggerFactory;

/** User-owned short sound effects; missing or invalid files leave Minecraft audio untouched. */
public final class CustomSounds {
    static final String[] KEYS={"hit","totem","disorientation","dust","trap","plast"};
    static final String[] LABELS={"Удар","Тотем","Дезориентация","Явная пыль","Трапка","Пласт"};
    static final Path DIR=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("sounds");
    private static final String[] DEFAULT={"minecraft:entity.player.attack.strong,minecraft:entity.player.attack.weak,minecraft:entity.player.attack.crit,minecraft:entity.player.attack.knockback,minecraft:entity.player.attack.sweep","minecraft:item.totem.use","","","",""};
    private record Audio(byte[] data,AudioFormat format){}
    private record Mapping(Map<String,Integer> events, Map<Integer,Audio> clips){}
    private static volatile Mapping mapping=new Mapping(Map.of(),Map.of());
    private static volatile boolean busy;
    private static volatile long next;
    private static final ExecutorService LOAD=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"IceVisuals-sound-loader");t.setDaemon(true);return t;});
    private static final ThreadPoolExecutor PLAY=new ThreadPoolExecutor(3,3,10,TimeUnit.SECONDS,new ArrayBlockingQueue<>(4),r->{Thread t=new Thread(r,"IceVisuals-sound");t.setDaemon(true);return t;},new ThreadPoolExecutor.AbortPolicy());
    private static final Map<Integer,String> stamps=new HashMap<>();
    private static final Map<Integer,Audio> cache=new HashMap<>();
    private static long configStamp=-1;
    private static Map<String,Integer> events=Map.of();
    static void tick(IceSettings s){
        if(!s.customSounds||!IceVisualsClient.modulesEnabled()||System.currentTimeMillis()<next)return;
        reload();
    }
    static void reload(){
        if(busy)return;busy=true;next=System.currentTimeMillis()+3000;
        LOAD.execute(()->{try{
            Files.createDirectories(DIR);
            Path config=DIR.resolve("events.properties");
            if(!Files.exists(config)){
                var p=new Properties();for(int i=0;i<KEYS.length;i++)p.setProperty(KEYS[i],DEFAULT[i]);
                try(var out=Files.newOutputStream(config,StandardOpenOption.CREATE_NEW)){p.store(out,"Minecraft sound event IDs, comma separated. Add exact custom-server IDs to the empty entries.");}
            }
            long stamp=Files.getLastModifiedTime(config).toMillis();
            if(stamp!=configStamp&&Files.size(config)<65536){
                var p=new Properties();try(var reader=Files.newBufferedReader(config)){p.load(reader);}
                Map<String,Integer> nextEvents=new HashMap<>();
                for(int i=0;i<KEYS.length;i++)for(String event:p.getProperty(KEYS[i],DEFAULT[i]).split(",")){
                    event=event.strip();if(event.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))nextEvents.putIfAbsent(event,i);
                }
                events=Map.copyOf(nextEvents);configStamp=stamp;
            }
            for(int i=0;i<KEYS.length;i++){
                Path mp3=DIR.resolve(KEYS[i]+".mp3");
                Path file=Files.isRegularFile(mp3,LinkOption.NOFOLLOW_LINKS)?mp3:DIR.resolve(KEYS[i]+".wav");
                String key=Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)?file.getFileName()+":"+Files.getLastModifiedTime(file).toMillis()+":"+Files.size(file):"";
                if(key.equals(stamps.get(i)))continue;
                stamps.put(i,key);cache.remove(i);
                if(!key.isEmpty()&&Files.size(file)<=4_000_000)try{cache.put(i,decode(file));}
                catch(Exception e){LoggerFactory.getLogger("IceVisuals").warn("Invalid custom sound {}",file.getFileName(),e);}
            }
            mapping=new Mapping(events,Map.copyOf(cache));
        }catch(Exception e){LoggerFactory.getLogger("IceVisuals").warn("Custom sound load failed",e);}
        finally{busy=false;}});
    }
    private static Audio decode(Path file)throws Exception{
        if(file.getFileName().toString().endsWith(".wav")){
            try(var input=AudioSystem.getAudioInputStream(file.toFile())){
                AudioFormat src=input.getFormat();
                if(src.getChannels()<1||src.getChannels()>2||src.getSampleRate()<8000||src.getSampleRate()>48000)throw new IOException("Unsupported WAV format");
                AudioFormat format=new AudioFormat(src.getSampleRate(),16,src.getChannels(),true,false);
                try(var pcm=AudioSystem.getAudioInputStream(format,input)){
                    int max=(int)(format.getFrameRate()*format.getFrameSize()*12);
                    byte[] data=pcm.readNBytes(max+1);if(data.length>max||data.length==0)throw new IOException("Sound must be at most 12 seconds");
                    return new Audio(data,format);
                }
            }
        }
        try(var in=new BufferedInputStream(Files.newInputStream(file))){
            Bitstream bitstream=new Bitstream(in);Decoder decoder=new Decoder();
            var out=new ByteArrayOutputStream();int rate=0,channels=0,frames=0;
            try{
                Header header;
                while((header=bitstream.readFrame())!=null){
                    try{
                        SampleBuffer samples=(SampleBuffer)decoder.decodeFrame(header,bitstream);
                        if(rate==0){rate=samples.getSampleFrequency();channels=samples.getChannelCount();if(rate<8000||rate>48000||channels<1||channels>2)throw new IOException("Unsupported MP3 format");}
                        if(rate!=samples.getSampleFrequency()||channels!=samples.getChannelCount())throw new IOException("Mixed audio format");
                        short[] data=samples.getBuffer();int len=samples.getBufferLength();
                        frames+=len/channels;if(frames>rate*12)throw new IOException("Sound must be at most 12 seconds");
                        for(int j=0;j<len;j++){out.write(data[j]&255);out.write((data[j]>>>8)&255);}
                    }finally{bitstream.closeFrame();}
                }
            }finally{bitstream.close();}
            if(rate==0||out.size()==0)throw new IOException("Empty sound");
            return new Audio(out.toByteArray(),new AudioFormat(rate,16,channels,true,false));
        }
    }
    static boolean ready(int index){return mapping.clips.containsKey(index);}
    static boolean preview(int index){
        var s=IceVisualsClient.settings;
        return s!=null&&IceVisualsClient.modulesEnabled()&&play(index,s.soundVolumes[index]/100f*MinecraftClient.getInstance().options.getSoundVolume(SoundCategory.MASTER));
    }
    public static boolean replace(SoundInstance sound){
        var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
        if(s==null||!s.customSounds||!IceVisualsClient.modulesEnabled()||m.player==null||m.world==null)return false;
        Integer index=mapping.events.get(sound.getId().toString());
        if(index==null||!ready(index))return false;
        float volume=s.soundVolumes[index]/100f*m.options.getSoundVolume(SoundCategory.MASTER);
        if(sound.getCategory()!=SoundCategory.MASTER)volume*=m.options.getSoundVolume(sound.getCategory());
        // Some vanilla sound instances resolve their underlying sample only after this hook.
        try{float gain=sound.getVolume();if(Float.isFinite(gain))volume*=Math.min(1,Math.max(0,gain));}catch(RuntimeException unresolved){/* use the configured local volume */}
        // Do not turn distant world effects into loud unattenuated UI sounds.
        if(!sound.isRelative()&&sound.getAttenuationType()==SoundInstance.AttenuationType.LINEAR){
            double dx=sound.getX()-m.player.getX(),dy=sound.getY()-m.player.getEyeY(),dz=sound.getZ()-m.player.getZ();
            volume*=Math.max(0,1-(float)Math.sqrt(dx*dx+dy*dy+dz*dz)/16);
        }
        if(sound.isRepeatable())return false;
        return play(index,volume);
    }
    private static boolean play(int index,float volume){
        Audio a=mapping.clips.get(index);if(a==null)return false;
        if(volume<=0)return true;
        try{if(!AudioSystem.isLineSupported(new DataLine.Info(SourceDataLine.class,a.format)))return false;}catch(RuntimeException unsupported){return false;}
        try{PLAY.execute(()->{
            if(!IceVisualsClient.modulesEnabled()||(!IceVisualsClient.settings.customSounds&&MinecraftClient.getInstance().currentScreen==null))return;
            byte[] data=a.data.clone();float gain=Math.max(0,Math.min(1,volume));
            for(int i=0;i+1<data.length;i+=2){short sample=(short)((data[i]&255)|(data[i+1]<<8));int value=Math.round(sample*gain);data[i]=(byte)value;data[i+1]=(byte)(value>>8);}
            try(SourceDataLine line=AudioSystem.getSourceDataLine(a.format)){
                line.open(a.format);line.start();line.write(data,0,data.length);line.drain();
            }catch(Exception e){LoggerFactory.getLogger("IceVisuals").debug("Custom sound playback failed",e);}
        });return true;}catch(RejectedExecutionException ignored){return false;}
    }
}
