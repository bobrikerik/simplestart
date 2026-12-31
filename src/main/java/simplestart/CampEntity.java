package simplestart;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CampEntity extends BlockEntity {
    public static final int MINUTE = 1200;
    public static final int MAX = 20 * MINUTE;
    private int fuel;

    public CampEntity(BlockPos pos, BlockState state) {
        super(Fire.CAMP_ENTITY, pos, state);
    }

    public int fuel() {
        return fuel;
    }

    public void setFuel(int value) {
        fuel = value;
        setChanged();
        int stage = fuel > 10 * MINUTE ? 3 : fuel > 5 * MINUTE ? 2 : fuel > 0 ? 1 : 0;
        BlockState state = getBlockState();
        if (state.getValue(CampBlock.STAGE) != stage) {
            BlockState next = state.setValue(CampBlock.STAGE, stage);
            if (stage > 0) next = next.setValue(CampBlock.BURNED, false);
            level.setBlock(worldPosition, next, 3);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CampEntity camp) {
        if (camp.fuel <= 0) return;
        boolean wet = level.isRainingAt(pos.above());
        for (Direction d : Direction.values()) {
            wet |= d != Direction.DOWN && level.getFluidState(pos.relative(d)).is(FluidTags.WATER);
        }
        if (wet) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
            camp.setFuel(0);
            return;
        }
        if (camp.fuel == 1) {
            level.setBlock(pos, camp.getBlockState().setValue(CampBlock.BURNED, true), 3);
        }
        camp.setFuel(camp.fuel - 1);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("fuel", fuel);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel = tag.getInt("fuel");
    }
}
