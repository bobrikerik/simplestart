package simplestart;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

// What the kiln turns things into. Returns null if it can't be fired
public class KilnRecipes {
    public static Item result(ItemStack input) {
        if (input.isEmpty()) return null;
        if (input.is(Leather.UNFIRED_POT)) return Leather.POT;
        if (input.is(Items.CLAY_BALL)) return Items.BRICK;
        if (input.is(Items.CLAY)) return Items.TERRACOTTA;
        if (input.is(Leather.GLASS_MIX)) return Items.GLASS;
        if (input.is(Items.NETHERRACK)) return Items.NETHER_BRICK;
        // Dyed terracotta becomes glazed terracotta
        String name = BuiltInRegistries.ITEM.getKey(input.getItem()).getPath();
        if (name.endsWith("_terracotta") && !name.endsWith("glazed_terracotta")) {
            return BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(
                    name.replace("_terracotta", "_glazed_terracotta")));
        }
        return null;
    }
}
