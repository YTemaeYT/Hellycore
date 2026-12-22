package dev.mynick.mixin;

import dev.mynick.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void mynick$name(CallbackInfoReturnable<Text> cir) {
        if (Config.changesName() && (Object) this == MinecraftClient.getInstance().player) {
            cir.setReturnValue(Config.displayName());
        }
    }
}
