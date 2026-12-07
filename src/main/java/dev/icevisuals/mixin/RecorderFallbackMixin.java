package dev.icevisuals.mixin;

import dev.icevisuals.GameRecorder;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
abstract class RecorderFallbackMixin {
    @Inject(method="render",at=@At("TAIL"),require=0)
    private void ice$backupRecordingHook(boolean tick,CallbackInfo ci){GameRecorder.captureFallback();}
}
