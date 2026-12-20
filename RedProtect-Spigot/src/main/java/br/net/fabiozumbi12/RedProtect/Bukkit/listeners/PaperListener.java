package br.net.fabiozumbi12.RedProtect.Bukkit.listeners;

import br.net.fabiozumbi12.RedProtect.Bukkit.RedProtect;
import br.net.fabiozumbi12.RedProtect.Bukkit.Region;
import br.net.fabiozumbi12.RedProtect.Bukkit.region.RegionManager;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent;
import org.bukkit.Location;
import org.bukkit.entity.AbstractWindCharge;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;

public class PaperListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWindChargeLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity() instanceof AbstractWindCharge charge) || !(charge.getShooter() instanceof Player shooter)) {
            return;
        }

        Region r = RedProtect.get().getRegionManager().getTopRegion(shooter.getLocation());
        if (WindChargeProtectionPolicy.shouldCancel(r != null, r != null && r.canPushAndPull(shooter))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWindChargePrime(ExplosionPrimeEvent e) {
        if (!(e.getEntity() instanceof AbstractWindCharge charge) || !(charge.getShooter() instanceof Player shooter)) {
            return;
        }

        if (hasProtectedRegionInExplosion(charge.getLocation(), shooter, e.getRadius())) {
            e.setCancelled(true);
        }
    }

    private boolean hasProtectedRegionInExplosion(Location center, Player shooter, float radius) {
        double safeRadius = Math.max(0.0, radius);
        if (!Double.isFinite(safeRadius)) {
            return true;
        }

        String world = center.getWorld().getName();
        RegionManager regionManager = RedProtect.get().getRegionManager();
        if (safeRadius > 8.0) {
            for (Region region : regionManager.getRegionsByWorld(world)) {
                if (!region.canPushAndPull(shooter) && WindChargeProtectionPolicy.sphereIntersectsBox(
                        center.getX(), center.getY(), center.getZ(), safeRadius,
                        region.getMinMbrX(), region.getMinY(), region.getMinMbrZ(),
                        region.getMaxMbrX() + 1.0, region.getMaxY() + 1.0, region.getMaxMbrZ() + 1.0)) {
                    return true;
                }
            }
            return false;
        }

        int minX = (int) Math.floor(center.getX() - safeRadius);
        int maxX = (int) Math.floor(center.getX() + safeRadius);
        int minY = (int) Math.floor(center.getY() - safeRadius);
        int maxY = (int) Math.floor(center.getY() + safeRadius);
        int minZ = (int) Math.floor(center.getZ() - safeRadius);
        int maxZ = (int) Math.floor(center.getZ() + safeRadius);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (!WindChargeProtectionPolicy.sphereIntersectsBox(
                            center.getX(), center.getY(), center.getZ(), safeRadius,
                            x, y, z, x + 1.0, y + 1.0, z + 1.0)) {
                        continue;
                    }
                    Region region = regionManager.getTopRegion(world, x, y, z);
                    if (region != null && !region.canPushAndPull(shooter)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityKnockback(EntityKnockbackEvent e) {
        if (e.getEntity() instanceof LivingEntity) {
            Region r = RedProtect.get().getRegionManager().getTopRegion(e.getEntity().getLocation());
            if (r != null) {
                Player attacker = null;
                if (e instanceof EntityPushedByEntityAttackEvent ep && ep.getPushedBy() instanceof Player p) {
                    attacker = p;
                }
                if (!r.canPushAndPull(attacker)) {
                    e.setCancelled(true);
                }
            }
        }
    }
}

