package simplestart;

import java.util.List;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class Fire {
    private static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry");
    // One strike in this many succeeds, in the same order as the woods
    private static final int[] ODDS = {12, 8, 6, 18, 12, 12, 18, 10};
    private static final int[] LIGHT = {0, 6, 10, 15};

    public static final Block TINDER = Registry.register(BuiltInRegistries.BLOCK, id("tinder"),
            new TinderBlock(BlockBehaviour.Properties.of().instabreak().noCollission().noOcclusion().sound(SoundType.GRASS)));
    public static final Block CAMPFIRE = Registry.register(BuiltInRegistries.BLOCK, id("campfire"),
            new CampBlock(BlockBehaviour.Properties.of().strength(1.0F).noOcclusion().forceSolidOn().sound(SoundType.WOOD)
                    .lightLevel(state -> LIGHT[state.getValue(CampBlock.STAGE)])));
    public static final BlockEntityType<CampEntity> CAMP_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("campfire"), BlockEntityType.Builder.of(CampEntity::new, CAMPFIRE).build(null));
    public static final Item KINDLING = Registry.register(BuiltInRegistries.ITEM, id("kindling"), new Item(new Item.Properties()));

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("simplestart", path);
    }

    private static Item bark(int wood) {
        return BuiltInRegistries.ITEM.get(id(WOODS.get(wood) + "_bark"));
    }

    private static int woodOf(ItemStack stack) {
        for (int i = 0; i < WOODS.size(); i++) {
            if (stack.is(bark(i))) return i;
        }
        return -1;
    }

    private static int fuelValue(ItemStack stack) {
        if (stack.is(ItemTags.NON_FLAMMABLE_WOOD)) return 0;
        if (stack.is(Items.STICK) || stack.is(ItemTags.SAPLINGS) || woodOf(stack) >= 0) return 1;
        if (stack.is(ItemTags.PLANKS) || stack.is(Items.BAMBOO) || stack.is(Items.CHARCOAL)) return 3;
        if (stack.is(ItemTags.LOGS_THAT_BURN) || stack.is(Items.COAL)) return 5;
        return 0;
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> entries.accept(KINDLING));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            boolean done = use(player, level, hand, hit.getBlockPos(), hit.getDirection());
            return done ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (level.isClientSide() || player.isCreative()) return;
            if (state.is(TINDER) && state.getValue(TinderBlock.STAGE) == 0) {
                Block.popResource(level, pos, new ItemStack(bark(state.getValue(TinderBlock.WOOD))));
            }
            if (state.is(CAMPFIRE) && state.getValue(CampBlock.BURNED)) {
                Block.popResource(level, pos, new ItemStack(Items.CHARCOAL));
            }
        });
    }

    // Returns true if the click did something
    private static boolean use(Player player, Level level, InteractionHand hand, BlockPos pos, Direction face) {
        ItemStack held = player.getItemInHand(hand);
        BlockState state = level.getBlockState(pos);
        boolean server = !level.isClientSide();
        boolean striking = hand == InteractionHand.MAIN_HAND && held.is(Items.FLINT) && player.getOffhandItem().is(Items.QUARTZ);

        if (state.is(TINDER)) {
            int stage = state.getValue(TinderBlock.STAGE);
            if (stage == 0 && held.is(Items.FLINT)) {
                if (server) {
                    level.setBlock(pos, state.setValue(TinderBlock.STAGE, 1), 3);
                    level.playSound(null, pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 1.0F, 1.2F);
                }
                return true;
            }
            if (stage == 1 && striking) {
                if (server && strike(player, (ServerLevel) level, pos, state.getValue(TinderBlock.WOOD))) {
                    level.setBlock(pos, state.setValue(TinderBlock.STAGE, 2), 3);
                }
                return true;
            }
            if (stage == 2 && held.is(KINDLING)) {
                if (server) {
                    level.setBlock(pos, CAMPFIRE.defaultBlockState().setValue(CampBlock.WOOD, state.getValue(TinderBlock.WOOD)), 3);
                    if (level.getBlockEntity(pos) instanceof CampEntity camp) camp.setFuel(CampEntity.MINUTE);
                    if (!player.isCreative()) held.shrink(1);
                }
                return true;
            }
            return false;
        }

        if (state.is(CAMPFIRE)) {
            if (state.getValue(CampBlock.STAGE) == 0) {
                if (!striking) return false;
                if (server && strike(player, (ServerLevel) level, pos, state.getValue(CampBlock.WOOD))
                        && level.getBlockEntity(pos) instanceof CampEntity camp) {
                    camp.setFuel(CampEntity.MINUTE);
                }
                return true;
            }
            int minutes = fuelValue(held);
            if (minutes == 0) return false;
            if (server && level.getBlockEntity(pos) instanceof CampEntity camp
                    && camp.fuel() + minutes * CampEntity.MINUTE <= CampEntity.MAX) {
                camp.setFuel(camp.fuel() + minutes * CampEntity.MINUTE);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (!player.isCreative()) held.shrink(1);
            }
            return true;
        }

        // Put bark down on top of a solid block
        int wood = woodOf(held);
        BlockPos above = pos.above();
        if (wood >= 0 && face == Direction.UP && !state.is(BlockTags.LOGS)
                && state.isFaceSturdy(level, pos, Direction.UP)
                && level.getBlockState(above).canBeReplaced() && level.getFluidState(above).isEmpty()) {
            if (server) {
                level.setBlock(above, TINDER.defaultBlockState().setValue(TinderBlock.WOOD, wood), 3);
                if (!player.isCreative()) held.shrink(1);
            }
            return true;
        }
        return false;
    }

    private static boolean strike(Player player, ServerLevel level, BlockPos pos, int wood) {
        if (player.getCooldowns().isOnCooldown(Items.FLINT)) return false;
        player.getCooldowns().addCooldown(Items.FLINT, 15);
        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.7F, 1.4F);
        level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.2);
        if (level.getRandom().nextInt(ODDS[wood]) != 0) return false;
        if (!player.isCreative()) {
            player.getMainHandItem().shrink(1);
            player.getOffhandItem().shrink(1);
        }
        return true;
    }
}
