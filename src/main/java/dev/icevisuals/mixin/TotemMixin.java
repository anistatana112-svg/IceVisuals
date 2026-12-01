package dev.icevisuals.mixin;
import dev.icevisuals.BurstEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ClientPlayNetworkHandler.class)
public class TotemMixin {
 @Inject(method="onEntityStatus",at=@At("TAIL"),require=0)
 private void ice$totem(EntityStatusS2CPacket p,CallbackInfo ci){var m=MinecraftClient.getInstance();if(m.world!=null&&m.player!=null&&p.getStatus()==35&&p.getEntity(m.world)==m.player)BurstEffects.totem();}
}
