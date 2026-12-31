package simplestart;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.config.IPluginConfig;

// Shows campfire timers when Jade is installed
public class JadeCompat implements IWailaPlugin {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("simplestart", "campfire");

    private static class Data implements IServerDataProvider<BlockAccessor> {
        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof CampfireBlockEntity camp) {
                CampData data = (CampData) camp;
                if (data.simplestart$managed()) tag.putInt("fuel", data.simplestart$fuel());
                tag.putInt("cooking", data.simplestart$cookingLeft());
                tag.putInt("burning", data.simplestart$burnLeft());
            }
        }

        @Override
        public ResourceLocation getUid() {
            return ID;
        }
    }

    private static class Text implements IBlockComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag tag = accessor.getServerData();
            if (tag.contains("fuel")) line(tooltip, "Fuel: ", tag.getInt("fuel"));
            if (tag.getInt("cooking") > 0) line(tooltip, "Cooked in: ", tag.getInt("cooking"));
            if (tag.getInt("burning") > 0) line(tooltip, "Food burns in: ", tag.getInt("burning"));
        }

        private static void line(ITooltip tooltip, String label, int ticks) {
            int seconds = (ticks + 19) / 20;
            tooltip.add(Component.literal(label + String.format("%d:%02d", seconds / 60, seconds % 60)));
        }

        @Override
        public ResourceLocation getUid() {
            return ID;
        }
    }

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(new Data(), CampfireBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(new Text(), CampfireBlock.class);
    }
}
