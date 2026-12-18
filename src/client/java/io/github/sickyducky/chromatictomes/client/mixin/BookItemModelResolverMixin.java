package io.github.sickyducky.chromatictomes.client.mixin;

import io.github.sickyducky.chromatictomes.ChromaticTomes;
import io.github.sickyducky.chromatictomes.client.BookTextureManager;
import io.github.sickyducky.chromatictomes.util.BookColorResolver;
import io.github.sickyducky.chromatictomes.util.BookSignatureGenerator;
import io.github.sickyducky.chromatictomes.util.EnchantmentAnalyzer;
import io.github.sickyducky.chromatictomes.util.EnchantmentColorRegistry;
import it.unimi.dsi.fastutil.ints.IntList;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public class BookItemModelResolverMixin {
    private static final BookTextureManager BOOK_TEXTURE_MANAGER = new BookTextureManager();
    private static final EnchantmentColorRegistry COLOR_REGISTRY = new EnchantmentColorRegistry();
    private static final BookColorResolver BOOK_COLOR_RESOLVER = new BookColorResolver(COLOR_REGISTRY);
    private static final Set<String> loggedColorSignatures = ConcurrentHashMap.newKeySet();
    private static final Field RENDER_STATE_LAYERS_FIELD = getField(ItemStackRenderState.class, "layers");
    private static final Field RENDER_STATE_ACTIVE_LAYER_COUNT_FIELD = getField(ItemStackRenderState.class, "activeLayerCount");

    @Inject(method = "appendItemLayers", at = @At("TAIL"))
    private void onAppendItemLayers(ItemStackRenderState renderState, ItemStack stack, ItemDisplayContext displayContext, Level world, ItemOwner owner, int seed, CallbackInfo info) {
        if (!EnchantmentAnalyzer.isEnchantedBook(stack)) {
            return;
        }

        EnchantmentAnalyzer.AnalysisResult analysis = EnchantmentAnalyzer.analyze(stack);
        String signature = BookSignatureGenerator.generateSignature(analysis);

        BOOK_TEXTURE_MANAGER.getTexture(stack);

        OptionalInt resolved = BOOK_COLOR_RESOLVER.resolveColor(analysis);
        if (resolved.isPresent()) {
            applyTint(renderState, resolved.getAsInt());
        }

        if (loggedColorSignatures.add(signature)) {
            if (resolved.isPresent()) {
                ChromaticTomes.LOGGER.info("Chromatic Tomes book color for signature {} -> {}", signature, String.format("0x%06X", resolved.getAsInt()));
            } else {
                ChromaticTomes.LOGGER.info("Chromatic Tomes book color for signature {} -> no configured color", signature);
            }
        }
    }

    private static void applyTint(ItemStackRenderState renderState, int rgb) {
        try {
            Object[] layers = (Object[]) RENDER_STATE_LAYERS_FIELD.get(renderState);
            int layerCount = RENDER_STATE_ACTIVE_LAYER_COUNT_FIELD.getInt(renderState);
            for (int i = 0; i < layerCount; i++) {
                Object layer = layers[i];
                if (layer == null) {
                    continue;
                }

                Method tintLayersMethod = layer.getClass().getMethod("tintLayers");
                IntList tintLayers = (IntList) tintLayersMethod.invoke(layer);
                tintLayers.add(rgb);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to apply custom item tint to ItemStackRenderState layers", e);
        }
    }

    private static Field getField(Class<?> type, String fieldName) {
        try {
            Field field = type.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException("Missing field " + fieldName + " on " + type.getName(), e);
        }
    }
}
