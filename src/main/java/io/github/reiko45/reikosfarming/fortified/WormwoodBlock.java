package io.github.reiko45.reikosfarming.fortified;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BushBlock;

/**
 * Wormwood: a silvery, bitter herb, the green in absinthe and the bite in vermouth. It grows from a cutting and is cut again and
 * again, like a Juniper Bush.
 *
 * <ul>
 *   <li>Plant a Wormwood Cutting on grass, dirt or farmland. It grows in four stages (cutting, young plant, grown plant, in
 *       flower), a little faster when watered, near bees or under greenhouse glass.</li>
 *   <li>Right-click one in flower (little yellow flower heads among the grey leaves) to cut two or three Wormwood; it grows
 *       back. The sickle, the Auto-Harvester, the Farm Golem and the tractor's harvester cut it too.</li>
 *   <li>Shears snip a cutting off a grown plant. Breaking one gives its cutting back.</li>
 * </ul>
 *
 * <p>Hung on a Drying Hook, Wormwood dries into Dried Wormwood for the still's basket and the Infusion Jar.
 */
public class WormwoodBlock extends JuniperBushBlock {
    public static final MapCodec<WormwoodBlock> CODEC = simpleCodec(WormwoodBlock::new);

    public WormwoodBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    public Item cutting() {
        return FortifiedWines.WORMWOOD_CUTTING.get();
    }

    @Override
    protected ItemStack picked(RandomSource random) {
        return new ItemStack(FortifiedWines.WORMWOOD.get(), 2 + random.nextInt(2));
    }

    @Override
    protected ItemStack brokenWhenRipe(RandomSource random) {
        return new ItemStack(FortifiedWines.WORMWOOD.get(), 1 + random.nextInt(2));
    }

    @Override
    protected double growthChance() {
        return Config.WORMWOOD_GROWTH_CHANCE.get();
    }

    @Override
    protected SoundEvent pickSound() {
        return SoundEvents.CAVE_VINES_PICK_BERRIES;
    }
}
