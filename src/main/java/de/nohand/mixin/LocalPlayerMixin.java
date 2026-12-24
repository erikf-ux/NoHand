package de.nohand.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import de.nohand.NoHand;
import de.nohand.Settings;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lässt die Hand beim Abbauen ruhig. Nur die Animation fällt weg: Der Server bekommt den Schwung weiterhin gemeldet,
 * und andere Spieler sehen ihn ganz normal.
 */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @WrapWithCondition(method = "swing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;swing(Lnet/minecraft/world/InteractionHand;)V"))
    private boolean nohand$swingsVisibly(AbstractClientPlayer player, InteractionHand hand) {
        return Settings.miningAnimation || !NoHand.isMining(player);
    }
}
