package simplestart.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import simplestart.CampHeat;

@Mixin(CampfireBlock.class)
public class CampfireBlockMixin {
    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void simplestart$heat(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(CampHeat.HEAT);
    }
}
