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

@Mixin(MinecraftClient.class)
abstract class BodyGlowMixin {
    @Inject(method="hasOutline",at=@At("HEAD"),cancellable=true)
    private void ice$glow(Entity entity,CallbackInfoReturnable<Boolean> cir){
        if(GlowRules.active(entity))cir.setReturnValue(true);
    }
}
