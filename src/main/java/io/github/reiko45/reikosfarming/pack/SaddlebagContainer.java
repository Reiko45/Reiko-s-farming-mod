package io.github.reiko45.reikosfarming.pack;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The inside of a donkey's or mule's saddlebags while the server has it in hand: what the bags' screen, a hopper or a
 * pickup changes. Every change is written straight back to the animal's {@link Saddlebags}, so it's saved with it and
 * players nearby see the bags fill. There's one for each animal ({@link PackAnimals#bags}), so two players looking in at once
 * see the same bags.
 */
public final class SaddlebagContainer extends SimpleContainer {
    private final AbstractHorse animal;

    SaddlebagContainer(AbstractHorse animal) {
        super(PackAnimals.BAG_SLOTS);
        this.animal = animal;
        animal.getData(PackAnimals.SADDLEBAGS).contents().copyInto(getItems());
    }

    public AbstractHorse animal() {
        return animal;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (PackAnimals.hasBags(animal)) {
            animal.setData(PackAnimals.SADDLEBAGS, new Saddlebags(true, ItemContainerContents.fromItems(getItems())));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return animal.isAlive() && PackAnimals.hasBags(animal) && PackAnimals.bags(animal) == this
                && player.canInteractWithEntity(animal, 4.0);
    }
}
