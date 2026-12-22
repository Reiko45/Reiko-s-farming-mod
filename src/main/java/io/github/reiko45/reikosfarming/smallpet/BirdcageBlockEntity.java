package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The bird in a {@link BirdcageBlock Birdcage}, and what it's doing there. */
public class BirdcageBlockEntity extends BlockEntity {
    /** How often a canary listens for trouble, in ticks. */
    private static final int LISTEN_INTERVAL = 20;
    /** How long it is between one song and the next by itself, on average, in ticks. */
    private static final int SONG_INTERVAL = 1200;
    private static final int PERFORM = 1;

    /** The bird, or null, and the same one brought to life, but not in the world. */
    @Nullable
    private CompoundTag bird;
    @Nullable
    private CageBird guest;
    /** How far through its piece it is, or -1. */
    private int performing = -1;
    private final Tune.Ear ear = new Tune.Ear();
    private boolean powered;
    /** What's the matter, and how far off. */
    private CanaryEntity.Danger danger = CanaryEntity.Danger.NONE;
    private int nearness;
    private int performances;
    /** Client side: ticks left of what it's singing. */
    private int singing;

    public BirdcageBlockEntity(BlockPos pos, BlockState state) {
        super(SmallPets.BIRDCAGE_BLOCK_ENTITY.get(), pos, state);
    }

    public boolean hasBird() {
        return bird != null;
    }

    /** All there is to know about the bird in it, or null. */
    @Nullable
    public CompoundTag birdTag() {
        return bird == null ? null : bird.copy();
    }

    /** The bird in it, not in the world, or null. */
    @Nullable
    public CageBird guest() {
        if (bird == null) {
            guest = null;
        } else if (guest == null && level != null) {
            guest = KeptAnimal.unpack(level, bird, CageBird.class);
            if (guest != null) {
                guest.setPos(worldPosition.getX() + 0.5, worldPosition.getY() + 0.3, worldPosition.getZ() + 0.5);
            }
        }
        return guest;
    }

    public CanaryEntity.Danger danger() {
        return danger;
    }

    /** How often it has sung in here since it was loaded. */
    public int performances() {
        return performances;
    }

    int comparator() {
        return danger == CanaryEntity.Danger.NONE ? 0 : nearness;
    }

    // --- In and out

    public void putIn(CompoundTag tag) {
        bird = tag.copy();
        guest = null;
        performing = -1;
        changed();
    }

    /** The bird's gone with the cage. */
    void emptied() {
        bird = null;
        guest = null;
    }

    /** The door's open: out it comes. Returns it, or null if there was none. */
    @Nullable
    public CageBird letOut() {
        CageBird out = level instanceof ServerLevel server ? KeptAnimal.unpack(server, bird, CageBird.class) : null;
        emptied();
        performing = -1;
        if (out != null) {
            out.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            out.setPersistenceRequired();
            level.addFreshEntity(out);
        }
        alarm(CanaryEntity.Danger.NONE, 0);
        changed();
        return out;
    }

    // --- Singing

    /** Up it strikes, if it isn't at it already, and isn't too worried or asleep. Returns whether it does. */
    public boolean perform() {
        CageBird singer = guest();
        if (singer == null || performing >= 0 || danger != CanaryEntity.Danger.NONE || level == null) {
            return false;
        }
        performing = 0;
        performances++;
        level.blockEvent(worldPosition, getBlockState().getBlock(), PERFORM, Math.min(255, singer.performanceTime() / 2));
        return true;
    }

    /** A redstone signal's come on, or gone off. */
    void powered(boolean on) {
        if (on && !powered && danger == CanaryEntity.Danger.NONE) {
            perform();
        }
        powered = on;
    }

    /** It hears {@code note} from a note block near by. */
    public void hear(int note) {
        if (level != null && guest() instanceof BudgieEntity) {
            ear.hear(note, level.getGameTime());
        }
    }

    // --- Each tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, BirdcageBlockEntity cage) {
        if (level instanceof ServerLevel server && cage.hasBird()) {
            cage.tick(server);
        }
    }

    private void tick(ServerLevel level) {
        CageBird singer = guest();
        if (singer == null) {
            return;
        }
        long now = level.getGameTime();
        if (singer instanceof BudgieEntity budgie) {
            Tune heard = ear.finished(now);
            if (heard.size() >= 2) {
                budgie.learn(heard);
                bird = KeptAnimal.pack(budgie);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.0);
                changed();
                performing = -1;
                perform();
            }
        } else if (singer instanceof CanaryEntity && Math.floorMod(now + worldPosition.asLong(), LISTEN_INTERVAL) == 0) {
            CanaryEntity.Danger felt = CanaryEntity.danger(level, worldPosition);
            double far = felt == CanaryEntity.Danger.MONSTER ? CanaryEntity.nearestMonster(level, worldPosition) : 0.0;
            int near = felt == CanaryEntity.Danger.NONE ? 0 : felt == CanaryEntity.Danger.LAVA ? 1
                    : Mth.clamp(15 - Mth.floor(far * 14.0 / Math.max(1, SmallPets.canaryAlarmRadius())), 1, 15);
            alarm(felt, near);
        }
        if (performing >= 0) {
            singer.performCaged(level, worldPosition, performing);
            if (++performing > singer.performanceTime()) {
                performing = -1;
            }
        } else if (singer.isOut() && !ear.isListening(now) && level.random.nextInt(SONG_INTERVAL) == 0) {
            perform();
        }
    }

    private void alarm(CanaryEntity.Danger felt, int near) {
        if (level == null || felt == danger && near == nearness) {
            return;
        }
        boolean was = danger != CanaryEntity.Danger.NONE;
        boolean is = felt != CanaryEntity.Danger.NONE;
        danger = felt;
        nearness = near;
        BlockState state = level.getBlockState(worldPosition);
        if (was != is && state.getBlock() instanceof BirdcageBlock) {
            if (is) {
                performing = -1;
                level.playSound(null, worldPosition, SmallPets.CANARY_ALARM.get(), SoundSource.BLOCKS, 1.6F, 1.0F);
            }
            level.setBlock(worldPosition, state.setValue(BirdcageBlock.ALARMED, is), Block.UPDATE_ALL);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    /** Who's in it, shown above the hotbar. */
    public Component status() {
        CageBird there = guest();
        if (there == null) {
            return Component.translatable("block.reikosfarming.birdcage.empty");
        }
        return danger == CanaryEntity.Danger.MONSTER ? Component.translatable("block.reikosfarming.birdcage.monster", there.getDisplayName())
                : danger == CanaryEntity.Danger.LAVA ? Component.translatable("block.reikosfarming.birdcage.lava", there.getDisplayName())
                : Component.translatable("block.reikosfarming.birdcage." + (there.isOut() ? "sings" : "asleep"), there.getDisplayName());
    }

    // --- For drawing

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == PERFORM) {
            singing = param * 2;
            return true;
        }
        return super.triggerEvent(id, param);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, BirdcageBlockEntity cage) {
        CageBird there = cage.guest();
        if (cage.singing > 0) {
            cage.singing--;
        }
        if (there != null) {
            there.poseCaged(cage.singing > 0 && !state.getValue(BirdcageBlock.ALARMED));
        }
    }

    // --- Saving

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (bird != null) {
            tag.put("Bird", bird);
        }
        tag.putBoolean("Powered", powered);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bird = tag.contains("Bird") ? tag.getCompound("Bird") : null;
        guest = null;
        powered = tag.getBoolean("Powered");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
