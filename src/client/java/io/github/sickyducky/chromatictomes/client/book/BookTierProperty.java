package io.github.sickyducky.chromatictomes.client.book;

import com.mojang.serialization.MapCodec;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;

/**
 * Numeric item model property {@code chromatic_tomes:book_tier}: 0 for a vanilla
 * book, 1 to 6 for a custom book (from the highest enchantment level).
 * Used by {@code minecraft:range_dispatch} in {@code assets/minecraft/items/enchanted_book.json}.
 */
public record BookTierProperty() implements RangeSelectItemModelProperty {
    public static final MapCodec<BookTierProperty> MAP_CODEC = MapCodec.unit(new BookTierProperty());

    @Override
    public float get(ItemStack itemStack, ClientLevel level, ItemOwner owner, int seed) {
        return BookAppearance.tier(itemStack);
    }

    @Override
    public MapCodec<BookTierProperty> type() {
        return MAP_CODEC;
    }
}
