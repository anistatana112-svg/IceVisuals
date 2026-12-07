package dev.icevisuals.mixin;

import dev.icevisuals.IceVisualsClient;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class OffhandMixin {
    @Inject(method="renderFirstPersonItem",at=@At("HEAD"),require=0)
    private void ice$start(AbstractClientPlayerEntity p,float tick,float pitch,Hand hand,float swing,ItemStack stack,float equip,MatrixStack matrices,OrderedRenderCommandQueue queue,int light,CallbackInfo ci){
        matrices.push();
        var settings=IceVisualsClient.settings;
        if(settings==null||!IceVisualsClient.modulesEnabled())return;
        float side=(hand==Hand.MAIN_HAND)==(p.getMainArm()==Arm.RIGHT)?1f:-1f;
        if(settings.handAnimations&&!p.isUsingItem()){
            float wave=(float)Math.sin((p.age+tick)*.09f)*.35f;
            switch(settings.handStyle){
                case 0->matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side*wave*22));
                case 1->{matrices.translate(0,-wave*.12f,wave*.12f);matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(wave*30));}
                case 2->matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side*wave*35));
            }
        }
        if(!settings.smallOffhand||stack.isOf(Items.TOTEM_OF_UNDYING)||stack.isOf(Items.FILLED_MAP))return;
        boolean sword=stack.isIn(ItemTags.SWORDS);
        float scale=hand==Hand.OFF_HAND?settings.offhandScale:sword?settings.swordScale:settings.mainHandScale;
        float size=Math.max(.40f,Math.min(1f,scale));
        matrices.translate(side*(1-size)*.55f,-(1-size)*.55f,0);
        matrices.scale(size,size,size);
        if(sword&&settings.swordSideAngle>0){
            // Camera-space roll around the resting hand, not around the screen centre.
            // Mirrored for the physical left hand; vanilla equip/swing transforms still execute.
            float amount=Math.min(50,settings.swordSideAngle)/50f;
            matrices.translate(side*(.56f+.11f*amount),-.52f-.13f*amount,0);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side*settings.swordSideAngle));
            matrices.translate(-side*.56f,.52f,0);
        }
    }
    @Inject(method="renderFirstPersonItem",at=@At("RETURN"),require=0)
    private void ice$end(AbstractClientPlayerEntity p,float tick,float pitch,Hand hand,float swing,ItemStack stack,float equip,MatrixStack matrices,OrderedRenderCommandQueue queue,int light,CallbackInfo ci){matrices.pop();}
}
