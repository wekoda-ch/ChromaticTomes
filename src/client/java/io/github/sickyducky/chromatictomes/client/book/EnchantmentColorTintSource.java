package io.github.sickyducky.chromatictomes.client.book;

import com.mojang.serialization.MapCodec;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Tint source {@code chromatic_tomes:enchantment_color}: colors the book cover
 * from its enchantments. Used in {@code assets/minecraft/items/enchanted_book.json}.
 */
public record EnchantmentColorTintSource() implements ItemTintSource {
    public static final MapCodec<EnchantmentColorTintSource> MAP_CODEC = MapCodec.unit(new EnchantmentColorTintSource());

    @Override
    public int calculate(ItemStack itemStack, ClientLevel level, LivingEntity owner) {
        return BookAppearance.coverColor(itemStack);
    }

    @Override
    public MapCodec<EnchantmentColorTintSource> type() {
        return MAP_CODEC;
    }
}
