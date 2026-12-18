package io.github.sickyducky.chromatictomes.client;

import io.github.sickyducky.chromatictomes.ChromaticTomes;
import io.github.sickyducky.chromatictomes.client.book.BookTierProperty;
import io.github.sickyducky.chromatictomes.client.book.EnchantmentColorTintSource;
import io.github.sickyducky.chromatictomes.client.config.ChromaticTomesConfig;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;

public class ChromaticTomesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Item model building blocks used by assets/minecraft/items/enchanted_book.json.
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, ChromaticTomes.id("enchantment_color"), EnchantmentColorTintSource.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, ChromaticTomes.id("book_tier"), BookTierProperty.MAP_CODEC);

		// Per-enchantment color overrides from config/chromatic_tomes.json.
		ChromaticTomesConfig.load();
	}
}
