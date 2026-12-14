package io.github.reiko45.reikosfarming.mice;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Who lives in a Cat Basket (by UUID, with the name it had last time it was seen) and how many mice it has caught. The
 * cat's own {@link BarnCats#HOME} says where it lives; this side keeps the basket to one cat and remembers its name for
 * when it's out of sight.
 */
public class CatBasketBlockEntity extends BlockEntity {
    /** Ticks between checks on the cat (and, for an empty basket, for strays nearby). */
    public static final int CHECK_INTERVAL = 100;

    @Nullable
    private UUID occupant;
    private String occupantName = "";
    private int catches;

    public CatBasketBlockEntity(BlockPos pos, BlockState state) {
        super(BarnCats.CAT_BASKET_BLOCK_ENTITY.get(), pos, state);
    }

    public boolean hasOccupant() {
        return occupant != null;
    }

    /** Whether {@code cat} is the cat that lives here. */
    public boolean isFor(Cat cat) {
        return occupant != null && occupant.equals(cat.getUUID());
    }

    /** The name of the cat that lives here, as it was last seen. */
    public Component occupantName() {
        return occupantName.isEmpty() ? Component.translatable("entity.minecraft.cat") : Component.literal(occupantName);
    }

    /** How many mice the cat that lives here has caught. */
    public int catches() {
        return catches;
    }

    public void addCatch() {
        catches++;
        setChanged();
    }

    /** Makes {@code cat} the one that lives here, or empties the basket. Use {@link BarnCats#moveIn} to move a cat in. */
    void setOccupant(@Nullable Cat cat) {
        UUID newOccupant = cat == null ? null : cat.getUUID();
        if (newOccupant == null || !newOccupant.equals(occupant)) {
            catches = 0;
        }
        occupant = newOccupant;
        occupantName = cat == null ? "" : nameOf(cat);
        setChanged();
    }

    private static String nameOf(Cat cat) {
        return cat.hasCustomName() && cat.getCustomName() != null ? cat.getCustomName().getString() : "";
    }

    /** The cat that lives here, if it's loaded; null if there's none or it's out of reach. */
    @Nullable
    public Cat resident(ServerLevel level) {
        if (occupant == null) {
            return null;
        }
        Entity entity = level.getEntity(occupant);
        return entity instanceof Cat cat && cat.isAlive() ? cat : null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CatBasketBlockEntity basket) {
        if (!(level instanceof ServerLevel serverLevel) || (level.getGameTime() + pos.asLong()) % CHECK_INTERVAL != 0) {
            return;
        }
        basket.check(serverLevel);
    }

    /**
     * Looks in on the cat: keeps it near, and forgets it if it has gone to live somewhere else. An empty basket takes in a
     * stray that has come by.
     */
    public void check(ServerLevel level) {
        if (occupant == null) {
            Cat stray = BarnCats.strayNear(level, worldPosition);
            if (stray != null) {
                BarnCats.moveIn(stray, this);
            }
            return;
        }
        Cat cat = resident(level);
        if (cat == null) {
            return; // out of reach for now
        }
        if (!cat.hasData(BarnCats.HOME) || !cat.getData(BarnCats.HOME).equals(worldPosition)) {
            setOccupant(null);
            return;
        }
        BarnCats.stayNear(cat, worldPosition);
        String name = nameOf(cat);
        if (!name.equals(occupantName)) {
            occupantName = name;
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (occupant != null) {
            tag.putUUID("Cat", occupant);
            tag.putString("CatName", occupantName);
        }
        tag.putInt("Catches", catches);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        occupant = tag.hasUUID("Cat") ? tag.getUUID("Cat") : null;
        occupantName = tag.getString("CatName");
        catches = tag.getInt("Catches");
    }
}
