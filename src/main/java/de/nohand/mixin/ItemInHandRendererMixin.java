package de.nohand.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.nohand.Settings;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ändert die Größe der Hand in der Ich-Ansicht, zusammen mit allem, was sie hält. */
@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    // Dort setzt das Spiel den Gegenstand der rechten Hand an, knapp unter dem unteren Bildrand.
    @Unique
    private static final float X = 0.56F;
    @Unique
    private static final float Y = -0.52F;
    @Unique
    private static final float Z = -0.72F;

    @Shadow
    private ItemStack offHandItem;

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
    private void nohand$resize(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
            float swing, ItemStack item, float lowered, PoseStack pose, SubmitNodeCollector collector, int light,
            CallbackInfo ci) {
        float size = Settings.handSize;
        boolean main = hand == InteractionHand.MAIN_HAND;
        boolean right = main == (player.getMainArm() == HumanoidArm.RIGHT);
        // Eine Karte in beiden Händen soll in der Mitte bleiben.
        boolean bothHands = main && item.has(DataComponents.MAP_ID) && offHandItem.isEmpty();
        float x = bothHands ? 0 : right ? X : -X;
        // Breite und Höhe schrumpfen auf den Ansatzpunkt zu, die Entfernung bleibt gleich. So ist das Bild der Hand
        // genau um diesen Faktor kleiner, und der Arm reicht trotzdem noch bis zum Bildrand.
        pose.last().pose().mul(new Matrix4f()
                .m00(size).m11(size)
                .m20((1 - size) * x / Z).m21((1 - size) * Y / Z));
    }
}
