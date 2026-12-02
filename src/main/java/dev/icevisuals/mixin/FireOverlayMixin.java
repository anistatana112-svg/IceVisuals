package dev.icevisuals.mixin;
import dev.icevisuals.IceVisualsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="net.minecraft.client.gui.hud.InGameOverlayRenderer")
public class FireOverlayMixin {
 @Inject(method="renderFireOverlay",at=@At("HEAD"),cancellable=true,require=0)
 private static void ice$hide(CallbackInfo ci){if(IceVisualsClient.settings!=null&&IceVisualsClient.settings.noFire)ci.cancel();}
}
