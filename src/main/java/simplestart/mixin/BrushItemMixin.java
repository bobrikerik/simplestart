package simplestart.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import simplestart.Brushing;

@Mixin(BrushItem.class)
public class BrushItemMixin {
    // The game already plays the arm movement, dust and sound. We add the digging.
    @Inject(method = "onUseTick", at = @At("HEAD"))
    private void simplestart$brush(Level level, LivingEntity user, ItemStack stack, int ticksLeft, CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel) || !(user instanceof ServerPlayer player)) return;
        int used = stack.getUseDuration(user) - ticksLeft + 1;
        if (used % 10 == 5) Brushing.stroke(serverLevel, player, stack);
    }
}
