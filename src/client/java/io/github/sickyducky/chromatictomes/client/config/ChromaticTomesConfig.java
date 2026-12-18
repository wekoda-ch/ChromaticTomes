package io.github.sickyducky.chromatictomes.client.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;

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
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Client configuration stored in {@code config/chromatic_tomes.json}:
 * <pre>{
 *   "colors": {"minecraft:sharpness": "#E53935"},
 *   "autoColors": {"somemod:frostbite": "#7FC8E8"}
 * }</pre>
 *
 * <p>{@code colors} holds user overrides (only colors that differ from the
 * default are written). {@code autoColors} holds the colors generated for
 * enchantments without a built-in default, so they stay the same between
 * sessions. User overrides win over auto colors. A missing or invalid file
 * keeps the defaults.</p>
 */
public final class ChromaticTomesConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("chromatic_tomes");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "chromatic_tomes.json";

    /**
     * Compatibility with other mods: auto colors for modded enchantments and
     * Chromatic covers for modded books. Saved as {@code modCompatibility}.
     */
    private static volatile boolean modCompatibility = true;

    /** Display names of the enchantments of the last world joined, by id. */
    private static volatile Map<String, Component> worldEnchantmentNames = Map.of();

    private ChromaticTomesConfig() {
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    /** Loads overrides and auto colors from disk into the shared registry. */
    public static void load() {
        EnchantmentColorRegistry registry = BookAppearance.colorRegistry();
        registry.resetAll();
        modCompatibility = true;
        Path path = path();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                JsonElement root = JsonParser.parseReader(reader);
                if (root.isJsonObject()) {
                    JsonObject object = root.getAsJsonObject();
                    JsonElement compat = object.get("modCompatibility");
                    if (compat != null && compat.isJsonPrimitive() && compat.getAsJsonPrimitive().isBoolean()) {
                        modCompatibility = compat.getAsBoolean();
                    } else if (compat != null) {
                        LOGGER.warn("[Chromatic Tomes] modCompatibility in {} is not true/false, using true", FILE_NAME);
                    }
                    // Auto colors first, so they never count as user overrides.
                    readColors(object, "autoColors", registry::setAutoColor);
                    readColors(object, "colors", registry::setColor);
                } else {
                    LOGGER.warn("[Chromatic Tomes] {} is not a JSON object, using default colors", FILE_NAME);
                }
            } catch (Exception e) {
                LOGGER.warn("[Chromatic Tomes] Could not read {}, using default colors", path, e);
            }
        }
        BookAppearance.clearCache();
    }

    private static void readColors(JsonObject root, String key, BiConsumer<String, Integer> setter) {
        JsonElement element = root.get(key);
        if (element == null) {
            return;
        }
        if (!(element instanceof JsonObject colors)) {
            LOGGER.warn("[Chromatic Tomes] \"{}\" in {} is not an object, ignoring it", key, FILE_NAME);
            return;
        }
        for (Map.Entry<String, JsonElement> entry : colors.entrySet()) {
            Integer rgb = parseColor(entry.getValue());
            if (rgb == null) {
                LOGGER.warn("[Chromatic Tomes] Ignoring invalid color for {} in {}: {}", entry.getKey(), FILE_NAME, entry.getValue());
            } else {
                setter.accept(entry.getKey(), rgb);
            }
        }
    }

    /** Writes the shared registry's overrides and auto colors to disk. */
    public static synchronized void save() {
        EnchantmentColorRegistry registry = BookAppearance.colorRegistry();
        JsonObject colors = new JsonObject();
        for (Map.Entry<String, Integer> entry : new TreeMap<>(registry.getColors()).entrySet()) {
            var defaultColor = registry.getDefaultColor(entry.getKey());
            if (defaultColor.isEmpty() || defaultColor.getAsInt() != entry.getValue()) {
                colors.addProperty(entry.getKey(), toHex(entry.getValue()));
            }
        }
        JsonObject autoColors = new JsonObject();
        for (Map.Entry<String, Integer> entry : new TreeMap<>(registry.getAutoColors()).entrySet()) {
            autoColors.addProperty(entry.getKey(), toHex(entry.getValue()));
        }
        JsonObject root = new JsonObject();
        root.addProperty("modCompatibility", modCompatibility);
        root.add("colors", colors);
        root.add("autoColors", autoColors);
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

    /**
     * Called when joining a world: gives an auto color to every enchantment of
     * the world's registry that has none (in id order, so the result is
     * stable), saves once if anything changed, and remembers the names for
     * the config screen.
     */
    public static void onJoinWorld(RegistryAccess registryAccess) {
        // Names are kept for the config screen either way; colors only when compatibility is on.
        Registry<Enchantment> enchantments = registryAccess.lookupOrThrow(Registries.ENCHANTMENT);
        EnchantmentColorRegistry registry = BookAppearance.colorRegistry();
        Map<String, Component> names = new TreeMap<>();
        for (Map.Entry<ResourceKey<Enchantment>, Enchantment> entry : enchantments.entrySet()) {
            names.put(entry.getKey().identifier().toString(), entry.getValue().description());
        }
        boolean changed = false;
        for (String id : names.keySet()) {
            if (isAllowed(id) && registry.ensureColor(id)) {
                changed = true;
                LOGGER.info("[Chromatic Tomes] Assigned auto color {} to {}", toHex(registry.getColorForEnchantment(id).orElse(0)), id);
            }
        }
        worldEnchantmentNames = Collections.unmodifiableMap(names);
        if (changed) {
            save();
        }
    }

    public static boolean modCompatibility() {
        return modCompatibility;
    }

    /** Changes the flag in memory; call {@link #save()} to write it. */
    public static void setModCompatibility(boolean enabled) {
        modCompatibility = enabled;
    }

    /** Whether an enchantment id is taken into account: vanilla always, others only with compatibility on. */
    public static boolean isAllowed(String enchantmentId) {
        return modCompatibility || enchantmentId.startsWith("minecraft:");
    }

    /** Display names of the enchantments of the last world joined, by id (sorted). */
    public static Map<String, Component> worldEnchantmentNames() {
        return worldEnchantmentNames;
    }

    private static String toHex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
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
