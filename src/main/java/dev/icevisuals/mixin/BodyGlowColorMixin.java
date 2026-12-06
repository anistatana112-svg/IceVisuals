package dev.icevisuals.mixin;

import dev.icevisuals.IceVisualsClient;
import dev.icevisuals.GlowRules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class BodyGlowColorMixin {
    @Inject(method="getTeamColorValue",at=@At("HEAD"),cancellable=true)
    private void ice$color(CallbackInfoReturnable<Integer> cir){
        if(GlowRules.active((Entity)(Object)this))cir.setReturnValue(IceVisualsClient.settings.glowColor&0xFFFFFF);
    }
}
