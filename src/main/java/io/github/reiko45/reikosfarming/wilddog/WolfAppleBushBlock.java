package io.github.reiko45.reikosfarming.wilddog;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BushBlock;

/**
 * A Wolf Apple bush: the lobeira of the dry grasslands, furry grey-green leaves, purple flowers and great green-gold fruit, half the
 * maned wolf's diet. It's sown by the wolves that eat it, or by hand, and picked again and again like a Juniper Bush.
 *
 * <ul>
 *   <li>Plant Wolf Apple Seeds on grass, dirt or farmland. It grows in four stages (seedling, young bush, in flower, ripe).</li>
 *   <li>Right-click a ripe one to pick one or two Wolf Apples; it grows more. The sickle, the Auto-Harvester, the Farm Golem and the
 *       tractor's harvester pick it too.</li>
 *   <li>Leave the fruit on, and a maned wolf helps itself at night.</li>
 * </ul>
 */
public class WolfAppleBushBlock extends JuniperBushBlock {
    public static final MapCodec<WolfAppleBushBlock> CODEC = simpleCodec(WolfAppleBushBlock::new);

    public WolfAppleBushBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    public Item cutting() {
        return WildDogs.WOLF_APPLE_SEEDS.get();
    }

    @Override
    protected ItemStack picked(RandomSource random) {
        return new ItemStack(WildDogs.WOLF_APPLE.get(), 1 + random.nextInt(2));
    }

    @Override
    protected ItemStack brokenWhenRipe(RandomSource random) {
        return new ItemStack(WildDogs.WOLF_APPLE.get());
    }

    @Override
    protected double growthChance() {
        return Config.WOLF_APPLE_GROWTH_CHANCE.get();
    }
}
