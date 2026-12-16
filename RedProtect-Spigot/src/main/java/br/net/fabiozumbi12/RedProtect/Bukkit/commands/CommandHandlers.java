/*
 * Copyright (c) 2012-2024 - @FabioZumbi12
 * Last Modified: 26/11/2024 17:51
 *
 * This class is provided 'as-is', without any express or implied warranty. In no event will the authors be held liable for any
 *  damages arising from the use of this class.
 *
 * Permission is granted to anyone to use this class for any purpose, including commercial plugins, and to alter it and
 * redistribute it freely, subject to the following restrictions:
 * 1 - The origin of this class must not be misrepresented; you must not claim that you wrote the original software. If you
 * use this class in other plugins, an acknowledgment in the plugin documentation would be appreciated but is not required.
 * 2 - Altered source versions must be plainly marked as such, and must not be misrepresented as being the original class.
 * 3 - This notice may not be removed or altered from any source distribution.
 *
 * Esta classe é fornecida "como está", sem qualquer garantia expressa ou implícita. Em nenhum caso os autores serão
 * responsabilizados por quaisquer danos decorrentes do uso desta classe.
 *
 * É concedida permissão a qualquer pessoa para usar esta classe para qualquer finalidade, incluindo plugins pagos, e para
 * alterá-lo e redistribuí-lo livremente, sujeito às seguintes restrições:
 * 1 - A origem desta classe não deve ser deturpada; você não deve afirmar que escreveu a classe original. Se você usar esta
 *  classe em um plugin, uma confirmação de autoria na documentação do plugin será apreciada, mas não é necessária.
 * 2 - Versões de origem alteradas devem ser claramente marcadas como tal e não devem ser deturpadas como sendo a
 * classe original.
 * 3 - Este aviso não pode ser removido ou alterado de qualquer distribuição de origem.
 */

package br.net.fabiozumbi12.RedProtect.Bukkit.commands;

