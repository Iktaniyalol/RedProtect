package br.net.fabiozumbi12.RedProtect.Bukkit.listeners;

public final class WindChargeProtectionPolicy {

    private WindChargeProtectionPolicy() {
    }

    public static boolean shouldCancel(boolean hasRegion, boolean actorCanPushAndPull) {
        return hasRegion && !actorCanPushAndPull;
    }

    public static boolean canAffectRegion(boolean actorCanPushAndPull, boolean actorCanBuild, boolean actorHasBypass) {
        return actorCanPushAndPull && (actorCanBuild || actorHasBypass);
    }

    public static boolean canPushTarget(boolean actorTrusted, boolean regionPvp, boolean targetIsPlayer) {
        if (targetIsPlayer) {
            return regionPvp;
        }
        return actorTrusted;
    }

    public static boolean sphereIntersectsBox(double centerX, double centerY, double centerZ, double radius,
                                       double minX, double minY, double minZ,
                                       double maxX, double maxY, double maxZ) {
        double dx = Math.max(Math.max(minX - centerX, 0.0), centerX - maxX);
        double dy = Math.max(Math.max(minY - centerY, 0.0), centerY - maxY);
        double dz = Math.max(Math.max(minZ - centerZ, 0.0), centerZ - maxZ);
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }
}
