package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
final class UtilityModules {
 static void render(DrawContext c,MinecraftClient m,IceSettings s){int w=m.getWindow().getScaledWidth(),h=m.getWindow().getScaledHeight(),x=w/2,y=h/2;
 if(s.crosshairEditor){int a=s.crosshairSize,g=s.crosshairGap,k=s.crosshairColor;c.fill(x-g-a,y,x-g,y+1,k);c.fill(x+g+1,y,x+g+a+1,y+1,k);c.fill(x,y-g-a,x+1,y-g,k);c.fill(x,y+g+1,x+1,y+g+a+1,k);}
 if(s.memoryManager){Runtime r=Runtime.getRuntime();long used=(r.totalMemory()-r.freeMemory())/1048576,max=r.maxMemory()/1048576;c.drawText(m.textRenderer,"RAM "+used+" / "+max+" MB",HudLayout.x("Memory",8),HudLayout.y("Memory",90),0xFF9CE8FF,true);}
 if(s.maceHelper&&m.player.getMainHandStack().isOf(Items.MACE))c.drawText(m.textRenderer,String.format(java.util.Locale.ROOT,"Скорость падения: %.2f",Math.max(0,-m.player.getVelocity().y)),x+12,y+25,0xFF9CE8FF,true);
 if(s.damagerHelper&&m.crosshairTarget instanceof EntityHitResult hit&&hit.getEntity() instanceof LivingEntity e)c.drawText(m.textRenderer,String.format(java.util.Locale.ROOT,"HP: %.1f / %.1f",e.getHealth(),e.getMaxHealth()),x+12,y+36,0xFFFFD060,true);
 }
}
