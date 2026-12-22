package io.github.reiko45.reikosfarming.crawly;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A tarantula: slow, shy and covered in hair.
 *
 * <ul>
 *   <li>It digs itself a {@link TarantulaBurrowBlock burrow} and lines it with silk ({@code tarantulasDig}). By day it sits in the
 *       mouth of it with only its front legs out, and it's in further than that as soon as it feels a footstep ({@link #isWithdrawn}).</li>
 *   <li>Too close, and it rears up and shows its fangs. If that's no use, it kicks a cloud of hairs off its back with its hind legs, and
 *       they {@link ItchyEffect itch} ({@code tarantulaHairs}). That leaves it bald till it sheds its skin. A cobalt blue comes from
 *       where they've no such hairs, and bites.</li>
 *   <li>Every {@value #MEALS_PER_MOLT} meals it lies down on its back and climbs out of its skin: a Tarantula Molt.</li>
 *   <li>A pair makes an egg sac. The mother carries it about under her till the spiderlings come out ({@code tarantulaEggTime}).</li>
 *   <li>Spiders leave whoever has a tarantula in their hand alone ({@link Crawlies}).</li>
 * </ul>
 */
public class TarantulaEntity extends CrawlyEntity {
    public static final List<String> KINDS = List.of("red_knee", "rose_hair", "goliath", "cobalt_blue", "pink_toe");
    public static final int RED_KNEE = 0;
    public static final int ROSE_HAIR = 1;
    public static final int GOLIATH = 2;
    public static final int COBALT_BLUE = 3;
    public static final int PINK_TOE = 4;
    private static final double[] SIZES = {1.0, 0.95, 1.4, 0.95, 0.85};

    private static final int BALD = 4;
    private static final int EGGS = 8;
    private static final int MOLTING = 16;
    private static final int WITHDRAWN = 32;

    public static final int MEALS_PER_MOLT = 4;
    /** How long it lies on its back, in ticks. */
    public static final int MOLT_TIME = 160;
    /** How long its hairs itch, and how far they fly, in blocks. */
    public static final int ITCH_TIME = 400;
    public static final double HAIRS = 3.0;
    public static final float BITE = 2.0F;
    /** How far off it feels a footstep, in its burrow, in blocks. */
    public static final double FEELS = 4.5;

    private int meals;
    private int eggTicks;
    private int eggKind;

    /** Client side. */
    private float withdrawn;
    private float oldWithdrawn;
    private float molt;
    private float oldMolt;

    public TarantulaEntity(EntityType<? extends TarantulaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MoltGoal());
        goalSelector.addGoal(2, new StandGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new SnatchGoal());
        goalSelector.addGoal(5, new ShelterGoal());
        goalSelector.addGoal(6, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(7, pestGoal());
        goalSelector.addGoal(8, strollGoal());
    }

    // --- Its kind

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    public Item item(int kind) {
        return Crawlies.TARANTULA_ITEMS.get(kind).get();
    }

    @Override
    public void setKind(int kind) {
        super.setKind(kind);
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(SIZES[getKind()]);
        }
    }

    /** Red-knees in the desert, rose hairs in the dry grass, and the others up and down the jungle. */
    @Override
    protected int wildKind(ServerLevelAccessor level, RandomSource random) {
        Holder<Biome> biome = level.getBiome(blockPosition());
        return kindIn(biome, random);
    }

    public static int kindIn(Holder<Biome> biome, RandomSource random) {
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            int roll = random.nextInt(10);
            return biome.is(net.minecraft.world.level.biome.Biomes.BAMBOO_JUNGLE) ? roll < 8 ? COBALT_BLUE : PINK_TOE : roll < 5 ? GOLIATH : roll < 9 ? PINK_TOE : COBALT_BLUE;
        }
        if (biome.is(BiomeTags.IS_SAVANNA)) {
            return random.nextInt(8) == 0 ? RED_KNEE : ROSE_HAIR;
        }
        if (biome.is(net.minecraft.world.level.biome.Biomes.MANGROVE_SWAMP) || biome.is(net.minecraft.world.level.biome.Biomes.SWAMP)) {
            return PINK_TOE;
        }
        return random.nextInt(6) == 0 ? ROSE_HAIR : RED_KNEE;
    }

    /** Whether it has hairs to kick: a cobalt blue has none that itch. */
    public boolean hasItchyHairs() {
        return getKind() != COBALT_BLUE;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Crawlies.CRAWLY_FOOD);
    }

    // --- How it is. All of it works on the client too.

    /** Whether it has kicked the hairs off its back. */
    public boolean isBald() {
        return flag(BALD);
    }

    public void setBald(boolean bald) {
        setFlag(BALD, bald);
    }

    public boolean hasEggs() {
        return flag(EGGS);
    }

    /** She has an egg sac, with spiderlings of kind {@code kind} in it for some. */
    public void setEggs(boolean eggs, int kind) {
        setFlag(EGGS, eggs);
        eggKind = kind;
        eggTicks = eggs ? Crawlies.tarantulaEggTime() : 0;
    }

    public boolean isMolting() {
        return flag(MOLTING);
    }

    /** Whether it's right down its burrow, and not only sitting in the mouth of it. */
    public boolean isWithdrawn() {
        return flag(WITHDRAWN);
    }

    /** Pink toes live up in the trees. */
    @Override
    public boolean onClimbable() {
        return getKind() == PINK_TOE && horizontalCollision && !isSheltered() || super.onClimbable();
    }

    // --- Its burrow

    @Override
    protected boolean isDen(BlockPos pos) {
        return level().getBlockState(pos).is(Crawlies.TARANTULA_BURROW.get());
    }

    @Nullable
    @Override
    protected BlockPos findDen(ServerLevel level) {
        BlockPos empty = Crawlies.emptyDen(level, Crawlies.BURROW_POI.getKey(), this, RANGE);
        return empty != null ? empty : dig(level);
    }

    /** Digs itself a burrow somewhere within a few blocks, if it may. Returns where, or null. */
    @Nullable
    public BlockPos dig(ServerLevel level) {
        if (!Crawlies.tarantulasDig()) {
            return null;
        }
        for (int tries = 0; tries < 12; tries++) {
            BlockPos spot = blockPosition().offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
            BlockState burrow = Crawlies.TARANTULA_BURROW.get().defaultBlockState();
            if (level.getBlockState(spot).isAir() && level.getBlockState(spot.below()).is(Crawlies.TARANTULAS_DIG) && burrow.canSurvive(level, spot)
                    && io.github.reiko45.reikosfarming.critter.WayThere.plan(this, spot, 0) instanceof net.minecraft.world.level.pathfinder.Path way && way.canReach()) {
                level.setBlock(spot, burrow, Block.UPDATE_ALL);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(spot.below())), spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5, 12,
                        0.25, 0.1, 0.25, 0.05);
                level.playSound(null, spot, SoundEvents.ROOTED_DIRT_BREAK, getSoundSource(), 0.6F, 1.2F);
                return spot;
            }
        }
        return null;
    }

    // --- Standing its ground

    @Override
    protected boolean standsUp() {
        return !isMolting();
    }

    @Override
    protected SoundEvent warning() {
        return Crawlies.TARANTULA_HISS.get();
    }

    /** A cloud of hairs if it has any left, and a bite if it hasn't. */
    @Override
    protected void lastStraw(LivingEntity enemy) {
        if (hasItchyHairs() && !isBald()) {
            if (Crawlies.tarantulaHairs()) {
                kickHairs();
            }
            return;
        }
        level().broadcastEntityEvent(this, STRIKE_EVENT);
        playSound(Crawlies.TARANTULA_HISS.get(), 0.9F, 1.3F);
        if (distanceToSqr(enemy) < 6.0 && enemy.hurt(damageSources().mobAttack(this), BITE) && !hasItchyHairs()) {
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 60), this);
        }
    }

    /** Off they fly, and everyone close by who isn't a tarantula itches. */
    public void kickHairs() {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        setBald(true);
        level.broadcastEntityEvent(this, STRIKE_EVENT);
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.5, getZ(), 50, 0.8, 0.4, 0.8, 0.02);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.4, getZ(), 12, 0.5, 0.3, 0.5, 0.05);
        playSound(Crawlies.TARANTULA_KICK.get(), 0.9F, getVoicePitch());
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(HAIRS, 2.0, HAIRS),
                one -> one.isAlive() && !(one instanceof CrawlyEntity) && !(one instanceof Player player && (player.isCreative() || player.isSpectator())))) {
            one.addEffect(new MobEffectInstance(Crawlies.ITCHY, ITCH_TIME), this);
        }
    }

    // --- Meals and skins

    @Override
    protected void eat(@Nullable ItemStack food) {
        super.eat(food);
        if (!isBaby()) {
            meals++;
        }
    }

    public int meals() {
        return meals;
    }

    /** It's ready to come out of its skin. */
    public void setReadyToMolt() {
        meals = MEALS_PER_MOLT;
    }

    /** Lies on its back, and comes out of its skin as good as new. */
    private final class MoltGoal extends Goal {
        private int ticks;

        MoltGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return meals >= MEALS_PER_MOLT && onGround() && !isInWater() && !isInLove() && !hasEggs() && !isAlarmed() && random.nextInt(reducedTickDelay(40)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return meals >= MEALS_PER_MOLT && !isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setSheltered(false);
            setFlag(MOLTING, true);
        }

        @Override
        public void tick() {
            if (++ticks < MOLT_TIME || meals < MEALS_PER_MOLT) {
                return;
            }
            meals = 0;
            setBald(false);
            heal(getMaxHealth());
            spawnAtLocation(Crawlies.TARANTULA_MOLT.get());
            playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.5F, 1.6F);
        }

        @Override
        public void stop() {
            setFlag(MOLTING, false);
        }
    }

    // --- Eggs

    /** Not a spiderling, but a whole sac of eggs to come. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        setEggs(true, getBreedOffspring(level, (AgeableMob) mate) instanceof CrawlyEntity little ? little.getKind() : getKind());
        finalizeSpawnChildFromBreeding(level, mate, null);
    }

    @Override
    public boolean canMate(Animal other) {
        return super.canMate(other) && !hasEggs() && !((TarantulaEntity) other).hasEggs();
    }

    /** Out they come, a few at a time. */
    public void hatch(ServerLevel level) {
        int young = 2 + random.nextInt(3);
        for (int i = 0; i < young; i++) {
            bringForth(level, eggKind);
        }
        setEggs(false, 0);
        playSound(SoundEvents.WOOL_BREAK, 0.6F, 1.5F);
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (hasEggs() && --eggTicks <= 0 && level() instanceof ServerLevel level) {
            hatch(level);
        }
        if (tickCount % 5 == 0) {
            setFlag(WITHDRAWN, isSheltered() && level().players().stream().anyMatch(player -> isUpsetBy(player, FEELS)));
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldWithdrawn = withdrawn;
            withdrawn = Mth.approach(withdrawn, isWithdrawn() ? 1.0F : 0.0F, isWithdrawn() ? 0.25F : 0.03F);
            oldMolt = molt;
            molt = Mth.approach(molt, isMolting() ? 1.0F : 0.0F, 0.05F);
        }
    }

    /** Client side: how far down its burrow it is, from 0, sitting in the mouth of it, to 1. */
    public float getWithdrawn(float partialTick) {
        return Mth.lerp(partialTick, oldWithdrawn, withdrawn);
    }

    /** Client side: how far over on its back it is, 0 to 1. */
    public float getMolt(float partialTick) {
        return Mth.lerp(partialTick, oldMolt, molt);
    }

    // --- Saving

    @Override
    protected void writeCrawly(CompoundTag tag) {
        super.writeCrawly(tag);
        if (isBald()) {
            tag.putBoolean("Bald", true);
        }
        if (meals > 0) {
            tag.putInt("Meals", meals);
        }
        if (hasEggs()) {
            tag.putInt("Eggs", eggTicks);
            tag.putInt("EggKind", eggKind);
        }
    }

    @Override
    protected void readCrawly(CompoundTag tag) {
        super.readCrawly(tag);
        setBald(tag.getBoolean("Bald"));
        meals = tag.getInt("Meals");
        setEggs(tag.contains("Eggs"), tag.getInt("EggKind"));
        eggTicks = tag.getInt("Eggs");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        CompoundTag own = new CompoundTag();
        writeCrawly(own);
        tag.put("Tarantula", own);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        CompoundTag own = tag.getCompound("Tarantula");
        setBald(own.getBoolean("Bald"));
        meals = own.getInt("Meals");
        setEggs(own.contains("Eggs"), own.getInt("EggKind"));
        eggTicks = own.getInt("Eggs");
    }
}
