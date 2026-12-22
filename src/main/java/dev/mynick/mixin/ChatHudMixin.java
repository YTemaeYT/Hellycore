package dev.mynick.mixin;

import dev.mynick.Config;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(ChatHud.class)
public class ChatHudMixin {
    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), argsOnly = true)
    private Text mynick$chat(Text message) {
        if (!Config.changesName()) return message;
        Pattern name = Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(Config.realName()) + "(?![A-Za-z0-9_])");
        if (!name.matcher(message.getString()).find()) return message;
        MutableText result = Text.empty();
        String replacement = Matcher.quoteReplacement(Config.shownPrefix() + Config.shownNick());
        message.visit((style, part) -> {
            result.append(Text.literal(name.matcher(part).replaceAll(replacement)).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }
}
