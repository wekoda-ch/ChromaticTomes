package io.github.sickyducky.chromatictomes.util;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * A simple registry that maps enchantment identifiers to base RGB colors.
 *
 * <p>It starts from {@link #DEFAULT_COLORS} (one color per vanilla
 * enchantment) and can be overridden at runtime, for example from the
 * client configuration.</p>
 *
 * <p>This class is intentionally independent from rendering, texture loading,
 * Oklab color mixing, and configuration systems.</p>
 */
public final class EnchantmentColorRegistry {
    /** Default base color of every vanilla enchantment, in display order. */
    public static final Map<String, Integer> DEFAULT_COLORS;

    static {
        Map<String, Integer> defaults = new LinkedHashMap<>();
        // Armor
        put(defaults, "protection", 0x8C9BAA);
        put(defaults, "fire_protection", 0xE8591A);
        put(defaults, "blast_protection", 0x7A5230);
        put(defaults, "projectile_protection", 0xB8A47A);
        put(defaults, "feather_falling", 0xEDEDED);
        put(defaults, "thorns", 0x2E7D32);
        put(defaults, "respiration", 0x4FC3F7);
        put(defaults, "aqua_affinity", 0x26A69A);
        put(defaults, "depth_strider", 0x1565C0);
        put(defaults, "frost_walker", 0xB3E5FC);
        put(defaults, "soul_speed", 0x3FD0D4);
        put(defaults, "swift_sneak", 0x0F5C64);
        // Any tool
        put(defaults, "unbreaking", 0x9E9E9E);
        put(defaults, "mending", 0x7CFC00);
        // Melee weapons
        put(defaults, "sharpness", 0xE53935);
        put(defaults, "smite", 0xFFE082);
        put(defaults, "bane_of_arthropods", 0x8E24AA);
        put(defaults, "knockback", 0xFFB74D);
        put(defaults, "fire_aspect", 0xFF5722);
        put(defaults, "looting", 0xFFD700);
        put(defaults, "sweeping_edge", 0xCFD8DC);
        // Tools
        put(defaults, "efficiency", 0xFFA000);
        put(defaults, "silk_touch", 0xF8BBD0);
        put(defaults, "fortune", 0x00C853);
        // Bow
        put(defaults, "power", 0xB71C1C);
        put(defaults, "punch", 0xFF8A65);
        put(defaults, "flame", 0xFF6F00);
        put(defaults, "infinity", 0x7E57C2);
        // Fishing rod
        put(defaults, "luck_of_the_sea", 0x00897B);
        put(defaults, "lure", 0x81D4FA);
        // Trident
        put(defaults, "loyalty", 0x4DB6AC);
        put(defaults, "impaling", 0x00838F);
        put(defaults, "riptide", 0x0288D1);
        put(defaults, "channeling", 0xFFF176);
        // Crossbow
        put(defaults, "multishot", 0x8D6E63);
        put(defaults, "quick_charge", 0x29B6F6);
        put(defaults, "piercing", 0x90A4AE);
        // Mace
        put(defaults, "density", 0x455A64);
        put(defaults, "breach", 0x6D4C41);
        put(defaults, "wind_burst", 0xE0F7FA);
        // Spear
        put(defaults, "lunge", 0xAD1457);
        // Curses
        put(defaults, "binding_curse", 0x880E4F);
        put(defaults, "vanishing_curse", 0x4A148C);
        DEFAULT_COLORS = Collections.unmodifiableMap(defaults);
    }

    private static void put(Map<String, Integer> map, String path, int rgb) {
        map.put("minecraft:" + path, rgb);
    }

    private final Map<String, Integer> colors = new HashMap<>(DEFAULT_COLORS);

    public OptionalInt getColorForEnchantment(String enchantmentId) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        Integer color = colors.get(enchantmentId);
        return color == null ? OptionalInt.empty() : OptionalInt.of(color);
    }

    public void setColor(String enchantmentId, int rgb) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        if (rgb < 0x000000 || rgb > 0xFFFFFF) {
            throw new IllegalArgumentException("RGB color must be between 0x000000 and 0xFFFFFF");
        }
        colors.put(enchantmentId, rgb);
    }

    /** Restores the default color of one enchantment (or removes it if it has none). */
    public void resetColor(String enchantmentId) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        Integer defaultColor = DEFAULT_COLORS.get(enchantmentId);
        if (defaultColor == null) {
            colors.remove(enchantmentId);
        } else {
            colors.put(enchantmentId, defaultColor);
        }
    }

    /** Restores every default color and drops all other entries. */
    public void resetAll() {
        colors.clear();
        colors.putAll(DEFAULT_COLORS);
    }

    /** Returns a read-only view of the current colors. */
    public Map<String, Integer> getColors() {
        return Collections.unmodifiableMap(colors);
    }
}
