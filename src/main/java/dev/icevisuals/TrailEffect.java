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
 private static final ArrayList<Ring> rings=new ArrayList<>();
 private static List<Quad> frame=List.of();
 private static Object world;private static boolean grounded;
 private static BufferAllocator allocator;private static VertexConsumerProvider.Immediate buffers;private static RenderLayer layer;
 static void tick(MinecraftClient m,IceSettings s){if(m.player==null||m.world==null||!s.trails){rings.clear();world=null;return;}boolean ground=m.player.isOnGround();if(world!=m.world){rings.clear();world=m.world;grounded=ground;}long now=System.nanoTime();rings.removeIf(r->now-r.start>900000000L);if(grounded&&!ground&&m.player.getVelocity().y>0){rings.add(new Ring(m.player.getX(),m.player.getY()-.12,m.player.getZ(),now));if(rings.size()>12)rings.removeFirst();}grounded=ground;}
 static void init(){WorldRenderEvents.END_EXTRACTION.register(ctx->{var m=MinecraftClient.getInstance();if(m.player==null||!IceVisualsClient.settings.trails){frame=List.of();return;}var cam=ctx.camera().getCameraPos();long now=System.nanoTime();var quads=new ArrayList<Quad>();for(var r:rings){float t=(now-r.start)/900000000f;if(t<0||t>=1)continue;float radius=.25f+t*1.1f;float x=(float)(r.x-cam.x),y=(float)(r.y-cam.y)+.02f,z=(float)(r.z-cam.z);for(int band=0;band<3;band++){float inner=radius+band*.025f,outer=inner+.025f;int alpha=(int)((1-t)*(band==1?240:95));int color=(alpha<<24)|(band==1?0xB9F9FF:0x36BFFF);for(int i=0;i<48;i++){double a=i*Math.PI/24,b=(i+1)*Math.PI/24;quads.add(new Quad(new float[]{x+inner*(float)Math.cos(a),y,z+inner*(float)Math.sin(a),x+inner*(float)Math.cos(b),y,z+inner*(float)Math.sin(b),x+outer*(float)Math.cos(b),y,z+outer*(float)Math.sin(b),x+outer*(float)Math.cos(a),y,z+outer*(float)Math.sin(a)},color));}}}frame=List.copyOf(quads);});WorldRenderEvents.END_MAIN.register(ctx->{if(frame.isEmpty()||ctx.matrices()==null)return;if(buffers==null){allocator=new BufferAllocator(262144);buffers=VertexConsumerProvider.immediate(allocator);layer=RenderLayer.of("icevisuals_jump_rings",RenderSetup.builder(RenderPipelines.DEBUG_QUADS).build());}var v=buffers.getBuffer(layer);var mat=ctx.matrices().peek().getPositionMatrix();for(var q:frame)for(int i=0;i<12;i+=3)v.vertex(mat,q.p[i],q.p[i+1],q.p[i+2]).color(q.color);buffers.draw();});net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{if(allocator!=null)allocator.close();});}
}
