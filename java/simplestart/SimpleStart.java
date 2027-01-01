package simplestart;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

public class SimpleStart implements ModInitializer {
    private record Wood(Block log, Block stripped, Item bark) {}

    private static final List<Wood> WOODS = new ArrayList<>();

    private static Item bark(String name) {
        Item item = Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("simplestart", name + "_bark"), new Item(new Item.Properties()));
        CompostingChanceRegistry.INSTANCE.add(item, 0.3F);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> entries.accept(item));
        return item;
    }

    private static void wood(Item bark, Block log, Block stripped, Block wood, Block strippedWood) {
        WOODS.add(new Wood(log, stripped, bark));
        WOODS.add(new Wood(wood, strippedWood, bark));
    }

    @Override
    public void onInitialize() {
        Brushing.register();
        Fire.register();
        Leather.register();
        wood(bark("oak"), Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_WOOD, Blocks.STRIPPED_OAK_WOOD);
        wood(bark("spruce"), Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_WOOD, Blocks.STRIPPED_SPRUCE_WOOD);
        wood(bark("birch"), Blocks.BIRCH_LOG, Blocks.STRIPPED_BIRCH_LOG, Blocks.BIRCH_WOOD, Blocks.STRIPPED_BIRCH_WOOD);
        wood(bark("jungle"), Blocks.JUNGLE_LOG, Blocks.STRIPPED_JUNGLE_LOG, Blocks.JUNGLE_WOOD, Blocks.STRIPPED_JUNGLE_WOOD);
        wood(bark("acacia"), Blocks.ACACIA_LOG, Blocks.STRIPPED_ACACIA_LOG, Blocks.ACACIA_WOOD, Blocks.STRIPPED_ACACIA_WOOD);
        wood(bark("dark_oak"), Blocks.DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD);
        wood(bark("mangrove"), Blocks.MANGROVE_LOG, Blocks.STRIPPED_MANGROVE_LOG, Blocks.MANGROVE_WOOD, Blocks.STRIPPED_MANGROVE_WOOD);
        wood(bark("cherry"), Blocks.CHERRY_LOG, Blocks.STRIPPED_CHERRY_LOG, Blocks.CHERRY_WOOD, Blocks.STRIPPED_CHERRY_WOOD);

        // Logs broken without an axe drop nothing
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (level.isClientSide() || player.isCreative() || !state.is(BlockTags.LOGS)
                    || player.getMainHandItem().is(ItemTags.AXES)) return true;
            level.destroyBlock(pos, false, player);
            return false;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            for (Wood w : WOODS) {
                boolean strip = state.is(w.log) && (held.is(Items.FLINT) || held.is(ItemTags.AXES));
                boolean restore = state.is(w.stripped) && held.is(w.bark);
                if (!strip && !restore) continue;
                // Axes strip the normal way; we only add the bark
                if (strip && held.is(ItemTags.AXES)) {
                    if (!level.isClientSide()) Block.popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(w.bark));
                    return InteractionResult.PASS;
                }
                if (!level.isClientSide()) {
                    Block result = strip ? w.stripped : w.log;
                    level.setBlock(pos, result.defaultBlockState()
                            .setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)), 3);
                    level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (strip) Block.popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(w.bark));
                    if (!player.isCreative()) held.shrink(1);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            return InteractionResult.PASS;
        });
    }
}
