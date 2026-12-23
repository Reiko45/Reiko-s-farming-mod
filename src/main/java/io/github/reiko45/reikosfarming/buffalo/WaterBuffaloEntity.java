package io.github.reiko45.reikosfarming.buffalo;

import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tractor.PlowEntity;
import io.github.reiko45.reikosfarming.voice.Voices;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * A water buffalo: a big, slate grey, crescent-horned cow that loves the water. It's milked like a cow (for Buffalo Milk) and
 * breeds on wheat, rice and sugar cane.
 *
 * <ul>
 *   <li>It wallows: when it hasn't for a while, it goes looking for water, mud or a paddy nearby to stand in (see
 *       {@link WallowGoal}). A buffalo that's wallowed today is happier, one that hasn't unhappier.</li>
 *   <li>With a Buffalo Plough on it, led on a lead, it ploughs the ground behind it as it goes (see {@link #plough}). Sneak
 *       and use shears to take the plough off; it drops if the buffalo dies.</li>
 * </ul>
 */
public class WaterBuffaloEntity extends Cow {
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.7F, 0.8F).withEyeHeight(0.65F);
    private static final EntityDataAccessor<Boolean> DATA_PLOUGH = SynchedEntityData.defineId(WaterBuffaloEntity.class, EntityDataSerializers.BOOLEAN);
    /** A buffalo that last wallowed longer ago than this goes looking for a wallow, in ticks. */
    public static final long WALLOW_AGAIN = 6000L;
    /** How far behind its middle the plough's share cuts, in blocks. */
    public static final double PLOUGH_BEHIND = 1.6;
    /** How far it walks between one furrow and the next, in blocks. */
    private static final double FURROW_STEP = 0.6;
    private static final long NEVER = Long.MIN_VALUE;

    /** When it last wallowed, as a game time. */
    private long lastWallow = NEVER;
    /** Where it was when it last ploughed, or null if it hasn't since it was led off. */
    @Nullable
    private Vec3 lastFurrow;

    public WaterBuffaloEntity(EntityType<? extends WaterBuffaloEntity> type, Level level) {
        super(type, level);
        // It likes the water, and walks into it as readily as on land.
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, stack -> stack.is(WaterBuffaloes.FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new WallowGoal(this));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PLOUGH, false);
    }

    /** Like other animals, but on mud as well as grass, so they turn up in mangroves too. */
    public static boolean checkBuffaloSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level, MobSpawnType reason,
            BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(WaterBuffaloes.SPAWNS_ON) && isBrightEnoughToSpawn(level, pos);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(WaterBuffaloes.FOOD);
    }

    @Nullable
    @Override
    public WaterBuffaloEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return WaterBuffaloes.ENTITY.get().create(level);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Voices.WATER_BUFFALO.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voices.WATER_BUFFALO.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voices.WATER_BUFFALO.death().get();
    }

    // --- The plough

    public boolean hasPlough() {
        return entityData.get(DATA_PLOUGH);
    }

    public void setPlough(boolean plough) {
        entityData.set(DATA_PLOUGH, plough);
        lastFurrow = null;
    }

    /** Whether a player is leading it on a lead. */
    public boolean isLedByAPlayer() {
        return getLeashHolder() instanceof Player;
    }

    /**
     * A Buffalo Plough goes on a grown buffalo; sneaking with shears takes it off. A bucket milks it for Buffalo Milk. (Animal
     * care has its say first: a sick buffalo gives no milk, and a happy one richer milk still.)
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(WaterBuffaloes.BUFFALO_PLOUGH.get()) && !isBaby() && !hasPlough()) {
            if (!level().isClientSide()) {
                setPlough(true);
                stack.consume(1, player);
                level().playSound(null, this, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0F, 0.8F);
                gameEvent(GameEvent.EQUIP, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.is(Tags.Items.TOOLS_SHEAR) && player.isSecondaryUseActive() && hasPlough()) {
            if (!level().isClientSide()) {
                setPlough(false);
                spawnAtLocation(new ItemStack(WaterBuffaloes.BUFFALO_PLOUGH.get()), 1.0F);
                level().playSound(null, this, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 0.9F);
                gameEvent(GameEvent.UNEQUIP, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.is(Items.BUCKET) && !isBaby()) {
            player.playSound(SoundEvents.COW_MILK, 1.0F, 0.85F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(WaterBuffaloes.BUFFALO_MILK_BUCKET.get())));
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (hasPlough()) {
            spawnAtLocation(new ItemStack(WaterBuffaloes.BUFFALO_PLOUGH.get()));
            setPlough(false);
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        if (lastWallow == NEVER) {
            lastWallow = now; // a new buffalo arrives freshly wallowed
        }
        if ((tickCount + getId()) % 10 == 0 && isWallowing()) {
            lastWallow = now;
        }
        if (hasPlough() && isLedByAPlayer() && !isBaby()) {
            Vec3 here = position();
            if (lastFurrow == null) {
                lastFurrow = here;
            } else if (here.subtract(lastFurrow).horizontalDistanceSqr() >= FURROW_STEP * FURROW_STEP) {
                lastFurrow = here;
                plough(level);
            }
        } else {
            lastFurrow = null;
        }
    }

    // --- Wallowing

    /**
     * Whether it's in water, or standing in mud or a paddy, right now: sunk into it, or with its middle over it (a buffalo is
     * wide, so on a patch of mud in grass it stands on the grass round about).
     */
    public boolean isWallowing() {
        return isInWater() || WaterBuffaloes.isWallow(getInBlockState()) || WaterBuffaloes.isWallow(getBlockStateOn())
                || WaterBuffaloes.isWallow(level().getBlockState(blockPosition().below()));
    }

    /** Whether it's wallowed in the last day. */
    public boolean hadAWallowToday() {
        return lastWallow != NEVER && level().getGameTime() - lastWallow < AnimalCare.DAY;
    }

    /** Whether it's a while since it wallowed, so it'll go looking for somewhere to. */
    public boolean wantsAWallow() {
        return lastWallow != NEVER && level().getGameTime() - lastWallow > WALLOW_AGAIN;
    }

    /** When it last wallowed, as a game time. */
    public long lastWallow() {
        return lastWallow;
    }

    public void setLastWallow(long time) {
        lastWallow = time;
    }

    // --- Ploughing

    /**
     * Ploughs a strip {@code buffaloPloughWidth} blocks wide (two wider behind a Carabao) across the ground just behind it (see
     * {@link #till}). Returns how many blocks it turned.
     */
    public int plough(ServerLevel level) {
        Player leader = getLeashHolder() instanceof Player player ? player : null;
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
        Vec3 across = new Vec3(-forward.z, 0.0, forward.x);
        Vec3 share = position().subtract(forward.scale(PLOUGH_BEHIND));
        int width = Breeds.ploughWidth(this, WaterBuffaloes.ploughWidth());
        int turned = 0;
        for (int offset = -(width - 1) / 2; offset <= width / 2; offset++) {
            BlockPos ground = BlockPos.containing(share.x + across.x * offset, getY() - 0.25, share.z + across.z * offset);
            if (till(level, ground, leader, this)) {
                turned++;
            }
        }
        if (turned > 0) {
            level.playSound(null, share.x, getY(), share.z, SoundEvents.HOE_TILL, SoundSource.NEUTRAL, 0.8F, 0.9F);
        }
        return turned;
    }

    /**
     * Ploughs the ground at {@code ground}, as {@code leader} (a player, or null) leads the plough: grass and dirt into farmland,
     * or into a Paddy Field where it's wet (water beside it), and mud into a Paddy Field wherever it is. Farmland beside water
     * floods into a paddy too. Grass and flowers on it are ploughed under; crops and anything else stop it. Returns whether it
     * ploughed it.
     */
    public static boolean till(ServerLevel level, BlockPos ground, @Nullable Player leader, @Nullable Entity actor) {
        BlockState soil = level.getBlockState(ground);
        if (soil.getBlock() instanceof PaddyFieldBlock) {
            return false;
        }
        boolean wet = soil.is(WaterBuffaloes.PADDY_SOILS) || WaterBuffaloes.isBesideWater(level, ground);
        BlockState ploughed;
        if (soil.is(WaterBuffaloes.PADDY_SOILS)) {
            ploughed = WaterBuffaloes.PADDY_FIELD.get().defaultBlockState();
        } else if (soil.is(ModTags.Blocks.PLOWABLE)) {
            ploughed = wet ? WaterBuffaloes.PADDY_FIELD.get().defaultBlockState() : Blocks.FARMLAND.defaultBlockState();
        } else if (soil.is(Blocks.FARMLAND) && wet) {
            ploughed = WaterBuffaloes.PADDY_FIELD.get().defaultBlockState();
        } else {
            return false;
        }
        BlockPos above = ground.above();
        BlockState cover = level.getBlockState(above);
        boolean ploughUnder = !cover.isAir();
        if (ploughUnder && !PlowEntity.isPlowedUnder(cover)) {
            return false;
        }
        if (leader != null && (!level.mayInteract(leader, ground) || !leader.mayUseItemAt(ground, Direction.UP, ItemStack.EMPTY))) {
            return false;
        }
        if (ploughUnder) {
            level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(ground, ploughed, Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_CHANGE, ground, GameEvent.Context.of(actor, ploughed));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil), ground.getX() + 0.5, ground.getY() + 1.0,
                ground.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.0);
        return true;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Plough", hasPlough());
        if (lastWallow != NEVER) {
            tag.putLong("LastWallow", lastWallow);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPlough(tag.getBoolean("Plough"));
        lastWallow = tag.contains("LastWallow") ? tag.getLong("LastWallow") : NEVER;
    }
}
