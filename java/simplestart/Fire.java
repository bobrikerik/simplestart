package simplestart;

import java.util.List;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class Fire {
    private static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry");
    // One strike in this many succeeds, in the same order as the woods
    private static final int[] ODDS = {12, 8, 6, 18, 12, 12, 18, 10};

    public static final Block TINDER = Registry.register(BuiltInRegistries.BLOCK, id("tinder"),
            new TinderBlock(BlockBehaviour.Properties.of().instabreak().noCollission().noOcclusion().sound(SoundType.GRASS)));
    public static final Block RESIN = Registry.register(BuiltInRegistries.BLOCK, id("resin"),
            new ResinBlock(BlockBehaviour.Properties.of().instabreak().noCollission().noOcclusion().sound(SoundType.HONEY_BLOCK)));
    public static final Item RESIN_ITEM = Registry.register(BuiltInRegistries.ITEM, id("resin"),
            new BlockItem(RESIN, new Item.Properties()));
    public static final Item RESIN_TAR = Registry.register(BuiltInRegistries.ITEM, id("resin_tar"), new Item(new Item.Properties()));

    // As slow as a bare hand in the normal game, and only 20 uses
    private static final Tier HATCHET_TIER = new Tier() {
        public int getUses() { return 20; }
        public float getSpeed() { return 1.0F; }
        public float getAttackDamageBonus() { return 0.0F; }
        public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_WOODEN_TOOL; }
        public int getEnchantmentValue() { return 5; }
        public Ingredient getRepairIngredient() { return Ingredient.of(Items.FLINT); }
    };
    public static final Item HATCHET = Registry.register(BuiltInRegistries.ITEM, id("flint_hatchet"),
            new AxeItem(HATCHET_TIER, new Item.Properties().attributes(DiggerItem.createAttributes(HATCHET_TIER, 3.0F, -3.2F))));
    public static final Item KINDLING = Registry.register(BuiltInRegistries.ITEM, id("kindling"), new Item(new Item.Properties()));

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("simplestart", path);
    }

    private static Item bark(int wood) {
        return BuiltInRegistries.ITEM.get(id(WOODS.get(wood) + "_bark"));
    }

    static boolean isBark(ItemStack stack) {
        return woodOf(stack) >= 0;
    }

    private static int woodOf(ItemStack stack) {
        for (int i = 0; i < WOODS.size(); i++) {
            if (stack.is(bark(i))) return i;
        }
        return -1;
    }

    static int fuelValue(ItemStack stack) {
        if (stack.is(ItemTags.NON_FLAMMABLE_WOOD)) return 0;
        if (stack.is(Items.STICK) || stack.is(ItemTags.SAPLINGS) || woodOf(stack) >= 0) return 1;
        if (stack.is(ItemTags.PLANKS) || stack.is(Items.BAMBOO) || stack.is(Items.CHARCOAL)) return 3;
        if (stack.is(ItemTags.LOGS_THAT_BURN) || stack.is(Items.COAL)) return 5;
        return 0;
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(KINDLING);
            entries.accept(RESIN_ITEM);
            entries.accept(RESIN_TAR);
            entries.accept(HATCHET);
        });
        // Raw meat can't be eaten. Raw fish still can
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            boolean raw = stack.is(Items.BEEF) || stack.is(Items.PORKCHOP) || stack.is(Items.CHICKEN)
                    || stack.is(Items.MUTTON) || stack.is(Items.RABBIT);
            return raw ? InteractionResultHolder.fail(stack) : InteractionResultHolder.pass(stack);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            boolean done = use(player, level, hand, hit.getBlockPos(), hit.getDirection());
            return done ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
        });
        // Our campfires give 1 charcoal, and only once burned out
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (level.isClientSide() || !(blockEntity instanceof CampfireBlockEntity)
                    || !((CampData) blockEntity).simplestart$managed()) return true;
            boolean burned = ((CampData) blockEntity).simplestart$burned();
            level.destroyBlock(pos, false, player);
            if (burned && !player.isCreative()) Block.popResource(level, pos, new ItemStack(Items.CHARCOAL));
            return false;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (!level.isClientSide() && !player.isCreative()
                    && state.is(TINDER) && state.getValue(TinderBlock.STAGE) == 0) {
                Block.popResource(level, pos, new ItemStack(bark(state.getValue(TinderBlock.WOOD))));
            }
        });
    }

    // Returns true if the click did something
    private static boolean use(Player player, Level level, InteractionHand hand, BlockPos pos, Direction face) {
        ItemStack held = player.getItemInHand(hand);
        BlockState state = level.getBlockState(pos);
        boolean server = !level.isClientSide();
        boolean striking = hand == InteractionHand.MAIN_HAND && held.is(Items.FLINT) && player.getOffhandItem().is(Items.QUARTZ);
        boolean strikeable = (state.is(TINDER) && state.getValue(TinderBlock.STAGE) == 1)
                || (state.getBlock() instanceof CampfireBlock && !state.getValue(CampfireBlock.LIT));
        if (!server && striking && strikeable && !player.getCooldowns().isOnCooldown(Items.FLINT)) {
            StrikeAnim.start = level.getGameTime();
        }

        if (state.is(TINDER)) {
            int stage = state.getValue(TinderBlock.STAGE);
            // Flint and steel or a fire charge lights the bark on the first try
            if (stage < 2 && (held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE))) {
                if (server) {
                    level.setBlock(pos, state.setValue(TinderBlock.STAGE, 2), 3);
                    level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (held.is(Items.FIRE_CHARGE)) {
                        if (!player.isCreative()) held.shrink(1);
                    } else {
                        held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                    }
                }
                return true;
            }
            if (stage == 0 && held.is(Items.FLINT)) {
                if (server) {
                    level.setBlock(pos, state.setValue(TinderBlock.STAGE, 1), 3);
                    level.playSound(null, pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 1.0F, 1.2F);
                }
                return true;
            }
            if (stage == 1 && striking) {
                if (!server) StrikeAnim.start();
                if (server && strike(player, (ServerLevel) level, pos, state.getValue(TinderBlock.WOOD))) {
                    level.setBlock(pos, state.setValue(TinderBlock.STAGE, 2), 3);
                }
                return true;
            }
            if (stage == 2 && held.is(KINDLING)) {
                if (server) {
                    level.setBlock(pos, Blocks.CAMPFIRE.defaultBlockState()
                            .setValue(CampfireBlock.FACING, player.getDirection())
                            .setValue(CampHeat.HEAT, 2), 3);
                    if (level.getBlockEntity(pos) instanceof CampfireBlockEntity camp) {
                        ((CampData) camp).simplestart$manage(state.getValue(TinderBlock.WOOD), CampHeat.MINUTE);
                    }
                    if (!player.isCreative()) held.shrink(1);
                }
                return true;
            }
            return false;
        }

        if (state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) {
            boolean lit = state.getValue(CampfireBlock.LIT);
            if (!lit && striking && !state.getValue(CampfireBlock.WATERLOGGED)) {
                if (!server) StrikeAnim.start();
                if (server && level.getBlockEntity(pos) instanceof CampfireBlockEntity camp) {
                    CampData data = (CampData) camp;
                    if (strike(player, (ServerLevel) level, pos, data.simplestart$wood())) {
                        level.setBlock(pos, state.setValue(CampfireBlock.LIT, true).setValue(CampHeat.HEAT, 2), 3);
                        data.simplestart$manage(data.simplestart$wood(), CampHeat.MINUTE);
                    }
                }
                return true;
            }
            // Empty hand takes cooked food
            if (hand == InteractionHand.MAIN_HAND && held.isEmpty()) {
                if (!(level.getBlockEntity(pos) instanceof CampfireBlockEntity camp)) return false;
                if (!server) return false;
                ItemStack food = ((CampData) camp).simplestart$take();
                if (food.isEmpty()) return false;
                player.getInventory().placeItemBackInInventory(food);
                return true;
            }
            int minutes = fuelValue(held);
            if (minutes == 0 || !lit) return false;
            // The client doesn't know which campfires burn fuel, so it just asks the server
            if (!server) return true;
            if (level.getBlockEntity(pos) instanceof CampfireBlockEntity camp) {
                CampData data = (CampData) camp;
                if (!data.simplestart$managed()) return false;
                int total = data.simplestart$fuel() + minutes * CampHeat.MINUTE;
                if (total <= CampHeat.MAX) {
                    data.simplestart$setFuel(total);
                    level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (!player.isCreative()) held.shrink(1);
                }
                return true;
            }
            return false;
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

    static boolean strike(Player player, ServerLevel level, BlockPos pos, int wood) {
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
