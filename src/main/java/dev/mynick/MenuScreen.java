package dev.mynick;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    public MenuScreen() {
        super(Text.literal("MyNick"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 70;
        button("Ник", x, y, () -> client.setScreen(new EditScreen(this, EditScreen.Kind.NICK)));
        button("Префикс", x, y + 24, () -> client.setScreen(new EditScreen(this, EditScreen.Kind.PREFIX)));
        button("Титул", x, y + 48, () -> client.setScreen(new EditScreen(this, EditScreen.Kind.TITLE)));
        button("Скорборд и таб", x, y + 72, () -> client.setScreen(new ServerScreen(this)));
        button("Сбросить всё", x, y + 96, () -> {
            Config.data = new Config();
            Config.save();
        });
        button("Готово", x, y + 128, this::close);
    }

    private void button(String label, int x, int y, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run())
                .dimensions(x, y, 200, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, Names.full(), width / 2, height / 2 - 92, 0xFFFFFF);
    }
}
