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
 @Inject(method="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",at=@At("HEAD"),require=0)
 private void ice$start(DrawContext c,net.minecraft.scoreboard.ScoreboardObjective objective,CallbackInfo ci){var m=MinecraftClient.getInstance();int x=m.getWindow().getScaledWidth()-104,y=m.getWindow().getScaledHeight()/2-40;c.getMatrices().pushMatrix();c.getMatrices().translate(HudLayout.x("Scoreboard",x)-x,HudLayout.y("Scoreboard",y)-y);}
 @Inject(method="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",at=@At("RETURN"),require=0)
 private void ice$end(DrawContext c,net.minecraft.scoreboard.ScoreboardObjective objective,CallbackInfo ci){c.getMatrices().popMatrix();}
}
