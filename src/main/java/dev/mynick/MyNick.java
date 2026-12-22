package dev.mynick;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class MyNick implements ClientModInitializer {
    private boolean wasDown;
    private boolean openRequested;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.mynick.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.mynick"));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                dispatcher.register(ClientCommandManager.literal("mynick").executes(context -> {
                    openRequested = true;
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean pressed = false;
            while (key.wasPressed()) {
                pressed = true;
            }
            // Читаем клавишу напрямую: если она занята другим модом, wasPressed() не сработает.
            InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(key);
            boolean down = bound.getCategory() == InputUtil.Type.KEYSYM
                    && bound.getCode() != GLFW.GLFW_KEY_UNKNOWN
                    && InputUtil.isKeyPressed(client.getWindow().getHandle(), bound.getCode());
            if (down && !wasDown) {
                pressed = true;
            }
            wasDown = down;

            if (openRequested || (pressed && client.currentScreen == null)) {
                openRequested = false;
                client.setScreen(new MenuScreen());
            }
        });
    }
}
