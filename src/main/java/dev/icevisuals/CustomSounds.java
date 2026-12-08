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
import net.minecraft.client.sound.Channel;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.client.sound.AudioStream;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.sound.SoundCategory;
import org.slf4j.LoggerFactory;

/** User-owned short sound effects; missing or invalid files leave Minecraft audio untouched. */
public final class CustomSounds {
    static final String[] KEYS={"hit","totem","disorientation","dust","trap","plast"};
    static final String[] LABELS={"Удар","Тотем","Дезориентация","Явная пыль","Трапка","Пласт"};
    static final Path DIR=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("sounds");
    private static final String[] DEFAULT={"minecraft:entity.player.attack.strong,minecraft:entity.player.attack.weak,minecraft:entity.player.attack.crit,minecraft:entity.player.attack.knockback,minecraft:entity.player.attack.sweep,minecraft:entity.player.attack.nodamage,minecraft:entity.player.hurt","minecraft:item.totem.use","","","",""};
    private record Audio(byte[] data,AudioFormat format){}
    private record Mapping(Map<String,Integer> events, Map<Integer,Audio> clips){}
    private static volatile Mapping mapping=new Mapping(Map.of(),Map.of());
    private static volatile boolean busy;
    private static volatile long next;
    private static final ExecutorService LOAD=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"IceVisuals-sound-loader");t.setDaemon(true);return t;});
    private static volatile Channel channel;
    private static final AtomicInteger activeSounds=new AtomicInteger();
    private static final ThreadLocal<Boolean> bypass=ThreadLocal.withInitial(()->false);
    private static final java.util.ArrayDeque<String> RECENT=new java.util.ArrayDeque<>();
    public static void bind(Channel c){channel=c;}
    static synchronized List<String> recent(){return List.copyOf(RECENT);}
    private static synchronized void remember(String id){RECENT.remove(id);RECENT.addFirst(id);while(RECENT.size()>30)RECENT.removeLast();}
    static void assign(int index,String id){
        LOAD.execute(()->{try{
            Files.createDirectories(DIR);Path config=DIR.resolve("events.properties");
            var p=new Properties();for(int i=0;i<KEYS.length;i++)p.setProperty(KEYS[i],DEFAULT[i]);
            if(Files.exists(config))try(var in=Files.newBufferedReader(config)){p.load(in);}
            for(int i=0;i<KEYS.length;i++){var set=new LinkedHashSet<>(Arrays.asList(p.getProperty(KEYS[i],"").split(",")));set.remove("");set.remove(id);if(i==index)set.add(id);p.setProperty(KEYS[i],String.join(",",set));}
            var buffer=new StringWriter();p.store(buffer,"Minecraft sound event IDs");ConfigFiles.write(config,buffer.toString());
            configStamp=-1;
        }catch(Exception ex){LoggerFactory.getLogger("IceVisuals").warn("Cannot save sound binding",ex);}finally{next=0;reload();}});
    }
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
        return s!=null&&IceVisualsClient.modulesEnabled()&&play(index,s.soundVolumes[index]/100f,null);
    }
    public static boolean replace(SoundInstance sound){
        var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
        if(bypass.get()||s==null||!IceVisualsClient.modulesEnabled()||m.player==null||m.world==null)return false;
        remember(sound.getId().toString());
        if(!s.customSounds)return false;
        Integer index=mapping.events.get(sound.getId().toString());
        if(index==null||!ready(index))return false;
        float volume=s.soundVolumes[index]/100f;
        if(sound.getCategory()!=SoundCategory.MASTER)volume*=m.options.getSoundVolume(sound.getCategory());
        // Some vanilla sound instances resolve their underlying sample only after this hook.
        try{float gain=sound.getVolume();if(Float.isFinite(gain))volume*=Math.min(1,Math.max(0,gain));}catch(RuntimeException unresolved){/* use the configured local volume */}
        // Do not turn distant world effects into loud unattenuated UI sounds.
        if(!sound.isRelative()&&sound.getAttenuationType()==SoundInstance.AttenuationType.LINEAR){
            double dx=sound.getX()-m.player.getX(),dy=sound.getY()-m.player.getEyeY(),dz=sound.getZ()-m.player.getZ();
            volume*=Math.max(0,1-(float)Math.sqrt(dx*dx+dy*dy+dz*dz)/16);
        }
        if(sound.isRepeatable())return false;
        return play(index,volume,sound);
    }
    // Uses Minecraft's current OpenAL device and its sound executor, not a separate Windows mixer.
    private static boolean play(int index,float volume,SoundInstance original){
        Audio audio=mapping.clips.get(index);Channel c=channel;
        if(audio==null||c==null)return false;
        if(volume<=0)return true;
        if(activeSounds.incrementAndGet()>4){activeSounds.decrementAndGet();return false;}
        float gain=Math.max(0,Math.min(1,volume));PcmStream stream=new PcmStream(audio);
        try{
            c.createSource(SoundEngine.RunMode.STREAMING).whenComplete((manager,error)->{
                if(error!=null||manager==null){stream.close();fallback(original,error);return;}
                try{manager.run(source->{
                    try{
                        source.setRelative(true);source.disableAttenuation();source.setVolume(gain);source.setPitch(1);source.setLooping(false);
                        source.setStream(stream);source.play();
                    }catch(Exception e){stream.close();fallback(original,e);source.stop();}
                });}catch(RuntimeException e){stream.close();fallback(original,e);}
            });return true;
        }catch(RuntimeException e){stream.close();return false;}
    }
    private static void fallback(SoundInstance sound,Throwable error){
        if(error!=null)LoggerFactory.getLogger("IceVisuals").warn("Custom sound playback failed; restoring original",error);
        if(sound==null)return;
        var m=MinecraftClient.getInstance();var world=m.world;m.execute(()->{if(m.world==null||m.world!=world)return;bypass.set(true);try{m.getSoundManager().play(sound);}finally{bypass.remove();}});
    }
    private static final class PcmStream implements AudioStream {
        private final Audio a;private int position;private final java.util.concurrent.atomic.AtomicBoolean released=new java.util.concurrent.atomic.AtomicBoolean();
        PcmStream(Audio audio){a=audio;}
        @Override public AudioFormat getFormat(){return a.format;}
        @Override public ByteBuffer read(int size){
            int remaining=Math.min(size,a.data.length-position);remaining-=remaining%a.format.getFrameSize();
            var out=ByteBuffer.allocateDirect(Math.max(0,remaining));
            if(remaining>0){out.put(a.data,position,remaining);position+=remaining;}return out.flip();
        }
        @Override public void close(){position=a.data.length;if(released.compareAndSet(false,true))activeSounds.decrementAndGet();}
    }
}
