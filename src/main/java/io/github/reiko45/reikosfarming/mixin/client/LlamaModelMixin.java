package io.github.reiko45.reikosfarming.mixin.client;

import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A shorn llama looks trim: its body is drawn slimmer, across and up and down, while its neck keeps its fluff. The carpet
 * layer uses the same model, so a carpet sits snug on a shorn llama too.
 */
@Mixin(LlamaModel.class)
public abstract class LlamaModelMixin {
    @Shadow
    @Final
    private ModelPart body;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/horse/AbstractChestedHorse;FFFFF)V", at = @At("TAIL"))
    private void reikosfarming$trimShornBody(AbstractChestedHorse entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        float scale = entity instanceof Llama llama && LlamaFleece.looksShorn(llama) ? LlamaFleece.SHORN_SCALE : 1.0F;
        body.xScale = scale;
        body.zScale = scale;
    }
}
