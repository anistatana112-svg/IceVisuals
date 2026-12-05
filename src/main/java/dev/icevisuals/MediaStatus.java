package dev.icevisuals;
final class MediaStatus {
 static volatile String title="Нет активного трека",artist="",state="";
 static volatile String cover="";
 private static final java.util.concurrent.ExecutorService IO=java.util.concurrent.Executors.newCachedThreadPool(r->{Thread t=new Thread(r,"IceVisuals-media");t.setDaemon(true);return t;});private static long next;private static volatile boolean busy;
 static void poll(){if(busy||System.currentTimeMillis()<next)return;next=System.currentTimeMillis()+5000;if(!System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("win")){state="Требуется Windows";return;}busy=true;java.util.concurrent.CompletableFuture.runAsync(()->{Process p=null;try{
 String script;
 try(var in=MediaStatus.class.getResourceAsStream("/assets/icevisuals/media.ps1")){
     if(in==null)throw new java.io.IOException("Missing media bridge");
     script=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
 }
 p=new ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-EncodedCommand",java.util.Base64.getEncoder().encodeToString(script.getBytes(java.nio.charset.StandardCharsets.UTF_16LE))).redirectErrorStream(true).start();final Process running=p;var received=new java.util.concurrent.atomic.AtomicBoolean();var nativeArtwork=new java.util.concurrent.atomic.AtomicBoolean();var diagnostics=new StringBuffer();var output=java.util.concurrent.CompletableFuture.runAsync(()->{try(var reader=running.inputReader(java.nio.charset.StandardCharsets.UTF_8)){String line;while((line=reader.readLine())!=null){if(line.startsWith("\uFEFF"))line=line.substring(1);if(line.startsWith("ICE_MEDIA:")){var data=com.google.gson.JsonParser.parseString(line.substring(10)).getAsJsonObject();String newTitle=data.get("title").getAsString(),newArtist=data.get("artist").getAsString();if(!newTitle.equals(title)||!newArtist.equals(artist))cover="";title=newTitle;artist=newArtist;state=data.get("state").getAsString();received.set(true);}else if(line.startsWith("ICE_COVER:")){String image=CoverArt.prepare(line.substring(10));
 if(!image.isBlank() || !IceVisualsClient.settings.catalogArtwork)cover=image;
 nativeArtwork.set(!image.isBlank());}else if(line.startsWith("ICE_COVER_ERROR:")){org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Album cover: {}",line.substring(16));}else if(diagnostics.length()<2000)diagnostics.append(line).append(' ');}}catch(Exception e){diagnostics.append(e);}},IO);boolean finished=p.waitFor(25,java.util.concurrent.TimeUnit.SECONDS);if(!finished)p.destroyForcibly();output.get(3,java.util.concurrent.TimeUnit.SECONDS);if(!received.get())throw new IllegalStateException((finished?"No media payload":"PowerShell media query timed out")+"; "+diagnostics);
 if(!nativeArtwork.get() && IceVisualsClient.settings.catalogArtwork && !artist.isBlank()){
     String artwork=CoverArt.prepare(CatalogArtwork.lookup(title,artist));
     if(IceVisualsClient.settings.catalogArtwork)cover=artwork;
 }
 }catch(Exception e){title="Медиасеанс недоступен";artist="";state="См. latest.log";cover="";org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Windows media query failed",e);}finally{if(p!=null&&p.isAlive())p.destroyForcibly();busy=false;}},IO);}
}
