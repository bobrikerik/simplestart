package simplestart.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import simplestart.BrushResult;

@Mixin(BrushItem.class)
public class BrushItemMixin {
    // Turn the block into its "suspicious" form so the game handles the slow reveal
    @Inject(method = "useOn", at = @At("HEAD"))
    private void simplestart$prepare(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Level level = context.getLevel();
        if (level.isClientSide() || context.getPlayer() == null) return;
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        String table;
        Block suspicious;
        Block result;
        if (state.is(Blocks.GRAVEL)) {
            table = "gravel"; suspicious = Blocks.SUSPICIOUS_GRAVEL; result = Blocks.SAND;
        } else if (state.is(Blocks.SAND)) {
            table = "sand"; suspicious = Blocks.SUSPICIOUS_SAND; result = Blocks.CLAY;
        } else if (state.is(Blocks.RED_SAND)) {
            table = "red_sand"; suspicious = Blocks.SUSPICIOUS_SAND; result = Blocks.CLAY;
        } else {
            return;
        }
        level.setBlock(pos, suspicious.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity entity) {
            entity.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    ResourceLocation.fromNamespaceAndPath("simplestart", "brush/" + table)), level.getRandom().nextLong());
            ((BrushResult) entity).simplestart$setResult(result);
            entity.setChanged();
        }
    }
}
