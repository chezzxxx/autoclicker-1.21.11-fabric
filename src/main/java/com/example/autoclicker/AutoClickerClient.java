package com.example.autoclicker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class AutoClickerClient implements ClientModInitializer {
    public static AutoClicker INSTANCE;
    private static KeyBinding toggleKey;
    private static KeyBinding settingsKey;
    private static KeyBinding.Category CATEGORY;

    @Override
    public void onInitializeClient() {
        INSTANCE = new AutoClicker();
        INSTANCE.loadConfig();

        CATEGORY = KeyBinding.Category.create(Text.translatable("category.autoclicker"));

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.autoclicker.toggle", InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F, CATEGORY));

        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.autoclicker.settings", InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_G, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                if (client.currentScreen == null) {
                    INSTANCE.toggle();
                    if (client.player != null) {
                        client.player.sendMessage(
                            Text.literal("[AC] " + (INSTANCE.enabled ? "ON" : "OFF")), true);
                    }
                }
            }
            while (settingsKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new SettingsScreen(null));
                }
            }
            INSTANCE.tick(client);
        });
    }
}
