package simplestart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class Leather {
    private static final List<Item> ALL = new ArrayList<>();
    private static final Set<UUID> CTRL = new HashSet<>();

    public static final Block CLAY_PIECE = block("clay_piece", new ClayPieceBlock(clay()));
    public static final Block TUB = block("tub", new TubBlock(clay()));
    public static final Block KILN = block("kiln", new KilnBlock(clay()
            .lightLevel(state -> state.getValue(KilnBlock.LIT) ? 10 : 0)));
    public static final Block RACK = block("drying_rack", new RackBlock(BlockBehaviour.Properties.of()
            .strength(0.6F).noOcclusion().sound(SoundType.WOOD)));
    public static final BlockEntityType<StationEntity> STATION = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("station"), BlockEntityType.Builder.of(StationEntity::new, CLAY_PIECE, RACK).build(null));
    public static final BlockEntityType<KilnEntity> KILN_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("kiln"), BlockEntityType.Builder.of(KilnEntity::new, KILN).build(null));
    public static final MenuType<KilnMenu> KILN_MENU = Registry.register(BuiltInRegistries.MENU,
            id("kiln"), new MenuType<>(KilnMenu::new, FeatureFlags.VANILLA_SET));

    public static final Item UNFIRED_TUB = item("unfired_tub", new Item(new Item.Properties()));
    public static final Item UNFIRED_POT = item("unfired_pot", new Item(new Item.Properties()));
    public static final Item UNFIRED_KILN = item("unfired_kiln", new Item(new Item.Properties()));
    public static final Item TUB_ITEM = item("tub", new BlockItem(TUB, new Item.Properties()));
    public static final Item KILN_ITEM = item("kiln", new BlockItem(KILN, new Item.Properties()));
    public static final Item RACK_ITEM = item("drying_rack", new DoubleHighBlockItem(RACK, new Item.Properties()));
    public static final Item POT = item("pot", new Item(new Item.Properties()));
    public static final Item WATER_POT = item("water_pot", new Item(new Item.Properties().stacksTo(1)));
    public static final Item RAW_HIDE = item("raw_hide", new Item(new Item.Properties()));
    public static final Item TANNED_HIDE = item("tanned_hide", new Item(new Item.Properties()));
    public static final Item STRIPS = item("leather_strips", new Item(new Item.Properties()));
    public static final Item GLASS_MIX = item("glass_mix", new Item(new Item.Properties()));
    // Total damage: 2 for the whittling knife, 4 for the hunting knife
    public static final Item WHITTLING_KNIFE = item("whittling_knife", knife(60, 1));
    public static final Item HUNTING_KNIFE = item("hunting_knife", knife(200, 3));

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("simplestart", path);
    }

    private static Block block(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, id(name), block);
    }

    private static Item item(String name, Item item) {
        ALL.add(item);
        return Registry.register(BuiltInRegistries.ITEM, id(name), item);
    }

    private static BlockBehaviour.Properties clay() {
        return BlockBehaviour.Properties.of().strength(0.6F).noOcclusion().sound(SoundType.GRAVEL);
    }

    private static Item knife(int uses, int damage) {
        Tier tier = new Tier() {
            public int getUses() { return uses; }
            public float getSpeed() { return 1.5F; }
            public float getAttackDamageBonus() { return 0.0F; }
            public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_WOODEN_TOOL; }
            public int getEnchantmentValue() { return 5; }
            public Ingredient getRepairIngredient() { return Ingredient.of(Items.IRON_NUGGET); }
        };
        return new SwordItem(tier, new Item.Properties().attributes(SwordItem.createAttributes(tier, damage, -2.0F)));
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> ALL.forEach(entries::accept));
        PayloadTypeRegistry.playC2S().register(CtrlPayload.TYPE, CtrlPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CtrlPayload.TYPE, (payload, context) -> {
            if (payload.held()) CTRL.add(context.player().getUUID());
            else CTRL.remove(context.player().getUUID());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CTRL.remove(handler.player.getUUID()));

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            boolean knife = held.is(WHITTLING_KNIFE) || held.is(HUNTING_KNIFE);
            if (knife && state.is(Blocks.CLAY) && hit.getDirection() != Direction.DOWN) {
                if (!level.isClientSide()) {
                    boolean top = hit.getDirection() == Direction.UP;
                    int kind = !top ? 2 : CTRL.contains(player.getUUID()) ? 1 : 0;
                    level.setBlock(pos, CLAY_PIECE.defaultBlockState().setValue(ClayPieceBlock.KIND, kind)
                            .setValue(ClayPieceBlock.FACING, top ? player.getDirection().getOpposite() : hit.getDirection()), 3);
                    level.playSound(null, pos, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 1.0F, 1.0F);
                    held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            // Leather on planks makes a crafting table
            if (held.is(Items.LEATHER) && state.is(BlockTags.PLANKS)) {
                if (!level.isClientSide()) {
                    level.setBlock(pos, Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
                    level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (!player.isCreative()) held.shrink(1);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            return InteractionResult.PASS;
        });

        // Fill a pot from a water source
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack held = player.getItemInHand(hand);
            if (!held.is(POT) || player.isSpectator()) return InteractionResultHolder.pass(held);
            HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, true);
            if (!(hit instanceof BlockHitResult water) || hit.getType() != HitResult.Type.BLOCK
                    || !level.getFluidState(water.getBlockPos()).is(FluidTags.WATER)) {
                return InteractionResultHolder.pass(held);
            }
            if (!level.isClientSide()) {
                if (!player.isCreative()) held.shrink(1);
                player.getInventory().placeItemBackInInventory(new ItemStack(WATER_POT));
                level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
        });
    }
}
