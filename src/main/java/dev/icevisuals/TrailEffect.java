package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.render.*;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.util.BufferAllocator;
import java.util.*;
final class TrailEffect {
 private record Ring(double x,double y,double z,long start){}
 private record VisibleRing(float x,float y,float z,float radius,float fade){}
 private static final int SEGMENTS=48;private static final float[] SIN=new float[SEGMENTS+1],COS=new float[SEGMENTS+1];
 static{for(int i=0;i<=SEGMENTS;i++){double a=i*Math.PI*2/SEGMENTS;SIN[i]=(float)Math.sin(a);COS[i]=(float)Math.cos(a);}}
 private static final java.util.concurrent.CopyOnWriteArrayList<Ring> rings=new java.util.concurrent.CopyOnWriteArrayList<>();
 private static volatile List<VisibleRing> frame=List.of();
 private static Object world;private record Ground(boolean grounded,double x,double y,double z){}
 private static final Map<UUID,Ground> previous=new HashMap<>();
 private static BufferAllocator allocator;private static VertexConsumerProvider.Immediate buffers;private static RenderLayer layer;
 static void tick(MinecraftClient m,IceSettings s){
 if(m.player==null||m.world==null||!s.trails){rings.clear();previous.clear();world=null;return;}
 if(world!=m.world){rings.clear();previous.clear();world=m.world;}
 long now=System.nanoTime();rings.removeIf(r->now-r.start>900000000L);while(rings.size()>FrameBudget.particles(32))rings.remove(0);
 var seen=new HashSet<UUID>();
 for(var p:m.world.getPlayers()){if(p.isInvisible()||p.isSpectator()||p.squaredDistanceTo(m.player)>FrameBudget.cosmeticDistance()*FrameBudget.cosmeticDistance())continue;var id=p.getUuid();seen.add(id);boolean ground=p.isOnGround();var old=previous.put(id,new Ground(ground,p.getX(),p.getY(),p.getZ()));if(old!=null&&old.grounded&&!ground&&p.getY()-old.y>.01&&p.getY()-old.y<1.2){rings.add(new Ring(old.x,old.y,old.z,now));while(rings.size()>FrameBudget.particles(32))rings.remove(0);}}
 previous.keySet().retainAll(seen);
 }
 static void init(){
  WorldRenderEvents.END_EXTRACTION.register(ctx->{
   var m=MinecraftClient.getInstance();
   if(m.player==null||!IceVisualsClient.modulesEnabled()||!IceVisualsClient.settings.trails){frame=List.of();return;}
   var cam=ctx.camera().getCameraPos();long now=System.nanoTime();var visible=new ArrayList<VisibleRing>();
   for(var r:rings){
    float t=(now-r.start)/900000000f;if(t<0||t>=1)continue;
    visible.add(new VisibleRing((float)(r.x-cam.x),(float)(r.y-cam.y)+.02f,(float)(r.z-cam.z),.25f+t*1.1f,1-t));
   }
   frame=List.copyOf(visible);
  });
  WorldRenderEvents.END_MAIN.register(ctx->{
   var visible=frame;if(visible.isEmpty()||ctx.matrices()==null)return;
   if(buffers==null){allocator=new BufferAllocator(262144);buffers=VertexConsumerProvider.immediate(allocator);layer=RenderLayer.of("icevisuals_jump_rings",RenderSetup.builder(RenderPipelines.DEBUG_QUADS).build());}
   var v=buffers.getBuffer(layer);var mat=ctx.matrices().peek().getPositionMatrix();
   int step=FrameBudget.level()>=2?3:FrameBudget.level()==1?2:1;
   int first=FrameBudget.level()>=2?1:0,last=FrameBudget.level()>=2?2:3;
   for(var r:visible)for(int band=first;band<last;band++){
    float inner=r.radius+band*.025f,outer=inner+.025f;
    int color=((int)(r.fade*(band==1?240:95))<<24)|(band==1?0xB9F9FF:0x36BFFF);
    for(int i=0;i<SEGMENTS;i+=step){
     v.vertex(mat,r.x+inner*COS[i],r.y,r.z+inner*SIN[i]).color(color);
     v.vertex(mat,r.x+outer*COS[i],r.y,r.z+outer*SIN[i]).color(color);
     v.vertex(mat,r.x+outer*COS[i+step],r.y,r.z+outer*SIN[i+step]).color(color);
     v.vertex(mat,r.x+inner*COS[i+step],r.y,r.z+inner*SIN[i+step]).color(color);
    }
   }
   buffers.draw();
  });
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{frame=List.of();if(allocator!=null)allocator.close();});
 }
}
