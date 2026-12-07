package dev.icevisuals.mixin;

import dev.icevisuals.GameRecorder;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class RecorderMixin {
    @Inject(method="render",at=@At("TAIL"),require=1)
    private void ice$recordFrame(RenderTickCounter counter,boolean tick,CallbackInfo ci){GameRecorder.capture();}
}
