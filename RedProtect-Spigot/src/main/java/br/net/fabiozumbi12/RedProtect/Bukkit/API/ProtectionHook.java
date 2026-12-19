package br.net.fabiozumbi12.RedProtect.Bukkit.API;

import br.net.fabiozumbi12.RedProtect.Bukkit.Region;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public interface ProtectionHook {

    Boolean canBuild(Player p, Region r);

    Boolean canPvp(Player attacker, Player victim, Region r);

    Boolean allowExplosion(Entity source, Region r);

    Boolean canInteract(Player p, Region r);

    default Boolean allowMobGrief(Entity source, Region r) {
        return null;
    }

    default Boolean bypassDenyBreak(Player p, Region r, Block block) {
        return null;
    }

    boolean isLocked(Region r);
}
