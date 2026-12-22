package io.github.reiko45.reikosfarming.kelpcoast;

import io.github.reiko45.reikosfarming.reef.ClingingAnimal;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A sea urchin: a ball of spines that creeps about the rocks on tiny feet, up walls and all (see {@link KelpCoast}).
 *
 * <ul>
 *   <li>It eats kelp and seagrass, a plant at a time ({@code seaUrchinsGraze}, {@code seaUrchinGrazeTime}). Bitten off at the foot, the
 *       rest of the kelp floats away: with no sea otters about to eat them, urchins can make bare rock of a forest.</li>
 *   <li>Bare feet and bare hands get pricked ({@code seaUrchinsPrick}). Sneak to pick one up with care.</li>
 *   <li>{@value #FULL} meals and it's full of roe: three helpings rather than one. Two full ones close together soon make a third.</li>
 * </ul>
 */
public class SeaUrchinEntity extends ClingingAnimal {
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(SeaUrchinEntity.class, EntityDataSerializers.BYTE);

    /** How many meals it takes to fill it with roe. */
    public static final int FULL = 3;
    /** What a prick takes, and how long before it can prick anyone again, in ticks. */
    public static final float PRICK = 1.0F;
    public static final int PRICK_REST = 20;
    /** How far it reaches for a plant, and how far off it smells one, in blocks. */
    private static final double REACH = 1.6;
    private static final int NOSE = 5;
    /** How far apart two can be to have young, how many there may be round them for that, and how often they try, in ticks. */
    private static final double NEXT_DOOR = 3.0;
    private static final int CROWD = 8;
    public static final int BROOD_TIME = 1200;
    private static final double HALF = 0.22;
    private static final double THICK = 0.34;

    /** The kinds there are. */
    public enum Kind implements StringRepresentable {
        /** The one kelp forests are full of. */
        PURPLE,
        /** The biggest, brick red. */
        RED,
        /** Small, short-spined and green. */
        GREEN,
        /** Black, from warm seas, with spines as long as your hand. */
        LONG_SPINED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Kind byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : PURPLE;
        }

        public static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.getSerializedName().equals(name)) {
                    return kind;
                }
            }
            return PURPLE;
        }

        /** The ones that live in {@code biome}: long-spined ones where it's warm, the others elsewhere. */
        public static Kind wild(Holder<Biome> biome, RandomSource random) {
            if (biome.is(ReefLife.WARM_WATERS)) {
                return LONG_SPINED;
            }
            int pick = random.nextInt(10);
            return pick < 5 ? PURPLE : pick < 8 ? RED : GREEN;
        }
    }

    private int meals;
    private int grazeTicks;
    private int prickIn;
    /** Not saved. */
    private int pricks;

    public SeaUrchinEntity(EntityType<? extends SeaUrchinEntity> type, Level level) {
        super(type, level);
        grazeTicks = KelpCoast.urchinGrazeTime() / 2 + random.nextInt(Math.max(1, KelpCoast.urchinGrazeTime() / 2));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.MOVEMENT_SPEED, 0.01).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 4.0);
    }

    @Override
    protected double half() {
        return HALF;
    }

    @Override
    protected double thick() {
        return THICK;
    }

    @Override
    protected double pace() {
        return 0.006;
    }

    @Override
    protected int restTime() {
        return 160;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
    }

    // --- What it is

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
    }

    /** How many meals of kelp it has had, up to {@value #FULL}. */
    public int meals() {
        return meals;
    }

    public void setMeals(int meals) {
        this.meals = Mth.clamp(meals, 0, FULL);
    }

    public boolean isFull() {
        return meals >= FULL;
    }

    public int pricks() {
        return pricks;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (prickIn > 0) {
            prickIn--;
        } else if (tickCount % 5 == 0 && KelpCoast.urchinsPrick()) {
            for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.02), this::isBarefoot)) {
                prick(one);
                break;
            }
        }
        if (isInWater() && --grazeTicks <= 0) {
            graze(level);
        }
        if (isFull() && isInWater() && (tickCount + getId()) % BROOD_TIME == 0) {
            brood(level);
        }
    }

    /** Whether {@code one} has nothing between it and the spines. The animals of the sea know better than to touch them. */
    private boolean isBarefoot(LivingEntity one) {
        return one != this && one.isAlive() && !one.getType().is(ReefLife.STING_PROOF) && one.getItemBySlot(EquipmentSlot.FEET).isEmpty()
                && !(one instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    /** Someone has put a foot, or a hand, on its spines. */
    public void prick(LivingEntity one) {
        pricks++;
        prickIn = PRICK_REST;
        playSound(KelpCoast.URCHIN_PRICK.get(), 0.6F, 1.0F);
        one.hurt(damageSources().mobAttack(this), PRICK);
    }

    // --- Kelp

    /** The nearest plant to it within {@code radius} blocks that it would eat, or null. */
    @Nullable
    private BlockPos plantNear(int radius) {
        return Shores.nearest(level(), blockPosition(), radius, 1, at -> level().getBlockState(at).is(KelpCoast.URCHINS_GRAZE));
    }

    /** Whatever it grazes on that's close enough goes, at the foot. Returns whether it has eaten. */
    public boolean graze(ServerLevel level) {
        grazeTicks = KelpCoast.urchinGrazeTime();
        BlockPos plant = plantNear(2);
        if (plant == null || Vec3.atCenterOf(plant).distanceTo(position()) > REACH + 0.5) {
            grazeTicks /= 4; // it has to get there first
            return false;
        }
        BlockState state = level.getBlockState(plant);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), plant.getX() + 0.5, plant.getY() + 0.3, plant.getZ() + 0.5, 8, 0.2, 0.15, 0.2, 0.02);
        playSound(SoundEvents.AXOLOTL_ATTACK, 0.3F, 1.7F);
        if (KelpCoast.urchinsGraze() && EventHooks.canEntityGrief(level, this)) {
            level.destroyBlock(plant, false, this);
        }
        eat();
        return true;
    }

    private void eat() {
        setMeals(meals + 1);
        heal(1.0F);
    }

    /** It creeps the way its food is, if there's any about. */
    @Nullable
    @Override
    protected Vec3 pickPlace() {
        BlockPos plant = isFull() ? null : plantNear(NOSE);
        if (plant != null) {
            Vec3 way = Vec3.atCenterOf(plant).subtract(position());
            Vec3 near = switch (getFace().getAxis()) {
                case X -> new Vec3(0.0, way.y, way.z);
                case Y -> new Vec3(way.x, 0.0, way.z);
                case Z -> new Vec3(way.x, way.y, 0.0);
            };
            if (near.length() > 0.7) {
                Vec3 at = position().add(near.normalize().scale(Math.min(0.9, near.length() - 0.6)));
                if (holdsAt(at) && fitsAt(at)) {
                    return at;
                }
            }
        }
        return super.pickPlace();
    }

    /** Full of roe, with another full one close by, there's soon a little one. Returns it, or null. */
    @Nullable
    public SeaUrchinEntity brood(ServerLevel level) {
        List<SeaUrchinEntity> near = level.getEntitiesOfClass(SeaUrchinEntity.class, getBoundingBox().inflate(NEXT_DOOR), one -> one != this && one.isAlive());
        SeaUrchinEntity mate = near.stream().filter(one -> one.isFull() && one.isInWater()).findFirst().orElse(null);
        if (mate == null || near.size() >= CROWD) {
            return null;
        }
        for (int tries = 0; tries < 12; tries++) {
            Vec3 at = along((random.nextDouble() - 0.5) * 2.0, (random.nextDouble() - 0.5) * 2.0);
            if (!holdsAt(at) || !fitsAt(at) || at.distanceTo(position()) < 0.4) {
                continue;
            }
            SeaUrchinEntity little = KelpCoast.SEA_URCHIN.get().create(level);
            if (little == null) {
                return null;
            }
            little.setKind(random.nextBoolean() ? getKind() : mate.getKind());
            little.stickTo(at, getFace().getOpposite(), random.nextFloat() * 360.0F);
            little.setPersistenceRequired();
            level.addFreshEntity(little);
            meals = 0;
            mate.meals = 0;
            level.sendParticles(ParticleTypes.BUBBLE, at.x, at.y + 0.2, at.z, 6, 0.2, 0.1, 0.2, 0.02);
            return little;
        }
        return null;
    }

    // --- In the hand

    /** Kelp feeds it, and an empty hand picks it off its rock: with care, or not at all. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(KelpCoast.URCHIN_FOOD) && !isFull()) {
            if (level() instanceof ServerLevel level) {
                stack.consume(1, player);
                eat();
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.3, getZ(), 4, 0.2, 0.1, 0.2, 0.0);
                playSound(SoundEvents.AXOLOTL_ATTACK, 0.3F, 1.7F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!stack.isEmpty()) {
            return super.mobInteract(player, hand);
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!player.isSecondaryUseActive() && KelpCoast.urchinsPrick()) {
            prick(player);
            player.displayClientMessage(Component.translatable("entity.reikosfarming.sea_urchin.pricked"), true);
            return InteractionResult.CONSUME;
        }
        player.setItemInHand(hand, SeaUrchinItem.of(this));
        playSound(SoundEvents.SLIME_BLOCK_BREAK, 0.4F, 1.4F);
        discard();
        return InteractionResult.CONSUME;
    }

    /** It leaves itself. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(SeaUrchinItem.of(this));
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return new ItemStack(KelpCoast.urchinItem(getKind()));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getBiome(blockPosition()), level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_EGG_CRACK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_EGG_BREAK;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putInt("Meals", meals);
        tag.putInt("GrazeTicks", grazeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setMeals(tag.getInt("Meals"));
        if (tag.contains("GrazeTicks")) {
            grazeTicks = tag.getInt("GrazeTicks");
        }
    }
}
