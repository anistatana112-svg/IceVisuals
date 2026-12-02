package dev.icevisuals.mixin;
import dev.icevisuals.HudLayout;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
public class ScoreMixin {
 @org.spongepowered.asm.mixin.injection.ModifyArg(method="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)V"),index=1,require=0)
 private net.minecraft.text.Text ice$nickname(net.minecraft.text.Text text){var m=MinecraftClient.getInstance();var s=dev.icevisuals.IceVisualsClient.settings;if(s==null||!s.fakeName||m.player==null||s.nickname==null||s.nickname.isBlank())return text;String real=m.getSession().getUsername();String original=text.getString();if(!original.contains(real))return text;return net.minecraft.text.Text.literal(original.replace(real,s.nickname)).setStyle(text.getStyle());}

 @Inject(method="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",at=@At("HEAD"),require=0)
 private void ice$start(DrawContext c,net.minecraft.scoreboard.ScoreboardObjective objective,CallbackInfo ci){var m=MinecraftClient.getInstance();int x=m.getWindow().getScaledWidth()-104,y=m.getWindow().getScaledHeight()/2-40;c.getMatrices().pushMatrix();c.getMatrices().translate(HudLayout.x("Scoreboard",x),HudLayout.y("Scoreboard",y));float scale=HudLayout.scale("Scoreboard");c.getMatrices().scale(scale,scale);c.getMatrices().translate(-x,-y);}
 @Inject(method="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",at=@At("RETURN"),require=0)
 private void ice$end(DrawContext c,net.minecraft.scoreboard.ScoreboardObjective objective,CallbackInfo ci){c.getMatrices().popMatrix();}
}
