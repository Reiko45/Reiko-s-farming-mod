package io.github.reiko45.reikosfarming.woodlot;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The trees a woodlot can be coppiced from: the vanilla trees that grow from a sapling. Each is cut back to a
 * {@link CoppiceStoolBlock stool} of its own wood, which sends up shoots of its own leaves.
 */
public enum CoppiceWood implements StringRepresentable {
    OAK(Blocks.OAK_SAPLING, Blocks.OAK_LOG, Blocks.OAK_LEAVES, Tint.FOLIAGE),
    SPRUCE(Blocks.SPRUCE_SAPLING, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, Tint.EVERGREEN),
    BIRCH(Blocks.BIRCH_SAPLING, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, Tint.BIRCH),
    JUNGLE(Blocks.JUNGLE_SAPLING, Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Tint.FOLIAGE),
    ACACIA(Blocks.ACACIA_SAPLING, Blocks.ACACIA_LOG, Blocks.ACACIA_LEAVES, Tint.FOLIAGE),
    DARK_OAK(Blocks.DARK_OAK_SAPLING, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, Tint.FOLIAGE),
    MANGROVE(Blocks.MANGROVE_PROPAGULE, Blocks.MANGROVE_LOG, Blocks.MANGROVE_LEAVES, Tint.MANGROVE),
    CHERRY(Blocks.CHERRY_SAPLING, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Tint.NONE);

    public static final Codec<CoppiceWood> CODEC = StringRepresentable.fromEnum(CoppiceWood::values);

    /** How a wood's leaves are coloured, the way vanilla colours its leaf blocks. */
    public enum Tint {
        /** The biome's foliage colour. */
        FOLIAGE,
        /** Spruce's fixed blue-green. */
        EVERGREEN,
        /** Birch's fixed pale green. */
        BIRCH,
        /** Mangrove's fixed green. */
        MANGROVE,
        /** Drawn in their own colour (cherry's pink). */
        NONE
    }

    private final Block sapling;
    private final Block log;
    private final Block leaves;
    private final Tint tint;

    CoppiceWood(Block sapling, Block log, Block leaves, Tint tint) {
        this.sapling = sapling;
        this.log = log;
        this.leaves = leaves;
        this.tint = tint;
    }

    /** The sapling an axe cuts back into this wood's stool. */
    public Block sapling() {
        return sapling;
    }

    /** The log a grown stool's poles give, and whose bark and rings it shows. */
    public Block log() {
        return log;
    }

    /** The leaf block whose texture the shoots wear. */
    public Block leaves() {
        return leaves;
    }

    public Tint tint() {
        return tint;
    }

    /** The stool of this wood. */
    public CoppiceStoolBlock stool() {
        return Woodlot.stool(this).get();
    }

    /** What cutting a grown stool of this wood gives: {@code reikosfarming:gameplay/coppice/<wood>}. */
    public ResourceKey<LootTable> harvestLootTable() {
        return ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/coppice/" + getSerializedName()));
    }

    /** The bark texture. */
    public ResourceLocation barkTexture() {
        return ResourceLocation.withDefaultNamespace("block/" + getSerializedName() + "_log");
    }

    /** The rings on a cut log. */
    public ResourceLocation ringsTexture() {
        return ResourceLocation.withDefaultNamespace("block/" + getSerializedName() + "_log_top");
    }

    /** The leaves' texture. */
    public ResourceLocation leavesTexture() {
        return ResourceLocation.withDefaultNamespace("block/" + getSerializedName() + "_leaves");
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The wood whose sapling {@code block} is, or null if it isn't one that's coppiced. */
    @Nullable
    public static CoppiceWood ofSapling(Block block) {
        for (CoppiceWood wood : values()) {
            if (wood.sapling == block) {
                return wood;
            }
        }
        return null;
    }
}
