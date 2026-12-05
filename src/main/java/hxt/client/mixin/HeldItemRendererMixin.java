package hxt.client.mixin;

import hxt.client.HxtConfig;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First-person sword looks. Only changes what you see, never timing, reach or packets. */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(
            method = "renderFirstPersonItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"))
    private void hxt$swordLook(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                               float swing, ItemStack stack, float equip, MatrixStack matrices,
                               OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (!stack.isIn(ItemTags.SWORDS)) return;

        HxtConfig c = HxtConfig.get();
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == Arm.RIGHT ? 1 : -1;

        matrices.translate(c.itemX * side, c.itemY, -c.itemZ);

        // 0 when idle, 1 in the middle of a swing
        float wave = MathHelper.sin(MathHelper.sqrt(swing) * (float) Math.PI);
        switch (c.animation) {
            case SPIN -> {
                if (swing > 0) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-360f * swing * side));
            }
            case STAB -> {
                matrices.translate(0, 0, -0.5f * wave);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-30f * wave));
            }
            case SLAM -> {
                matrices.translate(0, 0.2f * wave, 0);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-70f * wave));
            }
            case SWIPE -> {
                matrices.translate(-0.35f * wave * side, 0, 0);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(60f * wave * side));
            }
            case OLD_SCHOOL -> {
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-25f * wave * side));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-20f * wave * side));
            }
            case VANILLA -> { }
        }

        matrices.scale(c.itemScale, c.itemScale, c.itemScale);
    }
}
