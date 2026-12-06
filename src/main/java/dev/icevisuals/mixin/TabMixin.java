package dev.icevisuals.mixin;
import dev.icevisuals.IceVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(PlayerListHud.class)
public class TabMixin {
 @Inject(method="getPlayerName",at=@At("RETURN"),cancellable=true,require=0)
 private void ice$name(PlayerListEntry e,CallbackInfoReturnable<Text> cir){var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;if(s!=null&&s.fakeName&&m.player!=null&&e.getProfile().id().equals(m.player.getUuid()))cir.setReturnValue(Text.literal(s.nickname));if(s!=null&&m.player!=null&&e.getProfile().id().equals(m.player.getUuid())&&dev.icevisuals.PlusAccess.active()) {cir.setReturnValue(Text.literal(dev.icevisuals.PlusAccess.badge()+" ").formatted(net.minecraft.util.Formatting.GOLD).append(cir.getReturnValue()));return;}if(s!=null&&s.communityEnabled){var remote=dev.icevisuals.CommunityClient.cosmetic(e.getProfile().id());if(remote!=null){String mark=remote.badge()>=0?new String[]{"❄","✦","◆"}[remote.badge()]:"◇";cir.setReturnValue(Text.literal(mark+" ").formatted(remote.badge()>=0?net.minecraft.util.Formatting.GOLD:remote.guest()?net.minecraft.util.Formatting.GRAY:net.minecraft.util.Formatting.AQUA).append(cir.getReturnValue()));}}}
}
