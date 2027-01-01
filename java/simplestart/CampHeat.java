package simplestart;

import net.minecraft.world.level.block.state.properties.IntegerProperty;

public class CampHeat {
    // 0 full fire, 1 small fire, 2 hot coals
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 2);
    public static final int MINUTE = 1200;
    public static final int MAX = 20 * MINUTE;
    public static final int BURN_TIME = 2 * MINUTE;
}
