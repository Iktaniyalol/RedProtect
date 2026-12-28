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
 * alterá-la e redistribuí-la livremente, sujeito às seguintes restrições:
 * 1 - A origem desta classe não deve ser deturpada; você não deve afirmar que escreveu esta classe original.
 * 2 - Versões de origem alteradas devem ser claramente marcadas como tais e não devem ser deturpadas como sendo a classe original.
 * 3 - Este aviso não pode ser removido ou alterado de qualquer distribuição de origem.
 */

package br.net.fabiozumbi12.RedProtect.Bukkit.guis;

import br.net.fabiozumbi12.RedProtect.Bukkit.RedProtect;
import br.net.fabiozumbi12.RedProtect.Bukkit.Region;
import br.net.fabiozumbi12.RedProtect.Core.config.CoreConfigManager;
import br.net.fabiozumbi12.RedProtect.Core.helpers.LogLevel;
import br.net.fabiozumbi12.RedProtect.Core.helpers.Replacer;
import net.sacredlabyrinth.phaed.simpleclans.ClanPlayer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.bukkit.ChatColor.translateAlternateColorCodes;

public class FlagGui implements Listener {

    private static final int PAGE_FLAGS = 45;
    private static final int SLOT_PREV = 45;
    private static final int SLOT_INDICATOR = 49;
    private static final int SLOT_NEXT = 53;

    private static final List<String> ITEM_LIST_FLAGS = Arrays.asList(
            "allow-place",
            "allow-break",
            "deny-place",
            "deny-break",
            "allow-enter-items",
            "deny-enter-items",
            "deny-exit-items");

    private static final List<String> COMPLEX_FLAGS = Arrays.asList(
            "allow-place",
            "allow-break",
            "deny-place",
            "deny-break",
            "allow-enter-items",
            "deny-enter-items",
            "deny-exit-items",
            "allow-cmds",
            "deny-cmds",
            "player-enter-command",
            "server-enter-command",
            "player-exit-command",
            "server-exit-command",
            "cmd-onhealth",
            "effects",
            "particles",
            "respawn-location",
            "gamemode",
            "max-players",
            "set-portal");

    private static final Map<String, Material> ADMIN_ICONS = buildAdminIcons();
    private static final Map<String, String[]> FLAG_MODELS = buildFlagModels();

    private final boolean editable;
    private final boolean showAll;
    private final int size;
    private final Player player;
    private final String name;
    private final Region region;
    private final List<String> viewFlags;
    private int page;
    private int maxPage;
    private ItemStack[] guiItems;
    private Inventory inv;

    public FlagGui(String name, Player player, Region region, boolean editable, int maxSlots) {
        this(name, player, region, editable, maxSlots, false);
    }

    public FlagGui(String name, Player player, Region region, boolean editable, int maxSlots, boolean showAll) {
        this.showAll = showAll;
        this.editable = editable;
        this.name = name;
        this.player = player;
        this.region = region;

        List<String> visible = this.collectFlags();
        int size;
        if (showAll) {
            this.viewFlags = visible;
            this.maxPage = Math.max(1, (visible.size() + PAGE_FLAGS - 1) / PAGE_FLAGS);
            size = 54;
        } else if (editable) {
            List<String> playerFlags = new ArrayList<>();
            for (String flag : visible) {
                if (!RedProtect.get().getConfigManager().guiRoot().gui_flags.containsKey(flag)) {
                    continue;
                }
                if (!RedProtect.get().getPermissionHandler().hasFlagPerm(player, flag)) {
                    continue;
                }
                playerFlags.add(flag);
            }
            playerFlags.sort(Comparator.comparingInt(this::guiSlot).thenComparing(f -> f));
            this.viewFlags = playerFlags;
            size = legacySize(maxSlots);
            this.maxPage = 1;
        } else {
            List<String> playerFlags = new ArrayList<>();
            for (String flag : visible) {
                if (flag.equals("pvp") && !RedProtect.get().getConfigManager().configRoot().flags.containsKey("pvp")) {
                    continue;
                }
                if (!RedProtect.get().getConfigManager().guiRoot().gui_flags.containsKey(flag)) {
                    continue;
                }
                if (!RedProtect.get().getPermissionHandler().hasFlagPerm(player, flag)) {
                    continue;
                }
                playerFlags.add(flag);
            }
            playerFlags.sort(Comparator.comparingInt(this::guiSlot).thenComparing(f -> f));
            this.viewFlags = playerFlags;
            size = Math.max(9, ((playerFlags.size() + 8) / 9) * 9);
            this.maxPage = 1;
        }
        this.size = size;
        this.page = 0;

        this.guiItems = new ItemStack[this.size];
        this.renderPage();
    }

    private List<String> collectFlags() {
        SortedSet<String> flags = RedProtect.get().getConfigManager().getDefFlags();
        if (showAll) {
            flags = new TreeSet<>(flags);
            flags.addAll(CoreConfigManager.ADMIN_FLAGS);
        }
        return new ArrayList<>(flags);
    }

