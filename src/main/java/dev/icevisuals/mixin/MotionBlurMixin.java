package dev.icevisuals.mixin;

import dev.icevisuals.MotionBlur;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class MotionBlurMixin {
    @Inject(method="render",at=@At("HEAD"),require=1)
    private void ice$beforeFrame(RenderTickCounter counter,boolean tick,CallbackInfo ci){
        dev.icevisuals.FrameBudget.sample();
        MotionBlur.beforeFrame();
    }
    @Inject(method="renderWorld",at=@At("TAIL"),require=1)
    private void ice$motionBlur(RenderTickCounter counter,CallbackInfo ci){
        MotionBlur.render();
    }
    @Inject(method="close",at=@At("HEAD"),require=1)
    private void ice$closeBlur(CallbackInfo ci){
        MotionBlur.close();
    }
}
