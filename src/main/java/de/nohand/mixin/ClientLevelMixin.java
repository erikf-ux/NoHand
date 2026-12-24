package de.nohand.mixin;

import de.nohand.Settings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blendet auf Wunsch die Risse aus, die ein Block beim Abbauen bekommt. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "destroyBlockProgress", at = @At("HEAD"), cancellable = true)
    private void nohand$hideCracks(int breaker, BlockPos pos, int stage, CallbackInfo ci) {
        if (!Settings.cracks) {
            ci.cancel();
        }
    }
}
