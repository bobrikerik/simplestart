package simplestart;

// Set only by a real strike, so the quartz doesn't move while fluffing
public class StrikeAnim {
    public static long until;

    public static void start() {
        until = System.currentTimeMillis() + 400;
    }
}
