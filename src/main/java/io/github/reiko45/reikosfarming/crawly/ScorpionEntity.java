package io.github.reiko45.reikosfarming.crawly;

import io.github.reiko45.reikosfarming.growlight.GrowLightNetwork;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/**
 * A scorpion: two claws in front, a sting behind, and all of it glowing in the moonlight.
 *
 * <ul>
 *   <li>It lies up by day under a {@link FlatStoneBlock Flat Stone}. Turn the stone over, and there it is.</li>
 *   <li>Its tail goes up over its back at a stranger who's too close, and after a moment it stings ({@code scorpionsSting}). The big
 *       black emperor hardly bothers: it pinches. It's the thin claws you want to look out for: a deathstalker's sting is the worst.</li>
 *   <li>Won over and left in peace, it gives a drop of Scorpion Venom to a glass bottle ({@code scorpionVenomTime} between drops).</li>
 *   <li>A pair takes each other by the claws and dances. The young ride round on their mother's back till they're big enough to walk
 *       ({@code scorpionYoungTime}).</li>
 *   <li>Moonlight makes it glow blue-green, and so does a lit Grow Light: it really does do that ({@link #isGlowing}).</li>
 * </ul>
 */
public class ScorpionEntity extends CrawlyEntity {
    private static final EntityDataAccessor<Byte> DATA_YOUNG = SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.BYTE);

    public static final List<String> KINDS = List.of("emperor", "deathstalker", "bark");
    public static final int EMPEROR = 0;
    public static final int DEATHSTALKER = 1;
    public static final int BARK = 2;
    private static final double[] SIZES = {1.25, 1.0, 0.85};

    private static final int GLOWING = 4;
    private static final int DANCING = 8;

    /** How many young fit on her back. */
    public static final int MOST_YOUNG = 6;
    /** How many of them stay round here when they've grown out of it. */
    public static final int YOUNG_THAT_STAY = 3;
    /** How long a pair dances, in ticks, and how far apart they hold each other, in blocks. */
    public static final int DANCE_TIME = 160;
    private static final double ARMS_LENGTH = 0.85;

    private int youngTicks;
    private int youngKind;
    private int venomRest;

    /** Client side: how brightly it glows. */
    private float glow;
    private float oldGlow;

    public ScorpionEntity(EntityType<? extends ScorpionEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StandGoal());
        goalSelector.addGoal(2, new DanceGoal());
        goalSelector.addGoal(3, new SnatchGoal());
        goalSelector.addGoal(4, new ShelterGoal());
        goalSelector.addGoal(5, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(6, pestGoal());
        goalSelector.addGoal(7, strollGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_YOUNG, (byte) 0);
    }

    // --- Its kind

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    public Item item(int kind) {
        return Crawlies.SCORPION_ITEMS.get(kind).get();
    }

    @Override
    public void setKind(int kind) {
        super.setKind(kind);
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(SIZES[getKind()]);
        }
    }

    @Override
    protected int wildKind(ServerLevelAccessor level, RandomSource random) {
        return kindIn(level.getBiome(blockPosition()), random);
    }

    /** Emperors where it's warm and green, deathstalkers on the sand, and bark scorpions among the red rocks. */
    public static int kindIn(Holder<Biome> biome, RandomSource random) {
        if (biome.is(BiomeTags.IS_JUNGLE) || biome.is(BiomeTags.IS_SAVANNA)) {
            return EMPEROR;
        }
        return biome.is(BiomeTags.IS_BADLANDS) ? random.nextInt(6) == 0 ? DEATHSTALKER : BARK : random.nextInt(6) == 0 ? BARK : DEATHSTALKER;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Crawlies.CRAWLY_FOOD);
    }

    // --- How it is. All of it works on the client too.

    /** Whether there's light on it that makes it glow: the moon's, on a clear night, or a Grow Light's. */
    public boolean isGlowing() {
        return flag(GLOWING);
    }

    public boolean isDancing() {
        return flag(DANCING);
    }

    /** How many young there are on its back. */
    public int getYoung() {
        return entityData.get(DATA_YOUNG);
    }

    /** She has {@code young} little ones of kind {@code kind} on her back for some time. */
    public void setYoung(int young, int kind) {
        entityData.set(DATA_YOUNG, (byte) Mth.clamp(young, 0, MOST_YOUNG));
        youngKind = kind;
        youngTicks = young > 0 ? Crawlies.scorpionYoungTime() : 0;
    }

    /** Whether the light at {@code pos} makes a scorpion glow. */
    public static boolean glowsAt(ServerLevel level, BlockPos pos) {
        return level.isNight() && level.getMoonBrightness() > 0.0F && !level.isRaining() && level.canSeeSky(pos) || GrowLightNetwork.isLitOver(level, pos);
    }

    // --- Its stone

    @Override
    protected boolean isDen(BlockPos pos) {
        return FlatStoneBlock.isShelter(level().getBlockState(pos));
    }

    @Nullable
    @Override
    protected BlockPos findDen(ServerLevel level) {
        return Crawlies.emptyDen(level, Crawlies.FLAT_STONE_POI.getKey(), this, RANGE);
    }

    /** Under its stone, there's nothing of it to be seen. */
    public boolean isHidden() {
        return isSheltered() && isDen(blockPosition());
    }

    // --- Standing its ground

    @Override
    protected boolean standsUp() {
        return true;
    }

    @Override
    protected SoundEvent warning() {
        return Crawlies.SCORPION_CLICK.get();
    }

    @Override
    protected void lastStraw(LivingEntity enemy) {
        if (enemy instanceof Player && !Crawlies.scorpionsSting()) {
            return;
        }
        sting(enemy);
    }

    /** Over the top goes its tail. */
    public void sting(LivingEntity enemy) {
        level().broadcastEntityEvent(this, STRIKE_EVENT);
        playSound(Crawlies.SCORPION_STING.get(), 0.8F, getVoicePitch());
        if (distanceToSqr(enemy) > 7.0 || !enemy.hurt(damageSources().mobAttack(this), getKind() == EMPEROR ? 2.0F : 1.0F)) {
            return;
        }
        if (getKind() == DEATHSTALKER) {
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 160), this);
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300), this);
        } else if (getKind() == BARK) {
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 100), this);
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100), this);
        }
    }

    @Override
    protected void snatch(LivingEntity prey) {
        super.snatch(prey);
        playSound(Crawlies.SCORPION_STING.get(), 0.5F, getVoicePitch());
    }

    // --- A drop of venom

    public boolean hasVenom() {
        return venomRest <= 0 && !isBaby();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).is(Items.GLASS_BOTTLE)) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            if (!isTrusting()) {
                // Not from a stranger. It says so.
                lastStraw(player);
                player.displayClientMessage(Component.translatable("entity.reikosfarming.scorpion.no_stranger"), true);
            } else if (!hasVenom()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.scorpion.no_venom"), true);
            } else {
                venomRest = Crawlies.venomTime();
                player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player, new ItemStack(Crawlies.SCORPION_VENOM.get())));
                playSound(SoundEvents.BOTTLE_FILL, 0.8F, 1.3F);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    // --- Dancing

    /** The young climb up on their mother's back. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        setYoung(3 + random.nextInt(MOST_YOUNG - 2), getBreedOffspring(level, (AgeableMob) mate) instanceof CrawlyEntity little ? little.getKind() : getKind());
        finalizeSpawnChildFromBreeding(level, mate, null);
    }

    @Override
    public boolean canMate(Animal other) {
        return super.canMate(other) && getYoung() == 0 && ((ScorpionEntity) other).getYoung() == 0;
    }

    /** They take each other by the claws, and to and fro they go. */
    private final class DanceGoal extends Goal {
        @Nullable
        private ScorpionEntity partner;
        private int ticks;

        DanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInLove() || (tickCount + getId()) % 10 > 1) {
                return false;
            }
            partner = null;
            for (ScorpionEntity one : level().getEntitiesOfClass(ScorpionEntity.class, getBoundingBox().inflate(8.0), ScorpionEntity.this::canMate)) {
                if (partner == null || distanceToSqr(one) < distanceToSqr(partner)) {
                    partner = one;
                }
            }
            return partner != null;
        }

        @Override
        public boolean canContinueToUse() {
            return partner != null && partner.isAlive() && partner.isInLove() && isInLove();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            partner = null;
            setFlag(DANCING, false);
        }

        /** Only one of the two leads: the one that was there first. */
        private boolean leads() {
            return partner != null && getId() < partner.getId();
        }

        @Override
        public void tick() {
            if (partner == null) {
                return;
            }
            faceNow(partner);
            double apart = Math.sqrt(distanceToSqr(partner));
            if (apart > ARMS_LENGTH + 0.7) {
                setFlag(DANCING, false);
                getNavigation().moveTo(partner, 1.0);
                return;
            }
            getNavigation().stop();
            setFlag(DANCING, true);
            ticks++;
            // Two steps that way and two steps this, turning a little all the time, and never letting go.
            if (leads()) {
                Vec3 between = partner.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                Vec3 way = between.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : between.normalize();
                double step = Mth.cos(ticks * 0.08F) * 0.022;
                Vec3 side = new Vec3(-way.z, 0.0, way.x).scale(0.008);
                push(way.scale(step).add(side));
            } else {
                Vec3 off = position().subtract(partner.position()).multiply(1.0, 0.0, 1.0);
                Vec3 there = partner.position().add((off.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : off.normalize()).scale(ARMS_LENGTH));
                push(there.subtract(position()).multiply(1.0, 0.0, 1.0).scale(0.12));
            }
            setInLoveTime(Math.max(getInLoveTime(), 40)); // they don't stop in the middle of it
            if (ticks % 20 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.5, getZ(), 1, 0.2, 0.1, 0.2, 0.0);
            }
            if (ticks >= DANCE_TIME && leads() && level() instanceof ServerLevel level) {
                spawnChildFromBreeding(level, partner);
            }
        }

        private void push(Vec3 by) {
            Vec3 now = getDeltaMovement();
            setDeltaMovement(now.x * 0.5 + by.x, now.y, now.z * 0.5 + by.z);
            hasImpulse = true;
        }
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        venomRest = Math.max(0, venomRest - 1);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (getYoung() > 0 && --youngTicks <= 0) {
            letYoungGo(level);
        }
        if ((tickCount + getId()) % 20 == 0) {
            setFlag(GLOWING, !isHidden() && glowsAt(level, blockPosition()));
        }
    }

    /** They climb down. Some go off to see the world, and some stay about. */
    public void letYoungGo(ServerLevel level) {
        int stay = Math.min(getYoung(), YOUNG_THAT_STAY);
        for (int i = 0; i < stay; i++) {
            bringForth(level, youngKind);
        }
        setYoung(0, 0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldGlow = glow;
            glow = Mth.approach(glow, isGlowing() ? 1.0F : 0.0F, 0.05F);
        }
    }

    /** Client side: how brightly it glows, 0 to 1. */
    public float getGlow(float partialTick) {
        return Mth.lerp(partialTick, oldGlow, glow);
    }

    /** For drawing one that isn't in the world. */
    public void setGlow(float glow) {
        this.glow = glow;
        this.oldGlow = glow;
    }

    // --- Saving

    @Override
    protected void writeCrawly(CompoundTag tag) {
        super.writeCrawly(tag);
        writeOwn(tag);
    }

    private void writeOwn(CompoundTag tag) {
        if (venomRest > 0) {
            tag.putInt("VenomRest", venomRest);
        }
        if (getYoung() > 0) {
            tag.putInt("Young", getYoung());
            tag.putInt("YoungKind", youngKind);
            tag.putInt("YoungTicks", youngTicks);
        }
    }

    @Override
    protected void readCrawly(CompoundTag tag) {
        super.readCrawly(tag);
        readOwn(tag);
    }

    private void readOwn(CompoundTag tag) {
        venomRest = tag.getInt("VenomRest");
        setYoung(tag.getInt("Young"), tag.getInt("YoungKind"));
        youngTicks = tag.getInt("YoungTicks");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        writeOwn(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        readOwn(tag);
    }
}
