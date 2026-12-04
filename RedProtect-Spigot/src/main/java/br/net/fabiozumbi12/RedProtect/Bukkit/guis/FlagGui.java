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
                    .replace("{max}", String.valueOf(this.maxPage)));
            if (this.page > 0) {
                this.guiItems[SLOT_PREV] = this.navItem(Material.ARROW, RedProtect.get().guiLang.getFlagString("prevpage"));
            }
            if (this.page < this.maxPage - 1) {
                this.guiItems[SLOT_NEXT] = this.navItem(Material.ARROW, RedProtect.get().guiLang.getFlagString("nextpage"));
            }
        }

        for (int slot = 0; slot < this.size; slot++) {
            if (this.guiItems[slot] == null) {
                this.guiItems[slot] = RedProtect.get().getConfigManager().getGuiSeparator();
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

    private ItemStack navItem(Material material, String text) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(translateAlternateColorCodes('&', text));
        item.setItemMeta(meta);
        return item;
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
                try {
                    String flag = this.inv.getItem(i).getItemMeta().getLore().get(1).replace("§0", "");
                    if (RedProtect.get().getConfigManager().getDefFlags().contains(flag)) {
                        RedProtect.get().getConfigManager().setGuiSlot(flag, i);
                    }
                } catch (Exception e) {
                    RedProtect.get().getLanguageManager().sendMessage(this.player, "gui.edit.error");
                    close(false);
                    return;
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
