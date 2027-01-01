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
            if (tag.getInt("stationfuel") > 0) line(tooltip, "Fuel: ", tag.getInt("stationfuel"));
            if (tag.getInt("left") > 0) line(tooltip, "Ready in: ", tag.getInt("left"));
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

    private static class StationData implements IServerDataProvider<BlockAccessor> {
        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlock() instanceof Station station && accessor.getBlockEntity() instanceof StationEntity entity) {
                tag.putInt("left", station.timeLeft(accessor.getBlockState(), entity));
                tag.putInt("stationfuel", entity.fuel);
            }
            if (accessor.getBlockEntity() instanceof KilnEntity kiln) tag.putInt("left", kiln.timeLeft());
        }

        @Override
        public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath("simplestart", "station");
        }
    }

    @Override
    public void register(IWailaCommonRegistration registration) {
        StationData stations = new StationData();
        registration.registerBlockDataProvider(stations, StationEntity.class);
        registration.registerBlockDataProvider(stations, KilnEntity.class);
        registration.registerBlockDataProvider(new Data(), CampfireBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(new Text(), CampfireBlock.class);
        registration.registerBlockComponent(new Text(), ClayPieceBlock.class);
        registration.registerBlockComponent(new Text(), KilnBlock.class);
        registration.registerBlockComponent(new Text(), RackBlock.class);
    }
}
