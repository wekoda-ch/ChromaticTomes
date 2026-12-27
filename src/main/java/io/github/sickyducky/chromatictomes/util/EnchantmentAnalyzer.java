package io.github.sickyducky.chromatictomes.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Analyzes enchanted books without touching rendering or texture logic.
 *
 * <p>This class exposes a small, reusable analysis API that can be consumed by
 * future texture-selection or registry code.</p>
 */
public final class EnchantmentAnalyzer {
    private EnchantmentAnalyzer() {
    }

    /**
     * Determines whether the provided stack represents an enchanted book: the
     * vanilla enchanted book, or any other item (for example a modded book)
     * that stores enchantments.
     *
     * @param stack the stack to inspect
     * @return {@code true} when the stack is an enchanted book item
     */
    public static boolean isEnchantedBook(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == Items.ENCHANTED_BOOK) {
            return true;
        }
        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        return stored != null && !stored.isEmpty();
    }

    /**
     * Analyzes an item stack and extracts enchantment data when it is an enchanted book.
     *
     * @param stack the stack to inspect
     * @return an analysis result that can be used by later systems
     */
    public static AnalysisResult analyze(ItemStack stack) {
        if (!isEnchantedBook(stack)) {
            return AnalysisResult.notEnchantedBook();
        }

        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        List<EnchantmentInfo> analyzedEnchantments = new ArrayList<>();

        for (var entry : enchantments.entrySet()) {
            analyzedEnchantments.add(new EnchantmentInfo(
                extractEnchantmentId(entry.getKey()),
                entry.getIntValue(),
                isCurse(entry.getKey())
            ));
        }

        return new AnalysisResult(true, List.copyOf(analyzedEnchantments));
    }

    private static boolean isCurse(Holder<Enchantment> holder) {
        try {
            return holder.is(EnchantmentTags.CURSE);
        } catch (IllegalStateException e) {
            // Tags are not loaded yet, for example a book built by another mod outside a world.
            return false;
        }
    }

    private static String extractEnchantmentId(Holder<Enchantment> holder) {
        return holder.unwrapKey()
            .map(key -> key.identifier().toString())
            .orElse("unknown");
    }

    /**
     * A lightweight representation of a single enchantment analysis result.
     *
     * @param id the enchantment identifier
     * @param level the enchantment level
     * @param curse whether the enchantment is in the {@code #minecraft:curse} tag (modded curses included)
     */
    public record EnchantmentInfo(String id, int level, boolean curse) {
    }

    /**
     * The full analysis result for an item stack.
     *
     * @param enchantedBook whether the analyzed stack is an enchanted book
     * @param enchantments the extracted enchantment data
     */
    public record AnalysisResult(boolean enchantedBook, List<EnchantmentInfo> enchantments) {
        public static AnalysisResult notEnchantedBook() {
            return new AnalysisResult(false, List.of());
        }

        /** Whether the book contains at least one curse. */
        public boolean curse() {
            for (EnchantmentInfo enchantment : enchantments) {
                if (enchantment.curse()) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Returns the highest enchantment level present on the book.
         *
         * <p>Levels above the vanilla max are preserved exactly.</p>
         *
         * @return the maximum enchantment level, or {@code 0} when no enchantments are present
         */
        public int highestEnchantmentLevel() {
            int maxLevel = 0;
            for (EnchantmentInfo enchantment : enchantments) {
                if (enchantment.level() > maxLevel) {
                    maxLevel = enchantment.level();
                }
            }
            return maxLevel;
        }

        public Optional<ThicknessCategory> thicknessCategory() {
            int level = highestEnchantmentLevel();
            if (level == 0) {
                return Optional.empty();
            }
            return Optional.of(ThicknessCategory.fromLevel(level));
        }
    }

    public enum ThicknessCategory {
        LEVEL_1,
        LEVEL_2,
        LEVEL_3,
        LEVEL_4,
        LEVEL_5,
        EXTREME;

        public static ThicknessCategory fromLevel(int level) {
            return switch (level) {
                case 1 -> LEVEL_1;
                case 2 -> LEVEL_2;
                case 3 -> LEVEL_3;
                case 4 -> LEVEL_4;
                case 5 -> LEVEL_5;
                default -> EXTREME;
            };
        }
    }
}
