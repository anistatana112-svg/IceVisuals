package dev.icevisuals.mixin;
import dev.icevisuals.IceVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameMenuScreen.class)
public abstract class PauseMixin {
 private boolean ice$confirmed;
 @Inject(method="disconnect",at=@At("HEAD"),cancellable=true,require=0)
 private void ice$confirm(CallbackInfo ci){
 var mc=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
 if(s==null||!s.pvpSave||ice$confirmed||mc.isInSingleplayer())return;
 ci.cancel();var parent=(GameMenuScreen)(Object)this;
 mc.setScreen(new ConfirmScreen(ok->{mc.setScreen(parent);if(ok){ice$confirmed=true;try{((PauseInvoker)this).ice$disconnect();}finally{ice$confirmed=false;}}},Text.literal("PvP-сейв"),Text.literal("Выйти с сервера?"),Text.literal("Выйти"),Text.literal("Остаться")));
 }
}
