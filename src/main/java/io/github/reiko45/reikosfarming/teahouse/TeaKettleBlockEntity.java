package io.github.reiko45.reikosfarming.teahouse;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A Tea Kettle's water and how hot it is.
 *
 * <p>It holds up to {@value #MAX_POURS} teapots' worth of water: a bucket fills it, a water bottle adds one. Set over something hot
 * and lit ({@code reikosfarming:kettle_heat_sources}) with water in it, it heats for {@code kettleBoilTime} ticks (a Charcoal
 * Brazier's fire faster), then boils, whistling once as it comes to the boil. Off the fire it cools as fast as it heated. Water that
 * has boiled stays hot enough for tea for {@code kettleStaysHot} ticks after, so a kettle lifted off the fire can be carried to the
 * teapot.
 */
public class TeaKettleBlockEntity extends BlockEntity {
    /** How many teapots a full kettle fills. */
    public static final int MAX_POURS = 4;

    private int pours;
    /** Ticks of heat it has had towards the boil, up to {@code kettleBoilTime}. */
    private int heat;
    /** The game time it was last at a boil, or -1 if it hasn't boiled. */
    private long boiledAt = -1L;

    public TeaKettleBlockEntity(BlockPos pos, BlockState state) {
        super(TeaHouse.TEA_KETTLE_BLOCK_ENTITY.get(), pos, state);
    }

    public int pours() {
        return pours;
    }

    /** Ticks it takes to come to the boil. */
    public static int boilTime() {
        return Math.max(1, Config.KETTLE_BOIL_TIME.get());
    }

    /** Whether something hot and lit is right below {@code pos} (see {@link TeaHouse#KETTLE_HEAT_SOURCES}). */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(TeaHouse.KETTLE_HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    /** Whether it's boiling: water in it, over the fire, at the boil. */
    public boolean isBoiling() {
        return pours > 0 && heat >= boilTime() && level != null && isHeated(level, worldPosition);
    }

    /** Whether the water in it is hot enough for tea: it's boiling, or it was a little while ago. */
    public boolean isHot() {
        return pours > 0 && level != null && (isBoiling() || KettleWater.isHot(boiledAt, level.getGameTime()));
    }

    /** How far towards the boil it is, from 0 to 1. */
    public float fraction() {
        return Math.min(1.0F, heat / (float) boilTime());
    }

    // --- Water

    /** Pours {@code amount} teapots' worth of water in, as much as fits. Returns how much went in. */
    public int fill(int amount) {
        int added = Math.min(amount, MAX_POURS - pours);
        if (added > 0) {
            pours += added;
            // Fresh cold water takes the heat out of it: it has to come back to the boil.
            heat = heat * (pours - added) / pours;
            boiledAt = -1L;
            changed();
        }
        return added;
    }

    /** The water in it, to carry off in the kettle's item. */
    public KettleWater water() {
        return pours <= 0 ? KettleWater.EMPTY : new KettleWater(pours, isBoiling() ? level.getGameTime() : boiledAt);
    }

    // --- Heating

    public static void serverTick(Level level, BlockPos pos, BlockState state, TeaKettleBlockEntity kettle) {
        kettle.heat(1);
    }

    /** Lets {@code ticks} pass: over the fire it heats (and boils), off it it cools. */
    public void heat(int ticks) {
        if (level == null) {
            return;
        }
        boolean wasBoiling = isBoiling();
        int boil = boilTime();
        if (pours > 0 && isHeated(level, worldPosition)) {
            int before = heat;
            // Water that boiled a moment ago (a kettle set straight back on the fire) is back at the boil at once.
            int warmed = KettleWater.isHot(boiledAt, level.getGameTime()) ? boil : heat + HotFires.heat(level, worldPosition, 1, ticks);
            heat = Math.min(boil, warmed);
            if (heat >= boil) {
                boiledAt = level.getGameTime();
                if (before < boil) {
                    // Coming to the boil: it whistles.
                    level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.BLOCKS, 0.6F, 2.0F);
                }
            }
            if (heat != before) {
                setChanged();
            }
        } else if (heat > 0) {
            heat = Math.max(0, heat - ticks);
            setChanged();
        }
        if (isBoiling() != wasBoiling) {
            updateState();
        }
    }

    /** Keeps the block's BOILING state (its steam) in step. */
    private void updateState() {
        if (level != null) {
            BlockState state = getBlockState();
            boolean boiling = isBoiling();
            if (state.hasProperty(TeaKettleBlock.BOILING) && state.getValue(TeaKettleBlock.BOILING) != boiling) {
                level.setBlock(worldPosition, state.setValue(TeaKettleBlock.BOILING, boiling), Block.UPDATE_ALL);
            }
        }
    }

    /** Pours one teapot's worth out, if it's hot. Returns whether it did. */
    public boolean pour() {
        if (!isHot()) {
            return false;
        }
        if (isBoiling() && level != null) {
            boiledAt = level.getGameTime();
        }
        pours--;
        if (pours == 0) {
            heat = 0;
        }
        changed();
        updateState();
        return true;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Pours", pours);
        tag.putInt("Heat", heat);
        tag.putLong("BoiledAt", boiledAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pours = Math.max(0, Math.min(MAX_POURS, tag.getInt("Pours")));
        heat = Math.max(0, tag.getInt("Heat"));
        boiledAt = tag.contains("BoiledAt") ? tag.getLong("BoiledAt") : -1L;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Keeping the water in the kettle's item when it's lifted off or broken

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        KettleWater water = input.getOrDefault(TeaHouse.KETTLE_WATER.get(), KettleWater.EMPTY);
        pours = Math.max(0, Math.min(MAX_POURS, water.pours()));
        boiledAt = water.boiledAt();
        // Water still hot comes straight back to the boil over a fire (see heat).
        heat = 0;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (pours > 0) {
            components.set(TeaHouse.KETTLE_WATER.get(), water());
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Pours");
        tag.remove("Heat");
        tag.remove("BoiledAt");
    }
}
