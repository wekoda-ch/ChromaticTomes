package io.github.sickyducky.chromatictomes.client.config;

import java.util.Map;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;

import io.github.sickyducky.chromatictomes.client.book.BookAppearance;
import io.github.sickyducky.chromatictomes.util.EnchantmentColorRegistry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Cloth Config screen listing every enchantment with its base color.
 * Only referenced when Cloth Config is loaded.
 */
final class ClothConfigScreen {
    private ClothConfigScreen() {
    }

    static Screen create(Screen parent) {
        EnchantmentColorRegistry registry = BookAppearance.colorRegistry();
        ConfigBuilder builder = ConfigBuilder.create()
            .setParentScreen(parent)
            .setTitle(Component.translatable("chromatic_tomes.config.title"))
            .setSavingRunnable(ChromaticTomesConfig::save);
        ConfigEntryBuilder entries = builder.entryBuilder();
        ConfigCategory category = builder.getOrCreateCategory(Component.translatable("chromatic_tomes.config.category.colors"));

        for (Map.Entry<String, Integer> entry : EnchantmentColorRegistry.DEFAULT_COLORS.entrySet()) {
            String id = entry.getKey();
            int current = registry.getColorForEnchantment(id).orElse(entry.getValue());
            category.addEntry(entries.startColorField(enchantmentName(id), current)
                .setDefaultValue(entry.getValue())
                .setTooltip(Component.literal(id))
                .setSaveConsumer(rgb -> registry.setColor(id, rgb & 0xFFFFFF))
                .build());
        }
        return builder.build();
    }

    private static Component enchantmentName(String id) {
        int colon = id.indexOf(':');
        String namespace = colon < 0 ? "minecraft" : id.substring(0, colon);
        String path = id.substring(colon + 1);
        return Component.translatableWithFallback("enchantment." + namespace + "." + path, id);
    }
}
