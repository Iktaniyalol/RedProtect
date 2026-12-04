/*
 * Copyright (c) 2012-2024 - @FabioZumbi12
 * Last Modified: 07/05/2024 20:14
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

package br.net.fabiozumbi12.RedProtect.Bukkit.helpers;

import br.net.fabiozumbi12.RedProtect.Bukkit.RedProtect;
import br.net.fabiozumbi12.RedProtect.Core.config.Category.FlagGuiCategory;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Openable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.LingeringPotionSplashEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.projectiles.ProjectileSource;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class VersionHelperLatest implements VersionHelper {

    @Override
    public String getVersion() {
        return "Latest";
    }

    public Set<Location> getPortalLocations(PortalCreateEvent e) {
        return e.getBlocks().stream().map(BlockState::getLocation).collect(Collectors.toSet());
    }

    public boolean denyEntLingPot(ProjectileHitEvent e, World world) {
        return RedProtect.get().getUtil().denyPotion(((LingeringPotionSplashEvent) e).getEntity().getItem(), world);
    }

    public Entity getEntLingPot(ProjectileHitEvent e) {
        return e.getEntity();
    }

    public ProjectileSource getPlayerLingPot(ProjectileHitEvent e) {
        return e.getEntity().getShooter();
    }

    public Block getBlockRelative(Block block) {
        if (block.getState() instanceof Sign) {
            Directional dir = (Directional) block.getBlockData();
            return block.getRelative(dir.getFacing().getOppositeFace());
        }
        return null;
    }

    public void toggleDoor(Block b) {
        if (b.getBlockData() instanceof Openable openable) {
            openable.setOpen(!openable.isOpen());
            b.setBlockData(openable);
        }
    }

    public boolean isOpenable(Block b) {
        return b.getBlockData() instanceof Openable;
    }


    @Override
    public FlagGuiCategory setGuiItems(FlagGuiCategory guiRoot) {
        RedProtect.get().logger.info("Loading GuiFlags for 1.14+");
        if (guiRoot.gui_separator.material.isEmpty())
            guiRoot.gui_separator.material = Material.WHITE_STAINED_GLASS_PANE.name();

        if (guiRoot.gui_flags.isEmpty()) {
            guiRoot.gui_flags.put("allow-fly", new FlagGuiCategory.GuiFlag(Material.FEATHER.name(), 8));
            guiRoot.gui_flags.put("allow-home", new FlagGuiCategory.GuiFlag(Material.COMPASS.name(), 2));
            guiRoot.gui_flags.put("allow-spawner", new FlagGuiCategory.GuiFlag(Material.LEAD.name(), 10));
            guiRoot.gui_flags.put("build", new FlagGuiCategory.GuiFlag(Material.DIRT.name(), 13));
            guiRoot.gui_flags.put("button", new FlagGuiCategory.GuiFlag(Material.STONE_BUTTON.name(), 6));
            guiRoot.gui_flags.put("chest", new FlagGuiCategory.GuiFlag(Material.TRAPPED_CHEST.name(), 3));
            guiRoot.gui_flags.put("door", new FlagGuiCategory.GuiFlag(Material.ACACIA_DOOR.name(), 0));
            guiRoot.gui_flags.put("ender-chest", new FlagGuiCategory.GuiFlag(Material.ENDER_CHEST.name(), 22));
            guiRoot.gui_flags.put("fishing", new FlagGuiCategory.GuiFlag(Material.FISHING_ROD.name(), 28));
            guiRoot.gui_flags.put("lever", new FlagGuiCategory.GuiFlag(Material.LEVER.name(), 5));
            guiRoot.gui_flags.put("minecart", new FlagGuiCategory.GuiFlag(Material.MINECART.name(), 25));
            guiRoot.gui_flags.put("mob-loot", new FlagGuiCategory.GuiFlag(Material.MYCELIUM.name(), 32));
            guiRoot.gui_flags.put("passives", new FlagGuiCategory.GuiFlag(Material.SADDLE.name(), 33));
            guiRoot.gui_flags.put("press-plate", new FlagGuiCategory.GuiFlag(Material.LIGHT_WEIGHTED_PRESSURE_PLATE.name(), 17));
            guiRoot.gui_flags.put("pvp", new FlagGuiCategory.GuiFlag(Material.STONE_SWORD.name(), 20));
            guiRoot.gui_flags.put("redstone", new FlagGuiCategory.GuiFlag(Material.REDSTONE.name(), 14));
            guiRoot.gui_flags.put("push-and-pull", new FlagGuiCategory.GuiFlag(Material.FISHING_ROD.name(), 21));
            guiRoot.gui_flags.put("can-pet", new FlagGuiCategory.GuiFlag(Material.BONE.name(), 11));
            guiRoot.gui_flags.put("can-back", new FlagGuiCategory.GuiFlag(Material.ENDER_EYE.name(), 15));
            guiRoot.gui_flags.put("can-collide", new FlagGuiCategory.GuiFlag(Material.SHIELD.name(), 23));
            guiRoot.gui_flags.put("can-hunger", new FlagGuiCategory.GuiFlag(Material.COOKED_BEEF.name(), 24));
        }

        for (String key : RedProtect.get().getConfigManager().getDefFlagsValues().keySet()) {
            guiRoot.gui_flags.putIfAbsent(key, new FlagGuiCategory.GuiFlag(
                    DEF_FLAG_ICONS.getOrDefault(key, Material.GOLDEN_APPLE).name(),
                    DEF_FLAG_SLOTS.getOrDefault(key, 0)));
        }
        return guiRoot;
    }

    private static final Map<String, Material> DEF_FLAG_ICONS = new HashMap<>();
    private static final Map<String, Integer> DEF_FLAG_SLOTS = new HashMap<>();

    static {
        DEF_FLAG_ICONS.put("allow-effects", Material.BEACON);
        DEF_FLAG_ICONS.put("allow-potions", Material.BREWING_STAND);
        DEF_FLAG_ICONS.put("block-transform", Material.PISTON);
        DEF_FLAG_ICONS.put("can-grow", Material.BONE_MEAL);
        DEF_FLAG_ICONS.put("fire", Material.CAMPFIRE);
        DEF_FLAG_ICONS.put("flow", Material.WATER_BUCKET);
        DEF_FLAG_ICONS.put("flow-damage", Material.LAVA_BUCKET);
        DEF_FLAG_ICONS.put("gravity", Material.SAND);
        DEF_FLAG_ICONS.put("iceform-player", Material.ICE);
        DEF_FLAG_ICONS.put("iceform-world", Material.PACKED_ICE);
        DEF_FLAG_ICONS.put("leaves-decay", Material.OAK_LEAVES);
        DEF_FLAG_ICONS.put("smart-door", Material.IRON_DOOR);
        DEF_FLAG_ICONS.put("spawn-animals", Material.HAY_BLOCK);
        DEF_FLAG_ICONS.put("spawn-monsters", Material.SPAWNER);
        DEF_FLAG_ICONS.put("teleport", Material.CHORUS_FRUIT);
        DEF_FLAG_ICONS.put("use-potions", Material.GLASS_BOTTLE);
        DEF_FLAG_ICONS.put("spawn-wither", Material.WITHER_SKELETON_SKULL);
        DEF_FLAG_ICONS.put("cropsfarm", Material.WHEAT);
        DEF_FLAG_ICONS.put("treefarm", Material.OAK_SAPLING);
        DEF_FLAG_ICONS.put("minefarm", Material.STONE_PICKAXE);

        DEF_FLAG_SLOTS.put("allow-effects", 34);
        DEF_FLAG_SLOTS.put("allow-potions", 35);
        DEF_FLAG_SLOTS.put("block-transform", 36);
        DEF_FLAG_SLOTS.put("can-grow", 37);
        DEF_FLAG_SLOTS.put("fire", 38);
        DEF_FLAG_SLOTS.put("flow", 39);
        DEF_FLAG_SLOTS.put("flow-damage", 40);
        DEF_FLAG_SLOTS.put("gravity", 41);
        DEF_FLAG_SLOTS.put("iceform-player", 42);
        DEF_FLAG_SLOTS.put("iceform-world", 43);
        DEF_FLAG_SLOTS.put("leaves-decay", 44);
        DEF_FLAG_SLOTS.put("smart-door", 45);
        DEF_FLAG_SLOTS.put("spawn-animals", 46);
        DEF_FLAG_SLOTS.put("spawn-monsters", 47);
        DEF_FLAG_SLOTS.put("teleport", 48);
        DEF_FLAG_SLOTS.put("use-potions", 49);
        DEF_FLAG_SLOTS.put("spawn-wither", 50);
        DEF_FLAG_SLOTS.put("cropsfarm", 51);
        DEF_FLAG_SLOTS.put("treefarm", 52);
        DEF_FLAG_SLOTS.put("minefarm", 53);
    }

    @Override
    public boolean existParticle(String particle) {
        return Arrays.stream(Particle.values()).anyMatch((it) -> it.name().equalsIgnoreCase(particle));
    }

    @Override
    public boolean spawnParticle(World world, String particle, double x, double y, double z) {
        Optional<Particle> optional = Arrays.stream(Particle.values())
                .filter((it) -> it.name().equalsIgnoreCase(particle))
                .findAny();
        if (optional.isPresent()) {
            world.spawnParticle(optional.get(), x, y, z, 1, 0, 0, 0, 0);
            return true;
        } else return false;
    }

    @Override
    public boolean spawnParticle(Player player, String particle, double x, double y, double z) {
        Optional<Particle> optional = Arrays.stream(Particle.values())
                .filter((it) -> it.name().equalsIgnoreCase(particle))
                .findAny();
        if (optional.isPresent()) {
            player.spawnParticle(optional.get(), x, y, z, 1, 0, 0, 0, 0);
            return true;
        } else return false;
    }
}

