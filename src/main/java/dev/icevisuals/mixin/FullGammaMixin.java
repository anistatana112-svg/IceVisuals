package dev.icevisuals.mixin;
import dev.icevisuals.IceVisualsClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(SimpleOption.class)
abstract class FullGammaMixin {
 @Inject(method="getValue",at=@At("HEAD"),cancellable=true)
 private void ice$gamma(CallbackInfoReturnable<Object> cir){
  var s=IceVisualsClient.settings;
  if(s==null||!s.fullGamma)return;
  var m=MinecraftClient.getInstance();
  if(m!=null&&m.options!=null&&(Object)this==m.options.getGamma())cir.setReturnValue(16.0D);
 }
}
