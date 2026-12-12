package io.github.reiko45.reikosfarming.soil;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.crossbreeding.Mutations;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crop rotation. Farmland remembers the last crop harvested ripe on it (see {@link Soils#useHarvest}).
 * When the next ripe crop harvested there is a different crop, it gives {@code cropRotationBonus}
 * more produce, and always at least one more. If the crop before was a legume (in
 * {@code reikosfarming:legumes}: beans, peas, peanuts and the like, which feed the soil), the
 * bonus is doubled, and at least two.
 *
 * <p>Planting the same crop again and again gives no bonus, but takes nothing away either. Like
 * fertilizer, the bonus is added in the crop quality loot modifier, so it works however the crop is
 * harvested: by hand, right-click, sickle, Auto-Harvester, Farm Golem or the tractor's harvester.
 */
public final class CropRotation {
    private CropRotation() {
    }

    public static boolean enabled() {
        return Config.CROP_ROTATION.get();
    }

    /**
     * What the soil remembers a harvested crop as: its block ID, with a shiny hybrid counted as its
     * plain form. Null for things that aren't crops (grape vines grow on and on in one place), or
     * when crop rotation is off.
     */
    @Nullable
    public static ResourceLocation cropKey(BlockState crop) {
        if (!enabled() || !(crop.getBlock() instanceof CropBlock)) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getKey(Mutations.plainForm(crop).getBlock());
    }

    /** Whether the crop the soil remembers as {@code key} is a legume. */
    public static boolean isLegume(@Nullable ResourceLocation key) {
        if (key == null) {
            return false;
        }
        Block crop = BuiltInRegistries.BLOCK.get(key);
        return crop.defaultBlockState().is(Soils.LEGUMES);
    }

    /** Whether harvesting {@code crop} on soil that remembers {@code before} is a rotation. */
    public static boolean isRotation(BlockState crop, SoilMemory.Entry before) {
        ResourceLocation key = cropKey(crop);
        return key != null && before.lastCrop() != null && !key.equals(before.lastCrop());
    }

    /**
     * Adds the rotation bonus to a ripe harvest of {@code crop} at {@code cropPos}, when the soil
     * under it remembered a different crop ({@code before}). Seeds and other drops stay as they are.
     */
    public static ObjectArrayList<ItemStack> addBonus(ObjectArrayList<ItemStack> loot, ServerLevel level, BlockPos cropPos,
            BlockState crop, SoilMemory.Entry before) {
        if (!isRotation(crop, before)) {
            return loot;
        }
        boolean legume = isLegume(before.lastCrop());
        double share = Config.CROP_ROTATION_BONUS.get() * (legume ? 2 : 1);
        if (share <= 0) {
            return loot;
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cropPos.getX() + 0.5, cropPos.getY() + 0.3, cropPos.getZ() + 0.5,
                legume ? 6 : 3, 0.25, 0.2, 0.25, 0.0);
        return SoilFertilizers.addProduce(loot, share, legume ? 2 : 1);
    }
}
