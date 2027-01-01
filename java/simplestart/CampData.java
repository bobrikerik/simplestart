package simplestart;

// Extra information we store on the normal campfire
public interface CampData {
    void simplestart$manage(int wood, int fuel);
    boolean simplestart$managed();
    boolean simplestart$burned();
    int simplestart$wood();
    int simplestart$fuel();
    void simplestart$setFuel(int fuel);
    // Ticks left until the next item is cooked, or -1
    int simplestart$cookingLeft();
    // Ticks left until the next cooked food burns, or -1
    int simplestart$burnLeft();
    net.minecraft.world.item.ItemStack simplestart$take();
}
