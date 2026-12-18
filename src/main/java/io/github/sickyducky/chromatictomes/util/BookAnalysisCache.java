package io.github.sickyducky.chromatictomes.util;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * A small cache for enchanted-book analysis results and their generated signatures.
 *
 * <p>Entries are keyed by the book's stored enchantments component, which is
 * immutable and compares by value. (ItemStack itself does not implement
 * equals/hashCode, so it cannot be used as a key.) The cache is bounded and
 * cleared when it grows too large.</p>
 */
public final class BookAnalysisCache {
    private static final int MAX_ENTRIES = 1024;

    private final Map<ItemEnchantments, CacheEntry> analysisCache = new ConcurrentHashMap<>();

    /**
     * Returns the cached analysis result for the provided stack, computing it once
     * when the stack has not been seen before.
     */
    public EnchantmentAnalyzer.AnalysisResult getAnalysis(ItemStack stack) {
        return getOrCreateEntry(stack).analysis;
    }

    /**
     * Returns the cached signature for the provided stack, computing it once
     * when the stack has not been seen before.
     */
    public String getSignature(ItemStack stack) {
        return getOrCreateEntry(stack).signature;
    }

    /**
     * Clears all cached analysis data.
     */
    public void clear() {
        analysisCache.clear();
    }

    private CacheEntry getOrCreateEntry(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");

        if (!EnchantmentAnalyzer.isEnchantedBook(stack)) {
            return createEntry(stack);
        }

        ItemEnchantments key = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        CacheEntry cachedEntry = analysisCache.get(key);
        if (cachedEntry != null) {
            return cachedEntry;
        }

        if (analysisCache.size() >= MAX_ENTRIES) {
            analysisCache.clear();
        }
        CacheEntry newEntry = createEntry(stack);
        analysisCache.put(key, newEntry);
        return newEntry;
    }

    private static CacheEntry createEntry(ItemStack stack) {
        EnchantmentAnalyzer.AnalysisResult analysis = EnchantmentAnalyzer.analyze(stack);
        return new CacheEntry(analysis, BookSignatureGenerator.generateSignature(analysis));
    }

    private record CacheEntry(
        EnchantmentAnalyzer.AnalysisResult analysis,
        String signature
    ) {
    }
}
