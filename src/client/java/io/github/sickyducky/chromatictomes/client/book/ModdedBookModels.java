package io.github.sickyducky.chromatictomes.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.sickyducky.chromatictomes.ChromaticTomes;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;

/**
 * Gives Chromatic Tomes covers to enchanted-book items from other mods, but
 * only when they use the vanilla enchanted book texture.
 *
 * <p>Before baking, every item model (other than the vanilla enchanted book,
 * which has its own item definition) that is a plain {@code minecraft:model}
 * whose model is {@code minecraft:item/enchanted_book}, or whose resolved
 * {@code layer0} texture is {@code minecraft:item/enchanted_book}, is wrapped
 * in the same range dispatch as {@code assets/minecraft/items/enchanted_book.json}.
 * The fallback is the item's original model, so books without stored
 * enchantments look exactly as before. Items with any other texture are left
 * untouched.</p>
 */
public final class ModdedBookModels implements ModelLoadingPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("chromatic_tomes");
    private static final Identifier VANILLA_BOOK_ITEM = Identifier.withDefaultNamespace("enchanted_book");
    private static final Identifier VANILLA_BOOK_MODEL = Identifier.withDefaultNamespace("item/enchanted_book");
    private static final Identifier VANILLA_BOOK_TEXTURE = Identifier.withDefaultNamespace("item/enchanted_book");
    private static final String[] TIER_SUFFIXES = {"i", "ii", "iii", "iv", "v", "vi"};

    @Override
    public void initialize(Context context) {
        context.modifyItemModelOnLoad().register(ModdedBookModels::wrapVanillaBook);
        context.modifyItemModelBeforeBake().register(ModdedBookModels::wrapIfVanillaBookTexture);
    }

    /**
     * Makes sure {@code minecraft:enchanted_book} always uses Chromatic Tomes
     * covers, even when another mod or resource pack replaces
     * {@code assets/minecraft/items/enchanted_book.json} after ours (Enchantments
     * Encore does). Whatever item model is loaded becomes the fallback, so books
     * without a color keep that look. Done on load, so our tier models are
     * always resolved.
     */
    private static ClientItem wrapVanillaBook(ClientItem item, ModelModifier.OnLoadItem.Context context) {
        if (!VANILLA_BOOK_ITEM.equals(context.itemId()) || isChromaticBook(item.model())) {
            return item;
        }
        LOGGER.info("[Chromatic Tomes] The enchanted_book item model was replaced by another mod or resource pack; applying Chromatic Tomes covers on top of it");
        return new ClientItem(chromaticBook(item.model()), item.properties(), item.registrySwapper());
    }

    private static boolean isChromaticBook(ItemModel.Unbaked model) {
        return model instanceof RangeSelectItemModel.Unbaked range && range.property() instanceof BookTierProperty;
    }

    private static ItemModel.Unbaked wrapIfVanillaBookTexture(ItemModel.Unbaked model, ModelModifier.BeforeBakeItem.Context context) {
        if (VANILLA_BOOK_ITEM.equals(context.itemId())
            || !(model instanceof CuboidItemModelWrapper.Unbaked plain)
            || !usesVanillaBookTexture(plain.model(), context)) {
            return model;
        }
        LOGGER.info("[Chromatic Tomes] Using Chromatic Tomes covers for {} (model {})", context.itemId(), plain.model());
        return chromaticBook(model);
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
            // Unusual or broken model: leave the item alone.
            return false;
        }
    }

    /** Same range dispatch as our enchanted_book.json, falling back to {@code original}. */
    private static ItemModel.Unbaked chromaticBook(ItemModel.Unbaked original) {
        List<RangeSelectItemModel.Entry> entries = new ArrayList<>(TIER_SUFFIXES.length);
        for (int i = 0; i < TIER_SUFFIXES.length; i++) {
            ItemModel.Unbaked tierModel = new CuboidItemModelWrapper.Unbaked(
                ChromaticTomes.id("item/enchanted_book_" + TIER_SUFFIXES[i]),
                Optional.empty(),
                List.of(new EnchantmentColorTintSource())
            );
            entries.add(new RangeSelectItemModel.Entry(i + 1, tierModel));
        }
        return new RangeSelectItemModel.Unbaked(Optional.empty(), new BookTierProperty(), 1.0f, entries, Optional.of(original));
    }
}
