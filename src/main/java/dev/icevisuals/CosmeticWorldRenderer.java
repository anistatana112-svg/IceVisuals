package dev.icevisuals;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.util.BufferAllocator;
import org.joml.Matrix4f;
import java.util.*;
final class CosmeticWorldRenderer {
 private record Face(float[] points,int color){}
 private static List<Face> frame=List.of();
 private static BufferAllocator allocator;
 private static VertexConsumerProvider.Immediate buffers;
 private static RenderLayer layer;
 static void init(){
 WorldRenderEvents.END_EXTRACTION.register(ctx->{
 var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
 if(m.player==null||m.world==null||m.options.getPerspective().isFirstPerson()||m.player.isInvisible()||s==null||(!s.cosmeticCrown&&!s.cosmeticWings)){frame=List.of();return;}
 float t=ctx.tickCounter().getTickProgress(false);var pos=m.player.getLerpedPos(t);var cam=ctx.camera().getCameraPos();
 var root=new Matrix4f().translation((float)(pos.x-cam.x),(float)(pos.y-cam.y),(float)(pos.z-cam.z));
 var faces=new ArrayList<Face>();
 if(s.cosmeticCrown){var head=new Matrix4f(root).translate(0,m.player.getEyeHeight(m.player.getPose())-.12f,0).rotateY((float)Math.toRadians(-m.player.getHeadYaw())).rotateX((float)Math.toRadians(m.player.getPitch(t))).translate(0,.22f,0);
 for(int i=0;i<4;i++){var side=new Matrix4f(head).rotateY(i*(float)Math.PI/2);box(faces,side,-.26f,0,-.26f,.26f,.075f,-.19f,0xFFE9B742);box(faces,side,-.045f,.075f,-.25f,.045f,.24f,-.19f,0xFFFFD875);}
 box(faces,head,-.035f,.17f,-.28f,.035f,.24f,-.25f,0xFF75DFFF);}
 if(s.cosmeticWings){var body=new Matrix4f(root).translate(0,m.player.getEyeHeight(m.player.getPose())-.32f,0).rotateY((float)Math.toRadians(-m.player.bodyYaw)).translate(0,0,-.14f);float flap=(float)Math.sin((m.player.age+t)*.16)*.28f;
 for(int sign:new int[]{-1,1}){var wing=new Matrix4f(body).rotateY(sign*(-.12f+flap*.55f));for(int i=0;i<6;i++){float a=.12f+i*.105f;var feather=new Matrix4f(wing).translate(sign*a,.18f-i*.045f,-.025f-i*.012f).rotateZ(sign*(.35f+i*.065f));box(faces,feather,-.065f,-.48f+i*.025f,-.035f,.065f,.12f,.035f,i%2==0?0xFFBDEAFF:0xFF79BFEA);}}}
 frame=List.copyOf(faces);
 });
 WorldRenderEvents.END_MAIN.register(ctx->{if(frame.isEmpty()||ctx.matrices()==null)return;
 if(buffers==null){allocator=new BufferAllocator(262144);buffers=VertexConsumerProvider.immediate(allocator);layer=RenderLayer.of("icevisuals_cosmetics",RenderSetup.builder(RenderPipelines.DEBUG_QUADS).build());}
 var v=buffers.getBuffer(layer);var mat=ctx.matrices().peek().getPositionMatrix();for(var f:frame){for(int i=0;i<12;i+=3)v.vertex(mat,f.points[i],f.points[i+1],f.points[i+2]).color(f.color);}buffers.draw();
 });
 net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{frame=List.of();if(allocator!=null)allocator.close();});
 }
 private static void box(List<Face> out,Matrix4f m,float x,float y,float z,float X,float Y,float Z,int color){float[][] p={{x,y,z},{X,y,z},{X,Y,z},{x,Y,z},{x,y,Z},{X,y,Z},{X,Y,Z},{x,Y,Z}};int[][] sides={{0,3,2,1},{4,5,6,7},{0,4,7,3},{1,2,6,5},{0,1,5,4},{3,7,6,2}};for(int[] side:sides){float[] a=new float[12];int j=0;for(int i:side){var v=m.transformPosition(new org.joml.Vector3f(p[i][0],p[i][1],p[i][2]));a[j++]=v.x;a[j++]=v.y;a[j++]=v.z;}out.add(new Face(a,color));}}
}
