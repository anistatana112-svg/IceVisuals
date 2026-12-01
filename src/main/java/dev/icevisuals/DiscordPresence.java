package dev.icevisuals;
import java.io.*;
import java.nio.charset.StandardCharsets;
import com.google.gson.*;
final class DiscordPresence {
 private static long next;private static volatile boolean busy;
 private static RandomAccessFile pipe;private static String activeId="";
 static void tick(IceSettings s,boolean playing){if(busy||System.currentTimeMillis()<next)return;next=System.currentTimeMillis()+15000;busy=true;String id=s.discordApplicationId,key=s.discordImageKey;boolean enabled=s.discordRpc&&playing&&id!=null&&id.matches("[0-9]{17,22}");java.util.concurrent.CompletableFuture.runAsync(()->{try{if(!enabled){close();return;}if(!id.equals(activeId))close();if(pipe==null){for(int i=0;i<10;i++)try{pipe=new RandomAccessFile("\\\\.\\pipe\\discord-ipc-"+i,"rw");break;}catch(IOException ignored){}if(pipe==null)return;activeId=id;JsonObject hello=new JsonObject();hello.addProperty("v",1);hello.addProperty("client_id",id);send(0,hello);}JsonObject activity=new JsonObject();activity.addProperty("details","Играет с IceVisuals");activity.addProperty("state","Minecraft 1.21.11");JsonObject assets=new JsonObject();assets.addProperty("large_image",key);assets.addProperty("large_text","IceVisuals");activity.add("assets",assets);JsonObject button=new JsonObject();button.addProperty("label","Телеграмм");button.addProperty("url","https://t.me/IceVisualsIV");JsonArray buttons=new JsonArray();buttons.add(button);activity.add("buttons",buttons);JsonObject args=new JsonObject();args.addProperty("pid",ProcessHandle.current().pid());args.add("activity",activity);JsonObject cmd=new JsonObject();cmd.addProperty("cmd","SET_ACTIVITY");cmd.add("args",args);cmd.addProperty("nonce",java.util.UUID.randomUUID().toString());send(1,cmd);}catch(Exception e){close();}finally{busy=false;}});}
 private static void send(int op,JsonObject json)throws IOException{byte[] bytes=json.toString().getBytes(StandardCharsets.UTF_8);pipe.writeInt(Integer.reverseBytes(op));pipe.writeInt(Integer.reverseBytes(bytes.length));pipe.write(bytes);}
 private static void close(){if(pipe!=null)try{pipe.close();}catch(IOException ignored){}pipe=null;activeId="";}
}
