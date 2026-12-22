package io.github.reiko45.reikosfarming.gardenbug;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;

/**
 * A ladybug: a round little beetle with spots, out on fine days, flying from crop to crop and eating the pests off them. Hold
 * out an empty hand to one that's sitting and it walks up your finger, and flies away with a bit of luck for you.
 */
public class LadybugEntity extends GardenBug {
    /** How long its luck lasts, and how long before it brings any more, in ticks. */
    public static final int LUCK_TIME = 2400;
    public static final int LUCK_COOLDOWN = 12000;

    private long luckAgain;

    public LadybugEntity(EntityType<? extends LadybugEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public GardenBugs.Family family() {
        return GardenBugs.LADYBUGS;
    }

    /** Seven-spots mostly; the brown pine ladybug in the conifers. */
    @Override
    protected int wildKind(ServerLevelAccessor level, RandomSource random) {
        if (level.getBiome(blockPosition()).is(BiomeTags.IS_TAIGA) && random.nextBoolean()) {
            return 3;
        }
        int roll = random.nextInt(10);
        return roll < 6 ? 0 : roll < 8 ? 1 : roll < 9 ? 2 : 3;
    }

    /** By day, when it isn't raining on it. */
    @Override
    public boolean isOut() {
        return level().isDay() && !level().isRainingAt(blockPosition());
    }

    @Override
    protected TagKey<Block> perches() {
        return GardenBugs.LADYBUG_PLANTS;
    }

    @Override
    protected int perchTime() {
        return 100 + random.nextInt(200);
    }

    @Override
    protected double flySpeed() {
        return 0.1;
    }

    @Override
    public boolean eatsPests() {
        return true;
    }

    /** Whether it has any luck to bring just now. */
    public boolean isLucky() {
        return level().getGameTime() >= luckAgain;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty() || hand != InteractionHand.MAIN_HAND || !isSettled()) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel level) {
            if (isLucky()) {
                luckAgain = level.getGameTime() + LUCK_COOLDOWN;
                player.addEffect(new MobEffectInstance(MobEffects.LUCK, LUCK_TIME));
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.3, getZ(), 8, 0.2, 0.2, 0.2, 0.0);
                playSound(GardenBugs.WINGS.get(), 0.5F, 1.2F);
            }
            takeOff();
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("LuckAgain", luckAgain);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        luckAgain = tag.getLong("LuckAgain");
    }
}
