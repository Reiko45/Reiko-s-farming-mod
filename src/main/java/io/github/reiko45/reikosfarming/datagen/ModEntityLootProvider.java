package io.github.reiko45.reikosfarming.datagen;

import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.EntityLootSubProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;

/** What the mod's mobs drop. */
public final class ModEntityLootProvider extends EntityLootSubProvider {
    public ModEntityLootProvider(HolderLookup.Provider registries) {
        super(FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    public void generate() {
        // A broken Farm Golem falls back into its hay bale, and a little wheat. Its basket spills out too (in the entity).
        add(FarmGolems.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.HAY_BLOCK)))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.WHEAT)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F))))));
        // A Farm Dog drops nothing, as wolves don't.
        add(FarmDogs.ENTITY.get(), LootTable.lootTable());
        add(HerdingDogs.BORDER_COLLIE.get(), LootTable.lootTable());
        add(HerdingDogs.CORGI.get(), LootTable.lootTable());
        // A duck drops a feather or two, and its meat (roasted, if it died on fire).
        add(Ducks.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Ducks.RAW_DUCK.get())
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A turkey drops one to three feathers, and a raw turkey or two (roasted, if it died on fire).
        add(Turkeys.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Turkeys.RAW_TURKEY.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A goose drops a feather or two and some down, and a raw goose (roasted, if it died on fire).
        add(io.github.reiko45.reikosfarming.goose.Geese.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.goose.Geese.GOOSE_DOWN.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.goose.Geese.RAW_GOOSE.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A quail drops a feather now and then, and a raw quail (roasted, if it died on fire).
        add(io.github.reiko45.reikosfarming.quail.Quails.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.quail.Quails.RAW_QUAIL.get())
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A water buffalo drops beef, more than a cow, and leather (its beef cooked, if it died on fire).
        add(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 3.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.BEEF)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // An ostrich drops two to four raw ostrich and now and then a plume; an emu one to three raw emu and some feathers; a
        // fallow deer venison and sometimes leather (a Raw Hide, when grown: see Tanning). Meat cooked if it died on fire.
        add(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH_PLUME.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.ratite.Ratites.RAW_OSTRICH.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.ratite.Ratites.EMU.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.ratite.Ratites.RAW_EMU.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.deer.Deer.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.deer.Deer.RAW_VENISON.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A yak drops beef and leather like a cow (a Raw Hide, when grown: see Tanning), its beef cooked if it died on fire. Its
        // fiber comes only from the shears.
        add(io.github.reiko45.reikosfarming.yak.Yaks.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.BEEF)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A reindeer drops leather (a Raw Hide, when grown: see Tanning) and venison, cooked if it died on fire. Its antlers come
        // only as it sheds them.
        add(io.github.reiko45.reikosfarming.reindeer.Reindeer.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.deer.Deer.RAW_VENISON.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A bison drops leather (two Raw Hides, when grown: see Tanning) and plenty of meat, cooked if it died on fire. Its wool
        // comes only from the shears, or as it moults.
        add(io.github.reiko45.reikosfarming.bison.Bison.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.bison.Bison.RAW_BISON.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // An elk drops leather (a Raw Hide, when grown: see Tanning) and venison; a moose two Raw Hides and plenty of venison. The
        // meat comes cooked if it died on fire. Their antlers come only as they shed them. A ferret drops nothing.
        add(io.github.reiko45.reikosfarming.elk.ElkMoose.ELK.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.deer.Deer.RAW_VENISON.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.elk.ElkMoose.MOOSE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.deer.Deer.RAW_VENISON.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.ferret.Ferrets.ENTITY.get(), LootTable.lootTable());
        // A barn owl drops a feather or two.
        add(io.github.reiko45.reikosfarming.owl.BarnOwls.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A guinea fowl drops a feather or two, and a raw guinea fowl (roasted, if it died on fire).
        add(io.github.reiko45.reikosfarming.guinea.GuineaFowl.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.guinea.GuineaFowl.RAW_GUINEA_FOWL.get())
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A peafowl drops a feather or two (a peacock some of his train as well: see PeafowlEntity).
        add(io.github.reiko45.reikosfarming.peafowl.Peafowl.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A pigeon drops a feather and its meat (roasted, if it died on fire); a pheasant a feather or two and its meat, a
        // partridge a feather and its meat.
        add(io.github.reiko45.reikosfarming.pigeon.Pigeons.ENTITY.get(), birdLoot(1.0F, io.github.reiko45.reikosfarming.pigeon.Pigeons.RAW_SQUAB.get()));
        add(io.github.reiko45.reikosfarming.gamebird.GameBirds.PHEASANT.get(),
                birdLoot(2.0F, io.github.reiko45.reikosfarming.gamebird.GameBirds.RAW_PHEASANT.get()));
        add(io.github.reiko45.reikosfarming.gamebird.GameBirds.PARTRIDGE.get(),
                birdLoot(1.0F, io.github.reiko45.reikosfarming.gamebird.GameBirds.RAW_PARTRIDGE.get()));
        // A mouse drops nothing.
        add(Mice.ENTITY.get(), LootTable.lootTable());
        // A brown bat drops nothing, like a bat; a barn swallow a feather now and then.
        add(io.github.reiko45.reikosfarming.bat.BatHouses.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.swallow.BarnSwallows.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // Mini animals give less than full-size ones: a mini cow a bit of beef and maybe leather, a mini pig a porkchop (both
        // cooked, if they died on fire), a mini goat nothing, like a goat. An alpaca drops nothing here (a fleeced one leaves a
        // little fiber: see AlpacaEntity).
        add(io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_COW.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.BEEF)
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_PIG.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.PORKCHOP)
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_GOAT.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.alpaca.Alpacas.ENTITY.get(), LootTable.lootTable());
        // An ox drops leather (two Raw Hides, when grown: see Tanning) and plenty of beef; a musk ox leather and a little less
        // beef. Both cooked, if they died on fire. Qiviut comes only from the comb, or as it sheds.
        add(io.github.reiko45.reikosfarming.ox.Oxen.ENTITY.get(), hideAndBeef(0.0F, 2.0F, 2.0F, 4.0F));
        add(io.github.reiko45.reikosfarming.muskox.MuskOxen.ENTITY.get(), hideAndBeef(0.0F, 2.0F, 1.0F, 3.0F));
        // A guinea pig is a pet and drops nothing; a capybara now and then its leather (a Raw Hide: see Tanning).
        add(io.github.reiko45.reikosfarming.guineapig.GuineaPigs.ENTITY.get(), LootTable.lootTable());
        // Nor does a hedgehog: it's the garden's friend, not a farm animal.
        add(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.ENTITY.get(), LootTable.lootTable());
        // Nor do badgers and moles. A wild boar drops its meat (cooked, if it died on fire) and some of its bristles; a boar's
        // tusks come apart from this (see WildBoarEntity).
        add(io.github.reiko45.reikosfarming.badger.Badgers.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.mole.Moles.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.boar.WildBoars.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.boar.WildBoars.RAW_WILD_BOAR.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.boar.WildBoars.BOAR_BRISTLES.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // Nor do raccoons, skunks and opossums: they're wild visitors to move on, not game (a raccoon drops what it stole).
        add(io.github.reiko45.reikosfarming.critter.NightCritters.RACCOON.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.critter.NightCritters.SKUNK.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.critter.NightCritters.OPOSSUM.get(), LootTable.lootTable());
        // Nor do coyotes and bobcats. A bear drops its meat (cooked, if it died on fire) and leather (Raw Hides: see Tanning).
        add(io.github.reiko45.reikosfarming.predator.Predators.COYOTE.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.predator.Predators.BOBCAT.get(), LootTable.lootTable());
        // The herds of the savanna and the big cats aren't game either: they give nothing.
        SafariData.animals().forEach(animal -> add(animal, LootTable.lootTable()));
        // Nor are the apes and the rainforest's animals, nor the night's and the forest's grazers.
        RainforestData.animals().forEach(animal -> add(animal, LootTable.lootTable()));
        NightForestData.animals().forEach(animal -> add(animal, LootTable.lootTable()));
        // Of the animals of the high mountains and the steppe only the saiga is game; a vicuña or a wild horse gives its hide.
        HighlandSteppeData.EMPTY_HANDED.forEach(type -> add(type.get(), LootTable.lootTable()));
        WorkingWildDogData.ANIMALS.forEach(type -> add(type.get(), LootTable.lootTable()));
        add(io.github.reiko45.reikosfarming.steppe.Steppes.SAIGA.get(), hideAndVenison(1.0F, 1.0F, 2.0F));
        for (var animal : java.util.List.of(io.github.reiko45.reikosfarming.highland.Highlands.VICUNA, io.github.reiko45.reikosfarming.steppe.Steppes.WILD_HORSE)) {
            add(animal.get(), LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.LEATHER)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                            .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        }
        // Of the small wild cats and the animals of the dunes only the oryx is game; a sidewinder may leave its rattle.
        DuneCatData.EMPTY_HANDED.forEach(type -> add(type.get(), LootTable.lootTable()));
        PetData.animals().forEach(type -> add(type, LootTable.lootTable()));
        add(io.github.reiko45.reikosfarming.dune.Dunes.ORYX.get(), hideAndVenison(2.0F, 1.0F, 3.0F));
        add(io.github.reiko45.reikosfarming.dune.Dunes.SIDEWINDER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .when(LootItemRandomChanceCondition.randomChance(0.5F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.desert.DesertAnimals.SNAKE_RATTLE.get()))));
        // Nor are those of the Asian forests and the South American wilds, but for the peccary: it's as good to eat as a wild boar.
        ForestWildsData.EMPTY_HANDED.forEach(type -> add(type.get(), LootTable.lootTable()));
        // Nor are the animals of the tropical islands: a tortoise and a crab leave nothing, and a sea bird a feather or two.
        IslandData.EMPTY_HANDED.forEach(type -> add(type.get(), LootTable.lootTable()));
        IslandData.FEATHERED.forEach(type -> add(type.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER).apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))))));
        add(io.github.reiko45.reikosfarming.southwilds.SouthWilds.PECCARY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.boar.WildBoars.RAW_WILD_BOAR.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // Nor do hippos, crocodiles, hyenas and cheetahs. The herds of the plains are game: wildebeest and gazelles are eaten as
        // venison, and a warthog's as good as a wild boar, with tusks to match now and then.
        for (var animal : java.util.List.of(io.github.reiko45.reikosfarming.plains.Plains.HIPPO, io.github.reiko45.reikosfarming.plains.Plains.CROCODILE,
                io.github.reiko45.reikosfarming.plains.Plains.HYENA, io.github.reiko45.reikosfarming.plains.Plains.CHEETAH)) {
            add(animal.get(), LootTable.lootTable());
        }
        add(io.github.reiko45.reikosfarming.plains.Plains.WILDEBEEST.get(), hideAndVenison(2.0F, 1.0F, 3.0F));
        add(io.github.reiko45.reikosfarming.plains.Plains.GAZELLE.get(), hideAndVenison(1.0F, 1.0F, 1.0F));
        add(io.github.reiko45.reikosfarming.plains.Plains.WARTHOG.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.boar.WildBoars.RAW_WILD_BOAR.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(registries, 0.35F, 0.1F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.boar.WildBoars.BOAR_TUSK.get()))));
        for (var bear : java.util.List.of(io.github.reiko45.reikosfarming.bear.Bears.BLACK_BEAR,
                io.github.reiko45.reikosfarming.bear.Bears.GRIZZLY_BEAR)) {
            add(bear.get(), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                            .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.bear.Bears.RAW_BEAR.get())
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F)))
                                    .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                    .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                            .add(LootItem.lootTableItem(Items.LEATHER)
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                    .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        }
        // A kangaroo is game: lean meat (cooked, if it died on fire) and leather. Koalas, wombats and platypuses leave nothing.
        add(io.github.reiko45.reikosfarming.kangaroo.Kangaroos.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.kangaroo.Kangaroos.RAW.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.koala.Koalas.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.wombat.Wombats.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.platypus.Platypuses.ENTITY.get(), LootTable.lootTable());
        // A python leaves its skin, a Komodo dragon a thick one, and a cassowary its plumes; the other big reptiles and the other animals
        // from down under leave nothing.
        add(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.PYTHON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.reptile.Reptiles.SNAKESKIN_ITEM.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.KOMODO_DRAGON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.downunder.DownUnder.CASSOWARY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.downunder.DownUnder.CASSOWARY_PLUME.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.IGUANA.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.CHAMELEON.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.downunder.DownUnder.TASMANIAN_DEVIL.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.downunder.DownUnder.ECHIDNA.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.downunder.DownUnder.KIWI.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.downunder.DownUnder.DINGO.get(), LootTable.lootTable());
        // Nor do the wild neighbours: squirrels, beavers and otters are there to watch, not to hunt.
        add(io.github.reiko45.reikosfarming.squirrel.Squirrels.ENTITY.get(), LootTable.lootTable());
        // Chipmunks (but for what's in their cheeks), prairie dogs, lizards and garden snakes neither; a porcupine leaves some quills.
        add(io.github.reiko45.reikosfarming.chipmunk.Chipmunks.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.reptile.Reptiles.LIZARD.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.reptile.Reptiles.GARDEN_SNAKE.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.porcupine.Porcupines.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.porcupine.Porcupines.QUILL.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.beaver.Beavers.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.otter.Otters.ENTITY.get(), LootTable.lootTable());
        // A bighorn or a mountain goat gives leather and a little mutton, like a sheep; a rattlesnake, now and then, its rattle. The
        // other animals of the mountains and the desert drop nothing: a snow leopard's no game.
        for (var type : java.util.List.of(io.github.reiko45.reikosfarming.crag.CragAnimals.BIGHORN, io.github.reiko45.reikosfarming.crag.CragAnimals.MOUNTAIN_GOAT)) {
            add(type.get(), hideAndMutton());
        }
        for (var type : java.util.List.of(io.github.reiko45.reikosfarming.crag.CragAnimals.MARMOT, io.github.reiko45.reikosfarming.crag.CragAnimals.SNOW_LEOPARD,
                io.github.reiko45.reikosfarming.desert.DesertAnimals.MEERKAT, io.github.reiko45.reikosfarming.desert.DesertAnimals.ROADRUNNER,
                io.github.reiko45.reikosfarming.desert.DesertAnimals.TORTOISE)) {
            add(type.get(), LootTable.lootTable());
        }
        add(io.github.reiko45.reikosfarming.desert.DesertAnimals.RATTLESNAKE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .when(LootItemRandomChanceCondition.randomChance(0.5F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.desert.DesertAnimals.SNAKE_RATTLE.get()))));
        // Nor do herons, kingfishers, seals and penguins (they drop the fish they're carrying).
        add(io.github.reiko45.reikosfarming.heron.Herons.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.kingfisher.Kingfishers.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.seal.Seals.ENTITY.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.penguin.Penguins.ENTITY.get(), LootTable.lootTable());
        // Nor do cranes, storks, shoebills, cormorants and loons, nor salamanders and olms; blind cave fish are fish.
        WetlandCaveData.EMPTY_HANDED.forEach(type -> add(type.get(), LootTable.lootTable()));
        // Nor do the showy birds and the cleanup crew.
        ShowyCleanupData.EMPTY_HANDED.forEach(type -> add(type.get(), LootTable.lootTable()));
        WoodPetData.EMPTY_HANDED.forEach(type -> add(type.get(), LootTable.lootTable()));
        add(io.github.reiko45.reikosfarming.woodland.Woodlands.ROE_DEER.get(), hideAndVenison(0.5F, 1.0F, 2.0F));
        add(io.github.reiko45.reikosfarming.cave.CaveAnimals.BLIND_CAVE_FISH.get(), fish(io.github.reiko45.reikosfarming.cave.CaveAnimals.RAW_CAVE_FISH.get()));
        // Whales, rays and seahorses leave nothing worth killing them for. A shark leaves a tooth or two, or none.
        for (var type : SeaLifeData.EMPTY_HANDED) {
            add(type.get(), LootTable.lootTable());
        }
        // Nor do most of the arctic, reef and tide pool animals. A hare is worth what a rabbit is, but for the foot; an octopus leaves ink,
        // and a jellyfish, sometimes, a bit of slime.
        for (var type : ArcticReefData.EMPTY_HANDED) {
            add(type.get(), LootTable.lootTable());
        }
        // A tarantula leaves a string or two, and a stick insect a stick. There's nothing to be had of a scorpion.
        add(io.github.reiko45.reikosfarming.crawly.Crawlies.TARANTULA.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.STRING).apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F))))));
        add(io.github.reiko45.reikosfarming.crawly.Crawlies.SCORPION.get(), LootTable.lootTable());
        add(io.github.reiko45.reikosfarming.crawly.Crawlies.STICK_INSECT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.STICK).apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.arctic.ArcticLife.ARCTIC_HARE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.RABBIT_HIDE)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.RABBIT).apply(SmeltItemFunction.smelted().when(shouldSmeltLoot())))));
        add(io.github.reiko45.reikosfarming.arctic.ArcticLife.SNOWY_OWL.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER).apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F))))));
        add(io.github.reiko45.reikosfarming.reef.ReefLife.OCTOPUS.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.INK_SAC)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.reef.ReefLife.JELLYFISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .when(LootItemRandomChanceCondition.randomChance(0.3F))
                        .add(LootItem.lootTableItem(Items.SLIME_BALL))));
        // Manatees, river dolphins, electric eels and morays leave nothing either. Piranhas and sturgeon are fish, and now and then a piranha's
        // jaw is worth keeping; an anglerfish leaves its light, a giant squid a boatload of meat (its beak is seen to by GiantSquidEntity).
        for (var type : RiverDeepData.EMPTY_HANDED) {
            add(type.get(), LootTable.lootTable());
        }
        add(io.github.reiko45.reikosfarming.river.RiverLife.PIRANHA.get(), fish(io.github.reiko45.reikosfarming.river.RiverLife.RAW_PIRANHA.get())
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .when(LootItemRandomChanceCondition.randomChance(0.2F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.river.RiverLife.PIRANHA_JAW.get()))));
        add(io.github.reiko45.reikosfarming.river.RiverLife.STURGEON.get(), fish(io.github.reiko45.reikosfarming.river.RiverLife.RAW_STURGEON.get()));
        add(io.github.reiko45.reikosfarming.deepsea.DeepSea.ANGLERFISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.deepsea.DeepSea.GLOWING_LURE.get())))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.BONE).apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F))))));
        add(io.github.reiko45.reikosfarming.deepsea.DeepSea.GIANT_SQUID.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.deepsea.DeepSea.RAW_CALAMARI.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(6.0F, 12.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 2.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.INK_SAC).apply(SetItemCountFunction.setCount(UniformGenerator.between(3.0F, 8.0F))))));
        // Sea otters, sea lions, urchins, sunfish and cleaner shrimp leave nothing. A lionfish's spines are seen to by LionfishEntity.
        for (var type : KelpReefData.EMPTY_HANDED) {
            add(type.get(), LootTable.lootTable());
        }
        add(io.github.reiko45.reikosfarming.kelpcoast.KelpCoast.CUTTLEFISH.get(), KelpReefData.cuttlefish());
        add(io.github.reiko45.reikosfarming.gamefish.GameFish.BASS.get(), fish(io.github.reiko45.reikosfarming.gamefish.GameFish.RAW_BASS.get()));
        add(io.github.reiko45.reikosfarming.gamefish.GameFish.PIKE.get(), fish(io.github.reiko45.reikosfarming.gamefish.GameFish.RAW_PIKE.get()));
        add(io.github.reiko45.reikosfarming.gamefish.GameFish.PERCH.get(), fish(io.github.reiko45.reikosfarming.gamefish.GameFish.RAW_PERCH.get()));
        add(io.github.reiko45.reikosfarming.gamefish.GameFish.WALLEYE.get(), fish(io.github.reiko45.reikosfarming.gamefish.GameFish.RAW_WALLEYE.get()));
        add(io.github.reiko45.reikosfarming.coralreef.CoralReef.LIONFISH.get(), fish(io.github.reiko45.reikosfarming.coralreef.CoralReef.RAW_LIONFISH.get()));
        add(io.github.reiko45.reikosfarming.coralreef.CoralReef.CLOWNFISH.get(), fish(Items.TROPICAL_FISH));
        add(io.github.reiko45.reikosfarming.coralreef.CoralReef.PARROTFISH.get(), fish(Items.TROPICAL_FISH));
        for (var shark : SeaLifeData.SHARKS) {
            add(shark.get(), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                            .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.sealife.SeaLife.SHARK_TOOTH.get())
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F))))));
        }
        // A songbird leaves a feather or none, and a pond turtle nothing: they're the garden's wildlife, not farm stock. (A turtle
        // sheds a scute now and then as it basks.)
        for (var bird : java.util.List.of(io.github.reiko45.reikosfarming.songbird.Songbirds.ROBIN,
                io.github.reiko45.reikosfarming.songbird.Songbirds.CARDINAL, io.github.reiko45.reikosfarming.songbird.Songbirds.BLUE_JAY)) {
            add(bird.get(), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                            .add(LootItem.lootTableItem(Items.FEATHER)
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F))))));
        }
        add(io.github.reiko45.reikosfarming.pondturtle.PondTurtles.ENTITY.get(), LootTable.lootTable());
        // A hawk or an eagle leaves one of its own feathers or none, a woodpecker a plain feather or none, a hummingbird nothing.
        for (var bird : java.util.Map.of(io.github.reiko45.reikosfarming.raptor.Raptors.HAWK, io.github.reiko45.reikosfarming.raptor.Raptors.HAWK_FEATHER,
                io.github.reiko45.reikosfarming.raptor.Raptors.EAGLE, io.github.reiko45.reikosfarming.raptor.Raptors.EAGLE_FEATHER,
                io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.ENTITY, net.minecraft.core.registries.BuiltInRegistries.ITEM.wrapAsHolder(Items.FEATHER))
                .entrySet()) {
            add(bird.getKey().get(), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                            .add(LootItem.lootTableItem(bird.getValue().value())
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F))))));
        }
        add(io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.ENTITY.get(), LootTable.lootTable());
        // Nor are the jungle's animals or the small hunters game: monkeys, sloths, weasels, wolverines and red pandas leave only what
        // they were carrying, toucans and macaws a plain feather or none (a macaw's bright ones are moulted, never taken).
        for (var animal : java.util.List.of(io.github.reiko45.reikosfarming.jungle.Jungles.MONKEY, io.github.reiko45.reikosfarming.jungle.Jungles.SLOTH,
                io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WEASEL, io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WOLVERINE,
                io.github.reiko45.reikosfarming.smallhunter.SmallHunters.RED_PANDA)) {
            add(animal.get(), LootTable.lootTable());
        }
        for (var bird : java.util.List.of(io.github.reiko45.reikosfarming.jungle.Jungles.TOUCAN, io.github.reiko45.reikosfarming.jungle.Jungles.MACAW)) {
            add(bird.get(), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                            .add(LootItem.lootTableItem(Items.FEATHER)
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F))))));
        }
        add(io.github.reiko45.reikosfarming.capybara.Capybaras.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A rhea drops a few Rhea Feathers and one to three raw rhea; an alligator one to three raw alligator and its hide (a Raw
        // Alligator Hide, for the Tanning Vat), and now and then another with Looting. Meat cooked if it died on fire.
        add(io.github.reiko45.reikosfarming.ratite.Rheas.RHEA.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.ratite.Rheas.RHEA_FEATHER.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.ratite.Rheas.RAW_RHEA.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.alligator.Alligators.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.alligator.Alligators.RAW_ALLIGATOR_HIDE.get())
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 0.5F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.alligator.Alligators.RAW_ALLIGATOR.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A pony drops leather, as a horse does (a Raw Hide, when grown: see Tanning). A mule deer drops leather and venison; a
        // pronghorn, slighter, a little less of each. The venison comes cooked if it died on fire; antlers and horns come only as
        // they shed them.
        add(io.github.reiko45.reikosfarming.pony.Ponies.PONY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        add(io.github.reiko45.reikosfarming.ranch.RangeGame.MULE_DEER.get(), hideAndVenison(2.0F, 1.0F, 3.0F));
        add(io.github.reiko45.reikosfarming.ranch.RangeGame.PRONGHORN.get(), hideAndVenison(1.0F, 1.0F, 2.0F));
        // A swan drops a feather or two, and no meat: nobody eats swan.
        add(io.github.reiko45.reikosfarming.swan.Swans.ENTITY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        // A grown carp or trout drops its meat (cooked, if it died on fire) and now and then a bit of bone meal, like cod and
        // salmon. A fry drops nothing (in the entity).
        add(FishFarming.CARP.get(), fish(FishFarming.RAW_CARP.get()));
        add(FishFarming.TROUT.get(), fish(FishFarming.RAW_TROUT.get()));
        // A crayfish drops a Raw Crayfish (cooked, if it died on fire), the catch a Fish Trap gives, and now and then bone meal.
        add(io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.ENTITY.get(), fish(io.github.reiko45.reikosfarming.traps.FishTraps.RAW_CRAYFISH.get()));
        // A grown catfish is a big fish, and gives one or two fillets (more with Looting); a tilapia one, like a carp. A koi gives
        // no meat, nobody eats their koi, only now and then a little bone meal. Fry drop nothing (in the entity).
        add(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.CATFISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.RAW_CATFISH.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.BONE_MEAL))
                        .when(LootItemRandomChanceCondition.randomChance(0.05F))));
        add(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.TILAPIA.get(), fish(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.RAW_TILAPIA.get()));
        add(io.github.reiko45.reikosfarming.koi.KoiPonds.KOI.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.BONE_MEAL))
                        .when(LootItemRandomChanceCondition.randomChance(0.05F))));
    }

    /** Up to {@code maxLeather} leather and venison in the given range, the venison cooked if it died on fire, more with Looting. */
    private LootTable.Builder hideAndVenison(float maxLeather, float minVenison, float maxVenison) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, maxLeather)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.deer.Deer.RAW_VENISON.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(minVenison, maxVenison)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))));
    }

    /** Up to two leather, and one or two mutton (cooked, if it died on fire), and more of each with Looting. */
    private LootTable.Builder hideAndMutton() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.MUTTON)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))));
    }

    /** Leather and beef in the given ranges, the beef cooked if it died on fire, and more of each with Looting. */
    private LootTable.Builder hideAndBeef(float minLeather, float maxLeather, float minBeef, float maxBeef) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.LEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(minLeather, maxLeather)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.BEEF)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(minBeef, maxBeef)))
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))));
    }

    /** A fish's loot: its meat, smelted if it died on fire, and a 5% chance of bone meal. */
    private LootTable.Builder fish(Item meat) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(meat).apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.BONE_MEAL))
                        .when(LootItemRandomChanceCondition.randomChance(0.05F)));
    }

    @Override
    protected Stream<EntityType<?>> getKnownEntityTypes() {
        return Stream.concat(Stream.of(SeaLifeData.types(), ArcticReefData.types(), RiverDeepData.types(), KelpReefData.types(), GameFishData.types(), CreepyCrawlyData.types(), PlainsData.animals(), HighlandSteppeData.animals(), ForestWildsData.animals(), IslandData.animals(), DuneCatData.animals(), PetData.animals(), WorkingWildDogData.animals(), RainforestData.animals().stream(), NightForestData.animals().stream(), WetlandCaveData.types(), ShowyCleanupData.types(), WoodPetData.types()).flatMap(types -> types), Stream.of(FarmGolems.ENTITY.get(), FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(),
                Ducks.ENTITY.get(), Turkeys.ENTITY.get(), Mice.ENTITY.get(),
                io.github.reiko45.reikosfarming.goose.Geese.ENTITY.get(), io.github.reiko45.reikosfarming.quail.Quails.ENTITY.get(),
                FishFarming.CARP.get(), FishFarming.TROUT.get(), io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.ENTITY.get(),
                io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH.get(), io.github.reiko45.reikosfarming.ratite.Ratites.EMU.get(),
                io.github.reiko45.reikosfarming.deer.Deer.ENTITY.get(), io.github.reiko45.reikosfarming.yak.Yaks.ENTITY.get(),
                io.github.reiko45.reikosfarming.bison.Bison.ENTITY.get(), io.github.reiko45.reikosfarming.owl.BarnOwls.ENTITY.get(),
                io.github.reiko45.reikosfarming.guinea.GuineaFowl.ENTITY.get(), io.github.reiko45.reikosfarming.reindeer.Reindeer.ENTITY.get(),
                io.github.reiko45.reikosfarming.peafowl.Peafowl.ENTITY.get(), io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_COW.get(),
                io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_GOAT.get(), io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_PIG.get(),
                io.github.reiko45.reikosfarming.alpaca.Alpacas.ENTITY.get(), io.github.reiko45.reikosfarming.ox.Oxen.ENTITY.get(),
                io.github.reiko45.reikosfarming.muskox.MuskOxen.ENTITY.get(), io.github.reiko45.reikosfarming.elk.ElkMoose.ELK.get(),
                io.github.reiko45.reikosfarming.elk.ElkMoose.MOOSE.get(), io.github.reiko45.reikosfarming.ferret.Ferrets.ENTITY.get(),
                io.github.reiko45.reikosfarming.pigeon.Pigeons.ENTITY.get(),
                io.github.reiko45.reikosfarming.gamebird.GameBirds.PHEASANT.get(), io.github.reiko45.reikosfarming.gamebird.GameBirds.PARTRIDGE.get(),
                io.github.reiko45.reikosfarming.guineapig.GuineaPigs.ENTITY.get(), io.github.reiko45.reikosfarming.capybara.Capybaras.ENTITY.get(),
                io.github.reiko45.reikosfarming.pony.Ponies.PONY.get(), io.github.reiko45.reikosfarming.ranch.RangeGame.MULE_DEER.get(),
                io.github.reiko45.reikosfarming.ranch.RangeGame.PRONGHORN.get(),
                io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.ENTITY.get(), io.github.reiko45.reikosfarming.swan.Swans.ENTITY.get(),
                io.github.reiko45.reikosfarming.ratite.Rheas.RHEA.get(), io.github.reiko45.reikosfarming.alligator.Alligators.ENTITY.get(),
                io.github.reiko45.reikosfarming.bat.BatHouses.ENTITY.get(), io.github.reiko45.reikosfarming.swallow.BarnSwallows.ENTITY.get(),
                io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.ENTITY.get(),
                io.github.reiko45.reikosfarming.badger.Badgers.ENTITY.get(), io.github.reiko45.reikosfarming.mole.Moles.ENTITY.get(),
                io.github.reiko45.reikosfarming.boar.WildBoars.ENTITY.get(),
                io.github.reiko45.reikosfarming.critter.NightCritters.RACCOON.get(), io.github.reiko45.reikosfarming.critter.NightCritters.SKUNK.get(),
                io.github.reiko45.reikosfarming.critter.NightCritters.OPOSSUM.get(),
                io.github.reiko45.reikosfarming.bear.Bears.BLACK_BEAR.get(), io.github.reiko45.reikosfarming.bear.Bears.GRIZZLY_BEAR.get(),
                io.github.reiko45.reikosfarming.predator.Predators.COYOTE.get(), io.github.reiko45.reikosfarming.predator.Predators.BOBCAT.get(),
                io.github.reiko45.reikosfarming.savanna.Savanna.ELEPHANT.get(), io.github.reiko45.reikosfarming.savanna.Savanna.GIRAFFE.get(),
                io.github.reiko45.reikosfarming.savanna.Savanna.ZEBRA.get(), io.github.reiko45.reikosfarming.savanna.Savanna.RHINO.get(),
                io.github.reiko45.reikosfarming.bigcat.BigCats.LION.get(), io.github.reiko45.reikosfarming.bigcat.BigCats.TIGER.get(),
                io.github.reiko45.reikosfarming.bigcat.BigCats.LEOPARD.get(), io.github.reiko45.reikosfarming.bigcat.BigCats.COUGAR.get(),
                io.github.reiko45.reikosfarming.squirrel.Squirrels.ENTITY.get(), io.github.reiko45.reikosfarming.beaver.Beavers.ENTITY.get(),
                io.github.reiko45.reikosfarming.otter.Otters.ENTITY.get(),
                io.github.reiko45.reikosfarming.porcupine.Porcupines.ENTITY.get(), io.github.reiko45.reikosfarming.chipmunk.Chipmunks.ENTITY.get(),
                io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.ENTITY.get(), io.github.reiko45.reikosfarming.reptile.Reptiles.LIZARD.get(),
                io.github.reiko45.reikosfarming.reptile.Reptiles.GARDEN_SNAKE.get(),
                io.github.reiko45.reikosfarming.heron.Herons.ENTITY.get(), io.github.reiko45.reikosfarming.kingfisher.Kingfishers.ENTITY.get(),
                io.github.reiko45.reikosfarming.seal.Seals.ENTITY.get(), io.github.reiko45.reikosfarming.penguin.Penguins.ENTITY.get(),
                io.github.reiko45.reikosfarming.crag.CragAnimals.BIGHORN.get(), io.github.reiko45.reikosfarming.crag.CragAnimals.MOUNTAIN_GOAT.get(),
                io.github.reiko45.reikosfarming.crag.CragAnimals.MARMOT.get(), io.github.reiko45.reikosfarming.crag.CragAnimals.SNOW_LEOPARD.get(),
                io.github.reiko45.reikosfarming.desert.DesertAnimals.MEERKAT.get(), io.github.reiko45.reikosfarming.desert.DesertAnimals.ROADRUNNER.get(),
                io.github.reiko45.reikosfarming.desert.DesertAnimals.TORTOISE.get(), io.github.reiko45.reikosfarming.desert.DesertAnimals.RATTLESNAKE.get(),
                io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.CATFISH.get(), io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.TILAPIA.get(),
                io.github.reiko45.reikosfarming.koi.KoiPonds.KOI.get(),
                io.github.reiko45.reikosfarming.songbird.Songbirds.ROBIN.get(), io.github.reiko45.reikosfarming.songbird.Songbirds.CARDINAL.get(),
                io.github.reiko45.reikosfarming.songbird.Songbirds.BLUE_JAY.get(),
                io.github.reiko45.reikosfarming.pondturtle.PondTurtles.ENTITY.get(),
                io.github.reiko45.reikosfarming.raptor.Raptors.HAWK.get(), io.github.reiko45.reikosfarming.raptor.Raptors.EAGLE.get(),
                io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.ENTITY.get(), io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.ENTITY.get(),
                io.github.reiko45.reikosfarming.jungle.Jungles.MONKEY.get(), io.github.reiko45.reikosfarming.jungle.Jungles.TOUCAN.get(),
                io.github.reiko45.reikosfarming.jungle.Jungles.MACAW.get(), io.github.reiko45.reikosfarming.jungle.Jungles.SLOTH.get(),
                io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WEASEL.get(),
                io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WOLVERINE.get(),
                io.github.reiko45.reikosfarming.smallhunter.SmallHunters.RED_PANDA.get(),
                io.github.reiko45.reikosfarming.kangaroo.Kangaroos.ENTITY.get(), io.github.reiko45.reikosfarming.koala.Koalas.ENTITY.get(),
                io.github.reiko45.reikosfarming.wombat.Wombats.ENTITY.get(), io.github.reiko45.reikosfarming.platypus.Platypuses.ENTITY.get(),
                io.github.reiko45.reikosfarming.bigreptile.BigReptiles.PYTHON.get(), io.github.reiko45.reikosfarming.bigreptile.BigReptiles.IGUANA.get(),
                io.github.reiko45.reikosfarming.bigreptile.BigReptiles.CHAMELEON.get(), io.github.reiko45.reikosfarming.bigreptile.BigReptiles.KOMODO_DRAGON.get(),
                io.github.reiko45.reikosfarming.downunder.DownUnder.TASMANIAN_DEVIL.get(), io.github.reiko45.reikosfarming.downunder.DownUnder.ECHIDNA.get(),
                io.github.reiko45.reikosfarming.downunder.DownUnder.CASSOWARY.get(), io.github.reiko45.reikosfarming.downunder.DownUnder.KIWI.get(),
                io.github.reiko45.reikosfarming.downunder.DownUnder.DINGO.get()));
    }

    /** Up to {@code feathers} feathers, and one {@code meat} (cooked, if it died on fire). */
    private LootTable.Builder birdLoot(float feathers, net.minecraft.world.item.Item meat) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.FEATHER)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, feathers)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(meat)
                                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))));
    }

    /** Golems are "misc" mobs, which vanilla expects to have no loot table unless it knows them. */
    @Override
    protected boolean canHaveLootTable(EntityType<?> type) {
        return type == FarmGolems.ENTITY.get() || super.canHaveLootTable(type);
    }
}
