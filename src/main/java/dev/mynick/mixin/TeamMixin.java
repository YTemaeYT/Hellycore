package dev.mynick.mixin;

import dev.mynick.Config;
import dev.mynick.Names;
import dev.mynick.SidebarState;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Строки скорборда собираются здесь из префикса и суффикса команды. */
@Mixin(Team.class)
public class TeamMixin {
    @Inject(method = "decorateName(Lnet/minecraft/scoreboard/AbstractTeam;Lnet/minecraft/text/Text;)Lnet/minecraft/text/MutableText;",
            at = @At("RETURN"), cancellable = true)
    private static void mynick$sidebar(AbstractTeam team, Text name, CallbackInfoReturnable<MutableText> cir) {
        if (!SidebarState.drawing) return;
        Text line = cir.getReturnValue();
        Text result = line;
        if (!Config.data.prefix.isEmpty()) {
            result = Names.replace(result, Config.data.serverRank, Names.prefix(), false);
        }
        if (Names.changesName()) {
            result = Names.replace(result, Names.realName(), Names.nickAndTitle(), true);
        }
        if (result != line) cir.setReturnValue(Text.empty().append(result));
    }
}
