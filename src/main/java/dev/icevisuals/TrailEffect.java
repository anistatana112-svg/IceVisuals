package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
final class TrailEffect {
 private static double x,y,z;private static Object world;
 static void tick(MinecraftClient m,IceSettings s){if(m.player==null||m.world==null||!s.trails){world=null;return;}double nx=m.player.getX(),ny=m.player.getY(),nz=m.player.getZ();if(world!=m.world){world=m.world;x=nx;y=ny;z=nz;return;}double dx=nx-x,dy=ny-y,dz=nz-z;double distance=dx*dx+dy*dy+dz*dz;if(distance>.0001&&distance<4){int count=Math.max(1,Math.min(4,s.trailDensity));for(int i=0;i<count;i++){double f=(i+.5)/count;m.particleManager.addParticle(ParticleTypes.SNOWFLAKE,x+dx*f,y+dy*f+.15,z+dz*f,0,.015,0);}}x=nx;y=ny;z=nz;}
}
