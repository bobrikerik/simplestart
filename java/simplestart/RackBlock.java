package simplestart;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

// Two blocks tall. CONTENT 0 empty, 1 wet hide, 2 leather. The lower half keeps the timer
public class RackBlock extends Block implements Station {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty CONTENT = IntegerProperty.create("content", 0, 2);

    public RackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(FACING, Direction.NORTH).setValue(CONTENT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF, FACING, CONTENT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!context.getLevel().getBlockState(context.getClickedPos().above()).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;
        if (direction == (lower ? Direction.UP : Direction.DOWN)) {
            return neighbor.is(this) ? state.setValue(CONTENT, neighbor.getValue(CONTENT)) : Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int top = state.getValue(HALF) == DoubleBlockHalf.LOWER ? 16 : 8;
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? Block.box(0, 0, 5, 16, top, 11) : Block.box(5, 0, 0, 11, top, 16);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new StationEntity(pos, state) : null;
    }

    private void setContent(Level level, BlockPos lower, int content) {
        BlockState state = level.getBlockState(lower);
        level.setBlock(lower.above(), state.setValue(HALF, DoubleBlockHalf.UPPER).setValue(CONTENT, content), 3);
        level.setBlock(lower, state.setValue(CONTENT, content), 3);
    }

    private static BlockPos base(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        BlockPos lower = base(state, pos);
        int content = state.getValue(CONTENT);
        if (stack.is(Leather.TANNED_HIDE) && content == 0) {
            if (!level.isClientSide()) {
                if (level.getBlockEntity(lower) instanceof StationEntity rack) rack.progress = 0;
                setContent(level, lower, 1);
                if (!player.isCreative()) stack.shrink(1);
            }
        } else if (stack.is(Leather.HUNTING_KNIFE) && content == 2) {
            if (!level.isClientSide()) {
                setContent(level, lower, 0);
                player.getInventory().placeItemBackInInventory(new ItemStack(Leather.STRIPS, 3));
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int content = state.getValue(CONTENT);
        if (content == 0) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            setContent(level, base(state, pos), 0);
            player.getInventory().placeItemBackInInventory(new ItemStack(content == 2 ? Items.LEATHER : Leather.TANNED_HIDE));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void tick(Level level, BlockPos pos, BlockState state, StationEntity rack) {
        if (state.getValue(CONTENT) != 1) return;
        Station.dry(level, pos, 2, rack);
        if (rack.progress >= DRY_TIME) setContent(level, pos, 2);
    }

    @Override
    public int timeLeft(BlockState state, StationEntity rack) {
        return state.getValue(CONTENT) == 1 ? DRY_TIME - rack.progress : -1;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && state.getValue(HALF) == DoubleBlockHalf.LOWER && state.getValue(CONTENT) > 0) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(),
                    new ItemStack(state.getValue(CONTENT) == 2 ? Items.LEATHER : Leather.TANNED_HIDE));
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
