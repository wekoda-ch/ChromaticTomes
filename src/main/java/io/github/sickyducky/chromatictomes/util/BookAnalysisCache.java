package io.github.sickyducky.chromatictomes.util;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.world.item.ItemStack;

/**
 * A small cache for enchanted-book analysis results and their generated signatures.
 *
 * <p>This class is intentionally independent from rendering, GUI, texture lookup,
 * and inventory scanning logic, so it can be swapped out later without affecting
 * the broader architecture.</p>
 */
public final class BookAnalysisCache {
    private final Map<ItemStack, CacheEntry> analysisCache = new HashMap<>();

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

        ItemStack cacheKey = stack.copy();
        CacheEntry cachedEntry = analysisCache.get(cacheKey);
        if (cachedEntry != null) {
            return cachedEntry;
        }

        EnchantmentAnalyzer.AnalysisResult analysis = EnchantmentAnalyzer.analyze(stack);
        String signature = BookSignatureGenerator.generateSignature(analysis);
        CacheEntry newEntry = new CacheEntry(analysis, signature);
        analysisCache.put(cacheKey, newEntry);
        return newEntry;
    }

    private record CacheEntry(
        EnchantmentAnalyzer.AnalysisResult analysis,
        String signature
    ) {
    }
}
