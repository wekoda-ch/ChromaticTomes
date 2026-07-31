package io.github.sickyducky.chromatictomes.registry;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import net.minecraft.resources.Identifier;

/**
 * A lightweight registry that maps deterministic book signatures to texture identifiers.
 *
 * <p>This class is intentionally independent from rendering, GUI, inventory scanning,
 * and enchantment analysis so it can be extended later for dynamic texture loading.</p>
 */
public final class BookTextureRegistry {
    private static final String TEST_SIGNATURE = "test";

    private final Map<String, Identifier> textures = new LinkedHashMap<>();

    public BookTextureRegistry() {
        register(TEST_SIGNATURE, TextureRegistry.TEST_ENCHANTED_BOOK_TEXTURE);
    }

    /**
     * Registers a texture identifier for a deterministic book signature.
     */
    public void register(String signature, Identifier texture) {
        Objects.requireNonNull(signature, "signature");
        Objects.requireNonNull(texture, "texture");
        textures.put(signature, texture);
    }

    /**
     * Returns the registered texture for the provided signature, if present.
     */
    public Optional<Identifier> getTexture(String signature) {
        Objects.requireNonNull(signature, "signature");
        return Optional.ofNullable(textures.get(signature));
    }

    /**
     * Clears all registered signature-to-texture mappings.
     */
    public void clear() {
        textures.clear();
    }
}
