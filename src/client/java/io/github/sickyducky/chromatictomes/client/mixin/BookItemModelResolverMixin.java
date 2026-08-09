package io.github.sickyducky.chromatictomes.client.mixin;

import io.github.sickyducky.chromatictomes.ChromaticTomes;
import io.github.sickyducky.chromatictomes.client.BookTextureManager;
import io.github.sickyducky.chromatictomes.util.BookSignatureGenerator;
import io.github.sickyducky.chromatictomes.util.EnchantmentAnalyzer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public class BookItemModelResolverMixin {
    private static final BookTextureManager BOOK_TEXTURE_MANAGER = new BookTextureManager();

    @Inject(method = "appendItemLayers", at = @At("HEAD"))
    private void onAppendItemLayers(ItemStackRenderState renderState, ItemStack stack, ItemDisplayContext displayContext, Level world, ItemOwner owner, int seed, CallbackInfo info) {
        if (!EnchantmentAnalyzer.isEnchantedBook(stack)) {
            return;
        }

        EnchantmentAnalyzer.AnalysisResult analysis = EnchantmentAnalyzer.analyze(stack);
        String signature = BookSignatureGenerator.generateSignature(analysis);

        BOOK_TEXTURE_MANAGER.getTexture(stack);
        ChromaticTomes.LOGGER.info("Chromatic Tomes book model resolution reached for enchanted book {} with signature {}", stack, signature);
    }
}
