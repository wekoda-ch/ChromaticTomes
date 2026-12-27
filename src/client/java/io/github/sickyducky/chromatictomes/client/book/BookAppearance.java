package io.github.sickyducky.chromatictomes.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

import io.github.sickyducky.chromatictomes.client.config.ChromaticTomesConfig;
import io.github.sickyducky.chromatictomes.util.BookColorResolver;
import io.github.sickyducky.chromatictomes.util.EnchantmentAnalyzer;
import io.github.sickyducky.chromatictomes.util.EnchantmentColorRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Client-side entry point used by the item model system to decide how an
 * enchanted book looks.
 *
 * <p>It delegates to the analysis and color logic, and caches the final look
 * (tier and color), because the game asks for it for every visible book on
 * every frame.</p>
 */
public final class BookAppearance {
    /** Tier returned when the vanilla book must be used. */
    public static final int VANILLA_TIER = 0;

    private static final int MAX_CACHED_LOOKS = 1024;
    private static final Look VANILLA_LOOK = new Look(VANILLA_TIER, -1);

    /**
     * Keyed by the stored enchantments component, which is immutable and
     * compares by value (ItemStack does not). Bounded: emptied when full.
     */
    private static final Map<ItemEnchantments, Look> LOOKS = new ConcurrentHashMap<>();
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
        return look(stack).tier();
    }

    /**
     * Returns the opaque ARGB cover color for the stack, or white (no tint)
     * when no color is configured.
     */
    public static int coverColor(ItemStack stack) {
        return look(stack).color();
    }

    private static Look look(ItemStack stack) {
        if (!isBookItem(stack)) {
            return VANILLA_LOOK;
        }
        ItemEnchantments key = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        Look look = LOOKS.get(key);
        if (look == null) {
            look = computeLook(stack);
            if (LOOKS.size() >= MAX_CACHED_LOOKS) {
                LOOKS.clear();
            }
            LOOKS.put(key, look);
        }
        return look;
    }

    private static Look computeLook(ItemStack stack) {
        EnchantmentAnalyzer.AnalysisResult analysis = analysis(stack);
        OptionalInt color = COLOR_RESOLVER.resolveColor(analysis);
        if (color.isEmpty()) {
            return VANILLA_LOOK;
        }
        int tier = analysis.thicknessCategory()
            .map(category -> category.ordinal() + 1)
            .orElse(VANILLA_TIER);
        return new Look(tier, ARGB.opaque(color.getAsInt()));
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
     * Returns the analysis, first giving an auto color to any enchantment that
     * has none yet (fallback for enchantments not seen when joining the
     * world). New auto colors are saved to the config file.
     *
     * <p>With compatibility with other mods turned off, enchantments outside
     * the {@code minecraft} namespace are dropped from the analysis: they get
     * no auto color and count neither for the color nor for the thickness, so
     * a book with only modded enchantments keeps its original model.</p>
     */
    private static EnchantmentAnalyzer.AnalysisResult analysis(ItemStack stack) {
        EnchantmentAnalyzer.AnalysisResult analysis = EnchantmentAnalyzer.analyze(stack);
        if (!ChromaticTomesConfig.modCompatibility()) {
            return vanillaOnly(analysis);
        }
        List<String> ids = new ArrayList<>();
        for (EnchantmentAnalyzer.EnchantmentInfo enchantment : analysis.enchantments()) {
            if (!"unknown".equals(enchantment.id())) {
                ids.add(enchantment.id());
            }
        }
        if (ChromaticTomesConfig.assignAutoColors(ids)) {
            ChromaticTomesConfig.save();
        }
        return analysis;
    }

    private static EnchantmentAnalyzer.AnalysisResult vanillaOnly(EnchantmentAnalyzer.AnalysisResult analysis) {
        List<EnchantmentAnalyzer.EnchantmentInfo> vanilla = new ArrayList<>();
        for (EnchantmentAnalyzer.EnchantmentInfo enchantment : analysis.enchantments()) {
            if (ChromaticTomesConfig.isAllowed(enchantment.id())) {
                vanilla.add(enchantment);
            }
        }
        return new EnchantmentAnalyzer.AnalysisResult(analysis.enchantedBook(), List.copyOf(vanilla));
    }

    /**
     * Forgets every cached look: after a color or setting change, when tags
     * (which define the curses) are reloaded, and when leaving a world.
     */
    public static void clearCache() {
        LOOKS.clear();
    }

    /** What a book looks like: its tier and its opaque ARGB cover color. */
    private record Look(int tier, int color) {
    }
}
