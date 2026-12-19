package br.net.fabiozumbi12.RedProtect.Bukkit.listeners;

final class BlockBreakPolicy {

    private BlockBreakPolicy() {
    }

    static boolean shouldDeny(boolean deniedByFlag, boolean bypassDeniedByFlag) {
        return deniedByFlag && !bypassDeniedByFlag;
    }
}