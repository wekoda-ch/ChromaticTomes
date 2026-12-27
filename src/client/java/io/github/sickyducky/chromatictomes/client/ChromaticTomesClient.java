package io.github.sickyducky.chromatictomes.client;

import io.github.sickyducky.chromatictomes.ChromaticTomes;
import io.github.sickyducky.chromatictomes.client.book.BookAppearance;
import io.github.sickyducky.chromatictomes.client.book.BookTierProperty;
import io.github.sickyducky.chromatictomes.client.book.EnchantmentColorTintSource;
import io.github.sickyducky.chromatictomes.client.book.ModdedBookModels;
import io.github.sickyducky.chromatictomes.client.config.ChromaticTomesConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;

public class ChromaticTomesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Item model building blocks used by assets/minecraft/items/enchanted_book.json.
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, ChromaticTomes.id("enchantment_color"), EnchantmentColorTintSource.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, ChromaticTomes.id("book_tier"), BookTierProperty.MAP_CODEC);

		// Chromatic covers for modded enchanted books that use the vanilla texture.
		ModelLoadingPlugin.register(new ModdedBookModels());

		// Per-enchantment color overrides and auto colors from config/chromatic_tomes.json.
		ChromaticTomesConfig.load();

		// Give every enchantment of the joined world (modded ones included) a color.
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
			ChromaticTomesConfig.onJoinWorld(handler.registryAccess()));

		// Curses come from a tag, so a data pack reload can change them. Leaving a world
		// drops its enchantments, so that the cache does not keep the old world in memory.
		CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> BookAppearance.clearCache());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> BookAppearance.clearCache());
	}
}
