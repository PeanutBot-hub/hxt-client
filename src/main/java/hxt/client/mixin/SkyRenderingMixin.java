package hxt.client.mixin;

import hxt.client.HxtConfig;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void hxt$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
        HxtConfig c = HxtConfig.get();
        if (c.sky != HxtConfig.Sky.VANILLA) {
            int color = c.sky.color;
            if (c.sky == HxtConfig.Sky.RAINBOW) {
                float hue = (Util.getMeasuringTimeMs() % 20000L) / 20000f;
                color = 0xFF000000 | MathHelper.hsvToRgb(hue, 0.65f, 0.95f);
            }
            state.skyColor = color;
        }
        if (c.extraStars) state.starBrightness = Math.max(state.starBrightness, 0.6f);
    }
}
