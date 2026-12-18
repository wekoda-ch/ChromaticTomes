package io.github.sickyducky.chromatictomes.client.config;

import java.util.Map;
import java.util.TreeSet;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;

import io.github.sickyducky.chromatictomes.client.book.BookAppearance;
import io.github.sickyducky.chromatictomes.util.EnchantmentColorRegistry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Cloth Config screen listing every enchantment with its base color: vanilla
 * enchantments first, then enchantments from other mods. Only referenced when
 * Cloth Config is loaded.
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
        Map<String, Component> worldNames = ChromaticTomesConfig.worldEnchantmentNames();

        ConfigCategory vanilla = builder.getOrCreateCategory(Component.translatable("chromatic_tomes.config.category.colors"));
        for (String id : EnchantmentColorRegistry.DEFAULT_COLORS.keySet()) {
            addColorEntry(vanilla, entries, registry, id, worldNames);
        }

        // Every non-vanilla enchantment that has a color, plus those of the current world.
        TreeSet<String> modded = new TreeSet<>(registry.getAutoColors().keySet());
        modded.addAll(registry.getColors().keySet());
        modded.addAll(worldNames.keySet());
        modded.removeAll(EnchantmentColorRegistry.DEFAULT_COLORS.keySet());
        if (!modded.isEmpty()) {
            ConfigCategory category = builder.getOrCreateCategory(Component.translatable("chromatic_tomes.config.category.modded"));
            for (String id : modded) {
                addColorEntry(category, entries, registry, id, worldNames);
            }
        }
        return builder.build();
    }

    private static void addColorEntry(ConfigCategory category, ConfigEntryBuilder entries,
                                      EnchantmentColorRegistry registry, String id, Map<String, Component> worldNames) {
        int defaultColor = registry.getDefaultColor(id).orElse(registry.getColorForEnchantment(id).orElse(0xFFFFFF));
        int current = registry.getColorForEnchantment(id).orElse(defaultColor);
        Component name = worldNames.containsKey(id) ? worldNames.get(id) : enchantmentName(id);
        category.addEntry(entries.startColorField(name, current)
            .setDefaultValue(defaultColor)
            .setTooltip(Component.literal(id))
            .setSaveConsumer(rgb -> registry.setColor(id, rgb & 0xFFFFFF))
            .build());
    }

    private static Component enchantmentName(String id) {
        int colon = id.indexOf(':');
        String namespace = colon < 0 ? "minecraft" : id.substring(0, colon);
        String path = id.substring(colon + 1);
        return Component.translatableWithFallback("enchantment." + namespace + "." + path, id);
    }
}
