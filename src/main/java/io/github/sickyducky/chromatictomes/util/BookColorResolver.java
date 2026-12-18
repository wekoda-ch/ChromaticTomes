package io.github.sickyducky.chromatictomes.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Resolves a final book color from enchantment analysis and configured enchantment colors.
 */
public final class BookColorResolver {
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
        if (configuredColors.size() == 1) {
            return OptionalInt.of(configuredColors.get(0));
        }

        // Similar colors are grouped into families first, so three greens do
        // not drown out one red (see ColorFamilyMixer).
        return OptionalInt.of(ColorFamilyMixer.mix(configuredColors));
    }
}
