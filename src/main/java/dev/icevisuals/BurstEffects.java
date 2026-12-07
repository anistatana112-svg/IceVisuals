package dev.icevisuals;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.*;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.entity.player.PlayerEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Client-only winter effects, anchored at the actual player, not the crosshair. */
public final class BurstEffects {
 private record Event(UUID id,double x,double y,double z,long start,int style,long seed){}
 private record Shot(float x,float y,float z,float t,int style,long seed){}
 private static final List<Event> events=new ArrayList<>();
 private static final Map<UUID,Boolean> alive=new HashMap<>();
 private static Object world;
 private static volatile List<Shot> frame=List.of();
 private static BufferAllocator allocator;
 private static VertexConsumerProvider.Immediate buffers;
 private static RenderLayer layer;
 private static boolean ready(MinecraftClient m){return IceVisualsClient.modulesEnabled()&&m.player!=null&&m.world!=null;}
 private static void reset(MinecraftClient m){if(world!=m.world){world=m.world;events.clear();alive.clear();frame=List.of();}}
 public static void trigger(PlayerEntity p,boolean totem){
  var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
  if(!ready(m)||p.squaredDistanceTo(m.player)>4096||!(totem?s.totemEffect:s.killEffect))return;
  reset(m);long now=System.nanoTime();int style=totem?2:Math.floorMod(s.killStyle,2);
  if(events.stream().anyMatch(e->e.id.equals(p.getUuid())&&(e.style==2)==totem&&now-e.start<500_000_000L))return;
  while(events.size()>=FrameBudget.particles(24))events.removeFirst();
  events.add(new Event(p.getUuid(),p.getX(),p.getY(),p.getZ(),now,style,now^p.getUuid().getLeastSignificantBits()));
 }
 static void tick(MinecraftClient m,IceSettings s){
  reset(m);if(!ready(m)||(!s.killEffect&&!s.totemEffect)){events.clear();alive.clear();return;}
  var seen=new HashSet<UUID>();
  for(var p:m.world.getPlayers()){boolean a=p.getHealth()>0;seen.add(p.getUuid());Boolean before=alive.put(p.getUuid(),a);if(Boolean.TRUE.equals(before)&&!a)trigger(p,false);}
  alive.keySet().retainAll(seen);
  long now=System.nanoTime();events.removeIf(e->now-e.start>2_400_000_000L||!(e.style==2?s.totemEffect:s.killEffect));
 }
 static void init(){
  WorldRenderEvents.END_EXTRACTION.register(ctx->{
   var m=MinecraftClient.getInstance();if(!ready(m)){frame=List.of();return;}var cam=ctx.camera().getCameraPos();long now=System.nanoTime();var shots=new ArrayList<Shot>();
   for(var e:events){if(shots.size()>=FrameBudget.particles(24))break;shots.add(new Shot((float)(e.x-cam.x),(float)(e.y-cam.y),(float)(e.z-cam.z),(now-e.start)/1_000_000_000f,e.style,e.seed));}
   frame=List.copyOf(shots);
  });
  WorldRenderEvents.END_MAIN.register(ctx->{
   if(frame.isEmpty()||ctx.matrices()==null)return;
   if(buffers==null){allocator=new BufferAllocator(262144);buffers=VertexConsumerProvider.immediate(allocator);layer=RenderLayer.of("icevisuals_winter_bursts",RenderSetup.builder(RenderPipelines.DEBUG_QUADS).build());}
   var vc=buffers.getBuffer(layer);var base=ctx.matrices().peek().getPositionMatrix();
   var rot=MinecraftClient.getInstance().gameRenderer.getCamera().getRotation();
   var right=new Vector3f(1,0,0).rotate(rot);var up=new Vector3f(0,1,0).rotate(rot);
   for(var q:frame){
    var mat=new Matrix4f(base).translate(q.x,q.y,q.z);float t=q.t;
    if(q.style==0&&t<.9f){float drop=4.8f*(1-Math.min(1,t*t/.49f));float size=Math.min(1,(.9f-t)*8);spike(vc,mat,drop+.1f,size);}
    if(q.style==1&&t>=.45f){float size=Math.min(1,(t-.45f)*4)*Math.max(0,Math.min(1,(2.4f-t)*2));if(size>0)mound(vc,mat,size);}
    Random r=new Random(q.seed);
    for(int i=0;i<FrameBudget.particles(q.style==2?65:45);i++){
     double a=r.nextDouble()*Math.PI*2;float speed=.4f+r.nextFloat()*2, phase=r.nextFloat()*.35f;
     float age=t-phase-(q.style==0?.55f:0);float life=q.style==1?1.4f:1.5f;
     if(age<0||age>life)continue;
     float radius,y;
     if(q.style==1){radius=(float)Math.sqrt(r.nextFloat())*1.15f;y=Math.max(.12f,4.4f+phase*2-age*age*5.3f);}
     else if(q.style==2){radius=age<.35f?1.5f*(1-age/.35f):speed*(age-.35f);y=age<.35f?2.8f-age*4:Math.max(.12f,1.4f+(age-.35f)*2-(age-.35f)*(age-.35f)*2.5f);}
     else{radius=age*speed;y=Math.max(.08f,.4f+age*2.7f-age*age*3);}
     float z=(float)Math.sin(a)*radius,x=(float)Math.cos(a)*radius,sz=(.035f+r.nextFloat()*.065f)*Math.min(1,(life-age)*5);
     flake(vc,mat,right,up,x,y,z,sz,i%3==0?0xFF9CE8FF:0xFFF5FBFF);
    }
   }
   buffers.draw();
  });
  ClientLifecycleEvents.CLIENT_STOPPING.register(m->{if(allocator!=null)allocator.close();events.clear();frame=List.of();});
 }
 private static void v(VertexConsumer vc,Matrix4f m,float x,float y,float z,int c){vc.vertex(m,x,y,z).color(c);}
 private static void spike(VertexConsumer vc,Matrix4f m,float y,float s){
  float w=.32f*s,h=2.1f*s;for(int i=0;i<6;i++){double a=i*Math.PI/3,b=(i+1)*Math.PI/3;float x=(float)Math.cos(a)*w,z=(float)Math.sin(a)*w,X=(float)Math.cos(b)*w,Z=(float)Math.sin(b)*w;int c=i%2==0?0xFFC6F5FF:0xFF65BEDF;
   v(vc,m,x,y+h,z,c);v(vc,m,X,y+h,Z,c);v(vc,m,0,y,0,c);v(vc,m,0,y,0,c);
   v(vc,m,0,y+h,0,c);v(vc,m,X,y+h,Z,c);v(vc,m,x,y+h,z,c);v(vc,m,0,y+h,0,c);}
 }
 private static void mound(VertexConsumer vc,Matrix4f m,float s){
  for(int i=0;i<12;i++){double a=i*Math.PI/6,b=(i+1)*Math.PI/6;float x=(float)Math.cos(a)*s,z=(float)Math.sin(a)*s,X=(float)Math.cos(b)*s,Z=(float)Math.sin(b)*s;int c=i%2==0?0xFFF7FDFF:0xFFDCEEF9;
   v(vc,m,x,.03f,z,c);v(vc,m,X,.03f,Z,c);v(vc,m,X*.60f,.32f*s,Z*.60f,c);v(vc,m,x*.60f,.32f*s,z*.60f,c);
   v(vc,m,x*.60f,.32f*s,z*.60f,c);v(vc,m,X*.60f,.32f*s,Z*.60f,c);v(vc,m,0,.53f*s,0,c);v(vc,m,0,.53f*s,0,c);}
 }
 private static void flake(VertexConsumer vc,Matrix4f m,Vector3f r,Vector3f u,float x,float y,float z,float s,int c){
  for(int i=0;i<4;i++){double a=i*Math.PI/2;float dx=(float)Math.cos(a)*s,dy=(float)Math.sin(a)*s;v(vc,m,x+r.x*dx+u.x*dy,y+r.y*dx+u.y*dy,z+r.z*dx+u.z*dy,c);}
 }
}