    private int guiSlot(String flag) {
        try {
            return RedProtect.get().getConfigManager().getGuiSlot(flag);
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }

    private int legacySize(int maxSlots) {
        if (maxSlots <= 9) {
            return 9;
        } else if (maxSlots <= 18) {
            return 18;
        } else if (maxSlots <= 27) {
            return 27;
        } else if (maxSlots <= 36) {
            return 36;
        } else if (maxSlots <= 45) {
            return 45;
        } else if (maxSlots <= 54) {
            return 54;
        } else {
            throw new IllegalArgumentException("Parameter size is exceeding size limit (54)");
        }
    }

    public boolean isEmpty() {
        return !showAll && !editable && viewFlags.isEmpty();
    }

    private void renderPage() {
        this.guiItems = new ItemStack[this.size];
        List<String> pageFlags;
        if (showAll) {
            int from = this.page * PAGE_FLAGS;
            int to = Math.min(from + PAGE_FLAGS, this.viewFlags.size());
            pageFlags = this.viewFlags.subList(from, to);
        } else {
            pageFlags = this.viewFlags;
        }

        if (editable) {
            for (String flag : pageFlags) {
                this.renderFlag(flag, this.guiSlot(flag));
            }
        } else {
            int total = pageFlags.size();
            for (int idx = 0; idx < total; idx++) {
                this.renderFlag(pageFlags.get(idx), this.slotFor(idx, total));
            }
        }

        if (showAll) {
            this.guiItems[SLOT_INDICATOR] = this.navItem(Material.PAPER, RedProtect.get().guiLang.getFlagString("page")
                    .replace("{cur}", String.valueOf(this.page + 1))
                    .replace("{max}", String.valueOf(this.maxPage)), "4net_gui:mass/quests");
            if (this.page > 0) {
                this.guiItems[SLOT_PREV] = this.navItem(Material.ARROW, RedProtect.get().guiLang.getFlagString("prevpage"), "4net_gui:mass/previous");
            }
            if (this.page < this.maxPage - 1) {
                this.guiItems[SLOT_NEXT] = this.navItem(Material.ARROW, RedProtect.get().guiLang.getFlagString("nextpage"), "4net_gui:mass/next");
            }
        }

    }

    private int slotFor(int idx, int total) {
        int row = idx / 9;
        int col = idx % 9;
        int totalRows = (total + 8) / 9;
        if (row == totalRows - 1) {
            int inLast = total - (totalRows - 1) * 9;
            if (inLast < 9) {
                col += (9 - inLast) / 2;
            }
        }
        return row * 9 + col;
    }

    private ItemStack navItem(Material material, String text, String model) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(translateAlternateColorCodes('&', text));
        applyModel(meta, model);
        item.setItemMeta(meta);
        return item;
    }

    private static void applyModel(ItemMeta meta, String model) {
        if (model == null || Bukkit.getServerResourcePack() == null) {
            return;
        }
        NamespacedKey key = NamespacedKey.fromString(model);
        if (key != null) {
            meta.setItemModel(key);
        }
    }

    private static void applyFlagModel(ItemMeta meta, String flag, Object value) {
        String[] models = FLAG_MODELS.get(flag);
        if (models == null) {
            return;
        }
        String model = models[0];
        if (value instanceof Boolean) {
            String stateModel = (Boolean) value ? models[1] : models[2];
            if (stateModel != null) {
                model = stateModel;
            }
        }
        applyModel(meta, model);
    }

    private void renderFlag(String flag, int slot) {
        try {
            if (flag.equals("pvp") && !RedProtect.get().getConfigManager().configRoot().flags.containsKey("pvp")) {
                return;
            }
            if (!showAll && !RedProtect.get().getPermissionHandler().hasFlagPerm(player, flag)) {
                return;
            }
            if (slot < 0 || slot >= this.size || this.guiItems[slot] != null) {
                return;
            }

            Material material = this.flagMaterial(flag);
            Object flagValue = this.region.getFlags().get(flag);
            boolean boolValue = flagValue instanceof Boolean && (Boolean) flagValue;

            String flagString;
            if (flagValue instanceof Boolean) {
                flagString = RedProtect.get().guiLang.getFlagString(flagValue.toString());
            } else if (flagValue == null) {
                flagString = RedProtect.get().guiLang.getFlagString("false");
            } else {
                flagString = RedProtect.get().guiLang.getFlagString("list");
            }

            if (flag.equalsIgnoreCase("clan")) {
                if (flagValue == null || flagValue.toString().isEmpty()) {
                    flagString = RedProtect.get().guiLang.getFlagString("false");
                } else {
                    flagString = RedProtect.get().guiLang.getFlagString("true");
                }
            }

            this.guiItems[slot] = new ItemStack(material);
            ItemMeta guiMeta = this.guiItems[slot].getItemMeta();
            guiMeta.setDisplayName(translateAlternateColorCodes('&', RedProtect.get().guiLang.getFlagName(flag)));
            List<String> lore = new ArrayList<>(Arrays.asList(
                    translateAlternateColorCodes('&', RedProtect.get().guiLang.getFlagString("value") + " " + flagString),
                    "§0" + flag));
            for (String line : RedProtect.get().guiLang.getFlagDescription(flag)) {
                Collections.addAll(lore, line.split("\n"));
            }
            guiMeta.setLore(lore);
            Enchantment enchType = Enchantment.UNBREAKING;
            if (boolValue) {
                guiMeta.addEnchant(enchType, 0, true);
            } else {
                guiMeta.removeEnchant(enchType);
            }
            guiMeta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            applyFlagModel(guiMeta, flag, flagValue);
            this.guiItems[slot].setItemMeta(guiMeta);
        } catch (Exception e) {
            RedProtect.get().getLanguageManager().sendMessage(this.player, "gui.edit.itemerror", new Replacer[]{new Replacer("{flag}", flag)});
        }
    }

