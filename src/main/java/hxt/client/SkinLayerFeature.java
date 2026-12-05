package hxt.client;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class SkinLayerFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    public record Skin(Identifier texture, SkinMeshCache.Mesh mesh, boolean hat, boolean jacket,
                       boolean leftSleeve, boolean rightSleeve, boolean leftPants, boolean rightPants) { }

    public static final RenderStateDataKey<Skin> SKIN = RenderStateDataKey.create(() -> "hxtclient:skin");

    public SkinLayerFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        Skin skin = ((FabricRenderState) state).getData(SKIN);
        if (skin == null || state.invisible) return;

        PlayerEntityModel model = getContextModel();
        float[][] p = skin.mesh().parts();
        if (skin.hat()) draw(matrices, queue, light, skin.texture(), model.head, p[0]);
        if (skin.jacket()) draw(matrices, queue, light, skin.texture(), model.body, p[1]);
        if (skin.rightSleeve()) draw(matrices, queue, light, skin.texture(), model.rightArm, p[2]);
        if (skin.leftSleeve()) draw(matrices, queue, light, skin.texture(), model.leftArm, p[3]);
        if (skin.rightPants()) draw(matrices, queue, light, skin.texture(), model.rightLeg, p[4]);
        if (skin.leftPants()) draw(matrices, queue, light, skin.texture(), model.leftLeg, p[5]);
    }

    private static void draw(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                             Identifier texture, ModelPart part, float[] data) {
        if (data.length == 0 || !part.visible) return;
        matrices.push();
        part.applyTransform(matrices);
        queue.submitCustom(matrices, RenderLayers.entityCutoutNoCull(texture), (entry, buffer) -> {
            for (int q = 0; q < data.length; q += SkinMeshCache.QUAD) {
                for (int k = 0; k < 4; k++) {
                    int i = q + k * 5;
                    buffer.vertex(entry, data[i], data[i + 1], data[i + 2])
                            .color(255, 255, 255, 255)
                            .texture(data[i + 3], data[i + 4])
                            .overlay(OverlayTexture.DEFAULT_UV)
                            .light(light)
                            .normal(entry, data[q + 20], data[q + 21], data[q + 22]);
                }
            }
        });
        matrices.pop();
    }
}
