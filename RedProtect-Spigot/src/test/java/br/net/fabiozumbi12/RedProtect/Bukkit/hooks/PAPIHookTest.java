package br.net.fabiozumbi12.RedProtect.Bukkit.hooks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PAPIHookTest {

    @Test
    void leftSubtractsUsedFromTotal() {
        assertEquals("13", PAPIHook.left("7", "20"));
        assertEquals("0", PAPIHook.left("20", "20"));
        assertEquals("8000", PAPIHook.left("0", "8000"));
    }

    @Test
    void leftNeverGoesNegative() {
        assertEquals("0", PAPIHook.left("25", "20"));
        assertEquals("0", PAPIHook.left("21", "20"));
    }

    @Test
    void unlimitedTotalIsPassedThrough() {
        assertEquals("-1", PAPIHook.left("7", "-1"));
        assertEquals("-1", PAPIHook.left("0", "-1"));
    }

    @Test
    void nullTotalFallsBackToTotal() {
        assertNull(PAPIHook.left("7", null));
        assertNull(PAPIHook.left(null, null));
    }

    @Test
    void nullUsedFallsBackToTotal() {
        assertEquals("20", PAPIHook.left(null, "20"));
    }

    @Test
    void nonNumericUsedFallsBackToTotal() {
        assertEquals("20", PAPIHook.left("unlimited", "20"));
        assertEquals("20", PAPIHook.left("", "20"));
    }

    @Test
    void surroundingWhitespaceIsTrimmed() {
        assertEquals("13", PAPIHook.left(" 7 ", " 20 "));
    }
}
