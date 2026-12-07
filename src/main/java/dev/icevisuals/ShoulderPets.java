package dev.icevisuals;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.joml.Matrix4f;

/** Original low-poly winter companions. Meshes are baked once; only joint matrices animate. */
final class ShoulderPets {
 static final String[] NAMES={"Йети","Эльф","Снеговик","Дед Мороз"};
 private static final int WHITE=0xFFF5FCFF, ICE=0xFFC7E8F4, BLUE=0xFF559BBE, DARK=0xFF243849,
   RED=0xFFB72243, LIGHT_RED=0xFFF45B62, GREEN=0xFF328568, GOLD=0xFFFFCC65, SKIN=0xFFF8C8A2;
 private record Model(List<CosmeticWorldRenderer.Face> body,List<CosmeticWorldRenderer.Face> leftArm,
   List<CosmeticWorldRenderer.Face> rightArm,List<CosmeticWorldRenderer.Face> leftLeg,List<CosmeticWorldRenderer.Face> rightLeg,
   float shoulderX,float shoulderY,float hipX,float hipY){}
 private static final List<Model> MODELS=new ArrayList<>(),LOW_MODELS=new ArrayList<>();
 private static boolean bakingLow;
 private static final Map<UUID,Gait> GAITS=new HashMap<>();
 private static Object world;
 private static final class Gait {
  double x,z;float phase,lastPhase,speed,lastSpeed;
  Gait(double x,double z){this.x=x;this.z=z;}
  void step(double nx,double nz){lastPhase=phase;lastSpeed=speed;double d=Math.hypot(nx-x,nz-z);x=nx;z=nz;float target=d>.012&&d<1.5?Math.min(1,(float)d/.14f):0;speed=target==0?Math.max(0,speed-.40f):speed+(target-speed)*.60f;if(target>0)phase+=(float)Math.min(1.5,d*9);if(speed==0){phase=lastPhase=0;}}
 }
 static void tick(MinecraftClient m){
  if(world!=m.world){GAITS.clear();world=m.world;}
  if(m.world==null||m.player==null||!IceVisualsClient.modulesEnabled()){GAITS.clear();return;}
  var s=IceVisualsClient.settings;if(s==null||(!s.communityEnabled&&s.shoulderPet<0)){GAITS.clear();return;}
  var seen=new HashSet<UUID>();int radius=FrameBudget.cosmeticDistance();
  for(var p:m.world.getPlayers()){if(p.squaredDistanceTo(m.player)>radius*radius)continue;
   if(p==m.player){if(s.shoulderPet<0||!PlusAccess.active())continue;}else{var c=s.communityEnabled?CommunityClient.cosmetic(p.getUuid()):null;if(c==null||c.pet()<0||c.badge()<0)continue;}var id=p.getUuid();seen.add(id);GAITS.computeIfAbsent(id,k->new Gait(p.getX(),p.getZ())).step(p.getX(),p.getZ());}
  GAITS.keySet().retainAll(seen);
 }
 static void init(){for(int i=0;i<NAMES.length;i++)MODELS.add(build(i));bakingLow=true;try{for(int i=0;i<NAMES.length;i++)LOW_MODELS.add(build(i));}finally{bakingLow=false;}}
 static void append(List<CosmeticWorldRenderer.Instance> dst,Matrix4f root,int pet,PlayerEntity p,float tick){
  if(pet<0||pet>=MODELS.size())return;
  Gait g=GAITS.get(p.getUuid());float phase=g==null?0:g.lastPhase+(g.phase-g.lastPhase)*tick,amp=g==null?0:g.lastSpeed+(g.speed-g.lastSpeed)*tick;
  var player=MinecraftClient.getInstance().player;boolean low=FrameBudget.level()>=2||(player!=null&&p.squaredDistanceTo(player)>16*16);pose(dst,root,pet,phase,amp,low);
 }
 static void pose(List<CosmeticWorldRenderer.Instance> out,Matrix4f root,int id,float phase,float amount){pose(out,root,id,phase,amount,false);}
 private static void pose(List<CosmeticWorldRenderer.Instance> out,Matrix4f root,int id,float phase,float amount,boolean low){
  var model=(low?LOW_MODELS:MODELS).get(id);float swing=(float)Math.sin(phase)*amount*.72f,bob=Math.abs((float)Math.sin(phase))*amount*.035f;
  var m=new Matrix4f(root).translate(0,bob,0).rotateZ((float)Math.sin(phase)*amount*.04f);
  out.add(new CosmeticWorldRenderer.Instance(model.body,m));
  for(int side:new int[]{-1,1}){
   var arm=new Matrix4f(m).translate(side*model.shoulderX,model.shoulderY,0).rotateX(side*swing);
   out.add(new CosmeticWorldRenderer.Instance(side<0?model.leftArm:model.rightArm,arm));
   var leg=new Matrix4f(m).translate(side*model.hipX,model.hipY,0).rotateX(-side*swing);
   out.add(new CosmeticWorldRenderer.Instance(side<0?model.leftLeg:model.rightLeg,leg));
  }
 }
 static void previewMesh(List<CosmeticWorldRenderer.Face> faces,Matrix4f m,int id){
  var parts=new ArrayList<CosmeticWorldRenderer.Instance>();pose(parts,m,id,0,0);
  for(var part:parts)CosmeticWorldRenderer.appendMesh(faces,part.mesh(),part.transform());
 }
 private static Model build(int id){
  var b=new ArrayList<CosmeticWorldRenderer.Face>();var la=new ArrayList<CosmeticWorldRenderer.Face>();var ra=new ArrayList<CosmeticWorldRenderer.Face>();var ll=new ArrayList<CosmeticWorldRenderer.Face>();var rl=new ArrayList<CosmeticWorldRenderer.Face>();
  float sx=.23f,sy=.67f,hx=.105f,hy=.28f;
  switch(id){
   case 0->{ // Yeti: blue face, furry paws, icy horns and tufts.
    ellipsoid(b,0,.49f,0,.25f,.27f,.17f,WHITE,10,6);
    ellipsoid(b,0,.48f,.12f,.16f,.18f,.085f,ICE,10,5);
    ellipsoid(b,0,.83f,0,.275f,.25f,.22f,WHITE,12,7);
    ellipsoid(b,0,.82f,.18f,.20f,.17f,.095f,BLUE,10,6);
    ellipsoid(b,0,.76f,.255f,.105f,.066f,.044f,0xFFD8EFF9,10,4);
    for(int sign:new int[]{-1,1}){
     ellipsoid(b,sign*.25f,.84f,0,.075f,.10f,.07f,ICE,8,4);
     cone(b,sign*.18f,1.00f,-.035f,sign*.075f,.19f,-.03f,.065f,.007f,0xFFB8F0FF,8);
     ellipsoid(b,sign*.09f,.87f,.26f,.042f,.048f,.018f,DARK,8,4);
     ellipsoid(b,sign*.083f,.885f,.273f,.013f,.014f,.008f,WHITE,6,3);
     box(b,sign*.09f,.70f,.23f,.027f,.05f,.025f,WHITE);
     for(int i=0;i<3;i++)cone(b,sign*(.17f+i*.026f),.91f-i*.07f,.13f,sign*.045f,-.075f,.025f,.044f,.005f,WHITE,5);
    }
    ellipsoid(b,0,.78f,.287f,.041f,.024f,.025f,DARK,8,4);
    for(var limb:List.of(la,ra)){ellipsoid(limb,0,-.10f,0,.115f,.18f,.105f,WHITE,8,5);ellipsoid(limb,0,-.23f,.025f,.10f,.07f,.105f,BLUE,8,4);}
    for(var limb:List.of(ll,rl)){ellipsoid(limb,0,-.075f,0,.10f,.14f,.09f,WHITE,8,4);ellipsoid(limb,0,-.203f,.035f,.105f,.08f,.13f,BLUE,8,4);for(int i=-1;i<=1;i++)ellipsoid(limb,i*.045f,-.21f,.139f,.018f,.025f,.02f,ICE,6,3);}
   }
   case 1->{ // Elf: emerald coat, pointed ears and a bent red cap.
    sx=.19f;sy=.65f;hx=.085f;hy=.29f;
    box(b,0,.49f,0,.34f,.36f,.23f,GREEN);
    box(b,0,.36f,.015f,.37f,.075f,.25f,DARK);box(b,0,.36f,.149f,.092f,.065f,.025f,GOLD);
    for(int k=0;k<3;k++)ellipsoid(b,0,.46f+k*.075f,.127f,.024f,.024f,.012f,GOLD,6,3);
    ellipsoid(b,0,.79f,0,.215f,.20f,.175f,SKIN,12,6);
    ellipsoid(b,0,.88f,-.03f,.221f,.124f,.17f,0xFFD78F43,10,5);
    for(int sign:new int[]{-1,1}){
     cone(b,sign*.18f,.79f,0,sign*.16f,.09f,0,.071f,.002f,SKIN,8);
     ellipsoid(b,sign*.085f,.81f,.165f,.034f,.045f,.018f,DARK,8,4);
     ellipsoid(b,sign*.079f,.826f,.177f,.011f,.012f,.007f,WHITE,6,3);
     ellipsoid(b,sign*.135f,.748f,.153f,.043f,.02f,.018f,0xFFE79784,8,3);
    }
    ellipsoid(b,0,.765f,.178f,.043f,.038f,.047f,SKIN,8,4);
    box(b,0,.708f,.16f,.065f,.015f,.014f,0xFF963E41);
    ellipsoid(b,0,.925f,-.014f,.24f,.048f,.19f,0xFFDEB24D,12,4);
    cone(b,0,.94f,-.018f,.08f,.28f,-.035f,.218f,.075f,RED,12);
    cone(b,.08f,1.22f,-.053f,.14f,-.085f,.02f,.075f,.016f,LIGHT_RED,8);
    ellipsoid(b,.235f,1.12f,-.033f,.049f,.049f,.049f,GOLD,8,4);
    for(var limb:List.of(la,ra)){box(limb,0,-.09f,0,.13f,.20f,.14f,GREEN);box(limb,0,-.17f,0,.145f,.052f,.15f,RED);ellipsoid(limb,0,-.208f,.018f,.06f,.06f,.06f,SKIN,8,4);}
    for(var limb:List.of(ll,rl)){box(limb,0,-.085f,0,.12f,.18f,.12f,RED);for(int k=0;k<2;k++)box(limb,0,-.06f-k*.087f,0,.125f,.035f,.125f,WHITE);box(limb,0,-.229f,.03f,.15f,.11f,.21f,DARK);cone(limb,0,-.23f,.095f,0,.06f,.105f,.065f,.007f,GREEN,8);}
   }
   case 2->{ // Snowman: faceted snowballs, scarf, carrot and top hat.
    sx=.205f;sy=.55f;hx=.113f;hy=.20f;
    ellipsoid(b,0,.34f,0,.26f,.24f,.225f,WHITE,14,7);
    ellipsoid(b,0,.67f,0,.215f,.22f,.196f,WHITE,14,7);
    for(int sign:new int[]{-1,1})ellipsoid(b,sign*.080f,.72f,.178f,.032f,.035f,.019f,DARK,8,4);
    cone(b,0,.66f,.184f,0,-.015f,.154f,.044f,.003f,0xFFFF9847,10);
    for(int k=-2;k<=2;k++)ellipsoid(b,k*.035f,.602f+Math.abs(k)*.007f,.178f,.013f,.013f,.012f,DARK,6,3);
    for(int k=0;k<3;k++)ellipsoid(b,0,.27f+k*.095f,.224f,.024f,.023f,.014f,DARK,8,4);
    ellipsoid(b,0,.493f,0,.231f,.061f,.211f,RED,14,5);box(b,.12f,.395f,.202f,.09f,.21f,.042f,RED);box(b,.12f,.305f,.226f,.09f,.026f,.015f,WHITE);
    cylinder(b,0,.873f,0,.228f,.032f,DARK,16);cylinder(b,0,.90f,0,.155f,.205f,DARK,14);cylinder(b,0,.938f,0,.163f,.055f,GREEN,14);
    for(var limb:List.of(la,ra)){int sign=limb==la?-1:1;cone(limb,0,0,0,sign*.19f,.04f,.01f,.036f,.02f,0xFF895538,7);cone(limb,sign*.15f,.04f,0,sign*.085f,.10f,.015f,.02f,.008f,0xFF895538,6);cone(limb,sign*.15f,.04f,0,sign*.087f,-.035f,.04f,.021f,.006f,0xFF895538,6);}
    for(var limb:List.of(ll,rl))ellipsoid(limb,0,-.12f,.035f,.115f,.078f,.13f,ICE,10,5);
   }
   default->{ // Father Frost: crimson coat, gold trim, long beard and winter hat.
    sx=.235f;sy=.66f;hx=.106f;hy=.29f;
    ellipsoid(b,0,.48f,0,.277f,.275f,.196f,RED,12,6);
    box(b,0,.32f,0,.44f,.072f,.31f,WHITE);box(b,0,.49f,.181f,.062f,.30f,.028f,WHITE);
    box(b,0,.43f,0,.48f,.075f,.355f,DARK);box(b,0,.43f,.188f,.12f,.088f,.026f,GOLD);box(b,0,.43f,.206f,.065f,.045f,.014f,DARK);
    ellipsoid(b,0,.815f,0,.228f,.198f,.189f,SKIN,12,6);
    for(int sign:new int[]{-1,1}){ellipsoid(b,sign*.19f,.77f,.05f,.065f,.11f,.10f,WHITE,8,4);ellipsoid(b,sign*.084f,.846f,.176f,.033f,.036f,.019f,DARK,8,4);ellipsoid(b,sign*.081f,.86f,.189f,.011f,.012f,.006f,WHITE,6,3);box(b,sign*.09f,.89f,.17f,.09f,.025f,.034f,WHITE);}
    for(int i=-2;i<=2;i++)ellipsoid(b,i*.057f,.69f-Math.abs(i)*-.022f,.162f,.078f,.15f-Math.abs(i)*.018f,.086f,WHITE,10,5);
    ellipsoid(b,0,.655f,.181f,.115f,.14f,.08f,WHITE,10,6);
    ellipsoid(b,-.065f,.755f,.205f,.083f,.037f,.046f,WHITE,10,4);ellipsoid(b,.065f,.755f,.205f,.083f,.037f,.046f,WHITE,10,4);
    ellipsoid(b,0,.793f,.205f,.052f,.043f,.052f,0xFFE4A188,10,5);
    ellipsoid(b,0,.956f,-.016f,.239f,.055f,.205f,WHITE,14,5);
    cone(b,0,.975f,-.016f,-.06f,.235f,-.035f,.215f,.075f,RED,12);
    cone(b,-.06f,1.21f,-.051f,-.14f,-.09f,.018f,.075f,.013f,LIGHT_RED,10);
    ellipsoid(b,-.213f,1.105f,-.033f,.06f,.06f,.06f,WHITE,10,5);
    for(var limb:List.of(la,ra)){ellipsoid(limb,0,-.10f,0,.105f,.16f,.10f,RED,10,5);ellipsoid(limb,0,-.203f,.014f,.11f,.055f,.11f,WHITE,10,4);ellipsoid(limb,0,-.25f,.024f,.09f,.07f,.087f,DARK,8,4);}
    for(var limb:List.of(ll,rl)){box(limb,0,-.08f,0,.17f,.19f,.16f,RED);box(limb,0,-.16f,0,.18f,.055f,.17f,WHITE);ellipsoid(limb,0,-.224f,.045f,.105f,.068f,.125f,DARK,10,4);}
   }
  }
  return new Model(List.copyOf(b),List.copyOf(la),List.copyOf(ra),List.copyOf(ll),List.copyOf(rl),sx,sy,hx,hy);
 }
 private static int shade(int c,float f){return 0xFF000000|Math.min(255,(int)(((c>>16)&255)*f))<<16|Math.min(255,(int)(((c>>8)&255)*f))<<8|Math.min(255,(int)((c&255)*f));}
 private static void face(List<CosmeticWorldRenderer.Face> out,int c,float[] a,float[] b,float[] d,float[] e){CosmeticWorldRenderer.quad(out,new Matrix4f(),c,a,b,d,e);}
 private static float[] v(float x,float y,float z){return new float[]{x,y,z};}
 private static void box(List<CosmeticWorldRenderer.Face> o,float x,float y,float z,float w,float h,float depth,int c){
  float a=x-w/2,b=x+w/2,d=y-h/2,e=y+h/2,f=z-depth/2,g=z+depth/2;
  face(o,c,v(a,d,g),v(b,d,g),v(b,e,g),v(a,e,g));face(o,shade(c,.74f),v(b,d,f),v(a,d,f),v(a,e,f),v(b,e,f));
  face(o,shade(c,.81f),v(a,d,f),v(a,d,g),v(a,e,g),v(a,e,f));face(o,shade(c,.89f),v(b,d,g),v(b,d,f),v(b,e,f),v(b,e,g));
  face(o,shade(c,1.10f),v(a,e,g),v(b,e,g),v(b,e,f),v(a,e,f));face(o,shade(c,.62f),v(a,d,f),v(b,d,f),v(b,d,g),v(a,d,g));
 }
 private static float[] ring(float x,float y,float z,float rx,float ry,float rz,double a,double p){return v(x+rx*(float)(Math.cos(p)*Math.cos(a)),y+ry*(float)Math.sin(p),z+rz*(float)(Math.cos(p)*Math.sin(a)));}
 static void ellipsoid(List<CosmeticWorldRenderer.Face> o,float x,float y,float z,float rx,float ry,float rz,int c,int n,int rings){
  if(bakingLow){n=Math.max(4,n*2/3);rings=Math.max(2,rings*2/3);}
  for(int j=0;j<rings;j++){double p=-Math.PI/2+j*Math.PI/rings,q=-Math.PI/2+(j+1)*Math.PI/rings;for(int i=0;i<n;i++){double a=i*Math.PI*2/n,b=(i+1)*Math.PI*2/n,mid=(a+b)/2,lat=(p+q)/2;float light=.82f+.11f*(float)Math.sin(lat)+.10f*(float)Math.sin(mid)+.04f*(float)Math.cos(mid);face(o,shade(c,light),ring(x,y,z,rx,ry,rz,b,p),ring(x,y,z,rx,ry,rz,a,p),ring(x,y,z,rx,ry,rz,a,q),ring(x,y,z,rx,ry,rz,b,q));}}
 }
 private static void cylinder(List<CosmeticWorldRenderer.Face> o,float x,float y,float z,float r,float h,int c,int n){cone(o,x,y,z,0,h,0,r,r,c,n);}
 static void cone(List<CosmeticWorldRenderer.Face> o,float x,float y,float z,float dx,float dy,float dz,float r,float tip,int c,int n){
  if(bakingLow)n=Math.max(4,n*2/3);
  var axis=new org.joml.Vector3f(dx,dy,dz).normalize();var u=new org.joml.Vector3f(axis).cross(Math.abs(axis.y)>.9f?new org.joml.Vector3f(1,0,0):new org.joml.Vector3f(0,1,0)).normalize();var w=new org.joml.Vector3f(axis).cross(u).normalize();
  for(int i=0;i<n;i++){double a=i*Math.PI*2/n,b=(i+1)*Math.PI*2/n;float[] p=conePoint(x,y,z,u,w,r,a),q=conePoint(x,y,z,u,w,r,b),s=conePoint(x+dx,y+dy,z+dz,u,w,tip,b),t=conePoint(x+dx,y+dy,z+dz,u,w,tip,a);int col=shade(c,.88f+.12f*(float)Math.cos((a+b)/2));face(o,col,p,q,s,t);face(o,shade(c,.8f),v(x,y,z),q,p,v(x,y,z));face(o,shade(c,1.03f),v(x+dx,y+dy,z+dz),t,s,v(x+dx,y+dy,z+dz));}
 }
 private static float[] conePoint(float x,float y,float z,org.joml.Vector3f u,org.joml.Vector3f w,float r,double a){float c=r*(float)Math.cos(a),s=r*(float)Math.sin(a);return v(x+c*u.x+s*w.x,y+c*u.y+s*w.y,z+c*u.z+s*w.z);}
}