    private Material flagMaterial(String flag) {
        if (RedProtect.get().getConfigManager().guiRoot().gui_flags.containsKey(flag)) {
            Material configured = Material.getMaterial(RedProtect.get().getConfigManager().guiRoot().gui_flags.get(flag).material);
            if (configured != null) {
                return configured;
            }
        }
        Material adminIcon = ADMIN_ICONS.get(flag);
        if (adminIcon != null) {
            return adminIcon;
        }
        return Material.BOOK;
    }

    private static Map<String, String[]> buildFlagModels() {
        Map<String, String[]> models = new LinkedHashMap<>();
        models.put("allow-break", new String[]{"4net_gui:e2/flag/by-id/allow-break", null, null});
        models.put("allow-cmds", new String[]{"4net_gui:e2/flag/by-id/allow-cmds", null, null});
        models.put("allow-create-portal", new String[]{"4net_gui:e2/flag/by-id/allow-create-portal", "4net_gui:e2/flag/by-id/allow-create-portal/true", "4net_gui:e2/flag/by-id/allow-create-portal/false"});
        models.put("allow-effects", new String[]{"4net_gui:e2/flag/by-id/allow-effects", "4net_gui:e2/flag/by-id/allow-effects/true", "4net_gui:e2/flag/by-id/allow-effects/false"});
        models.put("allow-enter-items", new String[]{"4net_gui:e2/flag/by-id/allow-enter-items", null, null});
        models.put("allow-fly", new String[]{"4net_gui:e2/motif/flight", "4net_gui:e2/flag/e2_motif_flight/true", "4net_gui:e2/flag/e2_motif_flight/false"});
        models.put("allow-home", new String[]{"4net_gui:mass/home", "4net_gui:e2/flag/mass_home/true", "4net_gui:e2/flag/mass_home/false"});
        models.put("allow-mod", new String[]{"4net_gui:e2/flag/by-id/allow-mod", "4net_gui:e2/flag/by-id/allow-mod/true", "4net_gui:e2/flag/by-id/allow-mod/false"});
        models.put("allow-place", new String[]{"4net_gui:e2/flag/by-id/allow-place", null, null});
        models.put("allow-potions", new String[]{"4net_gui:e2/motif/potion", "4net_gui:e2/flag/e2_motif_potion/true", "4net_gui:e2/flag/e2_motif_potion/false"});
        models.put("allow-spawner", new String[]{"4net_gui:e2/flag/by-id/allow-spawner", "4net_gui:e2/flag/by-id/allow-spawner/true", "4net_gui:e2/flag/by-id/allow-spawner/false"});
        models.put("block-transform", new String[]{"4net_gui:e2/flag/by-id/block-transform", "4net_gui:e2/flag/by-id/block-transform/true", "4net_gui:e2/flag/by-id/block-transform/false"});
        models.put("build", new String[]{"4net_gui:e2/flag/by-id/build", "4net_gui:e2/flag/by-id/build/true", "4net_gui:e2/flag/by-id/build/false"});
        models.put("button", new String[]{"4net_gui:e2/motif/button", "4net_gui:e2/flag/e2_motif_button/true", "4net_gui:e2/flag/e2_motif_button/false"});
        models.put("can-back", new String[]{"4net_gui:e2/flag/by-id/can-back", "4net_gui:e2/flag/by-id/can-back/true", "4net_gui:e2/flag/by-id/can-back/false"});
        models.put("can-collide", new String[]{"4net_gui:e2/flag/by-id/can-collide", "4net_gui:e2/flag/by-id/can-collide/true", "4net_gui:e2/flag/by-id/can-collide/false"});
        models.put("can-death", new String[]{"4net_gui:e2/flag/by-id/can-death", "4net_gui:e2/flag/by-id/can-death/true", "4net_gui:e2/flag/by-id/can-death/false"});
        models.put("can-drop", new String[]{"4net_gui:v5/withdraw", "4net_gui:e2/flag/v5_withdraw/true", "4net_gui:e2/flag/v5_withdraw/false"});
        models.put("can-grow", new String[]{"4net_gui:e2/flag/by-id/can-grow", "4net_gui:e2/flag/by-id/can-grow/true", "4net_gui:e2/flag/by-id/can-grow/false"});
        models.put("can-hunger", new String[]{"4net_gui:e2/flag/by-id/can-hunger", "4net_gui:e2/flag/by-id/can-hunger/true", "4net_gui:e2/flag/by-id/can-hunger/false"});
        models.put("can-move", new String[]{"4net_gui:e2/flag/by-id/can-move", "4net_gui:e2/flag/by-id/can-move/true", "4net_gui:e2/flag/by-id/can-move/false"});
        models.put("can-pet", new String[]{"4net_gui:e2/flag/by-id/can-pet", "4net_gui:e2/flag/by-id/can-pet/true", "4net_gui:e2/flag/by-id/can-pet/false"});
        models.put("can-pickup", new String[]{"4net_gui:v5/deposit", "4net_gui:e2/flag/v5_deposit/true", "4net_gui:e2/flag/v5_deposit/false"});
        models.put("can-projectiles", new String[]{"4net_gui:e2/flag/by-id/can-projectiles", "4net_gui:e2/flag/by-id/can-projectiles/true", "4net_gui:e2/flag/by-id/can-projectiles/false"});
        models.put("chest", new String[]{"4net_gui:e2/flag/by-id/chest", "4net_gui:e2/flag/by-id/chest/true", "4net_gui:e2/flag/by-id/chest/false"});
        models.put("cmd-onhealth", new String[]{"4net_gui:mass/commands", "4net_gui:e2/flag/mass_commands/true", "4net_gui:e2/flag/mass_commands/false"});
        models.put("cropsfarm", new String[]{"4net_gui:e2/flag/by-id/cropsfarm", "4net_gui:e2/flag/by-id/cropsfarm/true", "4net_gui:e2/flag/by-id/cropsfarm/false"});
        models.put("deny-break", new String[]{"4net_gui:e2/flag/by-id/deny-break", null, null});
        models.put("deny-cmds", new String[]{"4net_gui:mass/commands", "4net_gui:e2/flag/mass_commands/true", "4net_gui:e2/flag/mass_commands/false"});
        models.put("deny-enter-items", new String[]{"4net_gui:e2/flag/by-id/deny-enter-items", null, null});
        models.put("deny-exit-items", new String[]{"4net_gui:e2/flag/by-id/deny-exit-items", null, null});
        models.put("deny-place", new String[]{"4net_gui:e2/flag/by-id/deny-place", null, null});
        models.put("door", new String[]{"4net_gui:e2/motif/door", "4net_gui:e2/flag/e2_motif_door/true", "4net_gui:e2/flag/e2_motif_door/false"});
        models.put("effects", new String[]{"4net_gui:e2/motif/potion", "4net_gui:e2/flag/e2_motif_potion/true", "4net_gui:e2/flag/e2_motif_potion/false"});
        models.put("ender-chest", new String[]{"4net_gui:e2/flag/by-id/ender-chest", "4net_gui:e2/flag/by-id/ender-chest/true", "4net_gui:e2/flag/by-id/ender-chest/false"});
        models.put("enderpearl", new String[]{"4net_gui:e2/flag/by-id/teleport", "4net_gui:e2/flag/by-id/teleport/true", "4net_gui:e2/flag/by-id/teleport/false"});
        models.put("enter", new String[]{"4net_gui:e2/motif/door", "4net_gui:e2/flag/e2_motif_door/true", "4net_gui:e2/flag/e2_motif_door/false"});
        models.put("exit", new String[]{"4net_gui:e2/flag/by-id/exit", "4net_gui:e2/flag/by-id/exit/true", "4net_gui:e2/flag/by-id/exit/false"});
        models.put("fire", new String[]{"4net_gui:e2/motif/flame", "4net_gui:e2/flag/e2_motif_flame/true", "4net_gui:e2/flag/e2_motif_flame/false"});
        models.put("fishing", new String[]{"4net_gui:mass/fishman", "4net_gui:e2/flag/mass_fishman/true", "4net_gui:e2/flag/mass_fishman/false"});
        models.put("flow", new String[]{"4net_gui:e2/motif/water", "4net_gui:e2/flag/e2_motif_water/true", "4net_gui:e2/flag/e2_motif_water/false"});
        models.put("flow-damage", new String[]{"4net_gui:e2/motif/flame", "4net_gui:e2/flag/e2_motif_flame/true", "4net_gui:e2/flag/e2_motif_flame/false"});
        models.put("for-sale", new String[]{"4net_gui:mass/trade", "4net_gui:e2/flag/mass_trade/true", "4net_gui:e2/flag/mass_trade/false"});
        models.put("forcefly", new String[]{"4net_gui:e2/motif/flight", "4net_gui:e2/flag/e2_motif_flight/true", "4net_gui:e2/flag/e2_motif_flight/false"});
        models.put("gamemode", new String[]{"4net_gui:mass/commands", "4net_gui:e2/flag/mass_commands/true", "4net_gui:e2/flag/mass_commands/false"});
        models.put("gravity", new String[]{"4net_gui:e2/flag/by-id/gravity", "4net_gui:e2/flag/by-id/gravity/true", "4net_gui:e2/flag/by-id/gravity/false"});
        models.put("iceform-player", new String[]{"4net_gui:e2/motif/ice", "4net_gui:e2/flag/e2_motif_ice/true", "4net_gui:e2/flag/e2_motif_ice/false"});
        models.put("iceform-world", new String[]{"4net_gui:e2/motif/ice", "4net_gui:e2/flag/e2_motif_ice/true", "4net_gui:e2/flag/e2_motif_ice/false"});
        models.put("invincible", new String[]{"4net_gui:e2/flag/by-id/invincible", "4net_gui:e2/flag/by-id/invincible/true", "4net_gui:e2/flag/by-id/invincible/false"});
        models.put("keep-inventory", new String[]{"4net_gui:e2/flag/by-id/keep-inventory", "4net_gui:e2/flag/by-id/keep-inventory/true", "4net_gui:e2/flag/by-id/keep-inventory/false"});
        models.put("keep-levels", new String[]{"4net_gui:e2/motif/potion", "4net_gui:e2/flag/e2_motif_potion/true", "4net_gui:e2/flag/e2_motif_potion/false"});
        models.put("leaves-decay", new String[]{"4net_gui:e2/flag/by-id/leaves-decay", "4net_gui:e2/flag/by-id/leaves-decay/true", "4net_gui:e2/flag/by-id/leaves-decay/false"});
        models.put("lever", new String[]{"4net_gui:e2/flag/by-id/lever", "4net_gui:e2/flag/by-id/lever/true", "4net_gui:e2/flag/by-id/lever/false"});
        models.put("max-players", new String[]{"4net_gui:mass/profile", "4net_gui:e2/flag/mass_profile/true", "4net_gui:e2/flag/mass_profile/false"});
        models.put("minecart", new String[]{"4net_gui:e2/motif/minecart", "4net_gui:e2/flag/e2_motif_minecart/true", "4net_gui:e2/flag/e2_motif_minecart/false"});
        models.put("minefarm", new String[]{"4net_gui:e2/flag/by-id/minefarm", "4net_gui:e2/flag/by-id/minefarm/true", "4net_gui:e2/flag/by-id/minefarm/false"});
        models.put("mob-loot", new String[]{"4net_gui:e2/flag/by-id/mob-loot", "4net_gui:e2/flag/by-id/mob-loot/true", "4net_gui:e2/flag/by-id/mob-loot/false"});
        models.put("particles", new String[]{"4net_gui:mass/particles", "4net_gui:e2/flag/mass_particles/true", "4net_gui:e2/flag/mass_particles/false"});
        models.put("passives", new String[]{"4net_gui:e2/flag/by-id/passives", "4net_gui:e2/flag/by-id/passives/true", "4net_gui:e2/flag/by-id/passives/false"});
        models.put("player-damage", new String[]{"4net_gui:e2/flag/by-id/player-damage", "4net_gui:e2/flag/by-id/player-damage/true", "4net_gui:e2/flag/by-id/player-damage/false"});
        models.put("player-enter-command", new String[]{"4net_gui:mass/commands", "4net_gui:e2/flag/mass_commands/true", "4net_gui:e2/flag/mass_commands/false"});
        models.put("player-exit-command", new String[]{"4net_gui:mass/commands", "4net_gui:e2/flag/mass_commands/true", "4net_gui:e2/flag/mass_commands/false"});
        models.put("portal-enter", new String[]{"4net_gui:mass/portal_warp", "4net_gui:e2/flag/mass_portal_warp/true", "4net_gui:e2/flag/mass_portal_warp/false"});
        models.put("portal-exit", new String[]{"4net_gui:mass/portal_warp", "4net_gui:e2/flag/mass_portal_warp/true", "4net_gui:e2/flag/mass_portal_warp/false"});
        models.put("press-plate", new String[]{"4net_gui:e2/motif/plate", "4net_gui:e2/flag/e2_motif_plate/true", "4net_gui:e2/flag/e2_motif_plate/false"});
        models.put("push-and-pull", new String[]{"4net_gui:e2/flag/by-id/push-and-pull", "4net_gui:e2/flag/by-id/push-and-pull/true", "4net_gui:e2/flag/by-id/push-and-pull/false"});
        models.put("pvp", new String[]{"4net_gui:mass/pvp", "4net_gui:e2/flag/mass_pvp/true", "4net_gui:e2/flag/mass_pvp/false"});
        models.put("pvparena", new String[]{"4net_gui:mass/pvp", "4net_gui:e2/flag/mass_pvp/true", "4net_gui:e2/flag/mass_pvp/false"});
        models.put("redstone", new String[]{"4net_gui:e2/flag/by-id/redstone", "4net_gui:e2/flag/by-id/redstone/true", "4net_gui:e2/flag/by-id/redstone/false"});
        models.put("respawn-location", new String[]{"4net_gui:e2/flag/by-id/respawn-location", null, null});
        models.put("server-enter-command", new String[]{"4net_gui:mass/commands", "4net_gui:e2/flag/mass_commands/true", "4net_gui:e2/flag/mass_commands/false"});
        models.put("server-exit-command", new String[]{"4net_gui:mass/commands", "4net_gui:e2/flag/mass_commands/true", "4net_gui:e2/flag/mass_commands/false"});
        models.put("set-portal", new String[]{"4net_gui:mass/portal_warp", "4net_gui:e2/flag/mass_portal_warp/true", "4net_gui:e2/flag/mass_portal_warp/false"});
        models.put("show-map", new String[]{"4net_gui:e2/flag/by-id/show-map", "4net_gui:e2/flag/by-id/show-map/true", "4net_gui:e2/flag/by-id/show-map/false"});
        models.put("sign", new String[]{"4net_gui:mass/commands", "4net_gui:e2/flag/mass_commands/true", "4net_gui:e2/flag/mass_commands/false"});
        models.put("silent", new String[]{"4net_gui:e2/motif/sound", "4net_gui:e2/flag/e2_motif_sound/true", "4net_gui:e2/flag/e2_motif_sound/false"});
        models.put("smart-door", new String[]{"4net_gui:e2/motif/door", "4net_gui:e2/flag/e2_motif_door/true", "4net_gui:e2/flag/e2_motif_door/false"});
        models.put("spawn-animals", new String[]{"4net_gui:e2/flag/by-id/spawn-animals", "4net_gui:e2/flag/by-id/spawn-animals/true", "4net_gui:e2/flag/by-id/spawn-animals/false"});
        models.put("spawn-monsters", new String[]{"4net_gui:e2/flag/by-id/spawn-monsters", "4net_gui:e2/flag/by-id/spawn-monsters/true", "4net_gui:e2/flag/by-id/spawn-monsters/false"});
        models.put("spawn-wither", new String[]{"4net_gui:e2/flag/by-id/spawn-wither", "4net_gui:e2/flag/by-id/spawn-wither/true", "4net_gui:e2/flag/by-id/spawn-wither/false"});
        models.put("teleport", new String[]{"4net_gui:e2/flag/by-id/teleport", "4net_gui:e2/flag/by-id/teleport/true", "4net_gui:e2/flag/by-id/teleport/false"});
        models.put("treefarm", new String[]{"4net_gui:e2/flag/by-id/treefarm", "4net_gui:e2/flag/by-id/treefarm/true", "4net_gui:e2/flag/by-id/treefarm/false"});
        models.put("up-skills", new String[]{"4net_gui:mass/smith", "4net_gui:e2/flag/mass_smith/true", "4net_gui:e2/flag/mass_smith/false"});
        models.put("use-potions", new String[]{"4net_gui:e2/motif/potion", "4net_gui:e2/flag/e2_motif_potion/true", "4net_gui:e2/flag/e2_motif_potion/false"});
        return Collections.unmodifiableMap(models);
    }