import br.net.fabiozumbi12.RedProtect.Bukkit.RedProtect;
import br.net.fabiozumbi12.RedProtect.Bukkit.Region;
import br.net.fabiozumbi12.RedProtect.Bukkit.API.RedProtectAPI;
import br.net.fabiozumbi12.RedProtect.Bukkit.API.events.DeleteRegionEvent;
import br.net.fabiozumbi12.RedProtect.Bukkit.API.events.RenameRegionEvent;
import br.net.fabiozumbi12.RedProtect.Bukkit.guis.ChestFlagGui;
import br.net.fabiozumbi12.RedProtect.Bukkit.guis.ItemFlagGui;
import br.net.fabiozumbi12.RedProtect.Bukkit.guis.MobFlagGui;
import br.net.fabiozumbi12.RedProtect.Core.config.CoreConfigManager;
import br.net.fabiozumbi12.RedProtect.Core.helpers.Replacer;
import br.net.fabiozumbi12.RedProtect.Core.region.PlayerRegion;
import br.net.fabiozumbi12.UltimateFancy.UltimateFancy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.sacredlabyrinth.phaed.simpleclans.Clan;
import net.sacredlabyrinth.phaed.simpleclans.ClanPlayer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public class CommandHandlers {
    private static boolean lockedAbort(CommandSender src, Region r) {
        if (r != null && RedProtectAPI.hookIsLocked(r)) {
            RedProtect.get().getLanguageManager().sendMessage(src, "cmdmanager.region.locked");
            return true;
        } else {
            return false;
        }
    }

    public static void handleAddLeader(CommandSender src, String sVictim, Region r) {
        if (src instanceof Player p) {
            r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
            if (r == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                return;
            }
        }

        if (RedProtect.get().getPermissionHandler().hasRegionPermLeader(src, "addleader", r)) {
            if (lockedAbort(src, r)) {
                return;
            }

            Player pVictim = RedProtect.get().getServer().getPlayer(sVictim);
            if ((pVictim == null || !pVictim.isOnline()) && !src.hasPermission("redprotect.command.admin.addleader")) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.noplayer.online").replace("{player}", sVictim));
                return;
            }

            if (!src.hasPermission("redprotect.command.admin.addleader")) {
                int claimLimit = RedProtect.get().getPermissionHandler().getPlayerClaimLimit(pVictim);

                assert pVictim != null;

                int claimused = RedProtect.get().getRegionManager().getPlayerRegions(pVictim.getUniqueId().toString(), pVictim.getWorld().getName());
                boolean claimUnlimited = RedProtect.get().getPermissionHandler().hasPerm(src, "redprotect.limits.claim.unlimited");
                if (claimused >= claimLimit && claimLimit >= 0 && !claimUnlimited) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.addleader.limit").replace("{player}", pVictim.getName()));
                    return;
                }

                int pLimit = RedProtect.get().getPermissionHandler().getPlayerBlockLimit(pVictim);
                boolean areaUnlimited = RedProtect.get().getPermissionHandler().hasPerm(pVictim, "redprotect.limits.blocks.unlimited");
                int totalArea = RedProtect.get().getRegionManager().getTotalRegionSize(pVictim.getName(), pVictim.getWorld().getName());
                int regionArea = RedProtect.get().getUtil().simuleTotalRegionSize(pVictim.getUniqueId().toString(), r);
                int actualArea = 0;
                if (regionArea > 0) {
                    actualArea = totalArea + regionArea;
                }

                if (pLimit >= 0 && actualArea > pLimit && !areaUnlimited) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.addleader.blocklimit").replace("{player}", pVictim.getName()));
                    return;
                }
            }

            if (!r.isLeader(sVictim)) {
                if (src.hasPermission("redprotect.command.admin.addleader")) {
                    r.addLeader(sVictim);
                    RedProtect.get()
                        .logger
                        .addLog("(World " + r.getWorld() + ") Player " + src.getName() + " ADDED LEADER " + sVictim + " to region " + r.getName());
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            src,
                            RedProtect.get().getLanguageManager().get("cmdmanager.region.leader.added").replace("{player}", sVictim).replace("{region}", r.getName())
                        );
                    if (pVictim != null && pVictim.isOnline() && !pVictim.equals(src)) {
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(
                                pVictim,
                                RedProtect.get()
                                    .getLanguageManager()
                                    .get("cmdmanager.region.leader.youadded")
                                    .replace("{region}", r.getName())
                                    .replace("{player}", src.getName())
                            );
                    }

                    return;
                }

                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.leader.yousendrequest").replace("{player}", pVictim.getName()));
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(
                        pVictim,
                        RedProtect.get()
                            .getLanguageManager()
                            .get("cmdmanager.region.leader.sendrequestto")
                            .replace("{region}", r.getName())
                            .replace("{player}", src.getName())
                    );
                RedProtect.get().alWait.put(pVictim, r.getID() + "@" + src.getName());
                Bukkit.getScheduler()
                    .scheduleSyncDelayedTask(
                        RedProtect.get(),
                        () -> {
                            if (RedProtect.get().alWait.containsKey(pVictim)) {
                                RedProtect.get().alWait.remove(pVictim);
                                if (src instanceof Player && ((Player)src).isOnline()) {
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .sendMessage(
                                            src,
                                            RedProtect.get().getLanguageManager().get("cmdmanager.region.leader.requestexpired").replace("{player}", pVictim.getName())
                                        );
                                }
                            }
                        },
                        (long)RedProtect.get().getConfigManager().configRoot().region_settings.leadership_request_time * 20L
                    );
            } else {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.leader.already").replace("{player}", sVictim));
            }
        } else if (src instanceof Player) {
            RedProtect.get().getLanguageManager().sendMessage(src, "no.permission");
        }
    }

    public static void handleRemoveLeader(CommandSender src, String sVictim, Region r) {
        Region rLow = null;
        Map<Integer, Region> regions = new HashMap<>();
        if (src instanceof Player p) {
            r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
            rLow = RedProtect.get().getRegionManager().getLowRegion(p.getLocation());
            regions = RedProtect.get().getRegionManager().getGroupRegion(p.getLocation());
            if (r == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                return;
            }
        }

        if (RedProtect.get().getPermissionHandler().hasRegionPermLeader(src, "removeleader", r)) {
            if (lockedAbort(src, r)) {
                return;
            }

            Player pVictim = RedProtect.get().getServer().getPlayer(sVictim);
            if (RedProtect.get().getUtil().PlayerToUUID(sVictim) == null) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.noplayer.thisname").replace("{player}", sVictim));
                return;
            }

            if (rLow != null
                && rLow != r
                && (!RedProtect.get().getPermissionHandler().hasRegionPermLeader(src, "removeleader", rLow) || regions.size() > 1 && rLow.isLeader(sVictim))) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(
                        src,
                        RedProtect.get()
                            .getLanguageManager()
                            .get("cmdmanager.region.leader.cantremove.lowregion")
                            .replace("{player}", sVictim)
                            .replace("{region}", rLow.getName())
                    );
                return;
            }

            if (r.isLeader(sVictim)) {
                if (r.leaderSize() > 1) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            src,
                            RedProtect.get().getLanguageManager().get("cmdmanager.region.admin.added").replace("{player}", sVictim).replace("{region}", r.getName())
                        );
                    r.removeLeader(sVictim);
                    RedProtect.get()
                        .logger
                        .addLog("(World " + r.getWorld() + ") Player " + src.getName() + " DEMOTED TO ADMIN " + sVictim + " to region " + r.getName());
                    if (pVictim != null && pVictim.isOnline() && !pVictim.equals(src)) {
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(
                                pVictim,
                                RedProtect.get()
                                    .getLanguageManager()
                                    .get("cmdmanager.region.leader.youdemoted")
                                    .replace("{region}", r.getName())
                                    .replace("{player}", src.getName())
                            );
                    }
                } else {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.leader.cantremove").replace("{player}", sVictim));
                }
            } else {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.leader.notleader").replace("{player}", sVictim));
            }
        } else if (src instanceof Player) {
            RedProtect.get().getLanguageManager().sendMessage(src, "no.permission");
        }
    }

    public static void handleAddAdmin(CommandSender src, String sVictim, Region r) {
        if (src instanceof Player p) {
            r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
            if (r == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                return;
            }
        }

        if (RedProtect.get().getPermissionHandler().hasRegionPermAdmin(src, "addadmin", r)) {
            if (lockedAbort(src, r)) {
                return;
            }

            Player pVictim = RedProtect.get().getServer().getPlayer(sVictim);
            if (RedProtect.get().getUtil().PlayerToUUID(sVictim) == null) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.noplayer.thisname").replace("{player}", sVictim));
                return;
            }

            if (r.isLeader(sVictim)) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.leader.already").replace("{player}", sVictim));
                return;
            }

            if (!r.isAdmin(sVictim)) {
                r.addAdmin(sVictim);
                RedProtect.get().logger.addLog("(World " + r.getWorld() + ") Player " + src.getName() + " ADDED ADMIN " + sVictim + " to region " + r.getName());
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(
                        src, RedProtect.get().getLanguageManager().get("cmdmanager.region.admin.added").replace("{player}", sVictim).replace("{region}", r.getName())
                    );
                if (pVictim != null && pVictim.isOnline() && !pVictim.equals(src)) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            pVictim,
                            RedProtect.get()
                                .getLanguageManager()
                                .get("cmdmanager.region.admin.youadded")
                                .replace("{region}", r.getName())
                                .replace("{player}", src.getName())
                        );
                }
            } else {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.admin.already").replace("{player}", sVictim));
            }
        } else if (src instanceof Player) {
            RedProtect.get().getLanguageManager().sendMessage(src, "no.permission");
        }
    }

    public static void handleRemoveAdmin(CommandSender src, String sVictim, Region r) {
        if (src instanceof Player p) {
            r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
            if (r == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                return;
            }
        }

        if (RedProtect.get().getPermissionHandler().hasRegionPermAdmin(src, "removeadmin", r)) {
            if (lockedAbort(src, r)) {
                return;
            }

            Player pVictim = RedProtect.get().getServer().getPlayer(sVictim);
            if (RedProtect.get().getUtil().PlayerToUUID(sVictim) == null) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.noplayer.thisname").replace("{player}", sVictim));
                return;
            }

            if (r.isAdmin(sVictim)) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(
                        src,
                        RedProtect.get().getLanguageManager().get("cmdmanager.region.member.added").replace("{player}", sVictim).replace("{region}", r.getName())
                    );
                r.removeAdmin(sVictim);
                RedProtect.get()
                    .logger
                    .addLog("(World " + r.getWorld() + ") Player " + src.getName() + " DEMOTED TO MEMBER " + sVictim + " to region " + r.getName());
                if (pVictim != null && pVictim.isOnline() && !pVictim.equals(src)) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            pVictim,
                            RedProtect.get()
                                .getLanguageManager()
                                .get("cmdmanager.region.admin.youdemoted")
                                .replace("{region}", r.getName())
                                .replace("{player}", src.getName())
                        );
                }
            } else {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.admin.notadmin").replace("{player}", sVictim));
            }
        } else if (src instanceof Player) {
            RedProtect.get().getLanguageManager().sendMessage(src, "no.permission");
        }
    }

    public static void handleAddMember(CommandSender src, String sVictim, Region r) {
        if (src instanceof Player p) {
            r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
            if (r == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                return;
            }
        }

        if (RedProtect.get().getPermissionHandler().hasRegionPermAdmin(src, "addmember", r)) {
            if (lockedAbort(src, r)) {
                return;
            }

            if (RedProtect.get().getUtil().PlayerToUUID(sVictim) == null) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.noplayer.thisname").replace("{player}", sVictim));
                return;
            }

            Player pVictim = RedProtect.get().getServer().getPlayer(sVictim);
            if (r.isLeader(sVictim)) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.leader.already").replace("{player}", sVictim));
                return;
            }

            if (r.isAdmin(sVictim)) {
                r.addMember(sVictim);
                RedProtect.get().logger.addLog("(World " + r.getWorld() + ") Player " + src.getName() + " ADDED MEMBER " + sVictim + " to region " + r.getName());
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(
                        src,
                        RedProtect.get().getLanguageManager().get("cmdmanager.region.member.demoted").replace("{player}", sVictim).replace("{region}", r.getName())
                    );
                if (pVictim != null && pVictim.isOnline()) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            pVictim,
                            RedProtect.get()
                                .getLanguageManager()
                                .get("cmdmanager.region.admin.youdemoted")
                                .replace("{region}", r.getName())
                                .replace("{player}", src.getName())
                        );
                }
            } else if (!r.isMember(sVictim)) {
                r.addMember(sVictim);
                RedProtect.get().logger.addLog("(World " + r.getWorld() + ") Player " + src.getName() + " ADDED MEMBER " + sVictim + " to region " + r.getName());
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(
                        src,
                        RedProtect.get().getLanguageManager().get("cmdmanager.region.member.added").replace("{player}", sVictim).replace("{region}", r.getName())
                    );
                if (pVictim != null && pVictim.isOnline() && !pVictim.equals(src)) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            pVictim,
                            RedProtect.get()
                                .getLanguageManager()
                                .get("cmdmanager.region.member.youadded")
                                .replace("{region}", r.getName())
                                .replace("{player}", src.getName())
                        );
                }
            } else {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.member.already").replace("{player}", sVictim));
            }
        } else if (src instanceof Player) {
            RedProtect.get().getLanguageManager().sendMessage(src, "no.permission");
        }
    }

    public static void handleRemoveMember(CommandSender src, String sVictim, Region r) {
        if (src instanceof Player p) {
            r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
            if (r == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                return;
            }
        }

        if (RedProtect.get().getPermissionHandler().hasRegionPermAdmin(src, "removemember", r)) {
            if (lockedAbort(src, r)) {
                return;
            }

            Player pVictim = RedProtect.get().getServer().getPlayer(sVictim);
            if (RedProtect.get().getUtil().PlayerToUUID(sVictim) == null) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.noplayer.thisname").replace("{player}", sVictim));
                return;
            }

            if ((r.isMember(sVictim) || r.isAdmin(sVictim)) && !r.isLeader(sVictim)) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(
                        src,
                        RedProtect.get().getLanguageManager().get("cmdmanager.region.member.removed").replace("{player}", sVictim).replace("{region}", r.getName())
                    );
                r.removeMember(sVictim);
                RedProtect.get().logger.addLog("(World " + r.getWorld() + ") Player " + src.getName() + " REMOVED MEMBER " + sVictim + " to region " + r.getName());
                if (pVictim != null && pVictim.isOnline() && !pVictim.equals(src)) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            pVictim,
                            RedProtect.get()
                                .getLanguageManager()
                                .get("cmdmanager.region.member.youremoved")
                                .replace("{region}", r.getName())
                                .replace("{player}", src.getName())
                        );
                }
            } else {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(src, RedProtect.get().getLanguageManager().get("cmdmanager.region.member.notmember").replace("{player}", sVictim));
            }
        } else if (src instanceof Player) {
            RedProtect.get().getLanguageManager().sendMessage(src, "no.permission");
        }
    }

    public static void handleDelete(Player p) {
        Region r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
        if (RedProtect.get().getPermissionHandler().hasRegionPermLeader(p, "delete", r)) {
            if (r == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                return;
            }

            if (lockedAbort(p, r)) {
                return;
            }

            int claims = RedProtect.get().getConfigManager().configRoot().region_settings.can_delete_first_home_after_claims;
            if (!r.canDelete()
                && (claims == -1 || RedProtect.get().getRegionManager().getPlayerRegions(p.getUniqueId().toString(), p.getWorld().getName()) < claims)
                && !p.hasPermission("redprotect.bypass")) {
                if (claims != -1) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.cantdeletefirst-claims").replace("{claims}", claims + ""));
                } else {
                    RedProtect.get().getLanguageManager().sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.cantdeletefirst"));
                }

                return;
            }

            DeleteRegionEvent event = new DeleteRegionEvent(r, p);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }

            String rname = r.getName();
            String w = r.getWorld();
            RedProtect.get().getRegionManager().remove(r, w);
            RedProtect.get()
                .getLanguageManager()
                .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.deleted").replace("{region}", rname));
            RedProtect.get().logger.addLog("(World " + w + ") Player " + p.getName() + " REMOVED region " + rname);
        } else {
            RedProtect.get().getLanguageManager().sendMessage(p, "no.permission");
        }
    }

    public static void handleDeleteConsole(String rname, String world) {
        Region r = null;
        if (world != null && !world.isEmpty()) {
            if (Bukkit.getWorld(world) == null) {
                RedProtect.get().logger.warning("(Console) Invalid world: " + world);
                return;
            }
            r = RedProtect.get().getRegionManager().getRegion(rname, world);
        } else {
            for (World w : Bukkit.getWorlds()) {
                Region rr = RedProtect.get().getRegionManager().getRegion(rname, w.getName());
                if (rr != null) {
                    if (r != null) {
                        RedProtect.get().logger.warning("(Console) Region " + rname + " exists in more than one world, specify the world");
                        return;
                    }
                    r = rr;
                }
            }
        }
        if (r == null) {
            RedProtect.get().logger.warning("(Console) Region not found: " + rname);
            return;
        }
        DeleteRegionEvent event = new DeleteRegionEvent(r, null);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            RedProtect.get().logger.warning("(Console) Delete of " + rname + " cancelled by another plugin");
            return;
        }
        RedProtect.get().getRegionManager().remove(r, r.getWorld());
        RedProtect.get().logger.addLog("(Console) REMOVED region " + rname + " in world " + r.getWorld());
        RedProtect.get().logger.success("Region " + rname + " removed from world " + r.getWorld());
    }

    public static void handleDeleteName(Player p, String rname, String world) {
        Region r = RedProtect.get().getRegionManager().getRegion(rname, p.getWorld().getName());
        if (!world.isEmpty()) {
            if (Bukkit.getWorld(world) == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.invalidworld");
                return;
            }

            r = RedProtect.get().getRegionManager().getRegion(rname, world);
        }

        if (RedProtect.get().getPermissionHandler().hasRegionPermLeader(p, "delete", r)) {
            if (r == null) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.doesntexist.named").replace("{region}", rname));
                return;
            }

            if (lockedAbort(p, r)) {
                return;
            }

            int claims = RedProtect.get().getConfigManager().configRoot().region_settings.can_delete_first_home_after_claims;
            if (!r.canDelete()
                && (claims == -1 || RedProtect.get().getRegionManager().getPlayerRegions(p.getUniqueId().toString(), p.getWorld().getName()) < claims)
                && !p.hasPermission("redprotect.bypass")) {
                if (claims != -1) {
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.cantdeletefirst-claims").replace("{claims}", claims + ""));
                } else {
                    RedProtect.get().getLanguageManager().sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.cantdeletefirst"));
                }

                return;
            }

            DeleteRegionEvent event = new DeleteRegionEvent(r, p);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }

            RedProtect.get().getRegionManager().remove(r, r.getWorld());
            RedProtect.get()
                .getLanguageManager()
                .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.deleted").replace("{region}", rname));
            RedProtect.get().logger.addLog("(World " + world + ") Player " + p.getName() + " REMOVED region " + rname);
        } else {
            RedProtect.get().getLanguageManager().sendMessage(p, "no.permission");
        }
    }

    public static void handleRename(Player p, String newName) {
        Region r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
        if (RedProtect.get().getPermissionHandler().hasRegionPermLeader(p, "rename", r)) {
            if (r == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                return;
            }

            if (lockedAbort(p, r)) {
                return;
            }

            newName = RedProtect.get().getUtil().fixRegionName(p, newName);
            if (newName == null) {
                return;
            }

            RenameRegionEvent event = new RenameRegionEvent(r, newName, r.getName(), p);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }

            String oldname = event.getOldName();
            newName = event.getNewName();
            Region newRegion = RedProtect.get().getRegionManager().renameRegion(newName, r);
            RedProtect.get()
                .getLanguageManager()
                .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.rename.newname").replace("{region}", newRegion.getName()));
            RedProtect.get().logger.addLog("(World " + r.getWorld() + ") Player " + p.getName() + " RENAMED region " + oldname + " to " + newRegion.getName());
        } else {
            RedProtect.get().getLanguageManager().sendMessage(p, "no.permission");
        }
    }

    public static void handlePrioritySingle(Player p, int prior, String region) {
        Region r = RedProtect.get().getRegionManager().getRegion(region, p.getWorld().getName());
        if (!lockedAbort(p, r)) {
            if (RedProtect.get().getPermissionHandler().hasRegionPermLeader(p, "priority", r)) {
                if (r != null) {
                    r.setPrior(prior);
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            p,
                            RedProtect.get()
                                .getLanguageManager()
                                .get("cmdmanager.region.priority.set")
                                .replace("{region}", r.getName())
                                .replace("{value}", prior + "")
                        );
                    RedProtect.get().logger.addLog("(World " + r.getWorld() + ") Player " + p.getName() + " SET PRIORITY of region " + r.getName() + " to " + prior);
                } else {
                    RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                }
            }
        }
    }

    public static void handlePriority(Player p, int prior) {
        Region r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
        if (!lockedAbort(p, r)) {
            if (RedProtect.get().getPermissionHandler().hasRegionPermLeader(p, "priority", r)) {
                if (r != null) {
                    r.setPrior(prior);
                    RedProtect.get()
                        .getLanguageManager()
                        .sendMessage(
                            p,
                            RedProtect.get()
                                .getLanguageManager()
                                .get("cmdmanager.region.priority.set")
                                .replace("{region}", r.getName())
                                .replace("{value}", prior + "")
                        );
                    RedProtect.get().logger.addLog("(World " + r.getWorld() + ") Player " + p.getName() + " SET PRIORITY of region " + r.getName() + " to " + prior);
                } else {
                    RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                }
            }
        }
    }

    public static void handleInfoTop(Player p) {
        Region r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
        if (r == null) {
            RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.doesntexist");
        } else {
            Map<Integer, Region> groupr = RedProtect.get().getRegionManager().getGroupRegion(p.getLocation());
            if (RedProtect.get().getPermissionHandler().hasRegionPermAdmin(p, "info", r)) {
                p.sendMessage(RedProtect.get().getLanguageManager().get("cmdmanager.region.info.header").replace("{region}", r.getName()));
                p.sendMessage(r.info());
                if (groupr.size() > 1) {
                    p.sendMessage(RedProtect.get().getLanguageManager().get("cmdmanager.moreregions"));

                    for (Region regs : groupr.values()) {
                        if (regs != r) {
                            p.sendMessage(
                                RedProtect.get()
                                    .getLanguageManager()
                                    .get("cmdmanager.moreregions.entry")
                                    .replace("{region}", regs.getName())
                                    .replace("{priority}", regs.getPrior() + "")
                            );
                        }
                    }
                }
            } else {
                sendBriefInfo(p, r);
            }
        }
    }

    private static void sendBriefInfo(Player p, Region r) {
        p.sendMessage(RedProtect.get().getLanguageManager().get("playerlistener.region.entered").replace("{region}", r.getName()).replace("{leaders}", r.getLeadersDesc()));
    }


    public static void handleInfo(Player p, String region, String world) {
        Region r = RedProtect.get().getRegionManager().getRegion(region, p.getWorld().getName());
        if (!world.isEmpty()) {
            if (Bukkit.getWorld(world) == null) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.invalidworld");
                return;
            }

            r = RedProtect.get().getRegionManager().getRegion(region, world);
        }

        if (r == null) {
            RedProtect.get()
                .getLanguageManager()
                .sendMessage(p, RedProtect.get().getLanguageManager().get("correct.usage.invalid-region").replace("{region}", region));
        } else {
            if (!RedProtect.get().getPermissionHandler().hasRegionPermAdmin(p, "info", r)
                && !RedProtect.get().getPermissionHandler().hasRegionPermMember(p, "info", r)) {
                sendBriefInfo(p, r);
            } else {
                p.sendMessage(RedProtect.get().getLanguageManager().get("cmdmanager.region.info.header").replace("{region}", r.getName()));
                p.sendMessage(r.info());
            }
        }
    }

    public static void handletp(CommandSender sender, String rname, String wname, Player play) {
        World w = RedProtect.get().getServer().getWorld(wname);
        if (w == null) {
            RedProtect.get().getLanguageManager().sendMessage(sender, "cmdmanager.region.invalidworld");
        } else {
            Region region = RedProtect.get().getRegionManager().getRegion(rname, w.getName());
            if (region == null) {
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(sender, RedProtect.get().getLanguageManager().get("cmdmanager.region.doesntexist.named").replace("{region}", rname));
            } else {
                if (play == null) {
                    if (sender instanceof Player && !RedProtect.get().getPermissionHandler().hasRegionPermMember((Player)sender, "teleport", region)) {
                        RedProtect.get().getLanguageManager().sendMessage(sender, "no.permission");
                        return;
                    }
                } else if (!RedProtect.get().getPermissionHandler().hasPerm(sender, "redprotect.command.admin.teleport")) {
                    RedProtect.get().getLanguageManager().sendMessage(sender, "no.permission");
                    return;
                }

                Location loc = null;
                if (region.getTPPoint() != null) {
                    loc = region.getTPPoint();
                    loc.setX((double)loc.getBlockX() + 0.5);
                    loc.setZ((double)loc.getBlockZ() + 0.5);
                } else {
                    int limit = w.getMaxHeight();
                    if (w.getEnvironment().equals(Environment.NETHER)) {
                        limit = 124;
                    }

                    for (int i = limit; i > 0; i--) {
                        Material mat = w.getBlockAt(region.getCenterX(), i, region.getCenterZ()).getType();
                        Material mat1 = w.getBlockAt(region.getCenterX(), i + 1, region.getCenterZ()).getType();
                        Material mat2 = w.getBlockAt(region.getCenterX(), i + 2, region.getCenterZ()).getType();
                        if (!mat.name().contains("LAVA") && !mat.equals(Material.AIR) && mat1.equals(Material.AIR) && mat2.equals(Material.AIR)) {
                            loc = new Location(w, (double)region.getCenterX() + 0.5, (double)(i + 1), (double)region.getCenterZ() + 0.5);
                            break;
                        }
                    }
                }

                if (loc != null) {
                    if (play != null) {
                        if (RedProtect.get().hooks.checkEss() && sender instanceof Player) {
                            RedProtect.get().hooks.pless.getUser(sender).setLastLocation();
                        }

                        play.teleport(loc);
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(play, RedProtect.get().getLanguageManager().get("cmdmanager.region.teleport").replace("{region}", rname));
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(sender, RedProtect.get().getLanguageManager().get("cmdmanager.region.tpother").replace("{region}", rname));
                    } else if (sender instanceof Player) {
                        tpWait((Player)sender, loc, rname);
                    }
                }
            }
        }
    }

    private static void tpWait(Player p, Location loc, String rname) {
        if (p.hasPermission("redprotect.command.admin.teleport")) {
            p.teleport(loc);
        } else {
            int delay = RedProtect.get().getConfigManager().configRoot().region_settings.teleport_time;
            if (delay < 1) {
                p.teleport(loc);
                RedProtect.get()
                    .getLanguageManager()
                    .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.teleport").replace("{region}", rname));
            } else {
                if (!RedProtect.get().tpWait.contains(p.getName())) {
                    RedProtect.get().tpWait.add(p.getName());
                    RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.tpdontmove");
                    Bukkit.getScheduler()
                        .scheduleSyncDelayedTask(
                            RedProtect.get(),
                            () -> {
                                if (RedProtect.get().tpWait.contains(p.getName())) {
                                    RedProtect.get().tpWait.remove(p.getName());
                                    if (RedProtect.get().hooks.checkEss()) {
                                        RedProtect.get().hooks.pless.getUser(p).setLastLocation();
                                    }

                                    p.teleport(loc);
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.teleport").replace("{region}", rname));
                                }
                            },
                            (long)delay * 20L
                        );
                } else {
                    RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.tpneedwait");
                }
            }
        }
    }

    public static void handleWelcome(Player p, String wMessage) {
        Region r = RedProtect.get().getRegionManager().getTopRegion(p.getLocation());
        if (!lockedAbort(p, r)) {
            if (RedProtect.get().getPermissionHandler().hasRegionPermAdmin(p, "welcome", r)) {
                if (r != null) {
                    switch (wMessage) {
                        case "":
                            RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.welcomeoff");
                            break;
                        case "hide ":
                            RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.welcomehide");
                            break;
                        default:
                            RedProtect.get()
                                .getLanguageManager()
                                .sendMessage(
                                    p,
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .get("cmdmanager.region.welcomeset")
                                        .replace("{value}", ChatColor.translateAlternateColorCodes('&', wMessage))
                                );
                    }

                    r.setWelcome(wMessage);
                    RedProtect.get()
                        .logger
                        .addLog("(World " + r.getWorld() + ") Player " + p.getName() + " SET WELCOME of region " + r.getName() + " to " + wMessage);
                } else {
                    RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
                }
            } else {
                RedProtect.get().getLanguageManager().sendMessage(p, "no.permission");
            }
        }
    }

    public static void handleList(Player p, String uuid, int Page) {
        if (RedProtect.get().getPermissionHandler().hasPerm(p, "redprotect.command.admin.list")) {
            getRegionforList(p, uuid, Page);
        } else if (RedProtect.get().getPermissionHandler().hasPerm(p, "redprotect.command.list")
            && RedProtect.get().getUtil().PlayerToUUID(p.getName()).equalsIgnoreCase(uuid)) {
            getRegionforList(p, uuid, Page);
        } else {
            RedProtect.get().getLanguageManager().sendMessage(p, "no.permission");
        }
    }

    public static void getRegionforList(CommandSender sender, String uuid, int nPage) {
        Bukkit.getScheduler()
            .runTaskAsynchronously(
                RedProtect.get(),
                () -> {
                    boolean self = sender instanceof Player && ((Player)sender).getUniqueId().toString().equalsIgnoreCase(uuid);
                    List<Region> flat = new ArrayList<>();
                    Set<String> seenIds = new HashSet<>();
                    for (World w : Bukkit.getWorlds()) {
                        for (Region r : RedProtect.get().getRegionManager().getRegions(uuid, w.getName())) {
                            if (seenIds.add(r.getID())) {
                                flat.add(r);
                            }
                        }
                    }
                    for (World w : Bukkit.getWorlds()) {
                        for (Region r : RedProtect.get().getRegionManager().getMemberRegions(uuid, w.getName())) {
                            if (seenIds.add(r.getID())) {
                                flat.add(r);
                            }
                        }
                    }
                    if (flat.isEmpty()) {
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(sender, RedProtect.get().getLanguageManager().get(self ? "cmdmanager.player.younoregions" : "cmdmanager.player.noregions"));
                    } else {
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(
                                sender,
                                RedProtect.get()
                                    .getLanguageManager()
                                    .get(self ? "cmdmanager.region.own.list" : "cmdmanager.region.created.list")
                                    .replace("{player}", RedProtect.get().getUtil().UUIDtoPlayer(uuid))
                            );

                        int perPage = RedProtect.get().getConfigManager().configRoot().region_settings.region_list.region_per_page;
                        int pages = Math.max(1, (flat.size() + perPage - 1) / perPage);
                        int page = Math.min(Math.max(nPage, 1), pages);
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(
                                sender,
                                RedProtect.get()
                                    .getLanguageManager()
                                    .get("cmdmanager.region.listpage.header")
                                    .replace("{page}", page + "")
                                    .replace("{pages}", pages + "")
                            );
                        boolean canTp = RedProtect.get().getConfigManager().configRoot().region_settings.region_list.hover_and_click_teleport
                            && RedProtect.get().getPermissionHandler().hasRegionPermAdmin(sender, "teleport", null);
                        UltimateFancy fancy = new UltimateFancy(RedProtect.get());
                        int min = (page - 1) * perPage;
                        int max = Math.min(min + perPage, flat.size());

                        for (int i = min; i < max; i++) {
                            Region r = flat.get(i);
                            String entry = RedProtect.get()
                                .getLanguageManager()
                                .get(r.isLeader(uuid) ? "cmdmanager.region.list.entry" : "cmdmanager.region.list.entry.member")
                                .replace("{name}", r.getName())
                                .replace("{world}", r.getWorld())
                                .replace("{area}", RedProtect.get().getUtil().simuleTotalRegionSize(RedProtect.get().getUtil().PlayerToUUID(uuid), r) + "");
                            if (canTp) {
                                fancy.text((i > min ? "\n" : "") + entry)
                                    .hoverShowText(RedProtect.get().getLanguageManager().get("cmdmanager.list.hover").replace("{region}", r.getName()))
                                    .clickRunCmd("/rp " + getCmd("teleport") + " " + r.getName() + " " + r.getWorld())
                                    .next();
                            } else {
                                fancy.textAndNext((i > min ? "\n" : "") + entry);
                            }
                        }

                        if (page < pages) {
                            String next = "/rg list " + RedProtect.get().getUtil().UUIDtoPlayer(uuid) + " " + (page + 1);
                            fancy.text(
                                    "\n"
                                        + RedProtect.get()
                                            .getLanguageManager()
                                            .get("cmdmanager.region.listpage.more")
                                            .replace("{player}", RedProtect.get().getUtil().UUIDtoPlayer(uuid) + " " + (page + 1))
                                )
                                .clickRunCmd(next)
                                .hoverShowText(RedProtect.get().getLanguageManager().get("general.color") + next + "§r");
                        }

                        fancy.send(sender);
                    }
                }
            );
    }

    public static void handleFlag(Player p, String flag, String value, Region r) {
        if (checkCmd(flag, "help")) {
            sendFlagHelp(p);
        } else if (r == null) {
            RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.todo.that");
        } else if (!lockedAbort(p, r)) {
            Object objflag = RedProtect.get().getUtil().parseObject(value);
            if ((
                    !RedProtect.get().getPermissionHandler().canSetFlag(p, flag)
                        || !RedProtect.get().getConfigManager().configRoot().flags.containsKey(flag) && !CoreConfigManager.ADMIN_FLAGS.contains(flag)
                )
                && !flag.equalsIgnoreCase("info")) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.flag.noperm");
            } else if (!r.isAdmin(p) && !r.isLeader(p) && !RedProtect.get().getPermissionHandler().hasPerm(p, "redprotect.command.admin.flag")) {
                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.flag.nopermregion");
            } else {
                if (checkCmd(flag, "info")) {
                    p.sendMessage(RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.values"));
                    p.sendMessage(r.getFlagInfo());
                    return;
                }

                if (value.equalsIgnoreCase("remove")) {
                    if (CoreConfigManager.ADMIN_FLAGS.contains(flag) && r.getFlags().containsKey(flag)) {
                        r.removeFlag(flag);
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(
                                p, RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.removed").replace("{flag}", flag).replace("{region}", r.getName())
                            );
                        RedProtect.get().logger.addLog("(World " + r.getWorld() + ") Player " + p.getName() + " REMOVED FLAG " + flag + " of region " + r.getName());
                    } else {
                        RedProtect.get()
                            .getLanguageManager()
                            .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.notset").replace("{flag}", flag));
                    }

                    return;
                }

                if (!value.isEmpty()) {
                    if (RedProtect.get().getConfigManager().getDefFlagsValues().containsKey(flag) && !CoreConfigManager.ADMIN_FLAGS.contains(flag)) {
                        if (flag.equalsIgnoreCase("clan")) {
                            if (RedProtect.get().hooks.checkSC() && RedProtect.get().getPermissionHandler().hasPerm(p, "redprotect.flag.admin.clan")) {
                                if (!RedProtect.get().hooks.clanManager.isClan(value)) {
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.invalidclan").replace("{tag}", value));
                                    return;
                                }

                                Clan clan = RedProtect.get().hooks.clanManager.getClan(value);
                                if (!clan.isLeader(p)) {
                                    RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.flag.clancommand");
                                    return;
                                }

                                if (r.setFlag(p, flag, value)) {
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .sendMessage(
                                            p,
                                            RedProtect.get()
                                                .getLanguageManager()
                                                .get("cmdmanager.region.flag.set")
                                                .replace("{flag}", "'" + flag + "'")
                                                .replace("{value}", r.getFlagString(flag))
                                        );
                                    RedProtect.get()
                                        .logger
                                        .addLog(
                                            "(World "
                                                + r.getWorld()
                                                + ") Player "
                                                + p.getName()
                                                + " SET FLAG "
                                                + flag
                                                + " of region "
                                                + r.getName()
                                                + " to "
                                                + r.getFlagString(flag)
                                        );
                                }

                                return;
                            }

                            sendFlagHelp(p);
                            return;
                        }

                        if (objflag instanceof Boolean) {
                            if (r.setFlag(p, flag, objflag)) {
                                RedProtect.get()
                                    .getLanguageManager()
                                    .sendMessage(
                                        p,
                                        RedProtect.get()
                                            .getLanguageManager()
                                            .get("cmdmanager.region.flag.set")
                                            .replace("{flag}", "'" + flag + "'")
                                            .replace("{value}", r.getFlagBool(flag) + "")
                                    );
                                RedProtect.get()
                                    .logger
                                    .addLog(
                                        "(World "
                                            + r.getWorld()
                                            + ") Player "
                                            + p.getName()
                                            + " SET FLAG "
                                            + flag
                                            + " of region "
                                            + r.getName()
                                            + " to "
                                            + r.getFlagString(flag)
                                    );
                            }
                        } else if (!flag.equalsIgnoreCase("chest") && !flag.equalsIgnoreCase("spawn-animals") && !flag.equalsIgnoreCase("spawn-monsters")) {
                            RedProtect.get()
                                .getLanguageManager()
                                .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.usage").replace("{cmd}", getCmd("flag")));
                        } else if (r.setFlag(p, flag, value)) {
                            RedProtect.get()
                                .getLanguageManager()
                                .sendMessage(
                                    p,
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .get("cmdmanager.region.flag.set")
                                        .replace("{flag}", "'" + flag + "'")
                                        .replace("{value}", r.getFlagString(flag))
                                );
                            RedProtect.get()
                                .logger
                                .addLog(
                                    "(World "
                                        + r.getWorld()
                                        + ") Player "
                                        + p.getName()
                                        + " SET FLAG "
                                        + flag
                                        + " of region "
                                        + r.getName()
                                        + " to "
                                        + r.getFlagString(flag)
                                );
                        }

                        return;
                    }

                    if (CoreConfigManager.ADMIN_FLAGS.contains(flag)) {
                        if (!validate(flag, objflag)) {
                            SendFlagUsageMessage(p, flag);
                            return;
                        }

                        if (r.setFlag(p, flag, objflag)) {
                            RedProtect.get()
                                .getLanguageManager()
                                .sendMessage(
                                    p,
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .get("cmdmanager.region.flag.set")
                                        .replace("{flag}", "'" + flag + "'")
                                        .replace("{value}", r.getFlagString(flag))
                                );
                            RedProtect.get()
                                .logger
                                .addLog(
                                    "(World "
                                        + r.getWorld()
                                        + ") Player "
                                        + p.getName()
                                        + " SET FLAG "
                                        + flag
                                        + " of region "
                                        + r.getName()
                                        + " to "
                                        + r.getFlagString(flag)
                                );
                        }

                        return;
                    }

                    sendFlagHelp(p);
                } else {
                    if (flag.equalsIgnoreCase("clan")) {
                        if (RedProtect.get().hooks.checkSC()) {
                            ClanPlayer clanx = RedProtect.get().hooks.clanManager.getClanPlayer(p);
                            if (clanx == null) {
                                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.flag.haveclan");
                                return;
                            }

                            if (!clanx.isLeader()) {
                                RedProtect.get().getLanguageManager().sendMessage(p, "cmdmanager.region.flag.clancommand");
                                return;
                            }

                            if (r.getFlagString(flag).equalsIgnoreCase("")) {
                                if (r.setFlag(p, flag, clanx.getTag())) {
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .sendMessage(
                                            p,
                                            RedProtect.get()
                                                .getLanguageManager()
                                                .get("cmdmanager.region.flag.setclan")
                                                .replace("{clan}", "'" + clanx.getClan().getColorTag() + "'")
                                        );
                                }
                            } else {
                                RedProtect.get()
                                    .getLanguageManager()
                                    .sendMessage(
                                        p,
                                        RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.denyclan").replace("{clan}", "'" + r.getFlagString(flag) + "'")
                                    );
                                r.setFlag(p, flag, "");
                            }

                            RedProtect.get()
                                .logger
                                .addLog(
                                    "(World "
                                        + r.getWorld()
                                        + ") Player "
                                        + p.getName()
                                        + " SET FLAG "
                                        + flag
                                        + " of region "
                                        + r.getName()
                                        + " to "
                                        + r.getFlagString(flag)
                                );
                            return;
                        }

                        sendFlagHelp(p);
                        return;
                    }

                    if (RedProtect.get().getPermissionHandler().hasPerm(p, "redprotect.flag.item-gui")
                        && (
                            flag.equalsIgnoreCase("deny-enter-items")
                                || flag.equalsIgnoreCase("allow-enter-items")
                                || flag.equalsIgnoreCase("allow-place")
                                || flag.equalsIgnoreCase("allow-break")
                                || flag.equalsIgnoreCase("deny-place")
                                || flag.equalsIgnoreCase("deny-break")
                        )) {
                        ItemFlagGui itemGui = new ItemFlagGui(p, r, flag);
                        itemGui.open();
                        return;
                    }

                    if (RedProtect.get().getPermissionHandler().hasPerm(p, "redprotect.flag.spawn-mob-gui")
                        && (flag.equalsIgnoreCase("spawn-animals") || flag.equalsIgnoreCase("spawn-monsters"))) {
                        MobFlagGui mobFlagGui = new MobFlagGui(p, r, flag);
                        mobFlagGui.open();
                        return;
                    }

                    if (RedProtect.get().getPermissionHandler().hasPerm(p, "redprotect.flag.chest-gui") && flag.equalsIgnoreCase("chest")) {
                        ChestFlagGui chestFlagGui = new ChestFlagGui(p, r, flag);
                        chestFlagGui.open();
                        return;
                    }

                    if (RedProtect.get().getConfigManager().getDefFlagsValues().containsKey(flag)) {
                        if (r.setFlag(p, flag, !r.getFlagBool(flag))) {
                            RedProtect.get()
                                .getLanguageManager()
                                .sendMessage(
                                    p,
                                    RedProtect.get()
                                        .getLanguageManager()
                                        .get("cmdmanager.region.flag.set")
                                        .replace("{flag}", "'" + flag + "'")
                                        .replace("{value}", r.getFlagBool(flag) + "")
                                );
                            RedProtect.get()
                                .logger
                                .addLog(
                                    "(World "
                                        + r.getWorld()
                                        + ") Player "
                                        + p.getName()
                                        + " SET FLAG "
                                        + flag
                                        + " of region "
                                        + r.getName()
                                        + " to "
                                        + r.getFlagString(flag)
                                );
                        }
                    } else {
                        if (CoreConfigManager.ADMIN_FLAGS.contains(flag)) {
                            SendFlagUsageMessage(p, flag);
                        } else {
                            RedProtect.get()
                                .getLanguageManager()
                                .sendMessage(p, RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.usage").replace("{cmd}", getCmd("flag")));
                        }

                        sendFlagHelp(p);
                    }
                }
            }
        }
    }

    private static void SendFlagUsageMessage(Player p, String flag) {
        String message;
        if (!flag.equalsIgnoreCase("effects")
            && !flag.equalsIgnoreCase("allow-enter-items")
            && !flag.equalsIgnoreCase("deny-exit-items")
            && !flag.equalsIgnoreCase("deny-enter-items")
            && !flag.equalsIgnoreCase("gamemode")
            && !flag.equalsIgnoreCase("allow-cmds")
            && !flag.equalsIgnoreCase("deny-cmds")
            && !flag.equalsIgnoreCase("allow-break")
            && !flag.equalsIgnoreCase("allow-place")
            && !flag.equalsIgnoreCase("deny-break")
            && !flag.equalsIgnoreCase("deny-place")
            && !flag.equalsIgnoreCase("set-portal")
            && !flag.equalsIgnoreCase("respawn-location")
            && !flag.equalsIgnoreCase("particles")
            && !flag.equalsIgnoreCase("spawn-animals")
            && !flag.equalsIgnoreCase("spawn-monsters")
            && !flag.equalsIgnoreCase("cmd-onhealth")) {
            message = RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.usagetruefalse").replace("{flag}", flag);
        } else {
            message = RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.usage" + flag);
        }

        p.sendMessage(message.replace("{cmd}", getCmd("flag")));
    }

    private static void sendFlagHelp(Player p) {
        p.sendMessage(RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.helpheader"));
        p.sendMessage(
            RedProtect.get()
                .getLanguageManager()
                .get("cmdmanager.region.flag.list")
                .replace("{flags}", String.join(", ", RedProtect.get().getConfigManager().getDefFlags()))
        );
        StringBuilder sb = new StringBuilder();

        for (String flag : CoreConfigManager.ADMIN_FLAGS) {
            if (RedProtect.get().getPermissionHandler().hasPerm(p, "redprotect.command.admin.flag")) {
                sb.append(flag).append(", ");
            }
        }

        if (sb.length() > 1) {
            p.sendMessage(RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.admlist").replace("{flags}", sb.substring(0, sb.length() - 2)));
        }
    }

    private static boolean validate(String flag, Object value) {
        if ((
                flag.equalsIgnoreCase("forcefly")
                    || flag.equalsIgnoreCase("can-death")
                    || flag.equalsIgnoreCase("can-pickup")
                    || flag.equalsIgnoreCase("can-drop")
                    || flag.equalsIgnoreCase("keep-inventory")
                    || flag.equalsIgnoreCase("keep-levels")
                    || flag.equalsIgnoreCase("allow-fly")
                    || flag.equalsIgnoreCase("door")
                    || flag.equalsIgnoreCase("button")
                    || flag.equalsIgnoreCase("lever")
                    || flag.equalsIgnoreCase("pvp")
                    || flag.equalsIgnoreCase("player-damage")
                    || flag.equalsIgnoreCase("can-hunger")
                    || flag.equalsIgnoreCase("can-projectiles")
                    || flag.equalsIgnoreCase("can-pet")
                    || flag.equalsIgnoreCase("portal-enter")
                    || flag.equalsIgnoreCase("allow-create-portal")
                    || flag.equalsIgnoreCase("allow-mod")
                    || flag.equalsIgnoreCase("portal-exit")
                    || flag.equalsIgnoreCase("enderpearl")
                    || flag.equalsIgnoreCase("can-back")
                    || flag.equalsIgnoreCase("up-skills")
                    || flag.equalsIgnoreCase("enter")
                    || flag.equalsIgnoreCase("treefarm")
                    || flag.equalsIgnoreCase("sign")
                    || flag.equalsIgnoreCase("invincible")
                    || flag.equalsIgnoreCase("flow-damage")
                    || flag.equalsIgnoreCase("mob-loot")
                    || flag.equalsIgnoreCase("allow-potions")
                    || flag.equalsIgnoreCase("smart-door")
                    || flag.equalsIgnoreCase("allow-magiccarpet")
                    || flag.equalsIgnoreCase("allow-home")
                    || flag.equalsIgnoreCase("minecart")
                    || flag.equalsIgnoreCase("forcepvp")
                    || flag.equalsIgnoreCase("show-map")
                    || flag.equalsIgnoreCase("can-purge")
                    || flag.equalsIgnoreCase("minefarm")
            )
            && !(value instanceof Boolean)) {
            return false;
        } else {
            String[] split = value.toString().trim().split(",");
            if (flag.equalsIgnoreCase("spawn-monsters")) {
                if (value instanceof Boolean) {
                    return true;
                } else if (!(value instanceof String)) {
                    return false;
                } else {
                    for (String val : split) {
                        try {
                            EntityType entityType = EntityType.valueOf(val.toUpperCase());
                            if (!Monster.class.isAssignableFrom(entityType.getEntityClass())) {
                                return false;
                            }
                        } catch (Exception var21) {
                            return false;
                        }
                    }

                    return true;
                }
            } else if (flag.equalsIgnoreCase("spawn-animals")) {
                if (value instanceof Boolean) {
                    return true;
                } else if (!(value instanceof String)) {
                    return false;
                } else {
                    for (String val : split) {
                        try {
                            EntityType entityType = EntityType.valueOf(val.toUpperCase());
                            Class<? extends Entity> entityClass = entityType.getEntityClass();
                            if (Monster.class.isAssignableFrom(entityClass)
                                || Player.class.isAssignableFrom(entityClass)
                                || ArmorStand.class.isAssignableFrom(entityClass)
                                || !LivingEntity.class.isAssignableFrom(entityClass)) {
                                return false;
                            }
                        } catch (Exception var22) {
                            return false;
                        }
                    }

                    return true;
                }
            } else {
                if (flag.equalsIgnoreCase("particles")) {
                    if (!(value instanceof String)) {
                        return false;
                    }

                    String[] val = value.toString().split(" ");
                    if (val.length != 2 && val.length != 5 && val.length != 6) {
                        return false;
                    }

                    try {
                        Particle.valueOf(val[0].toUpperCase());
                    } catch (IllegalArgumentException var20) {
                        return false;
                    }

                    try {
                        Integer.valueOf(val[1]);
                    } catch (NumberFormatException var19) {
                        return false;
                    }

                    if (val.length >= 5) {
                        try {
                            Double.parseDouble(val[2]);
                            Double.parseDouble(val[3]);
                            Double.parseDouble(val[4]);
                        } catch (NumberFormatException var18) {
                            return false;
                        }
                    }

                    if (val.length == 6) {
                        try {
                            Double.parseDouble(val[5]);
                        } catch (NumberFormatException var17) {
                            return false;
                        }
                    }
                }

                if (flag.equalsIgnoreCase("gamemode")) {
                    if (!(value instanceof String)) {
                        return false;
                    }

                    try {
                        GameMode.valueOf(value.toString().toUpperCase());
                    } catch (IllegalArgumentException var16) {
                        return false;
                    }
                }

                if (flag.equalsIgnoreCase("setclan") && RedProtect.get().hooks.checkSC()) {
                    if (!(value instanceof String)) {
                        return false;
                    }

                    if (RedProtect.get().hooks.clanManager.getClan(value.toString()) == null) {
                        return false;
                    }
                }

                if (flag.equalsIgnoreCase("set-portal")) {
                    if (!(value instanceof String)) {
                        return false;
                    }

                    String[] valida = value.toString().split(" ");
                    if (valida.length != 2) {
                        return false;
                    }

                    if (Bukkit.getWorld(valida[1]) == null) {
                        return false;
                    }

                    Region r = RedProtect.get().getRegionManager().getRegion(valida[0], valida[1]);
                    if (r == null) {
                        return false;
                    }
                }

                if (flag.equalsIgnoreCase("respawn-location")) {
                    if (!(value instanceof String)) {
                        return false;
                    }

                    String valx = value.toString().trim();
                    if (valx.equalsIgnoreCase("tppoint")) {
                        return true;
                    }

                    String[] coords = valx.split(" ");
                    if (coords.length < 4) {
                        return false;
                    }

                    if (Bukkit.getWorld(coords[0]) == null) {
                        return false;
                    }

                    try {
                        Double.parseDouble(coords[1]);
                        Double.parseDouble(coords[2]);
                        Double.parseDouble(coords[3]);
                        if (coords.length >= 5) {
                            Float.parseFloat(coords[4]);
                        }

                        if (coords.length >= 6) {
                            Float.parseFloat(coords[5]);
                        }
                    } catch (NumberFormatException var15) {
                        return false;
                    }
                }

                if (flag.equalsIgnoreCase("max-players")) {
                    try {
                        Integer.parseInt(value.toString());
                    } catch (NumberFormatException var14) {
                        return false;
                    }
                }

                if (flag.equalsIgnoreCase("cmd-onhealth")) {
                    if (!(value instanceof String)) {
                        return false;
                    }

                    try {
                        String[] args = value.toString().split(",");

                        for (String arg : args) {
                            if (!arg.split(" ")[0].startsWith("health:") || !arg.split(" ")[1].startsWith("cmd:")) {
                                return false;
                            }

                            int health = Integer.parseInt(arg.split(" ")[0].substring(7));
                            if (health < 0 || health > 20) {
                                return false;
                            }
                        }
                    } catch (Exception var24) {
                        return false;
                    }
                }

                if (flag.equalsIgnoreCase("allow-cmds") || flag.equalsIgnoreCase("deny-cmds")) {
                    if (!(value instanceof String)) {
                        return false;
                    }

                    try {
                        String[] cmds = ((String)value).split(",");

                        for (String cmd : cmds) {
                            if (!cmd.contains("cmd:") && !cmd.contains("arg:")) {
                                return false;
                            }

                            String[] cmdargs = cmd.split(" ");

                            for (String cmd1 : cmdargs) {
                                if (cmd1.startsWith("cmd:") && cmd1.split(":")[1].isEmpty()) {
                                    return false;
                                }

                                if (cmd1.startsWith("arg:") && cmd1.split(":")[1].isEmpty()) {
                                    return false;
                                }
                            }
                        }
                    } catch (Exception var23) {
                        return false;
                    }
                }

                if (flag.equalsIgnoreCase("effects")) {
                    if (!(value instanceof String)) {
                        return false;
                    }

                    String[] effects = value.toString().split(",");

                    for (String eff : effects) {
                        String[] effect = eff.split(" ");
                        if (effect.length < 2) {
                            return false;
                        }

                        if (PotionEffectType.getByName(effect[0]) == null) {
                            return false;
                        }

                        try {
                            Integer.parseInt(effect[1]);
                        } catch (NumberFormatException var13) {
                            return false;
                        }
                    }
                }

                return true;
            }
        }
    }

    public static void handleKillWorld(CommandSender sender, World world, EntityType type) {
        int killed = 0;
        int total = 0;
        int living = 0;

        for (Entity e : world.getEntities()
            .stream()
            .filter(entity -> !(entity instanceof Player) && (entity instanceof LivingEntity && type == null || entity.getType().equals(type)))
            .toList()) {
            total++;
            if (RedProtect.get().getRegionManager().getTopRegion(e.getLocation()) == null) {
                e.remove();
                killed++;
            } else if (e instanceof LivingEntity && type == null) {
                living++;
            } else if (e.getType().equals(type)) {
                living++;
            }
        }

        RedProtect.get()
            .getLanguageManager()
            .sendMessage(
                sender,
                "cmdmanager.kill",
                new Replacer[]{
                    new Replacer("{total}", String.valueOf(total)),
                    new Replacer("{living}", String.valueOf(living)),
                    new Replacer("{killed}", String.valueOf(killed)),
                    new Replacer("{world}", world.getName())
                }
            );
    }

    public static void HandleHelpPage(CommandSender sender, int page) {
        sender.sendMessage(RedProtect.get().getLanguageManager().get("cmdmanager.available.cmds"));
        if (sender instanceof Player player) {
            int i = 0;

            for (String key : RedProtect.get().getLanguageManager().getHelpStrings()) {
                if ((
                        RedProtect.get().getPermissionHandler().hasCommandPerm(player, key)
                            || (key.equals("pos1") || key.equals("pos2")) && RedProtect.get().getPermissionHandler().hasCommandPerm(player, "redefine")
                    )
                    && !key.equalsIgnoreCase("flaggui")) {
                    i++;
                    if (i > page * 10 - 10 && i <= page * 10) {
                        player.sendMessage(
                            RedProtect.get().getLanguageManager().get("cmdmanager.help." + key).replace("{cmd}", getCmd(key)).replace("{alias}", getCmdAlias(key))
                        );
                    }

                    if (i > page * 10) {
                        player.sendMessage(RedProtect.get().getLanguageManager().get("cmdmanager.page").replace("{page}", page + 1 + ""));
                        break;
                    }
                }
            }
        } else {
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "kick "
                    + ChatColor.GOLD
                    + "<player> <region> <world> "
                    + ChatColor.DARK_AQUA
                    + "- Kick a player from a region"
            );
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "clear-kicks " + ChatColor.DARK_AQUA + "- Clear all pendent kicks");
            sender.sendMessage(
                ChatColor.GOLD + "rp " + ChatColor.RED + "info " + ChatColor.GOLD + "<region> <world> " + ChatColor.DARK_AQUA + "- Info about a region"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "flag "
                    + ChatColor.GOLD
                    + "<regionName> <Flag> <Value> <World> "
                    + ChatColor.DARK_AQUA
                    + "- Set a flag on region"
            );
            sender.sendMessage(
                ChatColor.GOLD + "rp " + ChatColor.RED + "flag " + ChatColor.GOLD + "info <region> <world> " + ChatColor.DARK_AQUA + "- Flag info for region"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "addmember "
                    + ChatColor.GOLD
                    + "<player> <region> <world> "
                    + ChatColor.DARK_AQUA
                    + "- Add player as member on region"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "addadmin "
                    + ChatColor.GOLD
                    + "<player> <region> <world> "
                    + ChatColor.DARK_AQUA
                    + "- Add player as admin on region"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "addleader "
                    + ChatColor.GOLD
                    + "<player> <region> <world> "
                    + ChatColor.DARK_AQUA
                    + "- Add player as leader on region"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "removemember "
                    + ChatColor.GOLD
                    + "<player> <region> <world> "
                    + ChatColor.DARK_AQUA
                    + "- Remove a player as member on region"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "removeadmin "
                    + ChatColor.GOLD
                    + "<player> <region> <world> "
                    + ChatColor.DARK_AQUA
                    + "- Remove a player as admin on region"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "removeleader "
                    + ChatColor.GOLD
                    + "<player> <region> <world> "
                    + ChatColor.DARK_AQUA
                    + "- Remove a player as leader on region"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "teleport "
                    + ChatColor.GOLD
                    + "<playerName> <regionName> <World> "
                    + ChatColor.DARK_AQUA
                    + "- Teleport player to a region"
            );
            sender.sendMessage(
                ChatColor.GOLD + "rp " + ChatColor.RED + "blocklimit " + ChatColor.GOLD + "<playerName> " + ChatColor.DARK_AQUA + "- Area limit for player"
            );
            sender.sendMessage(
                ChatColor.GOLD
                    + "rp "
                    + ChatColor.RED
                    + "claimlimit "
                    + ChatColor.GOLD
                    + "<playerName> [world] "
                    + ChatColor.DARK_AQUA
                    + "- Claim limit for player"
            );
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "list-areas " + ChatColor.DARK_AQUA + "- List All regions exceeding regen limit");
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "list-all " + ChatColor.DARK_AQUA + "- List All regions");
            sender.sendMessage(
                ChatColor.GOLD + "rp " + ChatColor.RED + "list " + ChatColor.GOLD + "<player> [page] " + ChatColor.DARK_AQUA + "- List All regions from player"
            );
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "fileTomysql " + ChatColor.DARK_AQUA + "- Convert from File to Mysql");
            sender.sendMessage(
                ChatColor.GOLD + "rp " + ChatColor.RED + "kill [world] " + ChatColor.DARK_AQUA + "- Kill all entities in a world outside protected regions"
            );
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "mychunktorp " + ChatColor.DARK_AQUA + "- Convert from MyChunk to RedProtect");
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "single-to-files " + ChatColor.DARK_AQUA + "- Convert single world files to regions files");
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "files-to-single " + ChatColor.DARK_AQUA + "- Convert regions files to single world files");
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "gpTorp " + ChatColor.DARK_AQUA + "- Convert from GriefPrevention to RedProtect");
            sender.sendMessage(
                ChatColor.GOLD + "rp " + ChatColor.RED + "save-all " + ChatColor.GOLD + "[-f]" + ChatColor.DARK_AQUA + "- Save all regions to database"
            );
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "load-all " + ChatColor.DARK_AQUA + "- Load all regions from database");
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "reload-config " + ChatColor.DARK_AQUA + "- Reload only the configs");
            sender.sendMessage(ChatColor.GOLD + "rp " + ChatColor.RED + "reload " + ChatColor.DARK_AQUA + "- Reload the plugin");
        }
    }

    public static String getCmd(String cmd) {
        return RedProtect.get().getLanguageManager().get("cmdmanager.translation." + cmd);
    }

    public static String getCmdAlias(String cmd) {
        return RedProtect.get().getLanguageManager().get("cmdmanager.translation." + cmd + ".alias");
    }

    public static boolean checkCmd(String arg, String cmd) {
        return arg.equalsIgnoreCase(getCmd(cmd)) || arg.equalsIgnoreCase(getCmdAlias(cmd)) || arg.equalsIgnoreCase(cmd);
    }
}
