package dev.mynick;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** Сборка ника, префикса и титула, замена кусков в чужом тексте. */
public final class Names {
    private Names() {
    }

    public static String realName() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    public static boolean changesName() {
        Config c = Config.data;
        return !c.nick.isEmpty() || !c.prefix.isEmpty() || !c.title.isEmpty();
    }

    /** Цвет из строки вида #FF0000, или -1. */
    public static int hex(String s) {
        String v = s.startsWith("#") ? s.substring(1) : s;
        return v.matches("[0-9a-fA-F]{6}") ? Integer.parseInt(v, 16) : -1;
    }

    private static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int x = (a >> shift) & 255;
            int y = (b >> shift) & 255;
            result |= Math.round(x + (y - x) * t) << shift;
        }
        return result;
    }

    /** Понимает коды &a, &l. Если заданы два цвета, рисует градиент. */
    public static MutableText styled(String raw, String from, String to) {
        List<Integer> chars = new ArrayList<>();
        List<Style> styles = new ArrayList<>();
        Style style = Style.EMPTY;
        for (int i = 0; i < raw.length(); ) {
            int cp = raw.codePointAt(i);
            if ((cp == '&' || cp == '\u00a7') && i + 1 < raw.length()) {
                Formatting f = Formatting.byCode(raw.charAt(i + 1));
                if (f != null) {
                    style = f == Formatting.RESET ? Style.EMPTY : style.withExclusiveFormatting(f);
                    i += 2;
                    continue;
                }
            }
            chars.add(cp);
            styles.add(style);
            i += Character.charCount(cp);
        }

        int start = hex(from);
        int end = hex(to);
        if (start < 0) start = end;
        if (end < 0) end = start;

        MutableText out = Text.empty();
        for (int i = 0; i < chars.size(); i++) {
            Style s = styles.get(i);
            if (start >= 0) {
                float t = chars.size() == 1 ? 0f : (float) i / (chars.size() - 1);
                s = s.withColor(mix(start, end, t));
            }
            out.append(Text.literal(new String(Character.toChars(chars.get(i)))).setStyle(s));
        }
        return out;
    }

    public static MutableText nick() {
        Config c = Config.data;
        return styled(c.nick.isEmpty() ? realName() : c.nick, c.nickFrom, c.nickTo);
    }

    public static MutableText prefix() {
        Config c = Config.data;
        return styled(c.prefix, c.prefixFrom, c.prefixTo);
    }

    public static MutableText title() {
        Config c = Config.data;
        return styled(c.title, c.titleFrom, c.titleTo);
    }

    public static MutableText nickAndTitle() {
        MutableText out = Text.empty().append(nick());
        if (!Config.data.title.isEmpty()) out.append(" ").append(title());
        return out;
    }

    public static MutableText full() {
        MutableText out = Text.empty();
        if (!Config.data.prefix.isEmpty()) out.append(prefix()).append(" ");
        return out.append(nickAndTitle());
    }

    /**
     * Заменяет все вхождения target. Работает, даже если сервер раскрасил
     * каждую букву отдельно или разбил слово на части.
     */
    public static Text replace(Text source, String target, Text replacement, boolean wholeWord) {
        if (target.isEmpty()) return source;
        StringBuilder plain = new StringBuilder();
        List<Style> styles = new ArrayList<>();
        source.asOrderedText().accept((index, style, cp) -> {
            plain.appendCodePoint(cp);
            for (int i = 0; i < Character.charCount(cp); i++) styles.add(style);
            return true;
        });
        String text = plain.toString();

        MutableText out = Text.empty();
        int copied = 0;
        boolean changed = false;
        for (int at = text.indexOf(target); at >= 0; ) {
            int end = at + target.length();
            if (wholeWord && (isNameChar(text, at - 1) || isNameChar(text, end))) {
                at = text.indexOf(target, at + 1);
                continue;
            }
            copy(out, text, styles, copied, at);
            out.append(replacement);
            copied = end;
            changed = true;
            at = text.indexOf(target, end);
        }
        if (!changed) return source;
        copy(out, text, styles, copied, text.length());
        return out;
    }

    private static boolean isNameChar(String s, int i) {
        if (i < 0 || i >= s.length()) return false;
        char c = s.charAt(i);
        return c == '_' || (c < 128 && Character.isLetterOrDigit(c));
    }

    private static void copy(MutableText out, String text, List<Style> styles, int from, int to) {
        int start = from;
        for (int i = from + 1; i <= to; i++) {
            if (i == to || !styles.get(i).equals(styles.get(start))) {
                out.append(Text.literal(text.substring(start, i)).setStyle(styles.get(start)));
                start = i;
            }
        }
    }
}
