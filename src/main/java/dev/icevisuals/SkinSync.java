package dev.icevisuals;
import com.google.gson.*;
import java.nio.file.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

/** Local launcher texture and bounded, authenticated Community texture cache. */
public final class SkinSync {
 private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("icevisuals").resolve("launcher-skin.bgra");
 private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
 private static final String BASE=Endpoints.get("community");
 private static volatile String localPixels=null;
 private static String seenPixels=null;
 private static Identifier localTexture;
 private static long nextRead;
 private static UUID uploadedUuid;
 private static String uploadedPixels;
 private static final Map<UUID,Entry> textures=new ConcurrentHashMap<>();
 private record Entry(String hash,Identifier id){}
 private static String hash(String s)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.US_ASCII)));}
 static void tick(MinecraftClient m){
  long now=System.currentTimeMillis();if(now<nextRead)return;nextRead=now+1000;
  try{
   String pixels=null;
   if(Files.isRegularFile(FILE,LinkOption.NOFOLLOW_LINKS)){long length=Files.size(FILE);if(length==0)pixels="";else if(length==16384){byte[] bytes=Files.readAllBytes(FILE);if(bytes.length==16384)pixels=Base64.getEncoder().encodeToString(bytes);else throw new java.io.IOException("Incomplete skin");}else throw new java.io.IOException("Incomplete skin");}
   if(!Objects.equals(seenPixels,pixels)){
    Identifier next=pixels!=null&&!pixels.isEmpty()?texture(m,"local/"+hash(pixels),Base64.getDecoder().decode(pixels)):null;
    Identifier old=localTexture;localTexture=next;seenPixels=pixels;localPixels=pixels;
    if(old!=null&&!old.equals(next))destroy(m,old);
    CommunityClient.retry();
   }
  }catch(Exception ignored){}
  for(var e:textures.entrySet()){var c=CommunityClient.cosmetic(e.getKey());if(c==null||!e.getValue().hash.equals(c.skinHash())){if(textures.remove(e.getKey(),e.getValue()))destroy(m,e.getValue().id);}}
 }
 private static void destroy(MinecraftClient m,Identifier id){try{m.getTextureManager().destroyTexture(id);}catch(RuntimeException ignored){}}
 private static Identifier texture(MinecraftClient m,String name,byte[] pixels){
  if(pixels.length!=16384)throw new IllegalArgumentException("skin size");
  var image=new NativeImage(64,64,false);boolean registered=false;try{
  for(int y=0;y<64;y++)for(int x=0;x<64;x++){
   int p=(y*64+x)*4,b=pixels[p]&255,g=pixels[p+1]&255,r=pixels[p+2]&255,a=pixels[p+3]&255;
   if(y<16&&x<32||y>=16&&y<32||y>=48&&x>=16&&x<48)a=255;
   image.setColorArgb(x,y,(a<<24)|(r<<16)|(g<<8)|b);
  }
  var id=Identifier.of("icevisuals","community_skin/"+name);m.getTextureManager().registerTexture(id,new NativeImageBackedTexture(()->"IceVisuals skin",image));registered=true;return id;
  }finally{if(!registered)image.close();}
 }
 static void upload(UUID uuid,String token){
  String pixels=localPixels;if(pixels==null||uuid.equals(uploadedUuid)&&Objects.equals(pixels,uploadedPixels))return;
  try{
   var b=new JsonObject();b.addProperty("pixels",pixels);
   var request=HttpRequest.newBuilder(URI.create(BASE+"/skin")).timeout(Duration.ofSeconds(7)).header("Authorization","Bearer "+token).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(b.toString())).build();
   var response=HTTP.send(request,HttpResponse.BodyHandlers.discarding());if(response.statusCode()==200){uploadedUuid=uuid;uploadedPixels=pixels;}
  }catch(Exception ignored){}
 }
 static void download(Map<UUID,CommunityClient.Cosmetic> players){
  int requests=0;
  for(var e:players.entrySet()){
   String hash=e.getValue().skinHash();UUID id=e.getKey();
   if(hash==null||!hash.matches("[a-f0-9]{64}")||e.getValue().guest())continue;
   Entry current=textures.get(id);if(current!=null&&current.hash.equals(hash))continue;
   if(requests++>=4)break;
   try{
    var req=HttpRequest.newBuilder(URI.create(BASE+"/skin-data?uuid="+id.toString().replace("-","")+"&hash="+hash)).timeout(Duration.ofSeconds(5)).GET().build();
    var res=HTTP.send(req,HttpResponse.BodyHandlers.ofString());if(res.statusCode()!=200||res.body().length()>23000)continue;
    String pixels=JsonParser.parseString(res.body()).getAsJsonObject().get("pixels").getAsString();if(pixels.length()!=21848||!hash(pixels).equals(hash))continue;
    byte[] bytes=Base64.getDecoder().decode(pixels);if(bytes.length!=16384)continue;
    var m=MinecraftClient.getInstance();m.execute(()->{
      var c=CommunityClient.cosmetic(id);if(c==null||!hash.equals(c.skinHash())||textures.size()>=96&&!textures.containsKey(id))return;
      try{Entry old=textures.get(id);if(old!=null&&old.hash.equals(hash))return;
      var next=texture(m,id.toString()+"/"+hash,bytes);textures.put(id,new Entry(hash,next));if(old!=null&&!old.id.equals(next))destroy(m,old.id);}catch(Exception ignored){}
    });
   }catch(Exception ignored){}
  }
 }
 public static SkinTextures override(UUID uuid,SkinTextures vanilla){
  if(uuid==null||vanilla==null)return vanilla;
  var m=MinecraftClient.getInstance();if(m==null)return vanilla;Identifier id=null;
  if(m.player!=null&&uuid.equals(m.player.getUuid())&&localTexture!=null)id=localTexture;
  else {var c=CommunityClient.cosmetic(uuid);var e=textures.get(uuid);if(c!=null&&e!=null&&e.hash.equals(c.skinHash()))id=e.id;}
  if(id==null)return vanilla;
  return new SkinTextures(new AssetInfo.TextureAssetInfo(id,id),vanilla.cape(),vanilla.elytra(),PlayerSkinType.WIDE,false);
 }
}
