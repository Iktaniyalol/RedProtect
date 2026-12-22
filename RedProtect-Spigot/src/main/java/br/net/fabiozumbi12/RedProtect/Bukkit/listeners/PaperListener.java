package br.net.fabiozumbi12.RedProtect.Bukkit.listeners;

import br.net.fabiozumbi12.RedProtect.Bukkit.RedProtect;
import br.net.fabiozumbi12.RedProtect.Bukkit.Region;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent;
import org.bukkit.Bukkit;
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
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.projectiles.ProjectileSource;

public class PaperListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWindChargeLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity() instanceof AbstractWindCharge charge) || !(charge.getShooter() instanceof Player shooter)) {
            return;
        }

        Region r = RedProtect.get().getRegionManager().getTopRegion(shooter.getLocation());
        if (WindChargeProtectionPolicy.shouldCancel(r != null, r != null && r.canExplode(charge) && r.canPushAndPull(shooter))) {
            e.setCancelled(true);
        }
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