    private static Map<String, Material> buildAdminIcons() {
        Map<String, Material> icons = new LinkedHashMap<>();
        icons.put("spawn-wither", Material.WITHER_SKELETON_SKULL);
        icons.put("cropsfarm", Material.WHEAT);
        icons.put("keep-inventory", Material.BUNDLE);
        icons.put("keep-levels", Material.EXPERIENCE_BOTTLE);
        icons.put("can-drop", Material.DROPPER);
        icons.put("can-pickup", Material.HOPPER);
        icons.put("cmd-onhealth", Material.COMMAND_BLOCK);
        icons.put("can-death", Material.SKELETON_SKULL);
        icons.put("max-players", Material.PLAYER_HEAD);
        icons.put("forcefly", Material.ELYTRA);
        icons.put("gamemode", Material.COMMAND_BLOCK_MINECART);
        icons.put("player-damage", Material.CACTUS);
        icons.put("can-projectiles", Material.ARROW);
        icons.put("allow-place", Material.OAK_PLANKS);
        icons.put("allow-break", Material.IRON_PICKAXE);
        icons.put("deny-place", Material.BARRIER);
        icons.put("deny-break", Material.TNT);
        icons.put("allow-cmds", Material.REPEATER);
        icons.put("deny-cmds", Material.CHAIN_COMMAND_BLOCK);
        icons.put("allow-create-portal", Material.OBSIDIAN);
        icons.put("portal-exit", Material.END_PORTAL_FRAME);
        icons.put("portal-enter", Material.ENDER_EYE);
        icons.put("allow-mod", Material.NAME_TAG);
        icons.put("allow-enter-items", Material.SHULKER_BOX);
        icons.put("deny-enter-items", Material.BUCKET);
        icons.put("deny-exit-items", Material.MILK_BUCKET);
        icons.put("pvparena", Material.IRON_SWORD);
        icons.put("player-enter-command", Material.PAPER);
        icons.put("server-enter-command", Material.MAP);
        icons.put("player-exit-command", Material.BOOK);
        icons.put("server-exit-command", Material.WRITABLE_BOOK);
        icons.put("invincible", Material.GOLDEN_CHESTPLATE);
        icons.put("effects", Material.POTION);
        icons.put("treefarm", Material.OAK_SAPLING);
        icons.put("minefarm", Material.STONE_PICKAXE);
        icons.put("sign", Material.OAK_SIGN);
        icons.put("enter", Material.OAK_FENCE_GATE);
        icons.put("exit", Material.LEATHER_BOOTS);
        icons.put("up-skills", Material.ANVIL);
        icons.put("for-sale", Material.EMERALD);
        icons.put("enderpearl", Material.ENDER_PEARL);
        icons.put("set-portal", Material.FLINT_AND_STEEL);
        icons.put("respawn-location", Material.RESPAWN_ANCHOR);
        icons.put("particles", Material.BLAZE_POWDER);
        icons.put("show-map", Material.FILLED_MAP);
        icons.put("spawn-animals", Material.HAY_BLOCK);
        icons.put("spawn-monsters", Material.SPAWNER);
        icons.put("can-move", Material.SUGAR);
        icons.put("can-collide", Material.SLIME_BALL);
        icons.put("push-and-pull", Material.STICKY_PISTON);
        icons.put("leaves-decay", Material.OAK_LEAVES);
        icons.put("gravity", Material.SAND);
        icons.put("flow", Material.WATER_BUCKET);
        icons.put("iceform-world", Material.PACKED_ICE);
        icons.put("can-grow", Material.BONE_MEAL);
        icons.put("iceform-player", Material.ICE);
        icons.put("fire", Material.CAMPFIRE);
        icons.put("block-transform", Material.PISTON);
        icons.put("allow-effects", Material.BEACON);
        icons.put("teleport", Material.CHORUS_FRUIT);
        icons.put("use-potions", Material.GLASS_BOTTLE);
        icons.put("allow-potions", Material.BREWING_STAND);
        icons.put("flow-damage", Material.LAVA_BUCKET);
        icons.put("silent", Material.WHITE_WOOL);
        icons.put("smart-door", Material.IRON_DOOR);
        icons.put("can-back", Material.RECOVERY_COMPASS);
        icons.put("can-hunger", Material.COOKED_BEEF);
        return Collections.unmodifiableMap(icons);
    }

