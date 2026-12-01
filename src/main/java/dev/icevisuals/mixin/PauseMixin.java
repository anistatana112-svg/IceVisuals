package dev.icevisuals.mixin;
import dev.icevisuals.IceVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.AbstractInput;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ButtonWidget.class)
public abstract class PauseMixin {
 private boolean ice$confirmed;
 @Inject(method="onPress",at=@At("HEAD"),cancellable=true,require=0)
 private void ice$confirm(AbstractInput input,CallbackInfo ci){
 var mc=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
 if(s==null||!s.pvpSave||ice$confirmed||mc.isInSingleplayer()||!(mc.currentScreen instanceof GameMenuScreen parent))return;
 var button=(ButtonWidget)(Object)this;
 if(!(button.getMessage().getContent() instanceof TranslatableTextContent t)||!t.getKey().equals("menu.disconnect"))return;
 ci.cancel();
 mc.setScreen(new ConfirmScreen(ok->{mc.setScreen(parent);if(ok){ice$confirmed=true;try{button.onPress(input);}finally{ice$confirmed=false;}}},Text.literal("PvP-сейв"),Text.literal("Выйти с сервера?"),Text.literal("Выйти"),Text.literal("Остаться")));
 }
}
