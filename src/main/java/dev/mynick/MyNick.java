package dev.mynick;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class MyNick implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.mynick.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.mynick"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                client.setScreen(new MenuScreen());
            }
        });
    }
}
