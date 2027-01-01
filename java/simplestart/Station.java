package simplestart;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public interface Station extends EntityBlock {
    int DRY_TIME = 6000;

    void tick(Level level, BlockPos pos, BlockState state, StationEntity entity);

    // Ticks left, or -1 when nothing is running
    int timeLeft(BlockState state, StationEntity entity);

    @Override
    default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StationEntity(pos, state);
    }

    @Override
    default <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (l, p, s, be) -> {
            if (be instanceof StationEntity station) tick(l, p, s, station);
        };
    }

    // Rain restarts drying. Any burning campfire close by doubles the speed
    static void dry(Level level, BlockPos pos, int height, StationEntity entity) {
        if (level.isRainingAt(pos.above(height))) {
            entity.progress = 0;
        } else {
            int speed = 1;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, height, 1))) {
                BlockState near = level.getBlockState(p);
                if (near.is(BlockTags.CAMPFIRES) && near.getValue(CampfireBlock.LIT)) speed = 2;
            }
            entity.progress += speed;
        }
        entity.setChanged();
    }
}
