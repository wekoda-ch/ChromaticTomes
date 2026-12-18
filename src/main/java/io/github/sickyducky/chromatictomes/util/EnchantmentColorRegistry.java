package io.github.sickyducky.chromatictomes.util;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * A simple registry that maps enchantment identifiers to base RGB colors.
 *
 * <p>This class is intentionally independent from rendering, texture loading,
 * Oklab color mixing, and configuration systems.</p>
 */
public final class EnchantmentColorRegistry {
    private final Map<String, Integer> colors = new HashMap<>();

    public EnchantmentColorRegistry() {
        // Small temporary test mapping set for validation during development.
        colors.put("minecraft:sharpness", 0xFF0000);
        colors.put("minecraft:protection", 0x00FF00);
        colors.put("minecraft:efficiency", 0x0000FF);
    }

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
}
