package io.github.reiko45.reikosfarming.smithy;

import com.reiko.cars.car.CarCondition;
import java.util.Locale;
import net.minecraft.world.item.Item;

/**
 * A heavy-duty part from the Blacksmith's Forge for Reiko's Car Mod's Farm Tractor, and the part of its wear and tear it stands up
 * to. See {@link ForgedParts}.
 */
public enum ForgedPart {
    /** Steel-Belted Tires: its tires wear half as fast. */
    TIRES(CarCondition.Part.TIRES, "steel_belted_tires"),
    /** A Forged Crankshaft: its engine wears half as fast. */
    ENGINE(CarCondition.Part.ENGINE, "forged_crankshaft"),
    /** Hardened Brake Drums: its brakes wear half as fast. */
    BRAKES(CarCondition.Part.BRAKES, "hardened_brake_drums"),
    /** A Steel Grille Guard: crashes dent its body half as much. */
    BODY(CarCondition.Part.BODY, "steel_grille_guard");

    private final CarCondition.Part part;
    private final String itemName;

    ForgedPart(CarCondition.Part part, String itemName) {
        this.part = part;
        this.itemName = itemName;
    }

    /** The part of the car mod's wear and tear it stands up to. */
    public CarCondition.Part part() {
        return part;
    }

    public String itemName() {
        return itemName;
    }

    /** Its bit in {@link Smithy#FORGED_PARTS}. */
    public int bit() {
        return 1 << ordinal();
    }

    public Item item() {
        return switch (this) {
            case TIRES -> Smithy.STEEL_BELTED_TIRES.get();
            case ENGINE -> Smithy.FORGED_CRANKSHAFT.get();
            case BRAKES -> Smithy.HARDENED_BRAKE_DRUMS.get();
            case BODY -> Smithy.STEEL_GRILLE_GUARD.get();
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
