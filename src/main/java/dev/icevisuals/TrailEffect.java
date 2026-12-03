package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.render.*;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.util.BufferAllocator;
import java.util.*;
final class TrailEffect {
 private record Ring(double x,double y,double z,long start){}
 private record Quad(float[] p,int color){}
 private static final java.util.concurrent.CopyOnWriteArrayList<Ring> rings=new java.util.concurrent.CopyOnWriteArrayList<>();
 private static volatile List<Quad> frame=List.of();
 private static Object world;private record Ground(boolean grounded,double x,double y,double z){}
 private static final Map<UUID,Ground> previous=new HashMap<>();
 private static BufferAllocator allocator;private static VertexConsumerProvider.Immediate buffers;private static RenderLayer layer;
 static void tick(MinecraftClient m,IceSettings s){
 if(m.player==null||m.world==null||!s.trails){rings.clear();previous.clear();world=null;return;}
 if(world!=m.world){rings.clear();previous.clear();world=m.world;}
 long now=System.nanoTime();rings.removeIf(r->now-r.start>900000000L);
 var seen=new HashSet<UUID>();
 for(var p:m.world.getPlayers()){if(p.isInvisible()||p.isSpectator()||p.squaredDistanceTo(m.player)>4096)continue;var id=p.getUuid();seen.add(id);boolean ground=p.isOnGround();var old=previous.put(id,new Ground(ground,p.getX(),p.getY(),p.getZ()));if(old!=null&&old.grounded&&!ground&&p.getY()-old.y>.01&&p.getY()-old.y<1.2){rings.add(new Ring(old.x,old.y,old.z,now));if(rings.size()>32)rings.remove(0);}}
 previous.keySet().retainAll(seen);
 }
 static void init(){WorldRenderEvents.END_EXTRACTION.register(ctx->{var m=MinecraftClient.getInstance();if(m.player==null||!IceVisualsClient.settings.trails){frame=List.of();return;}var cam=ctx.camera().getCameraPos();long now=System.nanoTime();var quads=new ArrayList<Quad>();for(var r:rings){float t=(now-r.start)/900000000f;if(t<0||t>=1)continue;float radius=.25f+t*1.1f;float x=(float)(r.x-cam.x),y=(float)(r.y-cam.y)+.02f,z=(float)(r.z-cam.z);for(int band=0;band<3;band++){float inner=radius+band*.025f,outer=inner+.025f;int alpha=(int)((1-t)*(band==1?240:95));int color=(alpha<<24)|(band==1?0xB9F9FF:0x36BFFF);for(int i=0;i<48;i++){double a=i*Math.PI/24,b=(i+1)*Math.PI/24;quads.add(new Quad(new float[]{x+inner*(float)Math.cos(a),y,z+inner*(float)Math.sin(a),x+outer*(float)Math.cos(a),y,z+outer*(float)Math.sin(a),x+outer*(float)Math.cos(b),y,z+outer*(float)Math.sin(b),x+inner*(float)Math.cos(b),y,z+inner*(float)Math.sin(b)},color));}}}frame=List.copyOf(quads);});WorldRenderEvents.END_MAIN.register(ctx->{if(frame.isEmpty()||ctx.matrices()==null)return;if(buffers==null){allocator=new BufferAllocator(262144);buffers=VertexConsumerProvider.immediate(allocator);layer=RenderLayer.of("icevisuals_jump_rings",RenderSetup.builder(RenderPipelines.DEBUG_QUADS).build());}var v=buffers.getBuffer(layer);var mat=ctx.matrices().peek().getPositionMatrix();for(var q:frame)for(int i=0;i<12;i+=3)v.vertex(mat,q.p[i],q.p[i+1],q.p[i+2]).color(q.color);buffers.draw();});net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{if(allocator!=null)allocator.close();});}
}
