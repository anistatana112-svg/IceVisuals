package dev.icevisuals;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import com.google.gson.*;
import java.util.*;
import java.io.*;
final class CosmeticWorldRenderer {
 private record Face(float[] points,float[] uv,boolean crown){}
 private record Element(String name,float[] from,float[] to,JsonObject faces,JsonObject rotation,float texW,float texH){}
 private static List<Face> frame=List.of();
 private static List<Element> crown=List.of(),wings=List.of();
 private static BufferAllocator allocator;
 private static VertexConsumerProvider.Immediate buffers;
 private static final Identifier CROWN=Identifier.of("arestaff","textures/cosmetic/crown.png"),WINGS=Identifier.of("arestaff","textures/cosmetic/wings.png");
 private static float[] arr(JsonArray a){float[] f=new float[a.size()];for(int i=0;i<f.length;i++)f[i]=a.get(i).getAsFloat();return f;}
 private static List<Element> load(String name){
  try(var in=CosmeticWorldRenderer.class.getResourceAsStream("/assets/arestaff/models/cosmetic/"+name+".json")){
   if(in==null)throw new IOException("Missing model "+name);
   var root=JsonParser.parseReader(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();var out=new ArrayList<Element>();float tw=name.equals("crown")?64:128,th=64;if(root.has("resolution")&&root.get("resolution").isJsonObject()){var res=root.getAsJsonObject("resolution");tw=res.get("width").getAsFloat();th=res.get("height").getAsFloat();}if(root.has("texture_size")){var size=root.getAsJsonArray("texture_size");tw=size.get(0).getAsFloat();th=size.get(1).getAsFloat();}
   for(var item:root.getAsJsonArray("elements")){var e=item.getAsJsonObject();out.add(new Element(e.has("name")?e.get("name").getAsString():"",arr(e.getAsJsonArray("from")),arr(e.getAsJsonArray("to")),e.getAsJsonObject("faces"),e.has("rotation")&&e.get("rotation").isJsonObject()?e.getAsJsonObject("rotation"):null,tw,th));}return List.copyOf(out);
  }catch(Exception e){org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Cosmetic model load failed: "+name,e);return List.of();}
 }
 static void init(){
 crown=load("crown");wings=load("wings");
 WorldRenderEvents.END_EXTRACTION.register(ctx->{
 var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
 if(m.player==null||m.world==null||s==null){frame=List.of();return;}
 float t=ctx.tickCounter().getTickProgress(false);var cam=ctx.camera().getCameraPos();var faces=new ArrayList<Face>();
 for(var p:m.world.getPlayers()){if(p.isInvisible()||p.isSpectator()||p.squaredDistanceTo(m.player)>4096||(p==m.player&&m.options.getPerspective().isFirstPerson()))continue;var remote=s.communityEnabled?CommunityClient.cosmetic(p.getUuid()):null;boolean showCrown=p==m.player?s.cosmeticCrown:remote!=null&&remote.crown(),showWings=p==m.player?s.cosmeticWings:remote!=null&&remote.wings();if(!showCrown&&!showWings)continue;var pos=p.getLerpedPos(t);
 var root=new Matrix4f().translation((float)(pos.x-cam.x),(float)(pos.y-cam.y),(float)(pos.z-cam.z));
 if(showCrown){var head=new Matrix4f(root).translate(0,p.getEyeHeight(p.getPose())-.12f,0).rotateY((float)Math.toRadians(-p.getHeadYaw())).rotateX((float)Math.toRadians(p.getPitch(t))).translate(0,-.36f,0);for(var e:crown)emit(faces,head,e,true);}
 if(showWings){var body=new Matrix4f(root).translate(0,p.getEyeHeight(p.getPose())-.75f,0).rotateY((float)Math.toRadians(-p.bodyYaw)).translate(0,0,-.16f);float flap=0;for(var e:wings){int sign=(e.from[0]+e.to[0])/2>=8?1:-1;var wing=new Matrix4f(body).translate(sign*.035f,0,0).rotateY(sign*flap).translate(-sign*.035f,0,0);emit(faces,wing,e,false);}}
 }
 frame=List.copyOf(faces);
 });
 WorldRenderEvents.END_MAIN.register(ctx->{if(frame.isEmpty()||ctx.matrices()==null)return;
 if(buffers==null){allocator=new BufferAllocator(262144);buffers=VertexConsumerProvider.immediate(allocator);}
 var mat=ctx.matrices().peek().getPositionMatrix();
 for(var f:frame){var v=buffers.getBuffer(RenderLayers.entityCutoutNoCull(f.crown?CROWN:WINGS));for(int i=0;i<4;i++){int j=i*3;v.vertex(mat,f.points[j],f.points[j+1],f.points[j+2]).color(255,255,255,255).texture(f.uv[i*2],f.uv[i*2+1]).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0,1,0);}}buffers.draw();
 });
 net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{frame=List.of();if(allocator!=null)allocator.close();});
 }
 private static void emit(List<Face> out,Matrix4f m,Element e,boolean crown){
 m=new Matrix4f(m);if(e.rotation!=null&&e.rotation.has("origin")&&e.rotation.has("axis")&&e.rotation.has("angle")){float[] o=arr(e.rotation.getAsJsonArray("origin"));float ox=(o[0]-8)/16,oy=o[1]/16,oz=(o[2]-8)/16;float angle=(float)Math.toRadians(e.rotation.get("angle").getAsFloat());m.translate(ox,oy,oz);switch(e.rotation.get("axis").getAsString()){case "x"->m.rotateX(angle);case "y"->m.rotateY(angle);case "z"->m.rotateZ(angle);}m.translate(-ox,-oy,-oz);}
 float x=(e.from[0]-8)/16,y=e.from[1]/16,z=(e.from[2]-8)/16,X=(e.to[0]-8)/16,Y=e.to[1]/16,Z=(e.to[2]-8)/16;
 float[][] p={{x,y,z},{X,y,z},{X,Y,z},{x,Y,z},{x,y,Z},{X,y,Z},{X,Y,Z},{x,Y,Z}};
 String[] names={"north","south","west","east","down","up"};int[][] sides={{1,0,3,2},{4,5,6,7},{0,4,7,3},{5,1,2,6},{0,1,5,4},{3,7,6,2}};
 for(int k=0;k<6;k++){if(!e.faces.has(names[k]))continue;var face=e.faces.getAsJsonObject(names[k]);if(!face.has("uv"))continue;float[] u=arr(face.getAsJsonArray("uv"));float w=e.texW,h=e.texH;float[] raw={u[0]/w,u[3]/h,u[2]/w,u[3]/h,u[2]/w,u[1]/h,u[0]/w,u[1]/h};float[] uv=new float[8];int turns=face.has("rotation")?Math.floorMod(face.get("rotation").getAsInt()/90,4):0;for(int n=0;n<4;n++){int q=(n+turns)%4;uv[n*2]=raw[q*2];uv[n*2+1]=raw[q*2+1];}float[] a=new float[12];int j=0;for(int i:sides[k]){var v=m.transformPosition(new Vector3f(p[i][0],p[i][1],p[i][2]));a[j++]=v.x;a[j++]=v.y;a[j++]=v.z;}out.add(new Face(a,uv,crown));}
 }
}
