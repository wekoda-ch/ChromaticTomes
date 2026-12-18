package io.github.sickyducky.chromatictomes.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.sickyducky.chromatictomes.ChromaticTomes;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;

/**
 * Makes Chromatic Tomes covers win over any other mod or resource pack.
 *
 * <p>How:</p>
 * <ul>
 *   <li>Every item model definition is wrapped, just before baking and in the
 *       very last Fabric phase ({@link ModelModifier#WRAP_LAST_PHASE}), in the
 *       same range dispatch as {@code assets/minecraft/items/enchanted_book.json}.
 *       The fallback is whatever model was there after every other mod and
 *       resource pack had its say. This also covers enchanted books whose
 *       {@code minecraft:item_model} component points to another model.</li>
 *   <li>{@link BookTierProperty} returns 0 (the original model, unchanged)
 *       unless the stack is {@code minecraft:enchanted_book}, or an item from
 *       another mod whose model uses the vanilla enchanted book texture, and
 *       its enchantments have a color. So other items never change.</li>
 *   <li>Our six tier models are registered as extra models, so they are always
 *       loaded, whoever wins {@code items/enchanted_book.json}.</li>
 * </ul>
 */
public final class ModdedBookModels implements ModelLoadingPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("chromatic_tomes");
    private static final Identifier VANILLA_BOOK_MODEL = Identifier.withDefaultNamespace("item/enchanted_book");
    private static final Identifier VANILLA_BOOK_TEXTURE = Identifier.withDefaultNamespace("item/enchanted_book");
    private static final String[] TIER_SUFFIXES = {"i", "ii", "iii", "iv", "v", "vi"};
    private static final List<ExtraModelKey<Boolean>> TIER_MODEL_KEYS = new ArrayList<>();

    static {
        for (String suffix : TIER_SUFFIXES) {
            TIER_MODEL_KEYS.add(ExtraModelKey.create(() -> "chromatic_tomes:enchanted_book_" + suffix));
        }
    }

    /** Ids of non-vanilla items whose own model uses the vanilla enchanted book texture. */
    private static volatile Set<Identifier> moddedBookItems = Set.of();

    /** Whether an item (by registry id) was detected as a modded enchanted book. */
    public static boolean isModdedBookItem(Identifier itemId) {
        return moddedBookItems.contains(itemId);
    }

    public static boolean hasModdedBookItems() {
        return !moddedBookItems.isEmpty();
    }

    @Override
    public void initialize(Context context) {
        // Called on every model reload: start a fresh detection.
        Set<Identifier> detected = ConcurrentHashMap.newKeySet();
        moddedBookItems = detected;

        for (int i = 0; i < TIER_SUFFIXES.length; i++) {
            context.addModel(TIER_MODEL_KEYS.get(i), new SimpleUnbakedExtraModel<>(tierModelId(i), (resolved, baker) -> Boolean.TRUE));
        }

        context.modifyItemModelBeforeBake().register(ModelModifier.WRAP_LAST_PHASE,
            (model, ctx) -> wrap(model, ctx, detected));
    }

    private static ItemModel.Unbaked wrap(ItemModel.Unbaked model, ModelModifier.BeforeBakeItem.Context context, Set<Identifier> detected) {
        if (isChromaticBook(model)) {
            return model;
        }
        if (!context.itemId().equals(Identifier.withDefaultNamespace("enchanted_book"))
            && model instanceof CuboidItemModelWrapper.Unbaked plain
            && usesVanillaBookTexture(plain.model(), context)) {
            detected.add(context.itemId());
            LOGGER.info("[Chromatic Tomes] Using Chromatic Tomes covers for {} (model {})", context.itemId(), plain.model());
        }
        return chromaticBook(model);
    }

    private static boolean isChromaticBook(ItemModel.Unbaked model) {
        return model instanceof RangeSelectItemModel.Unbaked range && range.property() instanceof BookTierProperty;
    }

    private static boolean usesVanillaBookTexture(Identifier modelId, ModelModifier.BeforeBakeItem.Context context) {
        if (VANILLA_BOOK_MODEL.equals(modelId)) {
            return true;
        }
        try {
            ResolvedModel resolved = context.bakingContext().blockModelBaker().getModel(modelId);
            Material layer0 = resolved.getTopTextureSlots().getMaterial("layer0");
            return layer0 != null && VANILLA_BOOK_TEXTURE.equals(layer0.sprite());
        } catch (RuntimeException e) {
            // Unusual or broken model: not treated as a book.
            return false;
        }
    }

    private static Identifier tierModelId(int index) {
        return ChromaticTomes.id("item/enchanted_book_" + TIER_SUFFIXES[index]);
    }

    /** Same range dispatch as our enchanted_book.json, falling back to {@code original}. */
    private static ItemModel.Unbaked chromaticBook(ItemModel.Unbaked original) {
        List<RangeSelectItemModel.Entry> entries = new ArrayList<>(TIER_SUFFIXES.length);
        for (int i = 0; i < TIER_SUFFIXES.length; i++) {
            ItemModel.Unbaked tierModel = new CuboidItemModelWrapper.Unbaked(
                tierModelId(i),
                Optional.empty(),
                List.of(new EnchantmentColorTintSource())
            );
            entries.add(new RangeSelectItemModel.Entry(i + 1, tierModel));
        }
        return new RangeSelectItemModel.Unbaked(Optional.empty(), new BookTierProperty(), 1.0f, entries, Optional.of(original));
    }
}
