package dev.mynick;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Редактор одного элемента: текст, два цвета градиента и предпросмотр. */
public class EditScreen extends Screen {
    public enum Kind {
        NICK("Ник"), PREFIX("Префикс"), TITLE("Титул");

        final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    private static final String[][] PRESETS = {
            {"Огонь", "#FF0000", "#FFD500"},
            {"Океан", "#00C6FF", "#0047FF"},
            {"Закат", "#FF5F9E", "#7B2FF7"},
            {"Токсик", "#B6FF00", "#00C853"},
            {"Золото", "#FFF3A0", "#FF9D00"},
            {"Без", "", ""},
    };

    private final Screen parent;
    private final Kind kind;
    private TextFieldWidget text;
    private TextFieldWidget from;
    private TextFieldWidget to;

    public EditScreen(Screen parent, Kind kind) {
        super(Text.literal(kind.label));
        this.parent = parent;
        this.kind = kind;
    }

    @Override
    protected void init() {
        Config c = Config.data;
        String[] values = switch (kind) {
            case NICK -> new String[]{c.nick, c.nickFrom, c.nickTo};
            case PREFIX -> new String[]{c.prefix, c.prefixFrom, c.prefixTo};
            case TITLE -> new String[]{c.title, c.titleFrom, c.titleTo};
        };
        int x = width / 2 - 100;
        int y = height / 2 - 70;
        text = field(x, y, 200, values[0]);
        from = field(x, y + 36, 98, values[1]);
        to = field(x + 102, y + 36, 98, values[2]);

        for (int i = 0; i < PRESETS.length; i++) {
            String[] preset = PRESETS[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(preset[0]), b -> {
                from.setText(preset[1]);
                to.setText(preset[2]);
            }).dimensions(x + (i % 3) * 68, y + 62 + (i / 3) * 22, 64, 20).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить"), b -> save())
                .dimensions(x, y + 132, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
                .dimensions(x + 102, y + 132, 98, 20).build());
    }

    private TextFieldWidget field(int x, int y, int w, String value) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 20, Text.empty());
        f.setMaxLength(64);
        f.setText(value);
        return addDrawableChild(f);
    }

    private void save() {
        Config c = Config.data;
        String t = text.getText().trim();
        String a = from.getText().trim();
        String b = to.getText().trim();
        switch (kind) {
            case NICK -> {
                c.nick = t;
                c.nickFrom = a;
                c.nickTo = b;
            }
            case PREFIX -> {
                c.prefix = t;
                c.prefixFrom = a;
                c.prefixTo = b;
            }
            case TITLE -> {
                c.title = t;
                c.titleFrom = a;
                c.titleTo = b;
            }
        }
        Config.save();
        close();
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = width / 2 - 100;
        int y = height / 2 - 70;
        String shown = text.getText().isEmpty() && kind == Kind.NICK ? Names.realName() : text.getText();
        context.drawCenteredTextWithShadow(textRenderer,
                Names.styled(shown, from.getText(), to.getText()), width / 2, y - 28, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, kind.label + " (можно &l, &a)", x, y - 12, 0xAAAAAA);
        context.drawTextWithShadow(textRenderer, "Градиент: от #цвета до #цвета", x, y + 25, 0xAAAAAA);
    }
}
