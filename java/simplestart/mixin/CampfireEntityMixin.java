package simplestart.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import simplestart.CampData;
import simplestart.CampHeat;

// In cookingTime, -1 marks a finished item; cookingProgress then counts toward burning
@Mixin(CampfireBlockEntity.class)
public class CampfireEntityMixin implements CampData {
    @Shadow @Final private NonNullList<ItemStack> items;
    @Shadow @Final private int[] cookingProgress;
    @Shadow @Final private int[] cookingTime;

    // Only campfires made with kindling use fuel. Others stay as in the normal game
    @Unique private boolean simplestart$managed;
    @Unique private boolean simplestart$burned;
    @Unique private int simplestart$wood;
    @Unique private int simplestart$fuel;

    public void simplestart$manage(int wood, int fuel) {
        simplestart$managed = true;
        simplestart$burned = false;
        simplestart$wood = wood;
        simplestart$setFuel(fuel);
    }

    public boolean simplestart$managed() { return simplestart$managed; }
    public boolean simplestart$burned() { return simplestart$burned; }
    public int simplestart$wood() { return simplestart$wood; }
    public int simplestart$fuel() { return simplestart$fuel; }

    public void simplestart$setFuel(int fuel) {
        simplestart$fuel = fuel;
        ((CampfireBlockEntity) (Object) this).setChanged();
    }

    public int simplestart$cookingLeft() {
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty() && cookingTime[i] > 0) return cookingTime[i] - cookingProgress[i];
        }
        return -1;
    }

    public int simplestart$burnLeft() {
        int left = -1;
        for (int i = 0; i < items.size(); i++) {
            if (cookingTime[i] < 0 && items.get(i).has(DataComponents.FOOD)) {
                int ticks = CampHeat.BURN_TIME - cookingProgress[i];
                if (left < 0 || ticks < left) left = ticks;
            }
        }
        return left;
    }

    public ItemStack simplestart$take() {
        CampfireBlockEntity self = (CampfireBlockEntity) (Object) this;
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty() && cookingTime[i] < 0) {
                ItemStack stack = items.get(i);
                items.set(i, ItemStack.EMPTY);
                cookingTime[i] = 0;
                cookingProgress[i] = 0;
                simplestart$sync(self);
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Unique
    private static void simplestart$sync(CampfireBlockEntity camp) {
        camp.setChanged();
        camp.getLevel().sendBlockUpdated(camp.getBlockPos(), camp.getBlockState(), camp.getBlockState(), 3);
    }

    @Inject(method = "cookTick", at = @At("HEAD"), cancellable = true)
    private static void simplestart$lit(Level level, BlockPos pos, BlockState state, CampfireBlockEntity camp, CallbackInfo ci) {
        ci.cancel();
        CampfireEntityMixin self = (CampfireEntityMixin) (Object) camp;
        if (self.simplestart$managed && !self.simplestart$burn(level, pos, state)) return;
        self.simplestart$cook(level, camp);
    }

    // Unlit: nothing cooks or cools down, and food stays where it is
    @Inject(method = "cooldownTick", at = @At("HEAD"), cancellable = true)
    private static void simplestart$unlit(Level level, BlockPos pos, BlockState state, CampfireBlockEntity camp, CallbackInfo ci) {
        ci.cancel();
        CampfireEntityMixin self = (CampfireEntityMixin) (Object) camp;
        // Put out with a shovel or water while it still had fuel
        if (self.simplestart$managed && self.simplestart$fuel > 0) self.simplestart$setFuel(0);
    }

    // Uses up fuel. Returns false if the fire went out
    @Unique
    private boolean simplestart$burn(Level level, BlockPos pos, BlockState state) {
        // Lit some other way, such as flint and steel
        if (simplestart$fuel <= 0) {
            simplestart$fuel = CampHeat.MINUTE;
            simplestart$burned = false;
        }
        boolean wet = level.isRainingAt(pos.above());
        for (Direction d : Direction.values()) {
            wet |= d != Direction.DOWN && level.getFluidState(pos.relative(d)).is(FluidTags.WATER);
        }
        simplestart$setFuel(wet ? 0 : simplestart$fuel - 1);
        if (simplestart$fuel <= 0) {
            simplestart$burned = !wet;
            if (wet) level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
            level.setBlock(pos, state.setValue(CampfireBlock.LIT, false), 3);
            return false;
        }
        int heat = simplestart$fuel > 10 * CampHeat.MINUTE ? 0 : simplestart$fuel > 5 * CampHeat.MINUTE ? 1 : 2;
        if (state.getValue(CampHeat.HEAT) != heat) level.setBlock(pos, state.setValue(CampHeat.HEAT, heat), 3);
        return true;
    }

    @Unique
    private void simplestart$cook(Level level, CampfireBlockEntity camp) {
        boolean changed = false;
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            cookingProgress[i]++;
            if (cookingTime[i] >= 0) {
                if (cookingProgress[i] < cookingTime[i]) continue;
                SingleRecipeInput input = new SingleRecipeInput(stack);
                ItemStack result = level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, level)
                        .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(stack);
                items.set(i, result);
                cookingTime[i] = -1;
                cookingProgress[i] = 0;
                changed = true;
            } else if (cookingProgress[i] >= CampHeat.BURN_TIME && stack.has(DataComponents.FOOD)) {
                items.set(i, new ItemStack(Items.CHARCOAL));
                changed = true;
            }
        }
        if (changed) simplestart$sync(camp);
        else camp.setChanged();
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void simplestart$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        tag.putBoolean("ss_managed", simplestart$managed);
        tag.putBoolean("ss_burned", simplestart$burned);
        tag.putInt("ss_wood", simplestart$wood);
        tag.putInt("ss_fuel", simplestart$fuel);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void simplestart$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        simplestart$managed = tag.getBoolean("ss_managed");
        simplestart$burned = tag.getBoolean("ss_burned");
        simplestart$wood = tag.getInt("ss_wood");
        simplestart$fuel = tag.getInt("ss_fuel");
    }
}
