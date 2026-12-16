package io.github.reiko45.reikosfarming.denim;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Work clothes: Jeans and a Work Jacket worn together. Someone dressed for the job is easier on their tools: each point of wear a
 * farm tool ({@link Denim#WORK_CLOTHES_TOOLS}: hoes, sickles, scythes, shears and the like) would take, it's spared with
 * {@code workClothesToolSaving}, as Unbreaking would.
 */
public final class WorkClothes {
    private WorkClothes() {
    }

    /** Whether {@code entity} wears Jeans and a Work Jacket together. */
    public static boolean isWearing(@Nullable LivingEntity entity) {
        return entity != null && DenimClothingItem.isWearingJeans(entity) && DenimClothingItem.isWearingJacket(entity);
    }

    /**
     * How much wear {@code tool} takes of {@code amount} in the hands of {@code user}: less, at random, if it's a farm tool and the
     * user is in work clothes. Called as an item is about to be worn.
     */
    public static int wear(ItemStack tool, int amount, @Nullable LivingEntity user, RandomSource random) {
        if (amount <= 0 || !isWearing(user) || !tool.is(Denim.WORK_CLOTHES_TOOLS)) {
            return amount;
        }
        double saving = Config.WORK_CLOTHES_TOOL_SAVING.get();
        int worn = 0;
        for (int point = 0; point < amount; point++) {
            if (random.nextDouble() >= saving) {
                worn++;
            }
        }
        return worn;
    }
}
