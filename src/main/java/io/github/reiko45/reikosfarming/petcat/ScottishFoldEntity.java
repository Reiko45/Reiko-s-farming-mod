package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * A Scottish Fold: an owl's round face, with its ears folded down like the flap of an envelope. It sits like a little Buddha, bolt
 * upright with its feet out in front. It watches over you while you sleep: wake with one near your bed and it often has a present for
 * you, and a better one than other cats bring ({@code foldGiftChance}).
 */
public class ScottishFoldEntity extends PetCatEntity {
    /** How near your bed it must be to have a present for you in the morning, in blocks. */
    public static final double GIFT_RANGE = 12.0;
    private static final List<String> COATS = List.of("blue", "silver_tabby", "calico");

    public ScottishFoldEntity(EntityType<? extends ScottishFoldEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCatAttributes(12.0, 0.29, 3.0);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** What it has found for {@code owner} in the night: it's put down between them. */
    public List<ItemStack> givePresent(ServerLevel level, LivingEntity owner) {
        LootTable presents = level.getServer().reloadableRegistries().getLootTable(PetCats.FOLD_GIFTS);
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
        List<ItemStack> found = presents.getRandomItems(params);
        for (ItemStack stack : found) {
            ItemEntity item = new ItemEntity(level, (getX() + owner.getX()) / 2.0, Math.max(getY(), owner.getY()) + 0.3, (getZ() + owner.getZ()) / 2.0, stack);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        playSound(Voices.CAT_TRILL.get(), 1.0F, 1.1F);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 2, 0.2, 0.1, 0.2, 0.0);
        return found;
    }

    /** A small, high voice for such a round cat. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.12F;
    }
}
