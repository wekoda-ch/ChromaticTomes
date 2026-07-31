package io.github.sickyducky.chromatictomes.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.sickyducky.chromatictomes.util.EnchantmentAnalyzer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Scans the currently open container for enchanted books.
 *
 * <p>This class is intentionally separate from rendering or texture logic. It
 * provides a simple API for future systems that may need to inspect inventory
 * contents without modifying the GUI.</p>
 */
@Environment(EnvType.CLIENT)
public final class InventoryBookScanner {
    private InventoryBookScanner() {
    }

    /**
     * Scans the container currently open in the player's interface.
     *
     * @return a list of analysis results for each enchanted book found in the current container
     */
    public static List<EnchantmentAnalyzer.AnalysisResult> scanCurrentContainer() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.player == null) {
            return Collections.emptyList();
        }

        AbstractContainerMenu menu = minecraft.player.containerMenu;
        if (menu == null) {
            return Collections.emptyList();
        }

        List<EnchantmentAnalyzer.AnalysisResult> results = new ArrayList<>();
        for (var slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (EnchantmentAnalyzer.isEnchantedBook(stack)) {
                results.add(EnchantmentAnalyzer.analyze(stack));
            }
        }

        return List.copyOf(results);
    }
}
