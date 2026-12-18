package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.breed.Mohair;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Angora goats grow a coat that shears off into Mohair (see {@link Mohair}): goats take shears through NeoForge's
 * {@link IShearable}, so shears, the Shearing Station and other mods' shearing machines all work on an Angora. Other goats
 * are never shearable.
 */
@Mixin(Goat.class)
public abstract class GoatMixin implements IShearable {
    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return Mohair.canShear((Goat) (Object) this);
    }

    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return Mohair.shear((Goat) (Object) this, player);
    }
}
