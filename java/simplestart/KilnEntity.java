package simplestart;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Slots: 0 input, 1 fuel, 2 output. Works like a furnace with its own recipe list
public class KilnEntity extends BaseContainerBlockEntity {
    public static final int COOK_TIME = 200;
    private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private int burn;
    private int burnTotal;
    private int cook;

    private final ContainerData data = new ContainerData() {
        public int get(int i) {
            return i == 0 ? burn : i == 1 ? burnTotal : i == 2 ? cook : COOK_TIME;
        }
        public void set(int i, int value) {
            if (i == 0) burn = value;
            else if (i == 1) burnTotal = value;
            else if (i == 2) cook = value;
        }
        public int getCount() {
            return 4;
        }
    };

    public KilnEntity(BlockPos pos, BlockState state) {
        super(Leather.KILN_ENTITY, pos, state);
    }

    public static boolean isFuel(ItemStack stack) {
        return AbstractFurnaceBlockEntity.getFuel().containsKey(stack.getItem());
    }

    // True if the input can be fired and the result fits
    private boolean canFire() {
        Item result = KilnRecipes.result(items.get(0));
        if (result == null) return false;
        ItemStack out = items.get(2);
        return out.isEmpty() || (out.is(result) && out.getCount() < out.getMaxStackSize());
    }

    public int timeLeft() {
        return burn > 0 && canFire() ? COOK_TIME - cook : -1;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, KilnEntity kiln) {
        boolean wasLit = kiln.burn > 0;
        if (kiln.burn > 0) kiln.burn--;
        boolean ready = kiln.canFire();
        ItemStack fuel = kiln.items.get(1);
        if (ready && kiln.burn <= 0 && isFuel(fuel)) {
            kiln.burn = kiln.burnTotal = AbstractFurnaceBlockEntity.getFuel().get(fuel.getItem());
            ItemStack left = fuel.getItem() == Items.LAVA_BUCKET ? new ItemStack(Items.BUCKET) : ItemStack.EMPTY;
            fuel.shrink(1);
            if (fuel.isEmpty()) kiln.items.set(1, left);
        }
        if (ready && kiln.burn > 0) {
            if (++kiln.cook >= COOK_TIME) {
                Item result = KilnRecipes.result(kiln.items.get(0));
                if (kiln.items.get(2).isEmpty()) kiln.items.set(2, new ItemStack(result));
                else kiln.items.get(2).grow(1);
                kiln.items.get(0).shrink(1);
                kiln.cook = 0;
            }
        } else {
            kiln.cook = 0;
        }
        if (wasLit != kiln.burn > 0) level.setBlock(pos, state.setValue(KilnBlock.LIT, kiln.burn > 0), 3);
        kiln.setChanged();
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.simplestart.kiln");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> list) {
        items = list;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 || (slot == 1 && isFuel(stack));
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new KilnMenu(id, inventory, this, data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("burn", burn);
        tag.putInt("burnTotal", burnTotal);
        tag.putInt("cook", cook);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(3, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        burn = tag.getInt("burn");
        burnTotal = tag.getInt("burnTotal");
        cook = tag.getInt("cook");
    }
}
