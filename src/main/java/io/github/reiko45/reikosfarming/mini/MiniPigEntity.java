package io.github.reiko45.reikosfarming.mini;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A mini pig: a little round pig in a ginger, black, spotted or cream coat, too small for a saddle. Now and then a grown mini
 * pig roots about in the grass (or podzol, mycelium, coarse or rooted dirt) it stands on, turning it over to dirt, and a third
 * of the time it digs something up ({@code reikosfarming:gameplay/mini_pig_rooting}): seeds, a potato or carrot, a mushroom,
 * flint or a bone. Rooting is a snack for a cared-for pig. A sick pig doesn't root, and it doesn't where mobs may not change
 * blocks ({@code mobGriefing}) or when {@code miniPigRooting} is off.
 */
public class MiniPigEntity extends Pig implements MiniAnimal {
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(MiniPigEntity.class, EntityDataSerializers.INT);
    /** The chance a rooting turns something up. */
    public static final float FIND_CHANCE = 1.0F / 3.0F;

    private final Friendship friendship = new Friendship();
    /** Ticks until it next roots about. */
    private int rootIn;

    public MiniPigEntity(EntityType<? extends MiniPigEntity> type, Level level) {
        super(type, level);
        // Its scale is the attribute's base value, which nothing applies to its size till something changes: size it now.
        refreshDimensions();
        rootIn = nextRoot();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Pig.createAttributes().add(Attributes.MAX_HEALTH, 7.0).add(Attributes.SCALE, MiniAnimals.SCALE);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(4, new FollowFriendGoal(this, 1.15));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
    }

    @Override
    public MiniKind miniKind() {
        return MiniKind.PIG;
    }

    @Override
    public int getCoat() {
        return entityData.get(DATA_COAT);
    }

    @Override
    public void setCoat(int coat) {
        entityData.set(DATA_COAT, coat);
    }

    @Override
    public Friendship friendship() {
        return friendship;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Voices.MINI_PIG.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voices.MINI_PIG.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voices.MINI_PIG.death().get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * MiniAnimals.VOICE;
    }

    /** Far too small for a saddle. */
    @Override
    public boolean isSaddleable() {
        return false;
    }

    /** An empty hand pets it. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        InteractionResult petted = MiniAnimals.pet(this, player, hand);
        return petted.consumesAction() ? petted : super.mobInteract(player, hand);
    }

    // --- Rooting

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && isAlive() && --rootIn <= 0) {
            rootIn = nextRoot();
            if (!isBaby() && MiniAnimals.rooting() && EventHooks.canEntityGrief(level, this)) {
                root(level);
            }
        }
    }

    private int nextRoot() {
        int time = MiniAnimals.rootTime();
        return time / 2 + random.nextInt(Math.max(1, time));
    }

    /**
     * Roots in the block it's standing on, if it's something it roots in and it's well: turns it to dirt, maybe digs something
     * up, and has a snack. Returns whether it rooted.
     */
    public boolean root(ServerLevel level) {
        if (AnimalCare.isSick(this) || isPassenger() || !onGround()) {
            return false;
        }
        BlockPos below = getBlockPosBelowThatAffectsMyMovement();
        BlockState ground = level.getBlockState(below);
        if (!ground.is(MiniAnimals.ROOTABLE)) {
            return false;
        }
        level.levelEvent(2001, below, Block.getId(ground));
        level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
        level.gameEvent(GameEvent.BLOCK_CHANGE, below, GameEvent.Context.of(this, ground));
        playSound(Voices.MINI_PIG.ambient().get(), 1.0F, getVoicePitch() * 0.9F);
        if (random.nextFloat() < FIND_CHANCE) {
            for (ItemStack find : dig(level)) {
                spawnAtLocation(find, 0.3F);
            }
        }
        AnimalCare.eat(this, AnimalCare.SNACK / 2.0F);
        return true;
    }

    /** One roll of what a rooting turns up. */
    public List<ItemStack> dig(ServerLevel level) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(MiniAnimals.ROOTING_FINDS);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.THIS_ENTITY, this)
                .create(LootContextParamSets.GIFT);
        return table.getRandomItems(params);
    }

    // --- Breeding and saving

    @Nullable
    @Override
    public MiniPigEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        MiniPigEntity piglet = MiniAnimals.MINI_PIG.get().create(level);
        if (piglet != null) {
            piglet.setCoat(MiniAnimals.childCoat(random, this, otherParent));
        }
        return piglet;
    }

    /** Minis only breed with minis of their own kind. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof MiniPigEntity && super.canMate(other);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setCoat(miniKind().randomCoat(random));
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", miniKind().coatName(getCoat()));
        friendship.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Coat")) {
            setCoat(miniKind().coatId(tag.getString("Coat")));
        }
        friendship.load(tag);
    }
}
