package dev.icevisuals.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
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

@Mixin(HeldItemRenderer.class)
public class OffhandMixin {
    @WrapMethod(method="renderFirstPersonItem")
    private void ice$pose(AbstractClientPlayerEntity p,float tick,float pitch,Hand hand,float swing,ItemStack stack,float equip,MatrixStack matrices,OrderedRenderCommandQueue queue,int light,Operation<Void> original){
        var settings=IceVisualsClient.settings;
        boolean enabled=settings!=null&&IceVisualsClient.modulesEnabled();
        boolean animate=enabled&&settings.handAnimations&&!p.isUsingItem();
        boolean resize=enabled&&settings.smallOffhand&&!stack.isOf(Items.TOTEM_OF_UNDYING)&&!stack.isOf(Items.FILLED_MAP);
        if(!animate&&!resize){original.call(p,tick,pitch,hand,swing,stack,equip,matrices,queue,light);return;}
        matrices.push();
        try{
            float side=(hand==Hand.MAIN_HAND)==(p.getMainArm()==Arm.RIGHT)?1f:-1f;
            if(animate){
                float wave=(float)Math.sin((p.age+tick)*.09f)*.35f;
                switch(settings.handStyle){
                    case 0->matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side*wave*22));
                    case 1->{matrices.translate(0,-wave*.12f,wave*.12f);matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(wave*30));}
                    case 2->matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side*wave*35));
                }
            }
            if(resize){
                boolean sword=stack.isIn(ItemTags.SWORDS);
                float value=sword?settings.swordScale:hand==Hand.OFF_HAND?settings.offhandScale:settings.mainHandScale;
                float size=Float.isFinite(value)?Math.clamp(value,.40f,1f):1f;
                matrices.translate(side*(1-size)*.55f,-(1-size)*.55f,0);
                matrices.scale(size,size,size);
                if(sword){
                    // Rotate around the resting grip; mirror yaw/roll for the physical left arm.
                    matrices.translate(side*.56f,-.52f,-.72f);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side*Math.clamp(settings.swordYaw,-180,180)));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(Math.clamp(settings.swordPitch,-180,180)));
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side*Math.clamp(settings.swordSideAngle,-180,180)));
                    matrices.translate(-side*.56f,.52f,.72f);
                }
            }
            original.call(p,tick,pitch,hand,swing,stack,equip,matrices,queue,light);
        }finally{matrices.pop();}
    }
}
