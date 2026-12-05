package hxt.client.mixin;

import hxt.client.HxtConfig;
import hxt.client.SkinLayerFeature;
import hxt.client.SkinMeshCache;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.PlayerLikeEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Decides, per player per frame, whether to swap the flat outer skin layer for the 3D one. */
@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
            at = @At("TAIL"))
    private void hxt$skin(PlayerLikeEntity entity, PlayerEntityRenderState state, float tickProgress, CallbackInfo ci) {
        FabricRenderState data = (FabricRenderState) state;
        data.setData(SkinLayerFeature.SKIN, null); // states get reused

        HxtConfig c = HxtConfig.get();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || state.invisible || state.spectator) return;

        boolean self = entity == client.player;
        if (self ? !c.skinSelf : !c.skinOthers) return;
        if (!self) {
            double max = c.skinDistance;
            if (state.squaredDistanceToCamera > max * max) return;
            if (!SkinMeshCache.takeSlot(entity.getId(), c.skinMaxPlayers)) return;
        }

        @SuppressWarnings("unchecked")
        PlayerEntityRenderer<?> renderer = (PlayerEntityRenderer<?>) (Object) this;
        Identifier texture = renderer.getTexture(state);
        boolean slim = ((PlayerEntityModelAccessor) renderer.getModel()).hxt$thinArms();
        SkinMeshCache.Mesh mesh = SkinMeshCache.get(texture, slim);
        if (mesh == null) return; // not ready: keep the normal flat layer

        data.setData(SkinLayerFeature.SKIN, new SkinLayerFeature.Skin(texture, mesh,
                state.hatVisible, state.jacketVisible, state.leftSleeveVisible, state.rightSleeveVisible,
                state.leftPantsLegVisible, state.rightPantsLegVisible));
        state.hatVisible = false;
        state.jacketVisible = false;
        state.leftSleeveVisible = false;
        state.rightSleeveVisible = false;
        state.leftPantsLegVisible = false;
        state.rightPantsLegVisible = false;
    }
}
