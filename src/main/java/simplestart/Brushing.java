package simplestart;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Brushing {
    private static final int STROKES = 10;

    private static class Progress {
        ItemStack find;
        Block original;
        int strokes;
        long lastStroke;
    }

    // Kept until finished, so stopping and restarting doesn't reroll the find
    private static final Map<GlobalPos, Progress> BLOCKS = new HashMap<>();

    public static void register() {
        PayloadTypeRegistry.playS2C().register(BrushPayload.TYPE, BrushPayload.CODEC);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> BLOCKS.clear());
    }

    // One brush stroke, called twice a second while brushing
    public static void stroke(ServerLevel level, ServerPlayer player, ItemStack brush) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult target) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = target.getBlockPos();
        BlockState state = level.getBlockState(pos);
        String table;
        Block result;
        if (state.is(Blocks.GRAVEL)) {
            table = "gravel"; result = Blocks.SAND;
        } else if (state.is(Blocks.SAND)) {
            table = "sand"; result = Blocks.CLAY;
        } else if (state.is(Blocks.RED_SAND)) {
            table = "red_sand"; result = Blocks.CLAY;
        } else {
            return;
        }

        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        Progress progress = BLOCKS.get(key);
        if (progress == null || !state.is(progress.original)) {
            progress = new Progress();
            progress.original = state.getBlock();
            progress.find = roll(level, player, pos, table);
            BLOCKS.put(key, progress);
        } else if (level.getGameTime() - progress.lastStroke > 40) {
            progress.strokes = 0;
        }
        progress.lastStroke = level.getGameTime();
        progress.strokes++;

        // Light cracks show progress, even when there is nothing to find
        int crackId = -1 - player.getId();
        if (progress.strokes < STROKES) {
            level.destroyBlockProgress(crackId, pos, progress.strokes / 4);
            ServerPlayNetworking.send(player,
                    new BrushPayload(pos, target.getDirection(), progress.find, progress.strokes * 4 / STROKES));
            return;
        }
        level.destroyBlockProgress(crackId, pos, -1);
        BLOCKS.remove(key);
        ServerPlayNetworking.send(player, new BrushPayload(pos, target.getDirection(), ItemStack.EMPTY, 0));
        level.setBlock(pos, result.defaultBlockState(), 3);
        if (!progress.find.isEmpty()) Block.popResourceFromFace(level, pos, target.getDirection(), progress.find);
        brush.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        player.releaseUsingItem();
    }

    private static ItemStack roll(ServerLevel level, ServerPlayer player, BlockPos pos, String table) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .create(LootContextParamSets.ARCHAEOLOGY);
        List<ItemStack> items = level.getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                        ResourceLocation.fromNamespaceAndPath("simplestart", "brush/" + table)))
                .getRandomItems(params);
        return items.isEmpty() ? ItemStack.EMPTY : items.get(0);
    }
}
