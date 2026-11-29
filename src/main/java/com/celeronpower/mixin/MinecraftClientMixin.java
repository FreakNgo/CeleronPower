package com.celeronpower.mixin;

import com.celeronpower.CeleronPower;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    /** Frame-time profiling. Purely observational. */
    @Inject(method = "render(Z)V", at = @At("HEAD"), require = 0)
    private void celeron$frame(boolean tick, CallbackInfo ci) {
        CeleronPower.onFrame();
    }

    /** User FPS limiter + background throttle. Never raises the vanilla limit, only lowers it. */
    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true, require = 0)
    private void celeron$limit(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(CeleronPower.adjustFramerateLimit(cir.getReturnValueI(), (MinecraftClient) (Object) this));
    }
}
