package hu.lyricshud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class LyricsHudClient implements ClientModInitializer {
    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        LyricsConfig.load();
        NowPlaying.start();
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lyricshud.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.lyricshud"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) mc.setScreen(new ColorScreen(mc.currentScreen));
        });

        HudRenderCallback.EVENT.register((ctx, tickDelta) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden) return;
            String text = LyricsManager.currentText();
            if (text == null) return;
            int x = ctx.getScaledWindowWidth() / 2;
            int y = ctx.getScaledWindowHeight() - 72; // kicsit a hotbar felett
            ctx.drawCenteredTextWithShadow(mc.textRenderer, text, x, y, 0xFF000000 | LyricsConfig.color);
        });
    }
}
