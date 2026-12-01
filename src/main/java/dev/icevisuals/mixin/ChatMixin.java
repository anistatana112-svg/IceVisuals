package dev.icevisuals.mixin;
import dev.icevisuals.HudLayout;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ChatHud.class)
public class ChatMixin {
 @Inject(method="render",at=@At("HEAD"),require=0)
 private void ice$start(DrawContext c,CallbackInfo ci){var m=MinecraftClient.getInstance();int x=4,y=m.getWindow().getScaledHeight()-105;c.getMatrices().pushMatrix();c.getMatrices().translate(HudLayout.x("Chat",x)-x,HudLayout.y("Chat",y)-y);}
 @Inject(method="render",at=@At("RETURN"),require=0)
 private void ice$end(DrawContext c,CallbackInfo ci){c.getMatrices().popMatrix();}
}
