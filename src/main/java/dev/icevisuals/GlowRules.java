package dev.icevisuals;
import dev.icevisuals.IceVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
public final class GlowRules {
    public static boolean active(Entity e){
        var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
        int range=s==null?0:Math.min(s.glowRange,FrameBudget.level()==0?128:FrameBudget.cosmeticDistance());
        return s!=null&&IceVisualsClient.modulesEnabled()&&s.bodyGlow&&m.player!=null&&e.getEntityWorld()==m.world&&e instanceof PlayerEntity&&!e.isInvisible()&&!e.isSpectator()&&e.isAlive()&&(e!=m.player||s.glowSelf)&&e.squaredDistanceTo(m.player)<=range*range;
    }
}
