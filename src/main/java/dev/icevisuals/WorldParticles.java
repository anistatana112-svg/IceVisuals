package dev.icevisuals;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.*;
import net.minecraft.client.util.BufferAllocator;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Bounded, camera-facing world-space particles, never changes actual world state. */
final class WorldParticles {
    private static final Random RNG=new Random();
    private static final ArrayList<Particle> particles=new ArrayList<>();
    private static Object world;
    private static volatile List<Dot> frame=List.of();
    private static BufferAllocator allocator;
    private static VertexConsumerProvider.Immediate buffers;
    private static RenderLayer layer;
    private static class Particle {
        double x,y,z,vx,vy,vz;int age,life;float phase;boolean comet;
        Particle(MinecraftClient m){
            double theta=RNG.nextDouble()*Math.PI*2, r=2+RNG.nextDouble()*13;
            x=m.player.getX()+Math.cos(theta)*r;z=m.player.getZ()+Math.sin(theta)*r;y=m.player.getY()-.5+RNG.nextDouble()*9;
            vx=(RNG.nextDouble()-.5)*.035;vy=.012+RNG.nextDouble()*.02;vz=(RNG.nextDouble()-.5)*.035;
            life=100+RNG.nextInt(160);phase=RNG.nextFloat()*6.283f;age=RNG.nextInt(35);comet=RNG.nextInt(9)==0;
            if(comet){vx=.13;vy=-.06;vz=.08;life=90;}
        }
    }
    private record Dot(float x,float y,float z,float size,float angle,int color,boolean comet,int style,float vx,float vy,float vz){}
    static void tick(MinecraftClient m,IceSettings s){
        if(!IceVisualsClient.modulesEnabled()||!s.worldParticles||m.player==null||m.world==null){particles.clear();frame=List.of();world=null;return;}
        if(world!=m.world){world=m.world;particles.clear();}
        int cap=FrameBudget.particles(s.worldParticleCount);
        particles.removeIf(p->++p.age>=p.life||Math.abs(p.x-m.player.getX())>22||Math.abs(p.y-m.player.getY())>18||Math.abs(p.z-m.player.getZ())>22);
        while(particles.size()>cap)particles.removeLast();
        for(int i=0;i<4&&particles.size()<cap;i++)particles.add(new Particle(m));
        for(Particle p:particles){
            double t=p.age*.085+p.phase;
            p.x+=p.vx+(s.worldTurbulence?Math.sin(t)*.043:0);
            p.y+=p.vy+(s.worldTurbulence?Math.cos(t*.8)*.026:0);
            p.z+=p.vz+(s.worldTurbulence?Math.cos(t)*.043:0);
        }
    }
    static void init(){
        WorldRenderEvents.END_EXTRACTION.register(ctx->{
            var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
            if(m.player==null||!IceVisualsClient.modulesEnabled()||!s.worldParticles){frame=List.of();return;}
            var cam=ctx.camera().getCameraPos();var list=new ArrayList<Dot>(particles.size());
            for(var p:particles){
                float fade=Math.min(1,Math.min(p.age/15f,(p.life-p.age)/25f));
                float twinkle=.65f+.35f*(float)Math.sin(p.age*.13+p.phase);
                int color=((int)(fade*twinkle*230)<<24)|(s.worldParticleColor&0xFFFFFF);
                list.add(new Dot((float)(p.x-cam.x),(float)(p.y-cam.y),(float)(p.z-cam.z),p.comet?.14f:.075f,p.phase+p.age*.02f,color,p.comet&&s.worldParticleStyle==0&&FrameBudget.level()<2,s.worldParticleStyle,(float)p.vx,(float)p.vy,(float)p.vz));
            }
            frame=List.copyOf(list);
        });
        WorldRenderEvents.END_MAIN.register(ctx->{
            var dots=frame;if(dots.isEmpty()||ctx.matrices()==null)return;
            if(buffers==null){allocator=new BufferAllocator(524288);buffers=VertexConsumerProvider.immediate(allocator);layer=RenderLayer.of("icevisuals_world_particles",RenderSetup.builder(RenderPipelines.DEBUG_QUADS).build());}
            var vc=buffers.getBuffer(layer);var matrix=ctx.matrices().peek().getPositionMatrix();
            var cam=MinecraftClient.getInstance().gameRenderer.getCamera().getRotation();
            Vector3f right=new Vector3f(1,0,0).rotate(cam),up=new Vector3f(0,1,0).rotate(cam);
            for(var d:dots){
                int segments=d.style==1?20:d.style==2?18:d.style==3?8:5;
                if(FrameBudget.level()>=2&&(d.style==1||d.style==2))segments=Math.max(6,segments/2);
                float r=d.size;
                if(d.style==1||d.style==2){
                    for(int i=0;i<segments;i++){
                        double a=d.angle+i*2*Math.PI/segments,b=d.angle+(i+1)*2*Math.PI/segments;
                        float ra=d.style==2?r*(.25f+i/(float)segments):r,rb=d.style==2?r*(.25f+(i+1)/(float)segments):r;
                        quad(vc,matrix,right,up,d,(float)Math.cos(a)*(ra-.018f),(float)Math.sin(a)*(ra-.018f),(float)Math.cos(a)*ra,(float)Math.sin(a)*ra,(float)Math.cos(b)*rb,(float)Math.sin(b)*rb,(float)Math.cos(b)*(rb-.018f),(float)Math.sin(b)*(rb-.018f),d.color);
                    }
                }else{
                    for(int i=0;i<segments;i++){
                        double a=d.angle+i*2*Math.PI/segments,b=a+Math.PI/segments;
                        float inner=d.style==3?.012f:r*.28f;
                        double prev=a-Math.PI/segments;
                        quad(vc,matrix,right,up,d,0,0,(float)Math.cos(prev)*inner,(float)Math.sin(prev)*inner,(float)Math.cos(a)*r,(float)Math.sin(a)*r,(float)Math.cos(b)*inner,(float)Math.sin(b)*inner,d.color);
                    }
                }
                if(d.comet)for(int i=1;i<=7;i++){
                    float k=i*.65f,sz=r*(1-i/8f)*.55f;
                    int color=((d.color>>>24)*(8-i)/11<<24)|(d.color&0xffffff);
                    Dot tail=new Dot(d.x-d.vx*k,d.y-d.vy*k,d.z-d.vz*k,sz,0,color,false,0,0,0,0);
                    quad(vc,matrix,right,up,tail,-sz,-sz,sz,-sz,sz,sz,-sz,sz,color);
                }
            }
            buffers.draw();
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->{frame=List.of();if(allocator!=null)allocator.close();});
    }
    private static void quad(VertexConsumer v,Matrix4f m,Vector3f right,Vector3f up,Dot d,float ax,float ay,float bx,float by,float cx,float cy,float dx,float dy,int color){
        vertex(v,m,right,up,d,ax,ay,color);vertex(v,m,right,up,d,bx,by,color);vertex(v,m,right,up,d,cx,cy,color);vertex(v,m,right,up,d,dx,dy,color);
    }
    private static void vertex(VertexConsumer v,Matrix4f m,Vector3f right,Vector3f up,Dot d,float x,float y,int color){
        v.vertex(m,d.x+right.x*x+up.x*y,d.y+right.y*x+up.y*y,d.z+right.z*x+up.z*y).color(color);
    }
}
