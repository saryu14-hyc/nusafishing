package id.nusafishing.compat;

/**
 * Platform helper - Java 25 runtime baseline.
 */
public class PlatformHelper {
    public static int getJavaRelease() {
        return 25;
    }

    public static String getRuntimeStrategy() {
        return "Java 25 (Paper 1.21+ / 26.2+)";
    }

    public static boolean isJava25Optimized() {
        return true;
    }
}
