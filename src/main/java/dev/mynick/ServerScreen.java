package dev.mynick;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class ServerScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget rank;
    private TextFieldWidget position;

    public ServerScreen(Screen parent) {
        super(Text.literal("Скорборд и таб"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 40;
        rank = new TextFieldWidget(textRenderer, x, y, 200, 20, Text.empty());
        rank.setMaxLength(64);
        rank.setText(Config.data.serverRank);
        addDrawableChild(rank);
        position = new TextFieldWidget(textRenderer, x, y + 44, 200, 20, Text.empty());
        position.setText(String.valueOf(Config.data.tabPosition));
        addDrawableChild(position);

        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить"), b -> {
            Config.data.serverRank = rank.getText().trim();
            try {
                Config.data.tabPosition = Math.max(0, Integer.parseInt(position.getText().trim()));
            } catch (NumberFormatException e) {
                Config.data.tabPosition = 0;
            }
            Config.save();
            close();
        }).dimensions(x, y + 76, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
                .dimensions(x + 102, y + 76, 98, 20).build());
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = width / 2 - 100;
        int y = height / 2 - 40;
        context.drawTextWithShadow(textRenderer, "Твоя привилегия, как в скорборде", x, y - 12, 0xAAAAAA);
        context.drawTextWithShadow(textRenderer, "Место в табе (1 = верх, 0 = обычное)", x, y + 32, 0xAAAAAA);
    }
}
