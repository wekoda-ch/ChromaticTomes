package io.github.sickyducky.chromatictomes.client.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Mod Menu entrypoint. Only loaded by Mod Menu itself; the config screen
 * needs Cloth Config, so without it a message says what to install.
 */
public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (!FabricLoader.getInstance().isModLoaded("cloth-config")) {
            return ModMenuIntegration::missingClothConfig;
        }
        return ClothConfigScreen::create;
    }

    private static Screen missingClothConfig(Screen parent) {
        return new AlertScreen(
            () -> Minecraft.getInstance().gui.setScreen(parent),
            Component.translatable("chromatic_tomes.config.title"),
            Component.translatable("chromatic_tomes.config.missing_cloth_config")
        );
    }
}
