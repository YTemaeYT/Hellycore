package dev.mynick;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private TextFieldWidget nick;
    private TextFieldWidget prefix;
    private TextFieldWidget position;

    public MenuScreen() {
        super(Text.literal("MyNick"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 80;
        nick = field(x, y + 12, Config.data.nick);
        prefix = field(x, y + 48, Config.data.prefix);
        position = field(x, y + 84, String.valueOf(Config.data.tabPosition));

        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить"), b -> {
            Config.data.nick = nick.getText().trim();
            Config.data.prefix = prefix.getText().trim();
            try {
                Config.data.tabPosition = Math.max(0, Integer.parseInt(position.getText().trim()));
            } catch (NumberFormatException e) {
                Config.data.tabPosition = 0;
            }
            Config.save();
            close();
        }).dimensions(x, y + 116, 98, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить"), b -> {
            Config.data = new Config();
            Config.save();
            close();
        }).dimensions(x + 102, y + 116, 98, 20).build());
    }

    private TextFieldWidget field(int x, int y, String value) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, 200, 20, Text.empty());
        f.setMaxLength(64);
        f.setText(value);
        return addDrawableChild(f);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = width / 2 - 100;
        int y = height / 2 - 80;
        context.drawTextWithShadow(textRenderer, "Ник (цвета через &)", x, y, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Префикс (любые символы)", x, y + 36, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Место в табе (1 = верх, 0 = обычное)", x, y + 72, 0xFFFFFF);
    }
}
