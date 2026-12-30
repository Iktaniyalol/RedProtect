package br.net.fabiozumbi12.RedProtect.Bukkit.listeners;

import br.net.fabiozumbi12.RedProtect.Bukkit.RedProtect;
import br.net.fabiozumbi12.RedProtect.Bukkit.Region;
import br.net.fabiozumbi12.RedProtect.Bukkit.region.RegionManager;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.AbstractWindCharge;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.projectiles.ProjectileSource;

public class PaperListener implements Listener {

    private Player activeWindChargeShooter;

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

    @EventHandler(priority = EventPriority.HIGH)
    public void onWindChargePrime(ExplosionPrimeEvent e) {
        activeWindChargeShooter = null;
        if (e.isCancelled()) {
            return;
        }
        if (!(e.getEntity() instanceof AbstractWindCharge charge) || !(charge.getShooter() instanceof Player shooter)) {
            return;
        }

        if (hasDeniedRegion(charge.getLocation(), shooter, e.getRadius())) {
            e.setCancelled(true);
            return;
        }
        activeWindChargeShooter = shooter;
    }

    private boolean hasDeniedRegion(Location center, Player shooter, float radius) {
        double safeRadius = Math.max(0.0, radius);
        if (!Double.isFinite(safeRadius)) {
            return true;
        }

        String world = center.getWorld().getName();
        RegionManager regionManager = RedProtect.get().getRegionManager();
        Region shooterRegion = regionManager.getTopRegion(shooter.getLocation());
        if (safeRadius > 8.0) {
            for (Region region : regionManager.getRegionsByWorld(world)) {
                if (WindChargeProtectionPolicy.sphereIntersectsBox(
                        center.getX(), center.getY(), center.getZ(), safeRadius,
                        region.getMinMbrX(), region.getMinY(), region.getMinMbrZ(),
                        region.getMaxMbrX() + 1.0, region.getMaxY() + 1.0, region.getMaxMbrZ() + 1.0)
                        && !isWindChargeAllowed(region, shooter, shooterRegion)) {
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
                    if (region != null && !isWindChargeAllowed(region, shooter, shooterRegion)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isWindChargeAllowed(Region region, Player shooter, Region shooterRegion) {
        if (region.canWindCharge(shooter)) {
            return true;
        }
        return region == shooterRegion && region.getFlagBool("pvp");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityExplode(EntityExplodeEvent e) {
        activeWindChargeShooter = null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityKnockback(EntityKnockbackEvent e) {
        if (!(e.getEntity() instanceof LivingEntity)) {
            return;
        }
        Region r = RedProtect.get().getRegionManager().getTopRegion(e.getEntity().getLocation());
        if (r == null) {
            return;
        }
        if (e.getCause() == EntityKnockbackEvent.Cause.EXPLOSION) {
            Player windChargeShooter = activeWindChargeShooter;
            if (windChargeShooter != null) {
                Entity target = e.getEntity();
                if (target.getUniqueId().equals(windChargeShooter.getUniqueId())) {
                    return;
                }
                if (WindChargeProtectionPolicy.canPushTarget(
                        r.canWindCharge(windChargeShooter),
                        r.getFlagBool("pvp"),
                        target instanceof Player)) {
                    return;
                }
            }
            if (!r.canExplode(null)) {
                e.setCancelled(true);
            }
            return;
        }
        if (e instanceof EntityPushedByEntityAttackEvent ep) {
            Entity pusher = ep.getPushedBy();
            Player attacker = resolveAttacker(pusher);
            if (attacker != null) {
                if (!r.canPushAndPull(attacker)) {
                    e.setCancelled(true);
                }
            } else if (pusher instanceof Tameable tameable && tameable.isTamed() && r.flagExists("pvp") && !r.getFlagBool("pvp")) {
                e.setCancelled(true);
            }
            return;
        }
        if (!r.canPushAndPull()) {
            e.setCancelled(true);
        }
    }

    private Player resolveAttacker(Entity entity) {
        if (entity instanceof Player p) {
            return p;
        }
        if (entity instanceof TNTPrimed tnt) {
            return resolveAttacker(tnt.getSource());
        }
        if (entity instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof Entity e) {
                return resolveAttacker(e);
            }
        }
        if (entity instanceof Tameable tameable && tameable.isTamed() && tameable.getOwnerUniqueId() != null) {
            return Bukkit.getPlayer(tameable.getOwnerUniqueId());
        }
        return null;
    }
}
