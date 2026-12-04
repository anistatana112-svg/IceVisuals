package dev.icevisuals;
import java.nio.file.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.HexFormat;
import java.security.SecureRandom;
import java.security.MessageDigest;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
public final class PlusAccess {
 public static final String ACCOUNT_URL="https://icevisualss.pages.dev/account.html";
 private static final String API="https://icevisualss.pages.dev/api/client/";
 private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("device.token");
 private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).followRedirects(HttpClient.Redirect.NEVER).build();
 private static volatile String token="",hwid="",status="Устройство не привязано",nick="",proof="";
 private static volatile long expires,lease,next;
 private static volatile boolean linked,busy;
 private static boolean lastPlaying;
 private static long generation;
 public static boolean active(){long now=System.currentTimeMillis()/1000;return linked&&expires>now&&lease>now;}
 public static boolean linked(){return linked&&lease>System.currentTimeMillis()/1000;}
 public static String status(){return linked()?(nick.isBlank()?"Устройство привязано":nick)+" • "+(active()?"Plus до "+java.time.Instant.ofEpochSecond(expires).atZone(java.time.ZoneId.systemDefault()).toLocalDate():"Free"):status;}
 public static String proof(){return active()?proof:"";}
 public static String badge(){var s=IceVisualsClient.settings;return active()&&s!=null?new String[]{"✦","❄","◆"}[Math.floorMod(s.plusBadge,3)]:"";}
 private static void writePrivate(Path path,String value)throws java.io.IOException{Files.writeString(path,value,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);try{Files.setPosixFilePermissions(path,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));}catch(UnsupportedOperationException ignored){}}
 static void init(){try{Files.createDirectories(FILE.getParent());Path id=FILE.resolveSibling("device-installation");String seed=Files.exists(id)?Files.readString(id).trim():"";if(!seed.matches("[a-f0-9]{64}")){byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);seed=HexFormat.of().formatHex(bytes);writePrivate(id,seed);}hwid=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(seed.getBytes(java.nio.charset.StandardCharsets.UTF_8)));if(Files.exists(FILE))token=Files.readString(FILE).trim();if(!token.matches("[a-f0-9]{64}"))token="";if(!token.isEmpty())status="Проверка привязки…";}catch(Exception e){status="Ошибка чтения привязки";}}
 static synchronized void activate(String key){key=key.trim();if(!key.matches("[a-f0-9]{64}")){status="Токен должен содержать 64 hex-символа";return;}try{Files.createDirectories(FILE.getParent());writePrivate(FILE,key);token=key;invalidate();generation++;next=0;status="Проверка токена…";}catch(Exception e){status="Не удалось сохранить токен";}}
 private static void invalidate(){expires=lease=0;linked=false;proof="";nick="";}
 static synchronized void clear(){generation++;token="";invalidate();next=0;status="Устройство отвязано локально";try{Files.deleteIfExists(FILE);}catch(Exception e){status="Не удалось удалить токен с диска";}}
 static synchronized void tick(boolean playing){
  long now=System.currentTimeMillis();if(playing!=lastPlaying){lastPlaying=playing;next=0;}if(token.isEmpty()||hwid.isEmpty()||busy||now<next)return;
  busy=true;next=now+30000;final long g=generation;final String k=token;var b=new JsonObject();b.addProperty("hwid",hwid);b.addProperty("playing",playing);
  var req=HttpRequest.newBuilder(URI.create(API+(playing?"ping":"status"))).timeout(Duration.ofSeconds(10)).header("Content-Type","application/json").header("Authorization","Bearer "+k).POST(HttpRequest.BodyPublishers.ofString(b.toString())).build();
  HTTP.sendAsync(req,HttpResponse.BodyHandlers.ofString()).whenComplete((r,e)->{synchronized(PlusAccess.class){busy=false;if(g!=generation)return;
   if(e!=null){invalidate();status="Нет соединения с сайтом";return;}
   if(r.statusCode()!=200){invalidate();status=switch(r.statusCode()){case 401->"Токен отозван или аккаунт заблокирован";case 409->"Другое устройство: нужен сброс HWID";case 429->"Слишком много запросов";default->"Ошибка сайта HTTP "+r.statusCode();};if(r.statusCode()==401||r.statusCode()==409){next=Long.MAX_VALUE;}return;}
   try{var o=JsonParser.parseString(r.body()).getAsJsonObject();if(!o.has("ok")||!o.get("ok").getAsBoolean())throw new IllegalStateException();linked=true;expires=o.get("plus").getAsBoolean()?o.get("expires").getAsLong():0;lease=System.currentTimeMillis()/1000+75;nick=o.has("nick")?o.get("nick").getAsString():"";proof=o.has("proof")?o.get("proof").getAsString():"";status="Устройство привязано";}catch(Exception bad){invalidate();status="Некорректный ответ сайта";}
  }});
 }
}
