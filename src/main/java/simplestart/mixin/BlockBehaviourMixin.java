package simplestart.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public class BlockBehaviourMixin {
    // Without an axe a log takes about 42 seconds, like obsidian with an iron pickaxe
    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void simplestart$slowLogs(BlockState state, Player player, BlockGetter level, BlockPos pos,
            CallbackInfoReturnable<Float> cir) {
        if (state.is(BlockTags.LOGS) && !player.getMainHandItem().is(ItemTags.AXES)) {
            cir.setReturnValue(1.0F / 833.0F);
        }
    }
}
