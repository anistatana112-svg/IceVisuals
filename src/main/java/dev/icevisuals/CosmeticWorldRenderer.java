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
 private record Face(float[] points,float[] uv,boolean crown,int color){}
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
 if(showCrown){var head=new Matrix4f(root).translate(0,p.getEyeHeight(p.getPose())-.12f,0).rotateY((float)Math.toRadians(-p.getHeadYaw())).rotateX((float)Math.toRadians(p.getPitch(t)));if(p==m.player&&s.headStyle==1){for(int i=0;i<32;i++){float a=i*(float)Math.PI/16,b=(i+1)*(float)Math.PI/16;quad(faces,head,0xFF00E5FF,v(.35f*(float)Math.cos(a),.42f,.35f*(float)Math.sin(a)),v(.35f*(float)Math.cos(b),.42f,.35f*(float)Math.sin(b)),v(.29f*(float)Math.cos(b),.42f,.29f*(float)Math.sin(b)),v(.29f*(float)Math.cos(a),.42f,.29f*(float)Math.sin(a)));}}else if(p==m.player&&s.headStyle==2){for(int side:new int[]{-1,1})crystal(faces,head,side*.23f,.18f,0,side*.13f,.36f,-.08f,.09f,0xFF9CFFFF,0xFF00A8E8);}else crownMesh(faces,head);}
 if(showWings){var body=new Matrix4f(root).translate(0,p.getEyeHeight(p.getPose())-.38f,0).rotateY((float)Math.toRadians(-p.bodyYaw)).translate(0,0,-.17f);float flap=(float)Math.sin((p.age+t)*.12)*.16f;for(int side:new int[]{-1,1}){var wing=new Matrix4f(body).translate(side*.13f,0,0).rotateY(side*(.20f+flap));styledWing(faces,wing,side,p==m.player?s.wingStyle:0);}}

 }
 frame=List.copyOf(faces);
 });
 WorldRenderEvents.END_MAIN.register(ctx->{if(frame.isEmpty()||ctx.matrices()==null)return;
 if(buffers==null){allocator=new BufferAllocator(262144);buffers=VertexConsumerProvider.immediate(allocator);}
 var mat=ctx.matrices().peek().getPositionMatrix();
 for(var f:frame){var v=buffers.getBuffer(f.color==0?RenderLayers.entityCutoutNoCull(f.crown?CROWN:WINGS):SOLID);for(int i=0;i<4;i++){int j=i*3;if(f.color!=0)v.vertex(mat,f.points[j],f.points[j+1],f.points[j+2]).color(f.color);else v.vertex(mat,f.points[j],f.points[j+1],f.points[j+2]).color(255,255,255,255).texture(f.uv[i*2],f.uv[i*2+1]).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0,1,0);}}buffers.draw();
 });
 net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{frame=List.of();if(allocator!=null)allocator.close();});
 }
 private static final RenderLayer SOLID=RenderLayer.of("icevisuals_crystal_mesh",RenderSetup.builder(net.minecraft.client.gl.RenderPipelines.DEBUG_QUADS).build());
 private static void quad(List<Face> out,Matrix4f m,int color,float[]... p){float[] a=new float[12];int j=0;for(float[] q:p){var v=m.transformPosition(new Vector3f(q[0],q[1],q[2]));a[j++]=v.x;a[j++]=v.y;a[j++]=v.z;}out.add(new Face(a,new float[8],false,color));}
 private static float[] v(float x,float y,float z){return new float[]{x,y,z};}
 private static void crystal(List<Face> out,Matrix4f m,float x,float y,float z,float dx,float dy,float dz,float width,int light,int dark){
 var axis=new Vector3f(dx,dy,dz);var u=new Vector3f(-dy,dx,0).normalize().mul(width);var w=new Vector3f(axis).cross(u).normalize().mul(width*.65f);
 var base=new Vector3f(x,y,z);var center=new Vector3f(base).fma(.30f,axis);var tip=new Vector3f(base).add(axis);float[][] ring=new float[4][];for(int i=0;i<4;i++){var q=new Vector3f(center).add(i==0?u:i==1?w:i==2?new Vector3f(u).negate():new Vector3f(w).negate());ring[i]=v(q.x,q.y,q.z);}
 float[] b=v(x,y,z),t=v(tip.x,tip.y,tip.z);for(int i=0;i<4;i++){int c=i%2==0?light:dark;quad(out,m,c,b,ring[i],ring[(i+1)%4],b);quad(out,m,c,ring[i],t,ring[(i+1)%4],ring[i]);}}
 private static void styledWing(List<Face> out,Matrix4f m,int side,int style){
 if(style==0){wingMesh(out,m,side);return;}
 if(style==2){for(int i=0;i<5;i++){float k=i/4f;var joint=new Matrix4f(m).translate(side*k*.14f,.22f-k*.12f,-.04f);crystal(out,joint,0,0,0,side*.52f,.30f-k*.48f,-.13f,.065f,0xFF00E5FF,0xFF243E58);crystal(out,joint,side*.19f,0,-.02f,side*.25f,-.22f,-.12f,.035f,0xFFBDFBFF,0xFF0089B8);}return;}
 if(style==4){for(int i=0;i<12;i++){float k=i/11f;crystal(out,m,side*(.04f+k*.40f),.18f-k*.14f,-.04f,side*(.55f-k*.16f),.48f-k*1.12f,-.10f,.085f,0xFFF2FFFF,0xFF80CDE8);}return;}
 int light=style==3?0xFFFFCE78:0xFF9CFFFF,dark=style==3?0xFFFF7040:0xFF00A8E8;
 if(style==1){for(int i=0;i<5;i++){float k=i/4f;crystal(out,m,0,0,0,side*(.8f-k*.2f),.65f-k*1.25f,-.18f,.035f,light,dark);}for(int i=0;i<4;i++){float k=i/4f,l=(i+1)/4f;quad(out,m,dark,v(0,0,0),v(side*(.8f-k*.2f),.65f-k*1.25f,-.18f),v(side*(.8f-l*.2f),.65f-l*1.25f,-.18f),v(0,0,0));}return;}
 for(int i=0;i<9;i++){float k=i/8f;crystal(out,m,side*k*.35f,.12f,-.06f,side*(.68f-k*.2f),.7f-k*1.3f,-.12f,style==2?.045f:.09f,light,dark);}
 }
 private static void wingMesh(List<Face> out,Matrix4f m,int side){
 for(int i=0;i<7;i++){float k=i/6f;crystal(out,m,side*(.04f+k*.33f),.08f+k*.16f,-.04f-k*.12f,side*(.62f-k*.14f),.65f-k*1.12f,-.16f-k*.12f,.075f,0xFF9CFFFF,0xFF00A8E8);}
 for(int i=0;i<5;i++){float k=i/4f;crystal(out,m,side*(.12f+k*.28f),-.02f,-.13f,side*(.39f-k*.10f),-.34f-k*.28f,-.18f,.055f,0xFF73D7F4,0xFF23558E);}
 }
 private static void crownMesh(List<Face> out,Matrix4f m){
 for(int i=0;i<4;i++){var side=new Matrix4f(m).rotateY(i*(float)Math.PI/2);float y=.19f,z=.265f;quad(out,side,0xFFE9B84C,v(-.27f,y,z),v(.27f,y,z),v(.27f,y+.08f,z),v(-.27f,y+.08f,z));quad(out,side,0xFFFFDE82,v(-.27f,y+.08f,z),v(.27f,y+.08f,z),v(.27f,y+.08f,z-.035f),v(-.27f,y+.08f,z-.035f));crystal(out,side,0,y+.06f,z,0,.19f,0,.055f,0xFF9CFFFF,0xFF00A8E8);}
 }
 private static void emit(List<Face> out,Matrix4f m,Element e,boolean crown){
 m=new Matrix4f(m);if(e.rotation!=null&&e.rotation.has("origin")&&e.rotation.has("axis")&&e.rotation.has("angle")){float[] o=arr(e.rotation.getAsJsonArray("origin"));float ox=(o[0]-8)/16,oy=o[1]/16,oz=(o[2]-8)/16;float angle=(float)Math.toRadians(e.rotation.get("angle").getAsFloat());m.translate(ox,oy,oz);switch(e.rotation.get("axis").getAsString()){case "x"->m.rotateX(angle);case "y"->m.rotateY(angle);case "z"->m.rotateZ(angle);}m.translate(-ox,-oy,-oz);}
 float x=(e.from[0]-8)/16,y=e.from[1]/16,z=(e.from[2]-8)/16,X=(e.to[0]-8)/16,Y=e.to[1]/16,Z=(e.to[2]-8)/16;
 float[][] p={{x,y,z},{X,y,z},{X,Y,z},{x,Y,z},{x,y,Z},{X,y,Z},{X,Y,Z},{x,Y,Z}};
 String[] names={"north","south","west","east","down","up"};int[][] sides={{1,0,3,2},{4,5,6,7},{0,4,7,3},{5,1,2,6},{0,1,5,4},{3,7,6,2}};
 for(int k=0;k<6;k++){if(!e.faces.has(names[k]))continue;var face=e.faces.getAsJsonObject(names[k]);if(!face.has("uv"))continue;float[] u=arr(face.getAsJsonArray("uv"));float w=e.texW,h=e.texH;float[] raw={u[0]/w,u[3]/h,u[2]/w,u[3]/h,u[2]/w,u[1]/h,u[0]/w,u[1]/h};float[] uv=new float[8];int turns=face.has("rotation")?Math.floorMod(face.get("rotation").getAsInt()/90,4):0;for(int n=0;n<4;n++){int q=(n+turns)%4;uv[n*2]=raw[q*2];uv[n*2+1]=raw[q*2+1];}float[] a=new float[12];int j=0;for(int i:sides[k]){var v=m.transformPosition(new Vector3f(p[i][0],p[i][1],p[i][2]));a[j++]=v.x;a[j++]=v.y;a[j++]=v.z;}out.add(new Face(a,uv,crown,0));}
 }
}
