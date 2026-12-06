package dev.icevisuals.mixin;

import dev.icevisuals.MusicHud;
import dev.icevisuals.NearHud;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class MusicChatMixin {
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void icevisuals$mediaClick(Click click,boolean doubled,CallbackInfoReturnable<Boolean> cir){
        if(click.button()==0&&(MusicHud.clickHud(click.x(),click.y())||NearHud.clickHud(click.x(),click.y())))cir.setReturnValue(true);
    }
}
