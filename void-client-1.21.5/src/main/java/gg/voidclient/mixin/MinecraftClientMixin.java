package gg.voidclient.mixin;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidMultiplayerScreen;
import gg.voidclient.screen.VoidPauseScreen;
import gg.voidclient.screen.VoidTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow @Nullable public Screen currentScreen;

    // Replaces TitleScreen (Lunar-style cosmic menu) and GameMenuScreen (frameless 3D floating Void ESC).
    // InventoryScreen / HandledScreen / containers (EQ) remain 100% vanilla untouched.
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen voidClient$replaceScreens(Screen screen) {
        if (
            VoidClientMod.CONFIG.replaceTitleScreen
                && screen instanceof TitleScreen
                && !(screen instanceof VoidTitleScreen)
        ) {
            return new VoidTitleScreen();
        }
        if (
            VoidClientMod.CONFIG.replaceEscMenu
                && screen instanceof GameMenuScreen
                && !(screen instanceof VoidPauseScreen)
                && this.currentScreen == null
        ) {
            return new VoidPauseScreen();
        }
        if (
            screen instanceof MultiplayerScreen
                && !(screen instanceof VoidMultiplayerScreen)
        ) {
            if (VoidMultiplayerScreen.bypassCustomOnce) {
                VoidMultiplayerScreen.bypassCustomOnce = false;
                return screen;
            }
            return new VoidMultiplayerScreen(this.currentScreen);
        }
        return screen;
    }
}
