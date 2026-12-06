package dev.icevisuals;
import com.google.gson.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.MinecraftClient;
public final class CommunityClient {
 public record Cosmetic(boolean crown,boolean wings,boolean guest,int badge,int pet){}
 private static final String BASE=Endpoints.get("community");
 private static final HttpClient HTTP=HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(8)).build();
 private static volatile Map<UUID,Cosmetic> players=Map.of();
 private static volatile long validUntil;
 private static final Map<UUID,Long> lastSeen=new HashMap<>();
 private static long next;
 private static String guestKey;
 private static synchronized String guestKey() throws Exception {if(guestKey!=null)return guestKey;var p=java.nio.file.Path.of("config","icevisuals","guest.key");java.nio.file.Files.createDirectories(p.getParent());if(java.nio.file.Files.exists(p)){String k=java.nio.file.Files.readString(p).trim();if(k.matches("[a-f0-9]{64}"))return guestKey=k;}byte[] b=new byte[32];new java.security.SecureRandom().nextBytes(b);guestKey=HexFormat.of().formatHex(b);java.nio.file.Files.writeString(p,guestKey);return guestKey;}
 private static volatile boolean busy;
 private static volatile String status="";
 private static void notice(MinecraftClient m,String value){if(value.equals(status))return;status=value;org.slf4j.LoggerFactory.getLogger("IceVisuals").debug("Community: {}",value);}
 private static volatile String token="";
 private static volatile long expires;
 private static volatile String scope="";
 public static Cosmetic cosmetic(UUID id){return System.currentTimeMillis()<validUntil?players.get(id):null;}
 private static JsonObject request(String path,JsonObject body,String auth)throws Exception{
  var b=HttpRequest.newBuilder(URI.create(BASE+path)).timeout(Duration.ofSeconds(30));
  if(!auth.isEmpty())b.header("Authorization","Bearer "+auth);
  if(body!=null)b.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString()));else b.GET();
  HttpResponse<String> r;try{r=HTTP.send(b.build(),HttpResponse.BodyHandlers.ofString());}catch(java.io.IOException e){throw new java.io.IOException("Cloudflare "+path+": "+e.getClass().getSimpleName(),e);}
  if(r.statusCode()!=200)throw new IllegalStateException("Community HTTP "+r.statusCode());
  return JsonParser.parseString(r.body()).getAsJsonObject();
 }
 private static void accept(JsonObject response,String address){var result=new HashMap<UUID,Cosmetic>();
   for(var item:response.getAsJsonArray("players")){var p=item.getAsJsonObject();String u=p.get("uuid").getAsString().replace("-","").toLowerCase(Locale.ROOT);if(!u.matches("[a-f0-9]{32}"))continue;UUID id=UUID.fromString(u.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})","$1-$2-$3-$4-$5"));result.put(id,new Cosmetic(p.get("crown").getAsInt()!=0,p.get("wings").getAsInt()!=0,p.has("guest")&&p.get("guest").getAsInt()!=0,p.has("plus_badge")&&!p.get("plus_badge").isJsonNull()?Math.max(-1,Math.min(2,p.get("plus_badge").getAsInt())):-1,p.has("shoulder_pet")&&!p.get("shoulder_pet").isJsonNull()?Math.max(-1,Math.min(3,p.get("shoulder_pet").getAsInt())):-1));}
   if(address.equals(scope)&&IceVisualsClient.settings.communityEnabled){synchronized(lastSeen){long now=System.currentTimeMillis();var merged=new HashMap<UUID,Cosmetic>(players);for(var e:result.entrySet()){merged.put(e.getKey(),e.getValue());lastSeen.put(e.getKey(),now);}merged.keySet().removeIf(id->now-lastSeen.getOrDefault(id,0L)>45000);lastSeen.keySet().retainAll(merged.keySet());players=Map.copyOf(merged);validUntil=now+120000;}}}
 private static String canonical(String raw){String a=raw.trim().toLowerCase(Locale.ROOT);if(a.endsWith(":25565"))a=a.substring(0,a.length()-6);if(a.endsWith("."))a=a.substring(0,a.length()-1);return a;}
 private static void guest(MinecraftClient m,String address,UUID gameUuid,boolean crown,boolean wings,int pet,JsonArray visible)throws Exception{var guest=new JsonObject();guest.addProperty("installation",HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((guestKey()+":"+gameUuid).getBytes(StandardCharsets.UTF_8))));guest.addProperty("server",HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(address.getBytes(StandardCharsets.UTF_8))));guest.addProperty("uuid",gameUuid.toString().replace("-",""));guest.add("visible",visible);guest.addProperty("plusProof",PlusAccess.proof());guest.addProperty("badge",Math.floorMod(IceVisualsClient.settings.plusBadge,3));guest.addProperty("crown",crown);guest.addProperty("wings",wings);guest.addProperty("pet",pet);var response=request("/offline/presence",guest,"");accept(response,address);notice(m,"Community Offline: игроков в группе "+players.size()+" (включая себя)");m.execute(()->{if(m.world==null)return;long matched=m.world.getPlayers().stream().filter(p->cosmetic(p.getUuid())!=null).count();org.slf4j.LoggerFactory.getLogger("IceVisuals").info("Community: received={}, matchedWorldPlayers={}, scope={}",players.size(),matched,address);});}
 static void tick(MinecraftClient m,IceSettings s){
  var server=m.getCurrentServerEntry();
  if(!s.communityEnabled||m.player==null||server==null){scope="";synchronized(lastSeen){lastSeen.clear();}players=Map.of();validUntil=0;token="";expires=0;status="";return;}
  String address=canonical(server.address);
  if(m.getNetworkHandler()!=null){var connection=m.getNetworkHandler().getConnection();if(connection.getAddress() instanceof java.net.InetSocketAddress endpoint&&endpoint.getAddress()!=null){address=endpoint.getAddress().getHostAddress()+":"+endpoint.getPort();}}
  final String groupAddress=address;
  if(!address.equals(scope)){scope=address;synchronized(lastSeen){lastSeen.clear();}players=Map.of();validUntil=0;next=0;}
  long now=System.currentTimeMillis();if(busy||now<next)return;next=now+10000;busy=true;
  var session=m.getSession();var gameUuid=m.player.getUuid();boolean crown=PlusAccess.active()&&s.cosmeticCrown,wings=PlusAccess.active()&&s.cosmeticWings;int pet=PlusAccess.active()?s.shoulderPet:-1;var visible=new JsonArray();visible.add(gameUuid.toString().replace("-",""));if(m.world!=null)for(var p:m.world.getPlayers()){if(visible.size()>=80)break;visible.add(p.getUuid().toString().replace("-",""));}if(m.getNetworkHandler()!=null)for(var entry:m.getNetworkHandler().getPlayerList()){if(visible.size()>=80)break;visible.add(entry.getProfile().id().toString().replace("-",""));}
  CompletableFuture.runAsync(()->{try{
   if(gameUuid.version()==3){guest(m,groupAddress,gameUuid,crown,wings,pet,visible);return;}
   if(token.isEmpty()||expires<System.currentTimeMillis()/1000+60){
    notice(m,"Проверка игровой сессии…");
    var challenge=request("/auth/challenge",null,"");
    String nonce=challenge.get("challenge").getAsString();
    var join=new JsonObject();join.addProperty("accessToken",session.getAccessToken());join.addProperty("selectedProfile",session.getUuidOrNull().toString().replace("-",""));join.addProperty("serverId",nonce);
    HttpResponse<Void> joinResponse;try{joinResponse=HTTP.send(HttpRequest.newBuilder(URI.create(Endpoints.get("mojangJoin"))).timeout(Duration.ofSeconds(30)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(join.toString())).build(),HttpResponse.BodyHandlers.discarding());}catch(java.io.IOException e){throw new java.io.IOException("Mojang /join: "+e.getClass().getSimpleName(),e);}
    if(joinResponse.statusCode()!=204){guest(m,groupAddress,gameUuid,crown,wings,pet,visible);return;}
    challenge.addProperty("username",session.getUsername());
    var auth=request("/auth/verify",challenge,"");token=auth.get("token").getAsString();expires=auth.get("expires").getAsLong();
   }
   var body=new JsonObject();body.addProperty("server",HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(groupAddress.getBytes(StandardCharsets.UTF_8))));body.add("visible",visible);body.addProperty("plusProof",PlusAccess.proof());body.addProperty("badge",Math.floorMod(s.plusBadge,3));body.addProperty("crown",crown);body.addProperty("wings",wings);body.addProperty("pet",pet);
   var response=request("/presence",body,token);accept(response,groupAddress);notice(m,"Community подключён. Игроков на сервере: "+players.size());
  }catch(Exception e){token="";expires=0;notice(m,"Ошибка Community: "+(e instanceof IllegalStateException?e.getMessage():e.getClass().getSimpleName()+": "+java.util.Objects.toString(e.getMessage(),"нет подробностей")));org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Community sync failed",e);}finally{busy=false;}});
 }
}
