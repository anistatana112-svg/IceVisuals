package dev.icevisuals.mixin;
import dev.icevisuals.IceVisualsClient;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HeldItemRenderer.class)
public class OffhandMixin {
 @Inject(method="renderFirstPersonItem",at=@At("HEAD"),require=0)
 private void ice$start(net.minecraft.client.network.AbstractClientPlayerEntity p,float tick,float pitch,Hand hand,float swing,net.minecraft.item.ItemStack stack,float equip,MatrixStack matrices,net.minecraft.client.render.command.OrderedRenderCommandQueue queue,int light,CallbackInfo ci){matrices.push();if(hand==Hand.OFF_HAND&&IceVisualsClient.settings!=null&&IceVisualsClient.settings.smallOffhand){float z=Math.max(.2f,Math.min(1f,IceVisualsClient.settings.offhandScale));matrices.scale(z,z,z);}}
 @Inject(method="renderFirstPersonItem",at=@At("RETURN"),require=0)
 private void ice$end(net.minecraft.client.network.AbstractClientPlayerEntity p,float tick,float pitch,Hand hand,float swing,net.minecraft.item.ItemStack stack,float equip,MatrixStack matrices,net.minecraft.client.render.command.OrderedRenderCommandQueue queue,int light,CallbackInfo ci){matrices.pop();}
}
