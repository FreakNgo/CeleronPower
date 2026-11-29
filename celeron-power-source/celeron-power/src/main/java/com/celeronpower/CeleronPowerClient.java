package com.celeronpower;

import com.celeronpower.gui.CeleronScreen;
import com.celeronpower.core.SystemProbe;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class CeleronPowerClient implements ClientModInitializer {
    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        CeleronPower.cfg = ConfigIO.load();
        SystemProbe.startAsyncCpuDetect();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.celeron_power.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8, "key.categories.celeron_power"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new CeleronScreen(null));
            }
            CeleronPower.onClientTick(mc);
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> ThreadTuner.tune());
        ServerLifecycleEvents.SERVER_STARTED.register(server -> ThreadTuner.onServerThread());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> ConfigIO.save(CeleronPower.cfg));

        // Menu entry on the title and pause screens (the hotkey only works in-game).
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof TitleScreen || screen instanceof GameMenuScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Celeron Power"),
                        b -> mc.setScreen(new CeleronScreen(screen))).dimensions(4, 4, 92, 20).build());
            }
        });

        HudOverlay.register();
        CeleronPower.LOG.info("Celeron Power loaded. Press F8 in-game or use the button on the title/pause screen.");
    }
}
