package io.github.sickyducky.chromatictomes.client.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.sickyducky.chromatictomes.client.book.BookAppearance;
import io.github.sickyducky.chromatictomes.util.EnchantmentColorRegistry;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Client configuration stored in {@code config/chromatic_tomes.json}:
 * <pre>{"colors": {"minecraft:sharpness": "#E53935"}}</pre>
 *
 * <p>Only colors that differ from {@link EnchantmentColorRegistry#DEFAULT_COLORS}
 * are written. A missing or invalid file keeps the defaults.</p>
 */
public final class ChromaticTomesConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("chromatic_tomes");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "chromatic_tomes.json";

    private ChromaticTomesConfig() {
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    /** Loads overrides from disk into the shared registry. */
    public static void load() {
        EnchantmentColorRegistry registry = BookAppearance.colorRegistry();
        registry.resetAll();
        Path path = path();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                JsonElement root = JsonParser.parseReader(reader);
                if (root.isJsonObject() && root.getAsJsonObject().get("colors") instanceof JsonObject colors) {
                    for (Map.Entry<String, JsonElement> entry : colors.entrySet()) {
                        Integer rgb = parseColor(entry.getValue());
                        if (rgb == null) {
                            LOGGER.warn("[Chromatic Tomes] Ignoring invalid color for {} in {}: {}", entry.getKey(), FILE_NAME, entry.getValue());
                        } else {
                            registry.setColor(entry.getKey(), rgb);
                        }
                    }
                } else {
                    LOGGER.warn("[Chromatic Tomes] {} has no \"colors\" object, using default colors", FILE_NAME);
                }
            } catch (Exception e) {
                LOGGER.warn("[Chromatic Tomes] Could not read {}, using default colors", path, e);
            }
        }
        BookAppearance.clearCache();
    }

    /** Writes the shared registry's non-default colors to disk. */
    public static void save() {
        JsonObject colors = new JsonObject();
        Map<String, Integer> sorted = new TreeMap<>(BookAppearance.colorRegistry().getColors());
        for (Map.Entry<String, Integer> entry : sorted.entrySet()) {
            if (!entry.getValue().equals(EnchantmentColorRegistry.DEFAULT_COLORS.get(entry.getKey()))) {
                colors.addProperty(entry.getKey(), String.format("#%06X", entry.getValue()));
            }
        }
        JsonObject root = new JsonObject();
        root.add("colors", colors);
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            LOGGER.warn("[Chromatic Tomes] Could not write {}", path, e);
        }
        BookAppearance.clearCache();
    }

    private static Integer parseColor(JsonElement value) {
        if (value == null || !value.isJsonPrimitive()) {
            return null;
        }
        String text = value.getAsString().trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        } else if (text.startsWith("0x") || text.startsWith("0X")) {
            text = text.substring(2);
        }
        if (!text.matches("[0-9a-fA-F]{6}")) {
            return null;
        }
        return Integer.parseInt(text, 16);
    }
}
