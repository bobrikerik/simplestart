package simplestart;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TubBlock extends Block {
    public static final IntegerProperty WATER = IntegerProperty.create("water", 0, 3);
    public static final BooleanProperty SOAK = BooleanProperty.create("soak");

    public TubBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATER, 0).setValue(SOAK, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATER, SOAK);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(1, 0, 1, 15, 10, 15);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        int water = state.getValue(WATER);
        boolean soak = state.getValue(SOAK);
        BlockState next;
        Item give;
        if (stack.is(Leather.WATER_POT) && water < 3 && !soak) {
            next = state.setValue(WATER, water + 1);
            give = Leather.POT;
        } else if (stack.is(Items.WATER_BUCKET) && water < 3 && !soak) {
            next = state.setValue(WATER, 3);
            give = Items.BUCKET;
        } else if (stack.is(Leather.POT) && water > 0 && !soak) {
            next = state.setValue(WATER, water - 1);
            give = Leather.WATER_POT;
        } else if (stack.is(Items.BUCKET) && water == 3 && !soak) {
            next = state.setValue(WATER, 0);
            give = Items.WATER_BUCKET;
        } else if (Fire.isBark(stack) && water == 3 && !soak) {
            next = state.setValue(SOAK, true);
            give = null;
        } else if (stack.is(Leather.RAW_HIDE) && soak && water > 0) {
            next = state.setValue(WATER, water - 1).setValue(SOAK, water > 1);
            give = Leather.TANNED_HIDE;
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, next, 3);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.2F);
            if (!player.isCreative()) stack.shrink(1);
            if (give != null) player.getInventory().placeItemBackInInventory(new ItemStack(give));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
}
