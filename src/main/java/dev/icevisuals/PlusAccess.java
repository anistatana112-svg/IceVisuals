package dev.icevisuals;
import java.nio.file.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.UUID;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
public final class PlusAccess {
 private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("plus.key");
 private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
 private static volatile String code="",installation="",status="Free";
 private static volatile long expires,lease,next;
 private static volatile boolean busy;
 private static long generation;
 public static boolean active(){long now=System.currentTimeMillis()/1000;return expires>now&&lease>now;}
 public static String status(){return active()?"Plus • до "+java.time.Instant.ofEpochSecond(expires).atZone(java.time.ZoneId.systemDefault()).toLocalDate():status;}
 public static String code(){return active()?code:"";}
 public static String installation(){return installation;}
 public static String badge(){var s=IceVisualsClient.settings;return active()&&s!=null?new String[]{"✦","❄","◆"}[Math.floorMod(s.plusBadge,3)]:"";}
 static void init(){try{Files.createDirectories(FILE.getParent());Path id=FILE.resolveSibling("plus-installation");if(Files.exists(id))installation=Files.readString(id).trim();if(!installation.matches("[a-f0-9]{32}")){installation=UUID.randomUUID().toString().replace("-","");Files.writeString(id,installation);}if(Files.exists(FILE))code=Files.readString(FILE).trim();if(!code.matches("[a-f0-9]{64}"))code="";}catch(Exception e){status="Ошибка чтения ключа";}}
 static synchronized void activate(String key){key=key.trim().toLowerCase(java.util.Locale.ROOT);if(!key.matches("[a-f0-9]{64}")){status="Некорректный ключ (64 символа)";return;}try{Files.createDirectories(FILE.getParent());Files.writeString(FILE,key);code=key;expires=lease=0;generation++;next=0;status="Проверка ключа…";}catch(Exception e){status="Не удалось сохранить ключ";}}
 static synchronized void clear(){generation++;code="";expires=lease=0;next=0;status="Free";try{Files.deleteIfExists(FILE);}catch(Exception e){status="Не удалось удалить файл ключа";}}
 static synchronized void tick(){long now=System.currentTimeMillis();if(code.isEmpty()||installation.isEmpty()||busy||now<next)return;busy=true;next=now+60000;final long g=generation;final String k=code;var b=new JsonObject();b.addProperty("code",k);b.addProperty("installation",installation);var req=HttpRequest.newBuilder(URI.create("https://icevisuals.anistatana112.workers.dev/plus/status")).timeout(Duration.ofSeconds(10)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(b.toString())).build();HTTP.sendAsync(req,HttpResponse.BodyHandlers.ofString()).whenComplete((r,e)->{synchronized(PlusAccess.class){busy=false;if(g!=generation)return;if(e!=null||r.statusCode()!=200){status="Сервис Plus недоступен";return;}try{var o=JsonParser.parseString(r.body()).getAsJsonObject();expires=o.get("expires").getAsLong();lease=Math.min(expires,System.currentTimeMillis()/1000+120);status=active()?"Plus":"Ключ недействителен или истёк";}catch(Exception bad){expires=lease=0;status="Ошибка ответа Plus";}}});}
}
