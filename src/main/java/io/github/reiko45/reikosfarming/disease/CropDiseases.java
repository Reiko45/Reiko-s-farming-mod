package io.github.reiko45.reikosfarming.disease;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.Scarecrows;
import io.github.reiko45.reikosfarming.hedge.HedgeBirds;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.heirloom.Heirlooms;
import io.github.reiko45.reikosfarming.irrigation.DripIrrigation;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.RichSoil;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.woodland.Woodlands;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Crop diseases and pests.
 *
 * <p>Each time a growing crop tries to grow, it has a small chance ({@code cropDiseaseChance}) to
 * catch {@link Affliction#BLIGHT blight} or {@link Affliction#PESTS pests}. Like real fields,
 * big patches of one crop are most at risk: the chance is scaled by how many of the 8 crops
 * around it are the same crop, and a crop with fewer than {@value #MIN_SAME_NEIGHBOURS} never gets
 * sick on its own (it can still catch it from a sick neighbour). A sick crop stops
 * growing. Blight spreads to the crops around it ({@code cropDiseaseSpreadChance} each time it
 * would grow); pests spread half as fast but eat the crop back a stage at a time, and eat a sprout
 * to nothing. A {@link io.github.reiko45.reikosfarming.item.SprayerItem Sprayer} cures both and
 * protects the crops it sprays for a while ({@code cropSprayProtection}). Pests stay away from crops
 * near a scarecrow in a Pest Poncho, and leave any they were on.
 *
 * <p>Which crops are sick is kept per chunk in a {@link CropHealth} data attachment, and sent to
 * players who can see the chunk so their client can show spores and bugs.
 */
public final class CropDiseases {
    /** Chance each time pests get a turn that they eat a stage. */
    public static final double PEST_BITE_CHANCE = 0.25;
    /** Fewer neighbours of the same crop than this and a crop never gets sick by itself. */
    public static final int MIN_SAME_NEIGHBOURS = 3;

    private CropDiseases() {
    }

    /** Crops that can get sick: crop blocks in {@code reikosfarming:disease_prone}. */
    public static boolean canGetSick(BlockState state) {
        return state.getBlock() instanceof CropBlock && state.is(ModTags.Blocks.DISEASE_PRONE);
    }

    public static boolean enabled() {
        return Config.CROP_DISEASES.get();
    }

    // --- Reading and changing a crop's health

    /** What the crop at {@code pos} has, if anything. Works on the client too, for crops it has been told about. */
    @Nullable
    public static Affliction getAffliction(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return ClientCropHealth.get(pos);
        }
        if (!level.isLoaded(pos)) {
            return null;
        }
        CropHealth health = level.getChunkAt(pos).getExistingDataOrNull(ModRegistries.CROP_HEALTH);
        return health == null ? null : health.getAffliction(pos);
    }

    public static boolean isSick(Level level, BlockPos pos) {
        return enabled() && getAffliction(level, pos) != null;
    }

    /**
     * The crops in {@code area} that have {@code affliction}, in no particular order. Only loaded chunks are looked at,
     * and only their list of sick crops, so it's cheap however big the area.
     */
    public static List<BlockPos> afflictedIn(ServerLevel level, AABB area, Affliction affliction) {
        List<BlockPos> found = new ArrayList<>();
        for (int cx = SectionPos.blockToSectionCoord(Mth.floor(area.minX)); cx <= SectionPos.blockToSectionCoord(Mth.floor(area.maxX)); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(Mth.floor(area.minZ)); cz <= SectionPos.blockToSectionCoord(Mth.floor(area.maxZ)); cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                CropHealth health = chunk == null ? null : chunk.getExistingDataOrNull(ModRegistries.CROP_HEALTH);
                if (health == null || health.isEmpty()) {
                    continue;
                }
                for (Long2ObjectMap.Entry<Affliction> entry : health.afflictions().long2ObjectEntrySet()) {
                    BlockPos pos = BlockPos.of(entry.getLongKey());
                    if (entry.getValue() == affliction && area.contains(Vec3.atCenterOf(pos))) {
                        found.add(pos);
                    }
                }
            }
        }
        return found;
    }

    /** Whether a Sprayer's protection still covers the crop at {@code pos}. */
    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        CropHealth health = level.getChunkAt(pos).getExistingDataOrNull(ModRegistries.CROP_HEALTH);
        CropHealth.Entry entry = health == null ? null : health.get(pos);
        return entry != null && entry.isProtected(level.getGameTime());
    }

    /**
     * Makes the crop at {@code pos} sick, unless it is protected, grows on rich soil, can't get
     * sick or is a hardy heirloom crop that shrugs it off. Pests can't settle near a scarecrow in a Pest Poncho, birds from a hedgerow,
     * (at night) bats from a Bat House or a hedgehog from a Hedgehog House nearby, or (by day) songbirds from a Bird Feeder,
     * woodpeckers from a Suet Feeder or lizards from a Rock Pile may eat them first, and blight can't take hold on a crop watered by a
     * drip line, whose leaves stay dry. Returns whether it did.
     */
    public static boolean infect(ServerLevel level, BlockPos pos, Affliction affliction) {
        if (!canGetSick(level.getBlockState(pos)) || isProtected(level, pos) || getAffliction(level, pos) != null
                || RichSoil.keepsCropHealthy(level, pos) || Heirlooms.shrugsOff(level, pos, level.getRandom())) {
            return false;
        }
        if (affliction == Affliction.BLIGHT && DripIrrigation.keepsLeavesDry(level, pos)) {
            return false;
        }
        if (affliction == Affliction.PESTS && (Scarecrows.keepsPestsAway(level, pos) || HedgeBirds.eatBugs(level, pos, level.getRandom())
                || Hedgehogs.eatBugs(level, pos, level.getRandom()))) {
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.bat.BatHouses.eatBugs(level, pos, level.getRandom())) {
            // Bats from a Bat House nearby are out hunting: they snap the bugs up before they settle.
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.mole.Moles.eatGrubs(level, pos, level.getRandom())) {
            // A mole tunnelling under the field eats the grubs in the soil before they get at the roots.
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.songbird.Songbirds.eatBugs(level, pos, level.getRandom())) {
            // Songbirds from a Bird Feeder nearby are about by day: they pick the bugs off before they settle.
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.reptile.Reptiles.eatBugs(level, pos, level.getRandom())) {
            // Lizards from a Rock Pile nearby are out in the sun: they snap the bugs up as they land.
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.eatBugs(level, pos, level.getRandom())) {
            // Woodpeckers from a Suet Feeder nearby eat the bugs that come out of the trees.
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.gardenbug.GardenBugs.eatBugs(level, pos, level.getRandom())) {
            // Ladybugs and praying mantises in among the crops have them as they land.
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.showybird.ShowyBirds.kookaburraEats(level, pos)) {
            // Cuckoos like the hairy ones nobody else will touch.
            return false;
        }
        if (affliction == Affliction.PESTS && Woodlands.cuckooEats(level, pos)) {
            // A kookaburra on a perch nearby drops down on them.
            return false;
        }
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getData(ModRegistries.CROP_HEALTH).set(pos, affliction, 0);
        changed(level, chunk);
        return true;
    }

    /**
     * Cures the crop at {@code pos} and protects it for {@code protectTicks}. Returns whether it was
     * sick. Crops that can't get sick are left alone.
     */
    public static boolean cureAndProtect(ServerLevel level, BlockPos pos, long protectTicks) {
        if (!canGetSick(level.getBlockState(pos))) {
            return false;
        }
        LevelChunk chunk = level.getChunkAt(pos);
        CropHealth health = chunk.getData(ModRegistries.CROP_HEALTH);
        boolean wasSick = health.getAffliction(pos) != null;
        health.forgetExpired(level.getGameTime());
        health.set(pos, null, level.getGameTime() + protectTicks);
        if (wasSick) {
            changed(level, chunk);
        } else {
            chunk.setUnsaved(true);
        }
        return wasSick;
    }

    /** Forgets everything about the crop at {@code pos}, e.g. because it was broken. */
    public static void forget(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        CropHealth health = chunk.getExistingDataOrNull(ModRegistries.CROP_HEALTH);
        if (health != null) {
            boolean wasSick = health.getAffliction(pos) != null;
            if (health.remove(pos)) {
                if (wasSick) {
                    changed(level, chunk);
                } else {
                    chunk.setUnsaved(true);
                }
            }
        }
    }

    private static void changed(ServerLevel level, LevelChunk chunk) {
        chunk.setUnsaved(true);
        CropHealth health = chunk.getData(ModRegistries.CROP_HEALTH);
        PacketDistributor.sendToPlayersTrackingChunk(level, chunk.getPos(), CropHealthPayload.of(chunk.getPos(), health.afflictions()));
    }

    // --- Growing

    /**
     * Runs each time a crop tries to grow, after other mods' and the greenhouse's listeners, so a
     * sick crop never grows whatever they decided.
     */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (!enabled() || !(event.getLevel() instanceof ServerLevel level) || !canGetSick(event.getState())) {
            return;
        }
        if (tick(level, event.getPos(), event.getState(), level.getRandom(), Config.CROP_DISEASE_CHANCE.get())) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        }
    }

    /**
     * One growth attempt of a crop that can get sick. A healthy crop may catch something (with
     * {@code catchChance}); a sick one spreads it and, with pests, gets eaten. Returns whether the
     * crop is sick and so must not grow.
     */
    public static boolean tick(ServerLevel level, BlockPos pos, BlockState state, RandomSource random, double catchChance) {
        Affliction affliction = getAffliction(level, pos);
        if (affliction == null) {
            if (catchChance > 0 && random.nextDouble() < catchChance * crowding(level, pos, state) && !isProtected(level, pos)) {
                return infect(level, pos, random.nextBoolean() ? Affliction.BLIGHT : Affliction.PESTS);
            }
            return false;
        }
        if (affliction == Affliction.PESTS && Scarecrows.keepsPestsAway(level, pos)) {
            // A scarecrow in a Pest Poncho was set up nearby since: the bugs leave, and the crop grows on.
            forget(level, pos);
            level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.0);
            return false;
        }
        if (affliction == Affliction.PESTS && HedgeBirds.eatBugs(level, pos, random)) {
            // Birds from a hedgerow nearby pick the bugs off, and the crop grows on.
            forget(level, pos);
            level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.0);
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.bat.BatHouses.eatBugs(level, pos, random)) {
            // Bats from a Bat House nearby eat the bugs off it in the night, and the crop grows on.
            forget(level, pos);
            level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.0);
            return false;
        }
        if (affliction == Affliction.PESTS && io.github.reiko45.reikosfarming.songbird.Songbirds.eatBugs(level, pos, random)) {
            // Songbirds from a Bird Feeder nearby pick the bugs off it by day, and the crop grows on.
            forget(level, pos);
            level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.0);
            return false;
        }
        double spread = Config.CROP_DISEASE_SPREAD_CHANCE.get() * (affliction == Affliction.PESTS ? 0.5 : 1.0);
        if (random.nextDouble() < spread) {
            BlockPos neighbour = pos.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            if (!neighbour.equals(pos) && level.isLoaded(neighbour)) {
                infect(level, neighbour, affliction);
            }
        }
        if (affliction == Affliction.PESTS && random.nextDouble() < PEST_BITE_CHANCE && state.getBlock() instanceof CropBlock crop) {
            int age = crop.getAge(state);
            if (age > 0) {
                level.setBlock(pos, crop.getStateForAge(age - 1), Block.UPDATE_CLIENTS);
            } else {
                // Nothing left: the bugs ate the sprout. Breaking it clears its entry.
                level.destroyBlock(pos, false);
                forget(level, pos);
            }
        }
        return true;
    }

    /**
     * How crowded a crop is with its own kind: the share of the 8 spots around it holding the same
     * crop, or 0 with fewer than {@value #MIN_SAME_NEIGHBOURS}. Mixed rows of crops stay healthy.
     */
    public static double crowding(Level level, BlockPos pos, BlockState state) {
        int same = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && level.getBlockState(pos.offset(dx, 0, dz)).is(state.getBlock())) {
                    same++;
                }
            }
        }
        return same < MIN_SAME_NEIGHBOURS ? 0.0 : same / 8.0;
    }

    // --- Keeping the data right

    /** A crop that is broken or replaced loses its entry, so a new crop planted there starts healthy. */
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || canGetSick(event.getState())) {
            return;
        }
        LevelChunk chunk = level.getChunkAt(event.getPos());
        CropHealth health = chunk.getExistingDataOrNull(ModRegistries.CROP_HEALTH);
        if (health != null && health.get(event.getPos()) != null) {
            forget(level, event.getPos());
        }
    }

    /** Tells a player who starts seeing a chunk which crops in it are sick. */
    public static void onChunkSent(ChunkWatchEvent.Sent event) {
        CropHealth health = event.getChunk().getExistingDataOrNull(ModRegistries.CROP_HEALTH);
        if (health != null && !health.isEmpty()) {
            var sick = health.afflictions();
            if (!sick.isEmpty()) {
                PacketDistributor.sendToPlayer(event.getPlayer(), CropHealthPayload.of(event.getPos(), sick));
            }
        }
    }

    // --- Players

    /** Bone meal does nothing on a sick crop: cure it first. */
    public static void onBonemeal(BonemealEvent event) {
        if (isSick(event.getLevel(), event.getPos()) && canGetSick(event.getState())) {
            event.setSuccessful(false);
            if (event.getPlayer() instanceof ServerPlayer player) {
                tellAbout(player, event.getState(), getAffliction(event.getLevel(), event.getPos()));
            }
        }
    }

    /** Right-clicking a sick crop with an empty hand says what is wrong with it. */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty()
                || !(event.getEntity() instanceof ServerPlayer player) || !enabled()) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        Affliction affliction = getAffliction(event.getLevel(), event.getPos());
        if (affliction != null && canGetSick(state)) {
            tellAbout(player, state, affliction);
        }
    }

    private static void tellAbout(ServerPlayer player, BlockState state, @Nullable Affliction affliction) {
        if (affliction != null) {
            player.displayClientMessage(Component.translatable("crop.reikosfarming." + affliction.getSerializedName(),
                    state.getBlock().getName()), true);
        }
    }
}
