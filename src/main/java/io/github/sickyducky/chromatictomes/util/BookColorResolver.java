package io.github.sickyducky.chromatictomes.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Resolves a final book color from enchantment analysis and configured enchantment colors.
 *
 * <p>Curses have their own color and are mixed like any other enchantment, so
 * each curse stays recognizable. A cursed book is then mixed once, half and
 * half, with {@link #CURSE_BLACK}: it is darkened by the same amount whatever
 * its number of enchantments or curses.</p>
 */
public final class BookColorResolver {
    /**
     * Black mixed into cursed books. Not 0x000000, but the lightest gray that
     * still turns the darkest pixels of the cover texture (0x383838) pure black.
     */
    public static final int CURSE_BLACK = 0x020202;

    private final EnchantmentColorRegistry colorRegistry;

    public BookColorResolver(EnchantmentColorRegistry colorRegistry) {
        this.colorRegistry = Objects.requireNonNull(colorRegistry, "colorRegistry");
    }

    public OptionalInt resolveColor(EnchantmentAnalyzer.AnalysisResult analysis) {
        if (analysis == null || !analysis.enchantedBook() || analysis.enchantments().isEmpty()) {
            return OptionalInt.empty();
        }

        List<Integer> configuredColors = new ArrayList<>();
        for (EnchantmentAnalyzer.EnchantmentInfo enchantment : analysis.enchantments()) {
            OptionalInt color = colorRegistry.getColorForEnchantment(enchantment.id());
            color.ifPresent(configuredColors::add);
        }

        if (configuredColors.isEmpty()) {
            return OptionalInt.empty();
        }

        // Similar colors are grouped into families first, so three greens do
        // not drown out one red (see ColorFamilyMixer).
        int color = ColorFamilyMixer.mix(configuredColors);
        if (analysis.curse()) {
            // Last step, applied once: same hue, half the chroma, much darker.
            color = OklabColorMixer.mixColors(color, CURSE_BLACK);
        }
        return OptionalInt.of(color);
    }
}
