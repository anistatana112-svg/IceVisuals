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
 public static final String ACCOUNT_URL="https://icevisualss.pages.dev/account";
 private static final String API="https://icevisualss.pages.dev/api/client/";
 private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("account.session");
 private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).version(HttpClient.Version.HTTP_1_1).followRedirects(HttpClient.Redirect.NEVER).build();
 private static volatile String token="",hwid="",status="Войдите в аккаунт",nick="",proof="";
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
 static void init(){try{Files.createDirectories(FILE.getParent());Path id=FILE.resolveSibling("device-installation");String seed=Files.exists(id)?Files.readString(id).trim():"";if(!seed.matches("[a-f0-9]{64}")){byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);seed=HexFormat.of().formatHex(bytes);writePrivate(id,seed);}hwid=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(seed.getBytes(java.nio.charset.StandardCharsets.UTF_8)));token="";invalidate();status="Войдите в аккаунт";try{Files.deleteIfExists(FILE);}catch(java.io.IOException ignored){}}catch(Exception e){status="Ошибка чтения привязки";}}
 private static String networkError(Throwable error){
  Throwable cause=error;while(cause.getCause()!=null&&cause.getCause()!=cause)cause=cause.getCause();
  // Never log the request, headers, body, login credentials, or token.
  org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Account HTTPS request failed: {}",cause.getClass().getName());
  if(error instanceof java.net.http.HttpTimeoutException||cause instanceof java.net.SocketTimeoutException||cause instanceof java.net.http.HttpTimeoutException)return "Сайт не ответил вовремя";
  if(cause instanceof java.net.UnknownHostException||cause instanceof java.nio.channels.UnresolvedAddressException)return "DNS: адрес сайта не найден";
  if(cause instanceof javax.net.ssl.SSLException||error instanceof javax.net.ssl.SSLException)return "Ошибка TLS: проверьте Java 21 и сертификаты";
  if(cause instanceof java.net.ConnectException)return "Не удалось подключиться к сайту (TCP)";
  return "Ошибка соединения: "+cause.getClass().getSimpleName();
 }
 static boolean busy(){return busy;}
 static synchronized void login(String username,String password){
  if(busy)return;
  username=username.trim();
  if(!username.matches("[A-Za-z0-9_]{3,16}")||password.isEmpty()||password.length()>128){status="Введите логин и пароль от сайта";return;}
  if(hwid.isEmpty()){status="Не удалось прочитать идентификатор установки";return;}
  clear();final long g=generation;busy=true;status="Вход в аккаунт…";
  var b=new JsonObject();b.addProperty("nick",username);b.addProperty("password",password);b.addProperty("hwid",hwid);
  var req=HttpRequest.newBuilder(URI.create(API+"login")).timeout(Duration.ofSeconds(30)).header("Content-Type","application/json").header("Accept","application/json").header("User-Agent","IceVisuals/1.0.5").POST(HttpRequest.BodyPublishers.ofString(b.toString())).build();
  HTTP.sendAsync(req,HttpResponse.BodyHandlers.ofString()).whenComplete((r,e)->{synchronized(PlusAccess.class){busy=false;if(g!=generation)return;
   if(e!=null){status=networkError(e);return;}
   if(r.statusCode()!=200){status=switch(r.statusCode()){case 401->"Неверный логин или пароль / блокировка";case 403->"Смените временный пароль на сайте";case 409->"Другое устройство: нужен сброс HWID";case 503->"Сервис авторизации или БД недоступны";case 429->"Слишком много попыток";default->"Ошибка сайта HTTP "+r.statusCode();};return;}
   try{String k=JsonParser.parseString(r.body()).getAsJsonObject().get("token").getAsString();if(!k.matches("[a-f0-9]{64}"))throw new IllegalStateException();token=k;next=0;status="Проверка аккаунта…";tick(lastPlaying);}catch(Exception bad){status="Некорректный ответ авторизации";}
  }});
 }
 private static void invalidate(){expires=lease=0;linked=false;proof="";nick="";}
 static synchronized void clear(){generation++;token="";invalidate();next=0;status="Вы вышли из аккаунта";try{Files.deleteIfExists(FILE);}catch(Exception e){status="Не удалось удалить токен с диска";}}
 static synchronized void tick(boolean playing){
  long now=System.currentTimeMillis();if(playing!=lastPlaying){lastPlaying=playing;next=0;}if(token.isEmpty()||hwid.isEmpty()||busy||now<next)return;
  busy=true;next=now+30000;final long g=generation;final String k=token;var b=new JsonObject();b.addProperty("hwid",hwid);b.addProperty("playing",playing);
  var req=HttpRequest.newBuilder(URI.create(API+(playing?"ping":"status"))).timeout(Duration.ofSeconds(30)).header("Content-Type","application/json").header("Accept","application/json").header("User-Agent","IceVisuals/1.0.5").header("Authorization","Bearer "+k).POST(HttpRequest.BodyPublishers.ofString(b.toString())).build();
  HTTP.sendAsync(req,HttpResponse.BodyHandlers.ofString()).whenComplete((r,e)->{synchronized(PlusAccess.class){busy=false;if(g!=generation)return;
   if(e!=null){invalidate();status=networkError(e);return;}
   if(r.statusCode()!=200){invalidate();status=switch(r.statusCode()){case 401->"Токен отозван или аккаунт заблокирован";case 409->"Другое устройство: нужен сброс HWID";case 503->"Сервис авторизации или БД недоступны";case 429->"Слишком много запросов";default->"Ошибка сайта HTTP "+r.statusCode();};if(r.statusCode()==401||r.statusCode()==409){token="";next=Long.MAX_VALUE;}return;}
   try{var o=JsonParser.parseString(r.body()).getAsJsonObject();if(!o.has("ok")||!o.get("ok").getAsBoolean())throw new IllegalStateException();linked=true;expires=o.get("plus").getAsBoolean()?o.get("expires").getAsLong():0;lease=System.currentTimeMillis()/1000+75;nick=o.has("nick")?o.get("nick").getAsString():"";proof=o.has("proof")?o.get("proof").getAsString():"";status="Устройство привязано";}catch(Exception bad){invalidate();status="Некорректный ответ сайта";}
  }});
 }
}
