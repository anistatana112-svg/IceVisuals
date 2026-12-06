package dev.icevisuals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.*;
import org.slf4j.LoggerFactory;

final class MediaStatus {
    static volatile String title="Нет активного трека",artist="",state="",cover="",notice="";
    private static volatile Snapshot snapshot=new Snapshot("","","","",0,0,0,0,false,false,false,false);
    private record Snapshot(String app,String title,String artist,String state,long position,long start,long end,long sampled,boolean seek,boolean previous,boolean next,boolean toggle){}
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"IceVisuals-media");t.setDaemon(true);return t;});
    private static final ExecutorService READ=Executors.newCachedThreadPool(r->{Thread t=new Thread(r,"IceVisuals-media-output");t.setDaemon(true);return t;});
    private static volatile long next;
    private static volatile boolean busy,commandPending;
    private static String script;
    private static boolean windows(){return System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");}
    private static String str(JsonObject d,String k){return d.has(k)&&!d.get(k).isJsonNull()?d.get(k).getAsString():"";}
    private static long number(JsonObject d,String k){return d.has(k)?d.get(k).getAsLong():0;}
    private static boolean flag(JsonObject d,String k){return d.has(k)&&d.get(k).getAsBoolean();}
    static boolean playing(){return snapshot.state.equals("Playing");}
    static boolean seekable(){var s=snapshot;return s.seek&&s.end>s.start&&!commandPending;}
    static boolean supported(String action){var s=snapshot;return !commandPending&&!s.app.isEmpty()&&switch(action){case "previous"->s.previous;case "next"->s.next;case "toggle"->s.toggle;case "seek"->seekable();default->false;};}
    static long duration(){var s=snapshot;return Math.max(0,s.end-s.start);}
    static long position(){var s=snapshot;return Math.max(0,Math.min(Math.max(0,s.end-s.start),s.position-s.start+(s.state.equals("Playing")?Math.max(0,System.currentTimeMillis()-s.sampled):0)));}
    static String time(long ms){long sec=Math.max(0,ms/1000);return String.format(Locale.ROOT,"%d:%02d",sec/60,sec%60);}
    static String status(){return switch(state){case "Playing"->"Играет";case "Paused"->"Пауза";case "Stopped"->"Остановлено";default->state;};}
    static void poll(){
        if(busy||commandPending||System.currentTimeMillis()<next)return;
        if(!windows()){state="Требуется Windows";return;}
        busy=true;next=System.currentTimeMillis()+3000;
        WORK.execute(()->{try{query();}catch(Exception e){
            snapshot=new Snapshot("","","","",0,0,0,0,false,false,false,false);
            title="Медиасеанс недоступен";artist="";state="См. latest.log";cover="";
            LoggerFactory.getLogger("IceVisuals").warn("Windows media query failed",e);
        }finally{busy=false;}});
    }
    static void control(String action,long elapsed){
        if(!IceVisualsClient.modulesEnabled()||!windows()||!supported(action))return;
        Snapshot target=snapshot;
        commandPending=true;notice="";
        WORK.execute(()->{try{
            var env=new java.util.HashMap<String,String>();
            env.put("ICE_MEDIA_ACTION",action);env.put("ICE_MEDIA_APP",target.app);
            env.put("ICE_MEDIA_TITLE",target.title);env.put("ICE_MEDIA_ARTIST",target.artist);
            env.put("ICE_MEDIA_POSITION",Long.toString((target.start+Math.max(0,Math.min(target.end-target.start,elapsed)))*10000));
            var lines=run(env);
            notice=lines.contains("ICE_ACTION:true")?"":"Плеер отклонил команду";
            query();
        }catch(Exception e){notice="Команда не выполнена";LoggerFactory.getLogger("IceVisuals").warn("Media command failed",e);}
        finally{next=System.currentTimeMillis()+1000;commandPending=false;}});
    }
    private static void query() throws Exception{
        var lines=run(java.util.Map.of());
        boolean received=false;String raw="",album="";
        for(String line:lines){
            if(line.startsWith("ICE_MEDIA:")){
                JsonObject d=JsonParser.parseString(line.substring(10)).getAsJsonObject();album=str(d,"album");
                var updated=new Snapshot(str(d,"app"),str(d,"title"),str(d,"artist"),str(d,"state"),number(d,"position"),number(d,"start"),number(d,"end"),System.currentTimeMillis(),flag(d,"seek"),flag(d,"previous"),flag(d,"next"),flag(d,"toggle"));
                if(!updated.title.equals(title)||!updated.artist.equals(artist)||!updated.app.equals(snapshot.app))cover="";
                snapshot=updated;title=updated.title;artist=updated.artist;state=updated.state;received=true;
            }else if(line.startsWith("ICE_COVER:"))raw=line.substring(10);
            else if(line.startsWith("ICE_COVER_ERROR:"))LoggerFactory.getLogger("IceVisuals").debug("Album cover: {}",line.substring(16));
        }
        if(!received)throw new IllegalStateException("No media payload: "+String.join(" ",lines).substring(0,Math.min(1000,String.join(" ",lines).length())));
        String image=CoverArt.prepare(raw);
        if(!image.isBlank())cover=image;
        else if(IceVisualsClient.settings.catalogArtwork&&!artist.isBlank()){
            String fallback=CoverArt.prepare(CatalogArtwork.lookup(title,artist,album));
            if(IceVisualsClient.settings.catalogArtwork&&!fallback.isBlank())cover=fallback;
        }
    }
    private static java.util.List<String> run(java.util.Map<String,String> env) throws Exception{
        if(script==null)try(var in=MediaStatus.class.getResourceAsStream("/assets/icevisuals/media.ps1")){
            if(in==null)throw new java.io.IOException("Missing media bridge");
            script=Base64.getEncoder().encodeToString(new String(in.readAllBytes(),StandardCharsets.UTF_8).getBytes(StandardCharsets.UTF_16LE));
        }
        var builder=new ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-EncodedCommand",script).redirectErrorStream(true);
        builder.environment().keySet().removeIf(k->k.startsWith("ICE_MEDIA_"));builder.environment().putAll(env);
        Process p=builder.start();
        var output=CompletableFuture.supplyAsync(()->{try(var reader=p.inputReader(StandardCharsets.UTF_8)){return reader.lines().map(line->line.startsWith("\uFEFF")?line.substring(1):line).toList();}catch(Exception e){throw new CompletionException(e);}},READ);
        try{if(!p.waitFor(20,TimeUnit.SECONDS))throw new TimeoutException("Media bridge timed out");return output.get(3,TimeUnit.SECONDS);}
        finally{if(p.isAlive())p.destroyForcibly();}
    }
}
