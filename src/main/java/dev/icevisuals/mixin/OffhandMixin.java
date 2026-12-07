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
 private void ice$start(net.minecraft.client.network.AbstractClientPlayerEntity p,float tick,float pitch,Hand hand,float swing,net.minecraft.item.ItemStack stack,float equip,MatrixStack matrices,net.minecraft.client.render.command.OrderedRenderCommandQueue queue,int light,CallbackInfo ci){matrices.push();var settings=IceVisualsClient.settings;if(settings!=null&&settings.handAnimations&&!p.isUsingItem()){float wave=(float)Math.sin((p.age+tick)*.09f)*.35f;float sign=(hand==Hand.MAIN_HAND)==(p.getMainArm()==net.minecraft.util.Arm.RIGHT)?1f:-1f;switch(settings.handStyle){case 0->matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(sign*wave*22));case 1->{matrices.translate(0,-wave*.12f,wave*.12f);matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(wave*30));}case 2->matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(sign*wave*35));}}if(settings!=null&&IceVisualsClient.modulesEnabled()&&settings.smallOffhand&&!stack.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)&&!stack.isOf(net.minecraft.item.Items.FILLED_MAP)){float scale=hand==Hand.OFF_HAND?settings.offhandScale:stack.isIn(net.minecraft.registry.tag.ItemTags.SWORDS)?settings.swordScale:settings.mainHandScale;float z=Math.max(.40f,Math.min(1f,scale));float side=(hand==Hand.MAIN_HAND)==(p.getMainArm()==net.minecraft.util.Arm.RIGHT)?1f:-1f;matrices.translate(side*(1-z)*.55f,-(1-z)*.55f,0);matrices.scale(z,z,z);}}
 @Inject(method="renderFirstPersonItem",at=@At("RETURN"),require=0)
 private void ice$end(net.minecraft.client.network.AbstractClientPlayerEntity p,float tick,float pitch,Hand hand,float swing,net.minecraft.item.ItemStack stack,float equip,MatrixStack matrices,net.minecraft.client.render.command.OrderedRenderCommandQueue queue,int light,CallbackInfo ci){matrices.pop();}
}
