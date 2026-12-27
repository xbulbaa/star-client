package gg.voidclient.mixin;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lowers the first-person fire overlay when Niski ogień (Low Fire) is enabled,
 * keeping PvP visibility crystal clear.
 */
@Mixin(InGameOverlayRenderer.class)
public abstract class InGameOverlayRendererMixin {
    private static final ThreadLocal<Boolean> VOID_PUSHED_FIRE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void voidClient$lowFireHead(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (VoidClientMod.CONFIG.showLowFire) {
            matrices.push();
            matrices.translate(0.0f, -0.30f, 0.0f);
            VOID_PUSHED_FIRE.set(Boolean.TRUE);
        } else {
            VOID_PUSHED_FIRE.set(Boolean.FALSE);
        }
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void voidClient$lowFireReturn(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (Boolean.TRUE.equals(VOID_PUSHED_FIRE.get())) {
            matrices.pop();
            VOID_PUSHED_FIRE.set(Boolean.FALSE);
        }
    }
}
