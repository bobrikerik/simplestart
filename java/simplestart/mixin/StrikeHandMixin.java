package simplestart.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

// While flint swings in one hand, swing the quartz in to meet it (first person)
@Mixin(ItemInHandRenderer.class)
public class StrikeHandMixin {
    // Arguments: player, partial tick, pitch, hand, swing, item, equip, pose, buffers, light
    @ModifyArgs(method = "renderHandsWithItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void simplestart$strike(Args args) {
        AbstractClientPlayer player = args.get(0);
        InteractionHand hand = args.get(3);
        if (hand == InteractionHand.OFF_HAND && System.currentTimeMillis() < simplestart.StrikeAnim.until
                && player.getMainHandItem().is(Items.FLINT)
                && player.getOffhandItem().is(Items.QUARTZ)) {
            float partialTick = args.get(1);
            args.set(4, player.getAttackAnim(partialTick));
        }
    }
}
