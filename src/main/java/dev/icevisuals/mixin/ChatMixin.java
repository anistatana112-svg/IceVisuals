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
 @Inject(method="render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V",at=@At("HEAD"),require=0)
 private void ice$start(DrawContext c,net.minecraft.client.font.TextRenderer tr,int tick,int mx,int my,boolean interactable,boolean flag,CallbackInfo ci){var m=MinecraftClient.getInstance();int x=4,y=m.getWindow().getScaledHeight()-105;c.getMatrices().pushMatrix();c.getMatrices().translate(HudLayout.x("Chat",x),HudLayout.y("Chat",y));float scale=HudLayout.scale("Chat");c.getMatrices().scale(scale,scale);c.getMatrices().translate(-x,-y);}
 @Inject(method="render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V",at=@At("RETURN"),require=0)
 private void ice$end(DrawContext c,net.minecraft.client.font.TextRenderer tr,int tick,int mx,int my,boolean interactable,boolean flag,CallbackInfo ci){c.getMatrices().popMatrix();}
}
