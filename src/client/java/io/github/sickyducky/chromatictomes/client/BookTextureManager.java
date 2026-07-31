package io.github.sickyducky.chromatictomes.client;

import java.util.Objects;
import java.util.Optional;

import io.github.sickyducky.chromatictomes.registry.BookTextureRegistry;
import io.github.sickyducky.chromatictomes.util.BookAnalysisCache;
import io.github.sickyducky.chromatictomes.util.BookTextureResolver;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Public facade for resolving custom book textures.
 *
 * <p>This class intentionally delegates all work to the underlying resolver and
 * contains no analysis, signature generation, registry, or rendering logic.</p>
 */
public final class BookTextureManager {
    private final BookTextureResolver resolver;

    public BookTextureManager() {
        this(new BookAnalysisCache(), new BookTextureRegistry());
    }

    public BookTextureManager(BookAnalysisCache analysisCache, BookTextureRegistry textureRegistry) {
        this.resolver = new BookTextureResolver(
            Objects.requireNonNull(analysisCache, "analysisCache"),
            Objects.requireNonNull(textureRegistry, "textureRegistry")
        );
    }

    /**
     * Resolves the texture to use for the given stack, if any.
     */
    public Optional<Identifier> getTexture(ItemStack stack) {
        return resolver.resolve(stack);
    }
}
