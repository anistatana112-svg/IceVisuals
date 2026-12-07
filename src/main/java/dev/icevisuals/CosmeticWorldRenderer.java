package dev.icevisuals;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import com.google.gson.*;
import java.util.*;
import java.io.*;
final class CosmeticWorldRenderer {
 record Face(float[] points,int color){}
 record Instance(List<Face> mesh,Matrix4f transform){}
 private static volatile List<Instance> frame=List.of();
 private static final List<List<Face>> HEADS=new ArrayList<>(),LEFT=new ArrayList<>(),RIGHT=new ArrayList<>();
 private static List<Face> CAPE=List.of(),CAPE_HALF=List.of(),CAPE_LOW=List.of();
 private static BufferAllocator allocator;
 private static VertexConsumerProvider.Immediate buffers;
 static void init(){
 ShoulderPets.init();
 CAPE=HolidayCosmetics.cape(1);CAPE_HALF=HolidayCosmetics.cape(2);CAPE_LOW=HolidayCosmetics.cape(4);
 for(int i=0;i<HolidayCosmetics.HEAD_COUNT;i++){var mesh=new ArrayList<Face>();headMesh(mesh,new Matrix4f(),i);HEADS.add(List.copyOf(mesh));}
 for(int i=0;i<5;i++){var l=new ArrayList<Face>();var r=new ArrayList<Face>();styledWing(l,new Matrix4f(),-1,i);mirror(l,r);LEFT.add(List.copyOf(l));RIGHT.add(List.copyOf(r));}

 LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type,renderer,helper,context)->{
  if(renderer instanceof PlayerEntityRenderer<?> player)helper.register(new HeadCosmeticFeature(player));
 });
 WorldRenderEvents.END_EXTRACTION.register(ctx->{
 var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
 if(!IceVisualsClient.modulesEnabled()||m.player==null||m.world==null||s==null||(!s.communityEnabled&&(!PlusAccess.active()||(!s.cosmeticWings&&s.shoulderPet<0&&!s.portraitCape)))){frame=List.of();return;}
 int radius=FrameBudget.cosmeticDistance();
 float t=ctx.tickCounter().getTickProgress(false);var cam=ctx.camera().getCameraPos();var faces=new ArrayList<Instance>();
 for(var p:m.world.getPlayers()){if(p.isInvisible()||p.isSpectator()||p.squaredDistanceTo(m.player)>radius*radius||(p==m.player&&m.options.getPerspective().isFirstPerson()))continue;var remote=s.communityEnabled?CommunityClient.cosmetic(p.getUuid()):null;boolean showWings=p==m.player?PlusAccess.active()&&s.cosmeticWings:remote!=null&&remote.wings();int pet=p==m.player?(PlusAccess.active()?s.shoulderPet:-1):remote!=null&&remote.badge()>=0?remote.pet():-1;boolean cape=p==m.player?PlusAccess.active()&&s.portraitCape:remote!=null&&remote.cape();if(!showWings&&pet<0&&!cape)continue;var pos=p.getLerpedPos(t);
 var root=new Matrix4f().translation((float)(pos.x-cam.x),(float)(pos.y-cam.y),(float)(pos.z-cam.z));
 if(cape){float motion=(float)Math.min(1,p.getVelocity().horizontalLength()*5);var back=new Matrix4f(root).translate(0,p.getEyeHeight(p.getPose())-.23f,0).rotateY((float)Math.toRadians(-p.bodyYaw)).translate(0,0,-.22f).rotateX(.10f+motion*.65f+(float)Math.sin((p.age+t)*.12)*.04f);double d=p.squaredDistanceTo(m.player);int detail=FrameBudget.level();var capeMesh=detail>=3||d>32*32?CAPE_LOW:detail>=1||d>16*16?CAPE_HALF:CAPE;faces.add(new Instance(capeMesh,back));}
 if(pet>=0){var shoulder=new Matrix4f(root).translate(0,p.getEyeHeight(p.getPose())-.20f,0).rotateY((float)Math.toRadians(-p.bodyYaw)).translate(.51f,0,0).scale(.40f);ShoulderPets.append(faces,shoulder,pet,p,t);}
 if(showWings){
  var body=new Matrix4f(root).translate(0,p.getEyeHeight(p.getPose())-.38f,0).rotateY((float)Math.toRadians(-p.bodyYaw)).translate(0,0,-.17f);
  float flap=(float)Math.sin((p.age+t)*.12)*.10f;int style=p==m.player?Math.floorMod(s.wingStyle,5):remote.wingStyle();
  faces.add(new Instance(LEFT.get(style),new Matrix4f(body).translate(-.13f,0,0).rotateY(-(.20f+flap))));
  faces.add(new Instance(RIGHT.get(style),new Matrix4f(body).translate(.13f,0,0).rotateY(.20f+flap)));
 }

 }
 frame=List.copyOf(faces);
 });
 WorldRenderEvents.END_MAIN.register(ctx->{if(frame.isEmpty()||ctx.matrices()==null)return;
 if(buffers==null){allocator=new BufferAllocator(262144);buffers=VertexConsumerProvider.immediate(allocator);}
 var mat=ctx.matrices().peek().getPositionMatrix();
 var vertices=buffers.getBuffer(SOLID);var transform=new Matrix4f();
 for(var instance:frame){transform.set(mat).mul(instance.transform);for(var f:instance.mesh){for(int i=0;i<4;i++){int j=i*3;vertices.vertex(transform,f.points[j],f.points[j+1],f.points[j+2]).color(f.color|0xFF000000);}}}
 buffers.draw();
 });
 net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{frame=List.of();if(allocator!=null)allocator.close();for(var id:PREVIEWS.values())m.getTextureManager().destroyTexture(id);PREVIEWS.clear();});
 }
 private static final RenderPipeline OPAQUE=RenderPipeline.builder()
  .withLocation(Identifier.of("icevisuals","pipeline/cosmetics_opaque"))
  .withVertexShader("core/position_color").withFragmentShader("core/position_color")
  .withUniform("DynamicTransforms",UniformType.UNIFORM_BUFFER).withUniform("Projection",UniformType.UNIFORM_BUFFER)
  .withVertexFormat(VertexFormats.POSITION_COLOR,VertexFormat.DrawMode.QUADS)
  .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(true)
  .withCull(false).withoutBlend().build();
 static List<Face> head(int style){return HEADS.get(Math.floorMod(style,HEADS.size()));}
 static final RenderLayer SOLID=RenderLayer.of("icevisuals_cosmetics_opaque",RenderSetup.builder(OPAQUE).build());
 static void quad(List<Face> out,Matrix4f m,int color,float[]... p){float[] a=new float[12];int j=0;for(float[] q:p){var v=m.transformPosition(new Vector3f(q[0],q[1],q[2]));a[j++]=v.x;a[j++]=v.y;a[j++]=v.z;}out.add(new Face(a,color));}
 private static void mirror(List<Face> source,List<Face> target){
  for(var face:source){
   float[] points=new float[12];
   for(int i=0;i<4;i++){
    int j=(3-i)*3;
    points[i*3]=-face.points[j];
    points[i*3+1]=face.points[j+1];
    points[i*3+2]=face.points[j+2];
   }
   target.add(new Face(points,face.color));
  }
 }
 private static float[] v(float x,float y,float z){return new float[]{x,y,z};}
 private static void crystal(List<Face> out,Matrix4f m,float x,float y,float z,float dx,float dy,float dz,float width,int light,int dark){
 var axis=new Vector3f(dx,dy,dz);if(axis.lengthSquared()<1e-8f)return;var ref=Math.abs(axis.y)/axis.length()>.95f?new Vector3f(1,0,0):new Vector3f(0,1,0);var u=new Vector3f(axis).cross(ref).normalize().mul(width);var w=new Vector3f(axis).cross(u).normalize().mul(width*.65f);
 var base=new Vector3f(x,y,z);var center=new Vector3f(base).fma(.30f,axis);var tip=new Vector3f(base).add(axis);float[][] ring=new float[4][];for(int i=0;i<4;i++){var q=new Vector3f(center).add(i==0?u:i==1?w:i==2?new Vector3f(u).negate():new Vector3f(w).negate());ring[i]=v(q.x,q.y,q.z);}
 float[] b=v(x,y,z),t=v(tip.x,tip.y,tip.z);for(int i=0;i<4;i++){int c=i%2==0?light:dark;quad(out,m,c,b,ring[(i+1)%4],ring[i],b);quad(out,m,c,ring[i],ring[(i+1)%4],t,ring[i]);}}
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
 private record PreviewKey(int angle,int kind,int style){}
 private record Span(int x,int y,int end,int color){}
 private static final int PREVIEW_SCALE=48,EXTENT=PREVIEW_SCALE*3+4,SIDE=EXTENT*2+1;
 // Limit the higher-resolution preview cache to 32 textures.
 private static final Map<PreviewKey,Identifier> PREVIEWS=new LinkedHashMap<>(32,.75f,true);
 static void preview(net.minecraft.client.gui.DrawContext c,int x,int y,float scale,float angle,boolean head,int style){
  previewKind(c,x,y,scale,angle,head?0:1,style);
 }
 static void capePreview(net.minecraft.client.gui.DrawContext c,int x,int y,float scale,float angle){previewKind(c,x,y,scale,angle,3,0);}
 static void petPreview(net.minecraft.client.gui.DrawContext c,int x,int y,float scale,float angle,int style){previewKind(c,x,y,scale,angle,2,style);}
 private static void previewKind(net.minecraft.client.gui.DrawContext c,int x,int y,float scale,float angle,int kind,int style){
  int step=Math.floorMod(Math.round(angle*24/(float)(2*Math.PI)),24);
  var key=new PreviewKey(step,kind,Math.floorMod(style,kind==0?HolidayCosmetics.HEAD_COUNT:kind==1?5:kind==2?4:1));
  var id=PREVIEWS.get(key);
  if(id==null){
   if(PREVIEWS.size()>=32){
    var it=PREVIEWS.entrySet().iterator();
    MinecraftClient.getInstance().getTextureManager().destroyTexture(it.next().getValue());
    it.remove();
   }
   var pixels=new net.minecraft.client.texture.NativeImage(SIDE,SIDE,true);
   for(var span:buildPreview(PREVIEW_SCALE,step*(float)(2*Math.PI/24),kind,key.style)){
    int yy=span.y+EXTENT;if(yy<0||yy>=SIDE)continue;
    for(int xx=Math.max(-EXTENT,span.x);xx<Math.min(EXTENT+1,span.end);xx++)pixels.setColorArgb(xx+EXTENT,yy,span.color);
   }
   id=Identifier.of("icevisuals","preview/"+(kind==0?"head":kind==1?"wing":kind==2?"pet":"cape")+"_"+key.style+"_"+step);
   MinecraftClient.getInstance().getTextureManager().registerTexture(id,new net.minecraft.client.texture.NativeImageBackedTexture(()->"IceVisuals cosmetic preview",pixels));
   PREVIEWS.put(key,id);
  }
  float factor=Math.max(.04f,scale/PREVIEW_SCALE);
  int size=Math.max(1,Math.round(SIDE*factor)),origin=Math.round(EXTENT*factor);
  c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,id,x-origin,y-origin,0f,0f,size,size,SIDE,SIDE,SIDE,SIDE);
 }
 private static void headMesh(List<Face> faces,Matrix4f m,int style){
  if(style==0)crownMesh(faces,m);
  else if(style==1){for(int i=0;i<32;i++){float a=i*(float)Math.PI/16,b=(i+1)*(float)Math.PI/16;quad(faces,m,0xFF00E5FF,v(.35f*(float)Math.cos(a),.42f,.35f*(float)Math.sin(a)),v(.35f*(float)Math.cos(b),.42f,.35f*(float)Math.sin(b)),v(.29f*(float)Math.cos(b),.42f,.29f*(float)Math.sin(b)),v(.29f*(float)Math.cos(a),.42f,.29f*(float)Math.sin(a)));}}
  else if(style>=3)HolidayCosmetics.hat(faces,style);
  else for(int side:new int[]{-1,1})crystal(faces,m,side*.23f,.18f,0,side*.13f,.36f,-.08f,.09f,0xFF9CFFFF,0xFF00A8E8);
 }
 static void appendMesh(List<Face> out,List<Face> mesh,Matrix4f transform){
  for(var f:mesh)quad(out,transform,f.color,
   v(f.points[0],f.points[1],f.points[2]),v(f.points[3],f.points[4],f.points[5]),
   v(f.points[6],f.points[7],f.points[8]),v(f.points[9],f.points[10],f.points[11]));
 }
 private static List<Span> buildPreview(float scale,float angle,int kind,int style){
 int x=0,y=0;var spans=new ArrayList<Span>();
 var faces=new ArrayList<Face>();var m=new Matrix4f().rotateY(angle).rotateX(.12f);
 if(kind==0)appendMesh(faces,HEADS.get(style),m);
 else if(kind==2)ShoulderPets.previewMesh(faces,m,style);
 else if(kind==3)appendMesh(faces,CAPE,new Matrix4f(m).rotateY((float)Math.PI).translate(0,.47f,0));
 else{
  appendMesh(faces,LEFT.get(style),new Matrix4f(m).translate(-.13f,0,0).rotateY(-.2f));
  appendMesh(faces,RIGHT.get(style),new Matrix4f(m).translate(.13f,0,0).rotateY(.2f));
 }
 int extent=(int)Math.ceil(scale*3)+4,side=extent*2+1;
 int[] pixels=new int[side*side];
 float[] depth=new float[pixels.length];
 java.util.Arrays.fill(depth,Float.NEGATIVE_INFINITY);
 for(var f:faces){
  rasterTriangle(f,0,1,2,scale,extent,side,pixels,depth);
  rasterTriangle(f,0,2,3,scale,extent,side,pixels,depth);
 }
 spans.clear();for(int yy=0;yy<side;yy++){int xx=0;while(xx<side){int col=pixels[yy*side+xx],start=xx++;while(xx<side&&pixels[yy*side+xx]==col)xx++;if(col!=0)spans.add(new Span(start-extent,yy-extent,xx-extent,col));}}return List.copyOf(spans);
 }
 private static void rasterTriangle(Face f,int a,int b,int c,float scale,int extent,int side,int[] pixels,float[] depth){
  float[] p=f.points;
  float ax=p[a*3]*scale+extent,ay=extent-p[a*3+1]*scale;
  float bx=p[b*3]*scale+extent,by=extent-p[b*3+1]*scale;
  float cx=p[c*3]*scale+extent,cy=extent-p[c*3+1]*scale;
  float area=(bx-ax)*(cy-ay)-(by-ay)*(cx-ax);
  if(Math.abs(area)<1e-5f)return;
  int minX=Math.max(0,(int)Math.floor(Math.min(ax,Math.min(bx,cx))));
  int maxX=Math.min(side-1,(int)Math.ceil(Math.max(ax,Math.max(bx,cx))));
  int minY=Math.max(0,(int)Math.floor(Math.min(ay,Math.min(by,cy))));
  int maxY=Math.min(side-1,(int)Math.ceil(Math.max(ay,Math.max(by,cy))));
  for(int y=minY;y<=maxY;y++)for(int x=minX;x<=maxX;x++){
   float dx=x+.5f-ax,dy=y+.5f-ay;
   float v=(dx*(cy-ay)-dy*(cx-ax))/area;
   float w=((bx-ax)*dy-(by-ay)*dx)/area;
   float u=1-v-w;
   if(u<0||v<0||w<0)continue;
   float z=u*p[a*3+2]+v*p[b*3+2]+w*p[c*3+2];
   int index=y*side+x;
   if(z>=depth[index]){
    depth[index]=z;
    pixels[index]=f.color;
   }
  }
 }
 private static void crownMesh(List<Face> out,Matrix4f m){
 for(int i=0;i<4;i++){var side=new Matrix4f(m).rotateY(i*(float)Math.PI/2);float y=.19f,z=.265f;quad(out,side,0xFFE9B84C,v(-.27f,y,z),v(.27f,y,z),v(.27f,y+.08f,z),v(-.27f,y+.08f,z));quad(out,side,0xFFFFDE82,v(-.27f,y+.08f,z),v(.27f,y+.08f,z),v(.27f,y+.08f,z-.035f),v(-.27f,y+.08f,z-.035f));crystal(out,side,0,y+.06f,z,0,.19f,0,.055f,0xFF9CFFFF,0xFF00A8E8);}
 }
}
