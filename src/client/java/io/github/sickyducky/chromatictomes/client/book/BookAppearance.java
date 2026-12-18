package io.github.sickyducky.chromatictomes.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import io.github.sickyducky.chromatictomes.client.config.ChromaticTomesConfig;
import io.github.sickyducky.chromatictomes.util.BookAnalysisCache;
import io.github.sickyducky.chromatictomes.util.BookColorResolver;
import io.github.sickyducky.chromatictomes.util.EnchantmentAnalyzer;
import io.github.sickyducky.chromatictomes.util.EnchantmentColorRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Client-side entry point used by the item model system to decide how an
 * enchanted book looks.
 *
 * <p>It only delegates to the existing analysis and color logic, so the
 * rendering side never analyzes enchantments itself.</p>
 */
public final class BookAppearance {
    /** Tier returned when the vanilla book must be used. */
    public static final int VANILLA_TIER = 0;

    private static final BookAnalysisCache ANALYSIS_CACHE = new BookAnalysisCache();
    private static final EnchantmentColorRegistry COLOR_REGISTRY = new EnchantmentColorRegistry();
    private static final BookColorResolver COLOR_RESOLVER = new BookColorResolver(COLOR_REGISTRY);

    private BookAppearance() {
    }

    /** The shared color registry used for every book; call {@link #clearCache()} after changing it. */
    public static EnchantmentColorRegistry colorRegistry() {
        return COLOR_REGISTRY;
    }

    /**
     * Returns the book tier (1 to 6, from the highest enchantment level), or
     * {@link #VANILLA_TIER} when no custom appearance applies.
     */
    public static int tier(ItemStack stack) {
        if (!isBookItem(stack)) {
            return VANILLA_TIER;
        }
        EnchantmentAnalyzer.AnalysisResult analysis = analysis(stack);
        if (COLOR_RESOLVER.resolveColor(analysis).isEmpty()) {
            return VANILLA_TIER;
        }
        return analysis.thicknessCategory()
            .map(category -> category.ordinal() + 1)
            .orElse(VANILLA_TIER);
    }

    /**
     * Returns the opaque ARGB cover color for the stack, or white (no tint)
     * when no color is configured.
     */
    public static int coverColor(ItemStack stack) {
        if (!isBookItem(stack)) {
            return -1;
        }
        OptionalInt color = COLOR_RESOLVER.resolveColor(analysis(stack));
        return color.isPresent() ? ARGB.opaque(color.getAsInt()) : -1;
    }

    /**
     * Every item model is wrapped (see {@link ModdedBookModels}), so this is
     * called for every rendered item: keep it cheap. Only the vanilla enchanted
     * book and detected modded books that store enchantments qualify.
     */
    private static boolean isBookItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == Items.ENCHANTED_BOOK) {
            return true;
        }
        return ModdedBookModels.hasModdedBookItems()
            && ChromaticTomesConfig.modCompatibility()
            && stack.has(DataComponents.STORED_ENCHANTMENTS)
            && ModdedBookModels.isModdedBookItem(BuiltInRegistries.ITEM.getKey(stack.getItem()))
            && EnchantmentAnalyzer.isEnchantedBook(stack);
    }

    /**
     * Returns the cached analysis, first giving an auto color to any
     * enchantment that has none yet (fallback for enchantments not seen when
     * joining the world). New auto colors are saved to the config file.
     *
     * <p>With compatibility with other mods turned off, enchantments outside
     * the {@code minecraft} namespace are dropped from the analysis: they get
     * no auto color and count neither for the color nor for the thickness, so
     * a book with only modded enchantments keeps its original model.</p>
     */
    private static EnchantmentAnalyzer.AnalysisResult analysis(ItemStack stack) {
        EnchantmentAnalyzer.AnalysisResult analysis = ANALYSIS_CACHE.getAnalysis(stack);
        if (!ChromaticTomesConfig.modCompatibility()) {
            return vanillaOnly(analysis);
        }
        boolean assigned = false;
        for (EnchantmentAnalyzer.EnchantmentInfo enchantment : analysis.enchantments()) {
            if (!"unknown".equals(enchantment.id()) && COLOR_REGISTRY.ensureColor(enchantment.id())) {
                assigned = true;
            }
        }
        if (assigned) {
            ChromaticTomesConfig.save();
        }
        return analysis;
    }

    private static EnchantmentAnalyzer.AnalysisResult vanillaOnly(EnchantmentAnalyzer.AnalysisResult analysis) {
        boolean allVanilla = true;
        for (EnchantmentAnalyzer.EnchantmentInfo enchantment : analysis.enchantments()) {
            if (!ChromaticTomesConfig.isAllowed(enchantment.id())) {
                allVanilla = false;
                break;
            }
        }
        if (allVanilla) {
            return analysis;
        }
        List<EnchantmentAnalyzer.EnchantmentInfo> vanilla = new ArrayList<>();
        for (EnchantmentAnalyzer.EnchantmentInfo enchantment : analysis.enchantments()) {
            if (ChromaticTomesConfig.isAllowed(enchantment.id())) {
                vanilla.add(enchantment);
            }
        }
        return new EnchantmentAnalyzer.AnalysisResult(analysis.enchantedBook(), List.copyOf(vanilla), analysis.curse());
    }

    /** Clears cached analyses, for example after a resource reload. */
    public static void clearCache() {
        ANALYSIS_CACHE.clear();
    }
}
