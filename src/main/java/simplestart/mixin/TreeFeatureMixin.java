package simplestart.mixin;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import simplestart.Fire;
import simplestart.ResinBlock;

// Runs for every tree that generates or grows from a sapling
@Mixin(TreeFeature.class)
public class TreeFeatureMixin {
    @Inject(method = "place", at = @At("RETURN"))
    private void simplestart$resin(FeaturePlaceContext<TreeConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        List<BlockPos> logs = new ArrayList<>();
        int base = 0;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(2, 30, 2))) {
            if (level.getBlockState(p).is(Blocks.SPRUCE_LOG)) {
                logs.add(p.immutable());
                if (p.getY() == origin.getY()) base++;
            }
        }
        if (logs.isEmpty()) return;
        // 2x2 trees: 1 in 5. Others: 1 in 10
        boolean big = base >= 4;
        if (random.nextInt(big ? 5 : 10) != 0) return;

        // No other resin within 16 blocks
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-16, -8, -16), origin.offset(16, 24, 16))) {
            if (level.hasChunk(p.getX() >> 4, p.getZ() >> 4) && level.getBlockState(p).is(Fire.RESIN)) return;
        }

        List<BlockPos> spots = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        for (BlockPos log : logs) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos spot = log.relative(d);
                if (level.getBlockState(spot).isAir()) {
                    spots.add(spot);
                    states.add(Fire.RESIN.defaultBlockState().setValue(ResinBlock.FACING, d));
                }
            }
        }
        int count = big ? 2 + random.nextInt(3) : 1;
        for (int i = 0; i < count && !spots.isEmpty(); i++) {
            int pick = random.nextInt(spots.size());
            level.setBlock(spots.remove(pick), states.remove(pick), 2);
        }
    }
}
