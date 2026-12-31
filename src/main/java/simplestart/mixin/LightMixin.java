package simplestart.mixin;

import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import simplestart.CampHeat;

// Smaller fires give less light
@Mixin(BlockBehaviour.BlockStateBase.class)
public class LightMixin {
    @Inject(method = "getLightEmission", at = @At("HEAD"), cancellable = true)
    private void simplestart$light(CallbackInfoReturnable<Integer> cir) {
        BlockState state = (BlockState) (Object) this;
        if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)
                && state.getValue(CampHeat.HEAT) > 0) {
            cir.setReturnValue(state.getValue(CampHeat.HEAT) == 1 ? 10 : 6);
        }
    }
}
