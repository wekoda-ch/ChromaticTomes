package io.github.sickyducky.chromatictomes.util;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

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
        put(defaults, "protection", 0xA7B4C8);
        put(defaults, "fire_protection", 0xD84315);
        put(defaults, "blast_protection", 0x8E7CC3);
        put(defaults, "projectile_protection", 0xE6C88A);
        put(defaults, "feather_falling", 0xF5F5F5);
        put(defaults, "thorns", 0x1B9E77);
        put(defaults, "respiration", 0x5AC8FA);
        put(defaults, "aqua_affinity", 0x00BFA5);
        put(defaults, "depth_strider", 0x1E5BFF);
        put(defaults, "frost_walker", 0xA8E6FF);
        put(defaults, "soul_speed", 0x18D6C4);
        put(defaults, "swift_sneak", 0x3F51B5);
        // Any tool
        put(defaults, "unbreaking", 0xA1887F);
        put(defaults, "mending", 0xC6FF00);
        // Melee weapons
        put(defaults, "sharpness", 0xFF1744);
        put(defaults, "smite", 0xFFF59D);
        put(defaults, "bane_of_arthropods", 0xB04DFF);
        put(defaults, "knockback", 0x64B5F6);
        put(defaults, "fire_aspect", 0xFF6D00);
        put(defaults, "looting", 0xFFD600);
        put(defaults, "sweeping_edge", 0xE0E0E0);
        // Tools
        put(defaults, "efficiency", 0x00E5FF);
        put(defaults, "silk_touch", 0xF48FB1);
        put(defaults, "fortune", 0x00C853);
        // Bow
        put(defaults, "power", 0xD32F2F);
        put(defaults, "punch", 0x4FC3F7);
        put(defaults, "flame", 0xFFC400);
        put(defaults, "infinity", 0xE040FB);
        // Fishing rod
        put(defaults, "luck_of_the_sea", 0x2ECC71);
        put(defaults, "lure", 0xF06292);
        // Trident
        put(defaults, "loyalty", 0xB388FF);
        put(defaults, "impaling", 0x1DE9B6);
        put(defaults, "riptide", 0x2962FF);
        put(defaults, "channeling", 0xFFEA00);
        // Crossbow
        put(defaults, "multishot", 0xFF9100);
        put(defaults, "quick_charge", 0x40C4FF);
        put(defaults, "piercing", 0xCFD8DC);
        // Mace
        put(defaults, "density", 0x78909C);
        put(defaults, "breach", 0xD4E157);
        put(defaults, "wind_burst", 0x80D8FF);
        // Spear
        put(defaults, "lunge", 0xFF4081);
        // Curses
        put(defaults, "binding_curse", 0x880E4F);
        put(defaults, "vanishing_curse", 0x4A148C);
        DEFAULT_COLORS = Collections.unmodifiableMap(defaults);
    }

    private static void put(Map<String, Integer> map, String path, int rgb) {
        map.put("minecraft:" + path, rgb);
    }

    /** Default colors plus user overrides. */
    private final Map<String, Integer> colors = new ConcurrentHashMap<>(DEFAULT_COLORS);
    /** Generated colors for enchantments without a default (usually from other mods). */
    private final Map<String, Integer> autoColors = new ConcurrentHashMap<>();

    public OptionalInt getColorForEnchantment(String enchantmentId) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        Integer color = colors.get(enchantmentId);
        if (color == null) {
            color = autoColors.get(enchantmentId);
        }
        return color == null ? OptionalInt.empty() : OptionalInt.of(color);
    }

    /**
     * Returns the color an enchantment goes back to on reset: its built-in
     * default, else its auto color.
     */
    public OptionalInt getDefaultColor(String enchantmentId) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        Integer color = DEFAULT_COLORS.get(enchantmentId);
        if (color == null) {
            color = autoColors.get(enchantmentId);
        }
        return color == null ? OptionalInt.empty() : OptionalInt.of(color);
    }

    /**
     * Gives {@code enchantmentId} an auto color if it has no color at all,
     * distinct from every color in use.
     *
     * @return {@code true} if a new auto color was assigned
     */
    public synchronized boolean ensureColor(String enchantmentId) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        if (colors.containsKey(enchantmentId) || autoColors.containsKey(enchantmentId)) {
            return false;
        }
        Set<Integer> used = new HashSet<>(colors.values());
        used.addAll(autoColors.values());
        autoColors.put(enchantmentId, AutoColorGenerator.generate(enchantmentId, used));
        return true;
    }

    /** Sets a stored auto color (for example when loading the config file). */
    public void setAutoColor(String enchantmentId, int rgb) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        if (rgb < 0x000000 || rgb > 0xFFFFFF) {
            throw new IllegalArgumentException("RGB color must be between 0x000000 and 0xFFFFFF");
        }
        autoColors.put(enchantmentId, rgb);
    }

    /** Returns a read-only view of the auto colors. */
    public Map<String, Integer> getAutoColors() {
        return Collections.unmodifiableMap(autoColors);
    }

    public void setColor(String enchantmentId, int rgb) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        if (rgb < 0x000000 || rgb > 0xFFFFFF) {
            throw new IllegalArgumentException("RGB color must be between 0x000000 and 0xFFFFFF");
        }
        colors.put(enchantmentId, rgb);
    }

    /**
     * Restores the default color of one enchantment. For an enchantment
     * without a built-in default, this drops the override so its auto color
     * applies again.
     */
    public void resetColor(String enchantmentId) {
        Objects.requireNonNull(enchantmentId, "enchantmentId");
        Integer defaultColor = DEFAULT_COLORS.get(enchantmentId);
        if (defaultColor == null) {
            colors.remove(enchantmentId);
        } else {
            colors.put(enchantmentId, defaultColor);
        }
    }

    /** Restores every default color and drops all overrides and auto colors. */
    public void resetAll() {
        colors.clear();
        colors.putAll(DEFAULT_COLORS);
        autoColors.clear();
    }

    /** Returns a read-only view of the current colors. */
    public Map<String, Integer> getColors() {
        return Collections.unmodifiableMap(colors);
    }
}
