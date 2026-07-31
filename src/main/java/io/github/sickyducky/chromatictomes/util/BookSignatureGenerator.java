package io.github.sickyducky.chromatictomes.util;

import java.util.Comparator;
import java.util.List;

/**
 * Generates deterministic signatures for analyzed enchanted books.
 *
 * <p>The resulting signature is stable regardless of the order in which
 * enchantments are discovered, which makes it suitable for future caching and
 * texture lookup logic.</p>
 */
public final class BookSignatureGenerator {
    private BookSignatureGenerator() {
    }

    /**
     * Generates a deterministic signature for an analyzed enchanted book.
     *
     * @param analysis the analysis result produced by {@link EnchantmentAnalyzer}
     * @return a stable signature string uniquely identifying the enchantment combination
     */
    public static String generateSignature(EnchantmentAnalyzer.AnalysisResult analysis) {
        if (analysis == null || !analysis.enchantedBook()) {
            return "empty";
        }

        List<EnchantmentAnalyzer.EnchantmentInfo> sortedEnchantments = analysis.enchantments().stream()
            .sorted(Comparator
                .comparing(EnchantmentAnalyzer.EnchantmentInfo::id)
                .thenComparingInt(EnchantmentAnalyzer.EnchantmentInfo::level))
            .toList();

        StringBuilder builder = new StringBuilder();
        for (EnchantmentAnalyzer.EnchantmentInfo enchantment : sortedEnchantments) {
            if (builder.length() > 0) {
                builder.append(';');
            }
            builder.append(enchantment.id())
                .append(':')
                .append(enchantment.level());
        }

        return builder.toString();
    }
}
