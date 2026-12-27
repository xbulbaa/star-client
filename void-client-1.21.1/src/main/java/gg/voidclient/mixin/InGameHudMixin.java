package gg.voidclient.mixin;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * - Hides the vanilla crosshair whenever Void Client's custom Celownik+ is active.
 * - Replaces the vanilla server sidebar scoreboard with Void Client's editable/draggable
 *   Scoreboard renderer (hide red numbers 1..10, Void Glass style, drag & scale).
 */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void voidClient$hideVanillaCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (VoidClientMod.CONFIG.showCrosshair) {
            ci.cancel();
        }
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("HEAD"), cancellable = true)
    private void voidClient$replaceScoreboardSidebar(DrawContext context, ScoreboardObjective objective, CallbackInfo ci) {
        ci.cancel();
    }
}
