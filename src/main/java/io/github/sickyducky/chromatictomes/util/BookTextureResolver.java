package io.github.sickyducky.chromatictomes.util;

import java.util.Objects;
import java.util.Optional;

import io.github.sickyducky.chromatictomes.registry.BookTextureRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Resolves the texture identifier for an enchanted book by delegating to the
 * analysis cache and texture registry.
 *
 * <p>This class does not perform any rendering, GUI, inventory scanning, or
 * resource-loading work itself.</p>
 */
public final class BookTextureResolver {
    private final BookAnalysisCache analysisCache;
    private final BookTextureRegistry textureRegistry;

    public BookTextureResolver(BookAnalysisCache analysisCache, BookTextureRegistry textureRegistry) {
        this.analysisCache = Objects.requireNonNull(analysisCache, "analysisCache");
        this.textureRegistry = Objects.requireNonNull(textureRegistry, "textureRegistry");
    }

    /**
     * Resolves the texture identifier for an item stack, if it is an enchanted book.
     */
    public Optional<Identifier> resolve(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");

        if (!EnchantmentAnalyzer.isEnchantedBook(stack)) {
            return Optional.empty();
        }

        String signature = analysisCache.getSignature(stack);
        return textureRegistry.getTexture(signature);
    }
}
