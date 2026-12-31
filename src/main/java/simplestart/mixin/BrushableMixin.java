package simplestart.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import simplestart.BrushResult;

@Mixin(BrushableBlockEntity.class)
public class BrushableMixin implements BrushResult {
    @Unique
    private Block simplestart$result;

    @Override
    public void simplestart$setResult(Block block) {
        simplestart$result = block;
    }

    @Inject(method = "brushingCompleted", at = @At("TAIL"))
    private void simplestart$finish(Player player, CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (simplestart$result != null && self.getLevel() != null) {
            self.getLevel().setBlock(self.getBlockPos(), simplestart$result.defaultBlockState(), 3);
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void simplestart$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (simplestart$result != null) {
            tag.putString("simplestart_result", BuiltInRegistries.BLOCK.getKey(simplestart$result).toString());
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void simplestart$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (tag.contains("simplestart_result")) {
            simplestart$result = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(tag.getString("simplestart_result")));
        }
    }
}
