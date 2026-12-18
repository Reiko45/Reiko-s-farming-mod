package io.github.reiko45.reikosfarming.mixin.client;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lets the herd marks layer find an animal's head in any model (by its parts' names) and the size of its head (by its
 * cubes), to draw ear tags and a collar on it (see {@code HerdMarksLayer}).
 */
@Mixin(ModelPart.class)
public interface ModelPartAccessor {
    @Accessor("cubes")
    List<ModelPart.Cube> reikosfarming$getCubes();

    @Accessor("children")
    Map<String, ModelPart> reikosfarming$getChildren();
}
