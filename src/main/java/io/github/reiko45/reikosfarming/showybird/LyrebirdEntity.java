package io.github.reiko45.reikosfarming.showybird;

import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A lyrebird: a brown bird that scratches about under the trees, till the cock throws his tail up over his head and it's a lyre, two
 * curled ribbons with a veil of silver lace between them. The superb lyrebird lives in the woods and Albert's in the jungle. See
 * {@link ShowyBirds}.
 *
 * <ul>
 *   <li>It can do any voice it has heard: the animals round it, a bell, an anvil. It remembers the last {@value #MEMORY}
 *       ({@link #overhear}). Foxes and the like that hear it do something fierce run for it ({@code lyrebirdsMimic}).</li>
 *   <li>Raking over the ground ({@code lyrebirdRakeTime}) it turns up worms, seeds and saplings.</li>
 *   <li>The cock dances on a {@link BirdStageBlock Bird Stage}, and now and then drops a Lyre Plume.</li>
 * </ul>
 */
public class LyrebirdEntity extends StageBird {
    public static final String SUPERB = "superb";
    public static final String ALBERTS = "alberts";
    public static final List<String> KINDS = List.of(SUPERB, ALBERTS);
    /** How many voices it remembers. */
    public static final int MEMORY = 6;
    /** How far off it hears a voice to learn it, in blocks. */
    public static final double EARSHOT = 12.0;
    /** How long it goes through its repertoire, in ticks, and how often it changes voices. */
    public static final int SING_TIME = 150;
    public static final int VOICE_EVERY = 36;
    /** How near a fox has to be to be taken in. */
    public static final double FOOLS = 14.0;
    /** What it picks up: anything with a voice, and the odd noise about the farm. */
    private static final List<String> VOICES = List.of(".ambient", ".call", ".laugh", ".song", ".howl", ".honk", ".roar", ".growl", ".crow", ".cry", ".bray", ".whoop", ".scream",
            ".screech", ".bugle", ".gobble", ".squawk", ".chirp", ".croak", ".chatter", ".wail", ".trumpet");
    private static final List<String> NOISES = List.of("block.bell.use", "block.anvil.use", "block.note_block.", "item.goat_horn.", "block.wooden_door.open");
    /** Voices a fox runs from. */
    private static final List<String> FIERCE = List.of("wolf", "dog", "bear", "lion", "tiger", "leopard", "jaguar", "cheetah", "hyena", "ravager", "dingo", "tasmanian_devil", "crocodile");

    private final List<ResourceLocation> voices = new ArrayList<>();
    private long nextRake = -1L;
    private int fooled;

    public LyrebirdEntity(EntityType<? extends LyrebirdEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new DisplayGoal());
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new WatchGoal());
        goalSelector.addGoal(5, new SingGoal());
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(7, new NapGoal());
        goalSelector.addGoal(8, new ForageGoal(260));
        goalSelector.addGoal(9, new StageFlitGoal(2400));
        goalSelector.addGoal(10, new StrollGoal(1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        return level.getBiome(pos).is(BiomeTags.IS_JUNGLE) ? ALBERTS : SUPERB;
    }

    /** Hens are the same brown: it's the tail that's different. */
    @Override
    public String coat() {
        return getKind();
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ShowyBirds.LYREBIRD_FOOD;
    }

    @Override
    protected int hungerTime() {
        return 3000;
    }

    @Override
    protected double flushRadius() {
        return 4.5;
    }

    @Override
    protected double cruise() {
        return 0.3;
    }

    /** It's a bird of the forest floor. */
    @Override
    protected float perchShare() {
        return 0.15F;
    }

    @Override
    protected SoundEvent call() {
        return ShowyBirds.LYREBIRD_SONG.get();
    }

    @Override
    protected Item plume() {
        return ShowyBirds.LYRE_PLUME.get();
    }

    @Override
    protected double plumeChance() {
        return ShowyBirds.lyrePlumeChance();
    }

    // --- Its voices

    /** The voices it has learned, the latest last. */
    public List<ResourceLocation> voices() {
        return List.copyOf(voices);
    }

    /** Whether {@code sound} is something it would copy. */
    public static boolean isWorthCopying(ResourceLocation sound) {
        String path = sound.getPath();
        return !path.contains("lyrebird") && (path.startsWith("entity.") && VOICES.stream().anyMatch(path::contains) || NOISES.stream().anyMatch(path::startsWith));
    }

    /** Whether {@code sound} is the voice of something that eats foxes, or would like to. */
    public static boolean isFierce(ResourceLocation sound) {
        return FIERCE.stream().anyMatch(sound.getPath()::contains);
    }

    /** It has heard {@code sound}, and has it by heart. */
    public void overhear(ResourceLocation sound) {
        if (!isBaby() && isWorthCopying(sound)) {
            voices.remove(sound);
            voices.add(sound);
            if (voices.size() > MEMORY) {
                voices.removeFirst();
            }
        }
    }

    /** How many foxes and the like it has taken in. */
    public int fooled() {
        return fooled;
    }

    /** It does one of the voices it knows, or its own song. Returns which it did, or null for its own. */
    @Nullable
    public ResourceLocation mimic(ServerLevel level) {
        ResourceLocation voice = !ShowyBirds.lyrebirdsMimic() || voices.isEmpty() || random.nextInt(4) == 0 ? null : voices.get(random.nextInt(voices.size()));
        mimic(level, voice);
        return voice;
    }

    /** It does {@code voice}, or if that's null its own song. */
    public void mimic(ServerLevel level, @Nullable ResourceLocation voice) {
        SoundEvent sound = voice == null ? null : BuiltInRegistries.SOUND_EVENT.get(voice);
        ShowyBirds.imitating = true;
        try {
            playSound(sound == null ? call() : sound, sound == null ? 1.2F : 0.9F, sound == null ? getVoicePitch() : 1.08F);
        } finally {
            ShowyBirds.imitating = false;
        }
        level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.25, getZ(), 1, 0.2, 0.1, 0.2, 1.0);
        if (voice != null && isFierce(voice)) {
            for (LivingEntity intruder : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FOOLS, 5.0, FOOLS),
                    entity -> entity.isAlive() && entity.getType().is(Predators.LIVESTOCK_PREDATORS))) {
                fooled++;
                if (intruder instanceof PredatorEntity predator) {
                    predator.seeOff(position());
                } else if (intruder instanceof PathfinderMob other) {
                    Herding.scare(other, position());
                }
            }
        }
    }

    @Override
    protected void perform(ServerLevel level, int ticks) {
        if (ticks % VOICE_EVERY == 6) {
            mimic(level);
        }
    }

    /** It stands still and goes through everything it knows. */
    private final class SingGoal extends Goal {
        private int ticks;

        SingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && isIdle() && isOut() && random.nextInt(reducedTickDelay(700)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < SING_TIME && !isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.CALLING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ticks < SING_TIME && ticks % VOICE_EVERY == 6 && level() instanceof ServerLevel level) {
                mimic(level);
            }
            ticks++;
        }

        @Override
        public void stop() {
            LyrebirdEntity.this.stop(Action.CALLING);
        }
    }

    // --- Raking

    @Override
    protected void foraging(int left) {
        if (left % 10 == 0 && level() instanceof ServerLevel level) {
            BlockState ground = getBlockStateOn();
            if (!ground.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 6, 0.2, 0.05, 0.2, 0.08);
            }
            playSound(SoundEvents.ROOTED_DIRT_HIT, 0.5F, 1.2F);
        }
    }

    /** What it has turned up, now and then. */
    @Override
    protected void foraged(ServerLevel level) {
        long now = level.getGameTime();
        if (nextRake < 0L) {
            nextRake = now + random.nextInt(ShowyBirds.lyrebirdRakeTime());
        }
        if (now >= nextRake) {
            nextRake = now + ShowyBirds.lyrebirdRakeTime();
            for (ItemStack stack : ShowyBirds.roll(level, ShowyBirds.LYREBIRD_RAKING, position(), this)) {
                spawnAtLocation(stack);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        voices.forEach(voice -> list.add(StringTag.valueOf(voice.toString())));
        tag.put("Voices", list);
        tag.putLong("NextRake", nextRake);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        voices.clear();
        for (Tag voice : tag.getList("Voices", Tag.TAG_STRING)) {
            ResourceLocation sound = ResourceLocation.tryParse(voice.getAsString());
            if (sound != null) {
                voices.add(sound);
            }
        }
        nextRake = tag.contains("NextRake") ? tag.getLong("NextRake") : -1L;
    }
}
