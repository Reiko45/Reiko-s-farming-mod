package io.github.reiko45.reikosfarming.mixin.client;

import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the Saddlebags layer hang its bags on a donkey's or mule's body as it moves (see {@code SaddlebagsLayer}). */
@Mixin(HorseModel.class)
public interface HorseModelAccessor {
    @Accessor("body")
    ModelPart reikosfarming$getBody();

    /** The neck and head, for the Harness layer's collar. */
    @Accessor("headParts")
    ModelPart reikosfarming$getHeadParts();
}
