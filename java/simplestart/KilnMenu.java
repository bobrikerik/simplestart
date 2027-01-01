package simplestart;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class KilnMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public KilnMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(3), new SimpleContainerData(4));
    }

    public KilnMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(Leather.KILN_MENU, id);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, 56, 17));
        addSlot(new Slot(container, 1, 56, 53) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return KilnEntity.isFuel(stack);
            }
        });
        addSlot(new Slot(container, 2, 116, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    public float flame() {
        return data.get(1) == 0 ? 0 : (float) data.get(0) / data.get(1);
    }

    public boolean burning() {
        return data.get(0) > 0;
    }

    public float arrow() {
        return data.get(3) == 0 ? 0 : (float) data.get(2) / data.get(3);
    }

    // Shift-click
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < 3) moved = moveItemStackTo(stack, 3, slots.size(), true);
        else if (KilnRecipes.result(stack) != null) moved = moveItemStackTo(stack, 0, 1, false);
        else if (KilnEntity.isFuel(stack)) moved = moveItemStackTo(stack, 1, 2, false);
        else moved = false;
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
