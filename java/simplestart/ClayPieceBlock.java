package simplestart;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

// A freshly carved piece. KIND 0 tub, 1 pot, 2 kiln
public class ClayPieceBlock extends Block implements Station {
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 2);
    public static final BooleanProperty DRY = BooleanProperty.create("dry");
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public ClayPieceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, 0).setValue(DRY, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND, DRY, FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(KIND)) {
            case 0 -> Block.box(1, 0, 1, 15, 10, 15);
            case 1 -> Block.box(4, 0, 4, 12, 13, 12);
            default -> Block.box(1, 0, 1, 15, 14, 15);
        };
    }

    @Override
    public void tick(Level level, BlockPos pos, BlockState state, StationEntity entity) {
        if (state.getValue(DRY)) return;
        Station.dry(level, pos, 1, entity);
        if (entity.progress >= DRY_TIME) level.setBlock(pos, state.setValue(DRY, true), 3);
    }

    @Override
    public int timeLeft(BlockState state, StationEntity entity) {
        return state.getValue(DRY) ? -1 : DRY_TIME - entity.progress;
    }
}
