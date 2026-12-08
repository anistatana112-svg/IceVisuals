package dev.icevisuals;

import java.util.Locale;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Client-side estimate for a vertical drop, including accumulated fall distance. */
final class FallPreview {
    private static String height="", result="";
    private static int color;
    static final int WIDTH=194, HEIGHT=36;
    private static final EquipmentSlot[] ARMOR={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    static void tick(MinecraftClient m,IceSettings s) {
        height=""; result="";
        var p=m.player; var world=m.world;
        if(!s.fallPreview || !IceVisualsClient.modulesEnabled() || p==null || world==null || p.isSpectator() || p.isGliding() || p.getAbilities().flying || p.hasStatusEffect(StatusEffects.LEVITATION)) return;
        boolean ahead=p.isOnGround();
        double x=p.getX(), y=p.getY(), z=p.getZ();
        if(ahead) {
            Vec3d look=p.getRotationVec(1f);
            double len=Math.hypot(look.x,look.z);
            if(len>.001){x+=look.x/len*1.35;z+=look.z/len*1.35;}
        }
        if(!world.getChunkManager().isChunkLoaded((int)Math.floor(x/16),(int)Math.floor(z/16)))return;
        Vec3d start=new Vec3d(x,y+.02,z);
        var hit=world.raycast(new RaycastContext(start,new Vec3d(x,world.getBottomY()-1,z),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.ANY,p));
        if(hit.getType()==HitResult.Type.MISS){
            height="Падение: до пустоты";result="Опасно: нет опоры";color=0xFFFF6578;return;
        }
        double remaining=Math.max(0,y-hit.getPos().y);
        double total=remaining+(ahead?0:Math.max(0,p.fallDistance));
        if(total<.8)return;
        height=String.format(Locale.ROOT,"%s: %.1f бл.",ahead?"Впереди":"Под вами",remaining);
        BlockPos pos=hit.getBlockPos();
        var block=world.getBlockState(pos);
        var fluid=world.getFluidState(pos);
        if(fluid.isIn(FluidTags.LAVA)){result="Опасно: лава";color=0xFFFF6578;return;}
        double multiplier=1;
        if(block.isOf(Blocks.HAY_BLOCK)||block.isOf(Blocks.HONEY_BLOCK))multiplier=.2;
        else if(block.getBlock() instanceof net.minecraft.block.BedBlock)multiplier=.5;
        else if(block.isOf(Blocks.SLIME_BLOCK)&&!p.isSneaking())multiplier=0;
        if(fluid.isIn(FluidTags.WATER)||block.isOf(Blocks.COBWEB)||block.isOf(Blocks.POWDER_SNOW)||p.hasStatusEffect(StatusEffects.SLOW_FALLING)||p.getAbilities().invulnerable)multiplier=0;
        double damage=Math.max(0,Math.ceil((total-p.getAttributeValue(EntityAttributes.SAFE_FALL_DISTANCE))*p.getAttributeValue(EntityAttributes.FALL_DAMAGE_MULTIPLIER)*multiplier));
        var jump=p.getStatusEffect(StatusEffects.JUMP_BOOST);
        if(jump!=null)damage=Math.max(0,Math.ceil((total-p.getAttributeValue(EntityAttributes.SAFE_FALL_DISTANCE)-jump.getAmplifier()-1)*p.getAttributeValue(EntityAttributes.FALL_DAMAGE_MULTIPLIER)*multiplier));
        var resistance=p.getStatusEffect(StatusEffects.RESISTANCE);
        if(resistance!=null)damage*=Math.max(0,1-.2*(resistance.getAmplifier()+1));
        int protection=0;
        for(var slot:ARMOR)for(var enchant:p.getEquippedStack(slot).getEnchantments().getEnchantmentEntries()){
            if(enchant.getKey().matchesKey(Enchantments.PROTECTION))protection+=enchant.getIntValue();
            if(enchant.getKey().matchesKey(Enchantments.FEATHER_FALLING))protection+=3*enchant.getIntValue();
        }
        damage*=1-Math.min(20,protection)*.04;
        double hpLoss=Math.max(0,damage-p.getAbsorptionAmount());
        boolean lethal=hpLoss>=p.getHealth();
        color=lethal?0xFFFF6578:damage>0?0xFFFFCF82:0xFF83E5AD;
        result=lethal?"Смертельно":String.format(Locale.ROOT,"~−%.1f HP  •  %.1f HP",hpLoss,Math.max(0,p.getHealth()-hpLoss));
        if(damage<=0)result="Без урона от падения";
    }
    static void render(DrawContext c,MinecraftClient m,IceSettings s){
        if(!s.fallPreview || height.isEmpty())return;
        int x=HudLayout.x("FallSense",(m.getWindow().getScaledWidth()-WIDTH)/2),y=HudLayout.y("FallSense",m.getWindow().getScaledHeight()/2+28);
        HudLayout.begin(c,"FallSense",x,y);try{
        IceUi.hud(c,x,y,WIDTH,HEIGHT);
        c.drawText(m.textRenderer,height,x+8,y+6,IceUi.TEXT,false);
        c.drawText(m.textRenderer,result,x+8,y+20,color,false);
        }finally{HudLayout.end(c);}
    }
}
