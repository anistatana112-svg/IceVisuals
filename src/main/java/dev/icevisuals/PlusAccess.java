package dev.icevisuals;
import java.nio.file.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
public final class PlusAccess {
 public static final String ACCOUNT_URL=Endpoints.get("account");
 private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("account.session");
 private static final long SESSION_SECONDS=86400L;
 private static final SecureRandom RNG=new SecureRandom();
 private static volatile String hwid="",challenge="",status="Войдите через браузер",nick="";
 private static volatile long expires,lease,leaseNanos,plusNanos;
 private static volatile boolean linked;
 private static PublicKey verificationKey;
 private static final HttpClient PLAY_HTTP=HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
 private static String playToken="";
 private static volatile String communityProof="";
 private static boolean restoreBusy,manualLogin;
 private static long nextRestore;
 private static boolean playBusy,reportedPlaying,playMayBeActive,closing;
 private static java.util.concurrent.CompletableFuture<HttpResponse<String>> playRequest;
 private static long nextPlayPing,retryPlayAfter;
 private static volatile long confirmedPlayed=-1;
 private static volatile String playStatus="Ожидание входа в мир";
 private static final long PLAY_INTERVAL=15_000_000_000L, PLAY_RETRY=5_000_000_000L;
 private static String random(){byte[] b=new byte[32];RNG.nextBytes(b);return HexFormat.of().formatHex(b);}
 private static long now(){return System.currentTimeMillis()/1000;}
 public static boolean linked(){return linked&&now()<lease&&System.nanoTime()-leaseNanos<0;}
 public static boolean active(){return linked()&&now()<expires&&System.nanoTime()-plusNanos<0;}
 public static String status(){return linked()?nick+" • "+(active()?"Plus":"Free")+" • "+Math.max(0,Math.min(lease-now(),(leaseNanos-System.nanoTime())/1000000000L))+" сек.":status;}
 public static String proof(){return active()?communityProof:"";}
 static synchronized String playtimeStatus(){if(playToken.isEmpty())return "Учёт времени: требуется вход";long v=confirmedPlayed;return (v>=0?"Всего: "+(v/3600)+" ч "+(v%3600/60)+" мин "+v%60+" сек • ":"Время: ")+playStatus;}
 // Sent only to the existing first-party HTTPS Community endpoint, never to Mojang.
 static synchronized void communityAuth(JsonObject body){
  if(linked()&&!playToken.isEmpty()){body.addProperty("accountToken",playToken);body.addProperty("hwid",hwid);}
 }
 public static String badge(){var s=IceVisualsClient.settings;return active()&&s!=null?new String[]{"❄","✦","◆"}[Math.floorMod(s.plusBadge,3)]:"";}
 static void init(){
  try{
   Files.createDirectories(FILE.getParent());
   hwid=DeviceIdentity.load();
   try(var in=PlusAccess.class.getResourceAsStream("/assets/icevisuals/auth-public-key.txt")){
    if(in==null)throw new IllegalStateException("Public key missing");
    byte[] raw=Base64.getUrlDecoder().decode(new String(in.readAllBytes(),StandardCharsets.US_ASCII).trim());
    if(raw.length!=32)throw new IllegalStateException("Invalid key");
    byte[] prefix=HexFormat.of().parseHex("302a300506032b6570032100"),der=new byte[prefix.length+raw.length];
    System.arraycopy(prefix,0,der,0,prefix.length);System.arraycopy(raw,0,der,prefix.length,raw.length);
    verificationKey=KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(der));
   }
   challenge=random();
   if(Files.isRegularFile(FILE,LinkOption.NOFOLLOW_LINKS)&&Files.size(FILE)<=128){String saved=Files.readString(FILE,StandardCharsets.US_ASCII).trim();if(saved.matches("[a-f0-9]{64}")){playToken=saved;status="Восстановление входа…";}}
  }catch(Exception e){status="Ошибка подготовки входа";org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Browser auth initialization failed: {}",e.getClass().getSimpleName());}
 }
 static synchronized String browserUrl(){
  if(verificationKey==null||hwid.isEmpty()){status="Ключ входа недоступен";return ACCOUNT_URL;}
  manualLogin=true;challenge=random();
  status="Подтвердите вход в браузере";
  return ACCOUNT_URL+"#ice_challenge="+challenge+"&ice_hwid="+hwid+"&ice_v=2";
 }
 static synchronized void accept(String code){
  if(verificationKey==null||hwid.isEmpty()||challenge.isEmpty()){status="Сначала откройте вход через браузер";return;}
  try{
   code=code.trim();
   if(code.length()>2048||!code.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]{86}"))throw new IllegalArgumentException();
   String[] p=code.split("\\.",2);
   Signature verifier=Signature.getInstance("Ed25519");verifier.initVerify(verificationKey);verifier.update(p[0].getBytes(StandardCharsets.US_ASCII));
   if(!verifier.verify(Base64.getUrlDecoder().decode(p[1])))throw new SecurityException();
   JsonObject o=JsonParser.parseString(new String(Base64.getUrlDecoder().decode(p[0]),StandardCharsets.UTF_8)).getAsJsonObject();
   long t=now(),iat=o.get("iat").getAsLong(),end=o.get("exp").getAsLong(),plus=o.get("plusExpires").getAsLong();
   String username=o.get("nick").getAsString();
   if(o.get("v").getAsInt()!=1||!"icevisuals-browser".equals(o.get("aud").getAsString())||!challenge.equals(o.get("challenge").getAsString())||!hwid.equals(o.get("hwid").getAsString())||!username.matches("[A-Za-z0-9_]{3,18}")||iat>t+60||end<=t||end-iat!=SESSION_SECONDS||end>t+SESSION_SECONDS+60||plus<0)throw new SecurityException();
   long n=System.nanoTime();
   lease=end;leaseNanos=n+Math.min(SESSION_SECONDS,end-t)*1000000000L;
   expires=plus;plusNanos=n+Math.max(0,Math.min(SESSION_SECONDS,Math.min(end-t,plus-t)))*1000000000L;
   nick=username;linked=true;challenge="";status="Вход подтверждён";
   String token=o.has("playToken")?o.get("playToken").getAsString():"";
   String newToken=token.matches("[a-f0-9]{64}")?token:"";
   if(!newToken.equals(playToken)){reportedPlaying=playMayBeActive=false;communityProof="";confirmedPlayed=-1;playStatus="Ожидание входа в мир";}
   playToken=newToken;manualLogin=false;nextPlayPing=retryPlayAfter=0;saveSession();
  }catch(Exception e){status="Неверный или просроченный код. Откройте браузер заново.";}
 }
 private static void saveSession(){
  if(playToken.isEmpty())return;
  Path temp=null;try{
   try{temp=Files.createTempFile(FILE.getParent(),"session-",".tmp",java.nio.file.attribute.PosixFilePermissions.asFileAttribute(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")));}catch(UnsupportedOperationException e){temp=Files.createTempFile(FILE.getParent(),"session-",".tmp");}
   Files.writeString(temp,playToken,StandardCharsets.US_ASCII);
   try{Files.move(temp,FILE,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(temp,FILE,StandardCopyOption.REPLACE_EXISTING);}
  }catch(Exception e){org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Could not save login token");}finally{if(temp!=null)try{Files.deleteIfExists(temp);}catch(Exception ignored){}}
 }
 static synchronized void clear(){
  // Queue a final marker after the in-flight request, without blocking the render thread.
  if(!playToken.isEmpty()&&(reportedPlaying||playMayBeActive||playBusy)){final String token=playToken;var pending=playRequest;if(pending!=null&&!pending.isDone())pending.whenComplete((r,e)->endMarker(token));else endMarker(token);}
  playToken="";communityProof="";manualLogin=false;reportedPlaying=playMayBeActive=false;confirmedPlayed=-1;playStatus="Ожидание входа в мир";nextPlayPing=retryPlayAfter=nextRestore=0;linked=false;expires=lease=leaseNanos=plusNanos=0;nick="";challenge=random();status="Войдите через браузер";
  try{Files.deleteIfExists(FILE);}catch(Exception e){org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Could not remove saved login token");}
 }
 private static synchronized void restore(){
  if(restoreBusy||manualLogin||playToken.isEmpty()||verificationKey==null)return;
  final String token=playToken,nonce=random();challenge=nonce;restoreBusy=true;nextRestore=System.nanoTime()+30_000_000_000L;
  if(!linked())status="Восстановление входа…";
  var body=new JsonObject();body.addProperty("hwid",hwid);body.addProperty("challenge",nonce);
  try{
   var request=HttpRequest.newBuilder(URI.create(Endpoints.get("restore"))).timeout(Duration.ofSeconds(12)).header("Content-Type","application/json").header("Authorization","Bearer "+token).POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
   PLAY_HTTP.sendAsync(request,HttpResponse.BodyHandlers.ofString()).whenComplete((response,error)->{synchronized(PlusAccess.class){
    restoreBusy=false;if(!playToken.equals(token)||!challenge.equals(nonce)||manualLogin)return;
    if(error!=null){if(!linked())status="Нет связи, вход повторится автоматически";return;}
    if(response.statusCode()==401){clear();status="Вход отозван или истёк. Войдите снова.";return;}
    if(response.statusCode()!=200){if(!linked())status="Сервис входа временно недоступен";return;}
    try{accept(JsonParser.parseString(response.body()).getAsJsonObject().get("code").getAsString());}catch(Exception e){if(!linked())status="Не удалось восстановить вход";}
   }});
  }catch(RuntimeException e){restoreBusy=false;}
 }
 static synchronized void tick(boolean playing){
  if(closing)return;
  long n=System.nanoTime();
  if(!playToken.isEmpty()&&!manualLogin&&(!linked()||lease-now()<120)&&(nextRestore==0||n-nextRestore>=0))restore();
  if(!linked()||playToken.isEmpty()||playBusy)return;
  if(retryPlayAfter!=0&&n-retryPlayAfter<0)return;
  if(playing!=reportedPlaying||(!playing&&playMayBeActive)||(playing&&n-nextPlayPing>=0))sendPlay(playing);
 }
 private static HttpRequest playRequest(String token,boolean playing){
  JsonObject body=new JsonObject();body.addProperty("hwid",hwid);body.addProperty("playing",playing);
  return HttpRequest.newBuilder(URI.create(Endpoints.get("playtime"))).timeout(Duration.ofSeconds(8)).header("Content-Type","application/json").header("Authorization","Bearer "+token).POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
 }
 private static java.util.concurrent.CompletableFuture<HttpResponse<String>> endMarker(String token){
  try{return PLAY_HTTP.sendAsync(playRequest(token,false),HttpResponse.BodyHandlers.ofString());}
  catch(RuntimeException e){return java.util.concurrent.CompletableFuture.failedFuture(e);}
 }
 private static synchronized void sendPlay(boolean playing){
  final String token=playToken;if(token.isEmpty()||playBusy||closing)return;
  playBusy=true;if(playing)playMayBeActive=true;retryPlayAfter=0;nextPlayPing=System.nanoTime()+PLAY_INTERVAL;
  if(confirmedPlayed<0)playStatus="Синхронизация…";
  try{
   var pending=PLAY_HTTP.sendAsync(playRequest(token,playing),HttpResponse.BodyHandlers.ofString());
   playRequest=pending;
   pending.whenComplete((response,error)->{synchronized(PlusAccess.class){
    if(playRequest!=pending)return;playBusy=false;playRequest=null;
    if(!playToken.equals(token)||closing)return;
    if(error!=null||response.statusCode()!=200){
     if(error==null&&response.statusCode()==401){playStatus="Сессия истекла";clear();return;}
     playStatus=error==null?"HTTP "+response.statusCode()+" • повтор":"Нет связи • повтор";
     retryPlayAfter=nextPlayPing=System.nanoTime()+PLAY_RETRY;
     // Do not mark a failed start/stop as acknowledged. The next tick retries.
     return;
    }
    try{
     var data=JsonParser.parseString(response.body()).getAsJsonObject();
     if(!data.has("ok")||!data.get("ok").getAsBoolean())throw new IllegalStateException("Invalid playtime response");
     reportedPlaying=playMayBeActive=playing;
     if(data.has("played"))confirmedPlayed=Math.max(0,data.get("played").getAsLong());
     playStatus=playing?"синхронизировано":"сессия сохранена";
     String proof=data.has("proof")?data.get("proof").getAsString():"";
     communityProof=proof.matches("[a-f0-9]{64}\\.[0-9]{10}\\.[a-f0-9]{64}")?proof:"";
    }catch(Exception ex){playStatus="Ошибка ответа • повтор";retryPlayAfter=nextPlayPing=System.nanoTime()+PLAY_RETRY;}
   }});
  }catch(RuntimeException ex){playBusy=false;playRequest=null;playStatus="Нет связи • повтор";retryPlayAfter=nextPlayPing=System.nanoTime()+PLAY_RETRY;}
 }
 /** Best-effort final heartbeat on actual application exit, bounded to two seconds. */
 static void shutdownPlaytime(){
  final String token;final java.util.concurrent.CompletableFuture<HttpResponse<String>> pending;
  synchronized(PlusAccess.class){closing=true;token=playToken;pending=playRequest;if(token.isEmpty()||(!playMayBeActive&&!reportedPlaying&&pending==null))return;}
  long deadline=System.nanoTime()+2_000_000_000L;
  try{
   if(pending!=null&&!pending.isDone())pending.get(700,java.util.concurrent.TimeUnit.MILLISECONDS);
  }catch(Exception ignored){}
  try{
   long remaining=Math.max(1,deadline-System.nanoTime());
   endMarker(token).get(remaining,java.util.concurrent.TimeUnit.NANOSECONDS);
  }catch(Exception ignored){}
 }
}
