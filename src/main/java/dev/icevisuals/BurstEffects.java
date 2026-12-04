package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
public final class BurstEffects {
 private static LivingEntity target;private static long seen,kill,totem;
 public static void totem(){if(!IceVisualsClient.modulesEnabled())return;totem=System.currentTimeMillis();}
 static void tick(MinecraftClient m,IceSettings s){long now=System.currentTimeMillis();if(!IceVisualsClient.modulesEnabled()||m.player==null){target=null;kill=totem=0;return;}if(target!=null){if(now-seen>2000)target=null;else if(target.getHealth()<=0){kill=now;target=null;}}if(m.crosshairTarget instanceof EntityHitResult hit&&hit.getEntity() instanceof LivingEntity e&&e.getHealth()>0){target=e;seen=now;}}
 static void render(DrawContext c,MinecraftClient m,IceSettings s){long now=System.currentTimeMillis();if(s.killEffect)burst(c,m,now-kill,0,0xFF9CE8FF);if(s.totemEffect)burst(c,m,now-totem,Math.floorMod(s.totemStyle,5),0xFFFFD060);}
 private static void burst(DrawContext c,MinecraftClient m,long age,int style,int color){if(age<0||age>1000)return;int x=m.getWindow().getScaledWidth()/2,y=m.getWindow().getScaledHeight()/2;double t=age/1000.0;int alpha=(int)(255*(1-t));for(int i=0;i<32;i++){double a=i*Math.PI/16+t*style*2,r=12+t*100;int px=x+(int)(Math.cos(a)*r),py=y+(int)(Math.sin(a)*r*(style==2?.4:1));int size=style==3?5:2;int rgb=style==4?0x66FF99:color&0xFFFFFF;c.fill(px,py,px+size,py+size,(alpha<<24)|rgb);}}
}
