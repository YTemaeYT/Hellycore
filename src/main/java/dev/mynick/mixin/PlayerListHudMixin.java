package dev.mynick.mixin;

import dev.mynick.Config;
import dev.mynick.Names;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void mynick$name(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && Names.changesName()
                && entry.getProfile().getId().equals(client.player.getUuid())) {
            // Свой префикс заменяет серверный, без него серверный остаётся.
            cir.setReturnValue(Config.data.prefix.isEmpty()
                    ? Names.replace(cir.getReturnValue(), Names.realName(), Names.nickAndTitle(), true)
                    : Names.full());
        }
    }

    @Inject(method = "collectPlayerEntries", at = @At("RETURN"), cancellable = true)
    private void mynick$order(CallbackInfoReturnable<List<PlayerListEntry>> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || Config.data.tabPosition <= 0) return;
        PlayerListEntry self = client.player.networkHandler.getPlayerListEntry(client.player.getUuid());
        if (self == null) return;
        List<PlayerListEntry> list = new ArrayList<>(cir.getReturnValue());
        int size = list.size();
        if (!list.remove(self) && size > 0) list.remove(size - 1);
        list.add(Math.min(Config.data.tabPosition - 1, list.size()), self);
        cir.setReturnValue(list);
    }
}
