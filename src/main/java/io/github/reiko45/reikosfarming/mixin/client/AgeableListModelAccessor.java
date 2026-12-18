package io.github.reiko45.reikosfarming.mixin.client;

import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Lets the herd marks layer find the head of a cow, sheep, pig, goat, chicken or horse, and draw on a young one's head where
 * the model draws it, bigger and lower (see {@code HerdMarksLayer}).
 */
@Mixin(AgeableListModel.class)
public interface AgeableListModelAccessor {
    @Invoker("headParts")
    Iterable<ModelPart> reikosfarming$headParts();

    @Accessor("scaleHead")
    boolean reikosfarming$scaleHead();

    @Accessor("babyYHeadOffset")
    float reikosfarming$babyYHeadOffset();

    @Accessor("babyZHeadOffset")
    float reikosfarming$babyZHeadOffset();

    @Accessor("babyHeadScale")
    float reikosfarming$babyHeadScale();
}
