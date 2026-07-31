package io.github.sickyducky.chromatictomes.registry;

import io.github.sickyducky.chromatictomes.ChromaticTomes;
import net.minecraft.resources.Identifier;

/**
 * Exposes texture identifiers that other systems can reference.
 *
 * <p>This class intentionally only defines constants and does not perform any
 * resource loading, registration, or rendering work.</p>
 */
public final class TextureRegistry {
    public static final Identifier DEFAULT_ENCHANTED_BOOK_TEXTURE = ChromaticTomes.id("textures/book/default.png");
    public static final Identifier TEST_ENCHANTED_BOOK_TEXTURE = ChromaticTomes.id("textures/book/test.png");

    private TextureRegistry() {
    }
}
