package io.github.reiko45.reikosfarming.mixin.client;

import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import net.minecraft.client.model.CamelModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.camel.Camel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Bactrian has two humps, not vanilla's one: its hump is hidden here, and {@code CamelBreedLayer} draws the two. */
@Mixin(CamelModel.class)
public abstract class CamelModelMixin {
    @Shadow
    @Final
    private ModelPart root;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/camel/Camel;FFFFF)V", at = @At("TAIL"))
    private void reikosfarming$bactrianHumps(Camel camel, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch, CallbackInfo ci) {
        root.getChild("body").getChild("hump").visible = !Breeds.is(camel, AnimalBreed.BACTRIAN);
    }
}
