package dev.icevisuals.mixin;
import dev.icevisuals.SkinSync;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(PlayerListEntry.class)
public abstract class LauncherSkinMixin {
 @Inject(method="getSkinTextures",at=@At("RETURN"),cancellable=true,require=1)
 private void icevisuals$launcherSkin(CallbackInfoReturnable<SkinTextures> cir){
  PlayerListEntry entry=(PlayerListEntry)(Object)this;
  cir.setReturnValue(SkinSync.override(entry.getProfile().id(),cir.getReturnValue()));
 }
}