    @EventHandler
    void onInventoryClose(InventoryCloseEvent event) {
        if (!event.getPlayer().equals(this.player)) {
            return;
        }

        if (this.editable) {
            for (int i = 0; i < this.size; i++) {
                ItemStack item = this.inv.getItem(i);
                if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
                    continue;
                }
                List<String> lore = item.getItemMeta().getLore();
                if (lore == null || lore.size() < 2) {
                    continue;
                }
                String flag = lore.get(1).replace("§0", "");
                if (RedProtect.get().getConfigManager().getDefFlags().contains(flag)) {
                    RedProtect.get().getConfigManager().setGuiSlot(flag, i);
                }
            }
            RedProtect.get().getConfigManager().saveGui();
            RedProtect.get().getLanguageManager().sendMessage(this.player, "gui.edit.ok");
        }

        close(false);
    }

    @EventHandler
    void onDeath(PlayerDeathEvent event) {
        if (event.getEntity().equals(this.player)) {
            close(true);
        }
    }

    @EventHandler
    void onPlayerLogout(PlayerQuitEvent event) {
        if (event.getPlayer().equals(this.player)) {
            close(true);
        }
    }

    @EventHandler
    void onPluginDisable(PluginDisableEvent event) {
        RedProtect.get().logger.debug(LogLevel.DEFAULT, "Is PluginDisableEvent event.");
        for (Player play : event.getPlugin().getServer().getOnlinePlayers()) {
            play.closeInventory();
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof Player && holder.equals(this.player)) {

            if (this.editable) {
                return;
            }

            if (event.getInventory().equals(this.player.getOpenInventory().getTopInventory())) {
                event.setCancelled(true);
                ItemStack item = event.getCurrentItem();
                if (item == null || item.getType().equals(Material.AIR) || event.getRawSlot() < 0 || event.getRawSlot() > this.size - 1) {
                    return;
                }
                if (this.showAll && event.getRawSlot() == SLOT_PREV && this.page > 0) {
                    this.page--;
                    this.refresh();
                    return;
                }
                if (this.showAll && event.getRawSlot() == SLOT_NEXT && this.page < this.maxPage - 1) {
                    this.page++;
                    this.refresh();
                    return;
                }
                if (item.equals(RedProtect.get().getConfigManager().getGuiSeparator())) {
                    return;
                }
                ItemMeta itemMeta = item.getItemMeta();
                List<String> lore = itemMeta.getLore();
                if (lore == null || lore.size() < 2) {
                    return;
                }
                String flag = lore.get(1).replace("§0", "");
                if (RedProtect.get().getConfigManager().configRoot().flags_configuration.change_flag_delay.enable) {
                    if (RedProtect.get().getConfigManager().configRoot().flags_configuration.change_flag_delay.flags.contains(flag)) {
                        if (!RedProtect.get().changeWait.contains(this.region.getName() + flag)) {
                            applyFlag(flag, itemMeta, event);
                            RedProtect.get().getUtil().startFlagChanger(this.region.getName(), flag, player);
                        } else {
                            RedProtect.get().getLanguageManager().sendMessage(player, RedProtect.get().getLanguageManager().get("gui.needwait.tochange").replace("{seconds}", "" + RedProtect.get().getConfigManager().configRoot().flags_configuration.change_flag_delay.seconds));
                        }
                    } else {
                        applyFlag(flag, itemMeta, event);
                    }
                } else {
                    applyFlag(flag, itemMeta, event);
                }
            }
        }
    }

    private void refresh() {
        this.renderPage();
        this.inv.setContents(this.guiItems);
        this.player.updateInventory();
    }

    private void applyFlag(String flag, ItemMeta itemMeta, InventoryClickEvent event) {
        if (!RedProtect.get().getPermissionHandler().canSetFlag(this.player, flag)) {
            RedProtect.get().getLanguageManager().sendMessage(this.player, "cmdmanager.region.flag.noperm");
            return;
        }

        if (COMPLEX_FLAGS.contains(flag) && !(this.region.getFlags().get(flag) instanceof Boolean)) {
            if (ITEM_LIST_FLAGS.contains(flag) && RedProtect.get().getPermissionHandler().hasPerm(this.player, "redprotect.flag.item-gui")) {
                close(true);
                new ItemFlagGui(this.player, this.region, flag).open();
            } else {
                RedProtect.get().getLanguageManager().sendMessage(this.player, "cmdmanager.region.flag.readonly", new Replacer[]{new Replacer("{flag}", flag)});
            }
            return;
        }

        if (flag.equalsIgnoreCase("clan")) {
            ClanPlayer cp = RedProtect.get().hooks.clanManager.getClanPlayer(this.player);
            if (this.region.getFlagString(flag).isEmpty()) {
                if (this.region.setFlag(this.player, flag, cp.getTag())) {
                    RedProtect.get().getLanguageManager().sendMessage(this.player, RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.setclan").replace("{clan}", cp.getClan().getColorTag()));
                }
            } else {
                RedProtect.get().getLanguageManager().sendMessage(this.player, RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.denyclan").replace("{clan}", this.region.getFlagString(flag)));
            }
        } else {
            if ((flag.equalsIgnoreCase("spawn-animals") ||
                    flag.equalsIgnoreCase("spawn-monsters")) &&
                    RedProtect.get().getPermissionHandler().hasPerm(this.player, "redprotect.flag.spawn-mob-gui")) {
                close(true);
                new MobFlagGui(this.player, this.region, flag).open();
                return;
            }
            if (ITEM_LIST_FLAGS.contains(flag) &&
                    RedProtect.get().getPermissionHandler().hasPerm(this.player, "redprotect.flag.item-gui")) {
                close(true);
                new ItemFlagGui(this.player, this.region, flag).open();
                return;
            }
            if (flag.equalsIgnoreCase("chest") &&
                    RedProtect.get().getPermissionHandler().hasPerm(this.player, "redprotect.flag.chest-gui")) {
                close(true);
                new ChestFlagGui(this.player, this.region, flag).open();
                return;
            }
            if (this.region.setFlag(this.player, flag, !this.region.getFlagBool(flag))) {
                RedProtect.get().getLanguageManager().sendMessage(player, RedProtect.get().getLanguageManager().get("cmdmanager.region.flag.setvalue").replace("{flag}", flag).replace("{value}", String.valueOf(this.region.getFlagBool(flag))));
            }
        }

        Enchantment enchType = Enchantment.UNBREAKING;
        if (this.region.getFlagBool(flag)) {
            itemMeta.addEnchant(enchType, 0, true);
        } else {
            itemMeta.removeEnchant(enchType);
        }
        itemMeta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        String flagString = RedProtect.get().guiLang.getFlagString(this.region.getFlagString(flag));

        List<String> lore = new ArrayList<>(Arrays.asList(
                translateAlternateColorCodes('&', RedProtect.get().guiLang.getFlagString("value") + " " + flagString),
                "§0" + flag));
        for (String line : RedProtect.get().guiLang.getFlagDescription(flag)) {
            Collections.addAll(lore, line.split("\n"));
        }
        itemMeta.setLore(lore);
        applyFlagModel(itemMeta, flag, this.region.getFlags().get(flag));
        event.getCurrentItem().setItemMeta(itemMeta);

        RedProtect.get().logger.addLog("(World " + this.region.getWorld() + ") Player " + player.getName() + " CHANGED flag " + flag + " of region " + this.region.getName() + " to " + flagString);
    }

    private void close(boolean close) {
        //Unregister Listener
        HandlerList.unregisterAll(this);

        // Check for items
        this.player.updateInventory();
        Bukkit.getScheduler().runTaskLater(RedProtect.get(), this.player::updateInventory, 1);
        if (close) this.player.closeInventory();
    }

    public void open() {
        for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().equals(this.inv)) {
                Region r = RedProtect.get().getRegionManager().getTopRegion(player.getLocation());
                if (r != null && r.equals(this.region) && !player.equals(this.player)) {
                    RedProtect.get().getLanguageManager().sendMessage(this.player, "cmdmanager.region.rpgui-other", new Replacer[]{new Replacer("{player}", player.getName())});
                    return;
                }
            }
        }
        //Register Listener
        RedProtect.get().getServer().getPluginManager().registerEvents(this, RedProtect.get());

        this.inv = Bukkit.createInventory(player, this.size, this.name);
        inv.setContents(this.guiItems);
        player.openInventory(inv);
    }
}
