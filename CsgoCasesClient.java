package net.jjfrags.csgocases;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class CsgoCasesClient implements ClientModInitializer {
    public static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("csgocases", "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.csgocases.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT, // Left Arrow
                category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new MainScreen());
                }
            }
        });

        Models.Store.get(); // load the save file once at start
    }
}
