package gg.voidclient.mixin;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidAmetystScreen;
import gg.voidclient.screen.VoidPauseScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a sleek bottom-right "Ametyst GUI" button to the vanilla ESC pause screen
 * so players can freely toggle BOTH ways between Klasyczne GUI <-> Ametyst GUI.
 */
@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {
    protected GameMenuScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "initWidgets", at = @At("TAIL"))
    private void voidClient$addReturnButton(CallbackInfo ci) {
        if ((Object) this instanceof VoidPauseScreen) return;
        int w = 96;
        int h = 20;
        this.addDrawableChild(
            ButtonWidget.builder(Text.literal("Ametyst"), btn -> {
                if (this.client != null) {
                    this.client.setScreen(new VoidAmetystScreen(this));
                }
            }).dimensions(this.width - w - 10, this.height - h * 2 - 14, w, h).build()
        );
        this.addDrawableChild(
            ButtonWidget.builder(Text.literal("Ametyst GUI"), btn -> {
                VoidClientMod.CONFIG.replaceEscMenu = true;
                VoidClientMod.CONFIG.save();
                if (this.client != null) {
                    this.client.setScreen(new VoidPauseScreen());
                }
            }).dimensions(this.width - w - 10, this.height - h - 10, w, h).build()
        );
    }
}
