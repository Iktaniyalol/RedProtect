package br.net.fabiozumbi12.RedProtect.Bukkit.actions;

import br.net.fabiozumbi12.RedProtect.Bukkit.RedProtect;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

public final class RegionCreateGuard {

    private RegionCreateGuard() {
    }

    public static boolean isDenied(Player player) {
        if (player == null) {
            return false;
        }
        GameMode gm = player.getGameMode();
        if (gm != GameMode.CREATIVE && gm != GameMode.SPECTATOR) {
            return false;
        }
        return !player.hasPermission("redprotect.bypass.region-create");
    }

    public static boolean deny(Player player) {
        if (!isDenied(player)) {
            return false;
        }
        RedProtect.get().getLanguageManager().sendMessage(player, "regionbuilder.denied.gamemode");
        return true;
    }
}
