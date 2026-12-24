# Reiko's Farming

A farming mod for **Minecraft 1.21.1** on **NeoForge**, built to work alongside
[Pam's HarvestCraft 2](https://modrinth.com/user/matrexsvigil). HarvestCraft 2 is optional:
the mod runs on its own, and turns on its HarvestCraft features when HarvestCraft is installed.

It needs **[Reiko's Car Mod](https://github.com/Reiko45/Reiko-s-Car-Mod)** 1.39.4 or later, for the
plow, seeder and harvester that hitch to its Farm Tractor. The car mod in turn needs Reiko's Economy Mod and
BuildCraft Reborn, so a game with Reiko's Farming needs all three.

| | |
|---|---|
| Mod ID | `reikosfarming` |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 (works with 21.1.0 and later) |
| Java | 21 |
| Requires | Reiko's Car Mod 1.39.4+ (and the mods it needs) |

## Getting started

You need a Java 21 JDK. Everything else is downloaded by Gradle the first time you build.

```sh
./gradlew build              # builds the mod jar into build/libs/
./gradlew runClient          # starts Minecraft with the mod (and HarvestCraft 2) loaded
./gradlew runServer          # starts a dedicated server
./gradlew runGameTestServer  # runs the in-game tests on a headless server, then exits
./gradlew runData            # runs data generators into src/generated/resources
```

The car mod's jar, and the jars of the two mods it needs, are in `libs/`. They're built from
[Reiko45/Reiko-s-Car-Mod](https://github.com/Reiko45/Reiko-s-Car-Mod) (its `libs/` has the other
two). To move to a newer car mod, build it, copy `reikocars-<version>.jar` into `libs/`, and set
`reikocars_version` (and `reikocars_version_range`, the oldest version players may use) in
`gradle.properties`.

Players never run the game tests or the data generators, so `build` leaves their code (`gametest/`
and `datagen/`) out of the jar, and fails if any code left in the jar uses it. The dev runs still
have it. Data generators register themselves with `@EventBusSubscriber`, so the mod class doesn't
name them.

On Windows use `gradlew.bat` instead of `./gradlew`. In IntelliJ IDEA, open the folder as a
Gradle project and the run configurations above appear automatically.

## Project layout

```
src/main/java/io/github/reiko45/reikosfarming/
  ReikosFarming.java          mod entry point
  ReikosFarmingClient.java    client-only setup (config screen, crate label renderer)
  Config.java                 common config (config/reikosfarming-common.toml)
  registry/ModRegistries.java where new blocks, items and creative tabs are registered
  tags/ModTags.java           the shared c: item tags the mod reads
  compat/HarvestCraftCompat.java  checks which HarvestCraft 2 modules are installed
  compat/HarvestCraftTagFixes.java  registers the HarvestCraft Tag Fixes data pack
  compat/EconomyCompat.java   shows prices as cash when Reiko's Economy is installed
  feature/RightClickHarvest.java  right-click harvesting
  item/SickleItem.java        the sickles (all four tiers)
  scythe/                     the scythes (all four tiers): the two-handed sweep, and what it mows
  item/WateringCanItem.java   the watering can
  block/SprinklerBlock.java   the sprinkler
  block/RainCollectorBlock.java, RainCollectorBlockEntity.java  the rain collector (a water tank)
  irrigation/IrrigationPipeBlock.java  irrigation pipes (how they join up)
  irrigation/IrrigationNetwork.java    finds the tanks a run of pipes reaches and drinks from them
  irrigation/WaterTower*.java          the Water Tower: tanks that join into one tower, its stands, and water pressure
  irrigation/PipedWaterSource.java     what pipes draw water from (Rain Collectors, Hand Pumps) to fill towers and troughs
  compost/                    Compost Tea: the fluid and its bucket, the Compost Tea Brewer, feeding a field from a sprinkler
  soil/                       the Worm Composter, Earthworms and Vermicompost, rich soil, the soil memory behind crop
                              rotation, and the soil report on farmland
  feature/Watering.java       watering logic shared by the can and the sprinkler
  block/ProduceCrateBlock.java, ProduceCrateBlockEntity.java  the produce crate
  client/ProduceCrateRenderer.java  draws the item and count on a crate's front
  item/SeedBagItem.java       the seed bag
  storage/BulkContents.java   "one item and a count", shared by the crate and the seed bag
  block/SeedMakerBlock.java, SeedMakerBlockEntity.java  the seed maker
  feature/SeedMaking.java     which seed each crop turns into (paired by c: tag name)
  item/AlmanacItem.java       the Farmer's Almanac item
  feature/Almanac.java        the almanac's list of crops, built from the registries
  client/AlmanacBook.java     lays the almanac out as book pages, with the Seed Catalog's pages
  catalog/                    the Seed Catalog: which crops a player has found, its gifts, the Cornucopia
  checklist/                  the Animal Checklist: every kind of animal, where it lives, which a player has found
                              (client/AnimalChecklistPages.java lays out its pages)
  ledger/                     the Farm Ledger: what each player harvested, gathered and bred, day by day
                              (client/LedgerBook.java lays out its pages)
  block/CompostBinBlock.java  the compost bin
  item/FertilizerItem.java    fertilizer (3x3 bone meal for crops)
  block/ScarecrowBlock.java, feature/Scarecrows.java  the scarecrow and what it guards
  scarecrow/                  the scarecrow's outfits: hats, coats and what each does
  block/GreenhouseGlassBlock.java, feature/Greenhouse.java  greenhouse glass and its growth boost
  greenhouse/                 indoor farming: the Hydroponic Tray and its water, the Greenhouse Controller and
                              its check of the greenhouse (GreenhouseScan.java)
  coldframe/                  the Cold Frame, and frost on crops in snowy biomes (Frost.java)
  growlight/                  Grow Lights: strings of touching lights sharing a mill's power (GrowLightNetwork.java),
                              crops growing faster under them, and crops held back where no daylight reaches
  greywater/                  greywater: the fluid, the Kitchen Sink and Wash Tub that drain it into pipes, the
                              Mulch Basin that waters non-food plants with it, the Compost Toilet and Humus
  well/                       wells: Well Pipe, the Hand Pump, the Windpump and its tower, the water table
                              (Wells.java) and the Water Trough animals drink from (client/WindpumpRenderer.java
                              turns the wheel)
  heirloom/                   heirloom seeds: the traits component, the crops that remember their line (a chunk
                              attachment), the loot modifier that saves their seed, and the seed saving recipe
  insect/                     butterflies and fireflies: the mobs, where they spawn (InsectSpawning.java), the Bug Net,
                              caught insects and the Firefly Jar (client/ButterflyModel.java, FireflyRenderer.java)
  wildbee/                    bumblebees and mason bees: the mobs (WildBee.java), the Bumblebee Box and its colony, the
                              Mason Bee House and its tubes, pollination under glass and buzz pollination
                              (WildBeePollination.java), and where wild ones come (WildBeeSpawning.java)
                              (client/WildBeeModel.java draws both bees)
  block/AutoHarvesterBlock.java, AutoHarvesterBlockEntity.java  the auto-harvester
  golem/                      the Farm Golem: the mob, its work (FarmGolemWorkGoal.java) and its item
                              (client/FarmGolemModel.java, FarmGolemRenderer.java draw it and its basket)
  dog/                        the Farm Dog: the mob, its work (FarmDogWorkGoal.java), the pens it finds (Pens.java) and
                              how herded and chased animals move (Herding.java)
                              (client/FarmDogModel.java, FarmDogRenderer.java draw it and its collar)
                              Also the working dogs (WorkingDogs.java): the Great Pyrenees that lives with its herd
                              (GreatPyreneesEntity.java, SeeOffGoal.java), Jack Russells (JackRussellEntity.java) and
                              Bloodhounds (BloodhoundEntity.java) with their scents (Scent.java, ScentOf.java,
                              ScentRagItem.java), and the Dog Whistle (DogWhistleItem.java; client/DogsClient.java)
  petdog/                     the pet breeds of dog (PetDogs.java, PetDogEntity.java and one class each), the Dog Sled
                              (DogSledEntity.java) and the Ball (BallEntity.java, FetchBallGoal.java)
  petcat/                     the pet breeds of cat (PetCats.java, PetCatEntity.java and one class each), the Cat Sweater, and
                              where pet breeds come from (PetBreeding.java)
                              (client/PetsClient.java has the renderers of both)
  sled/                       what the Dog Sled and the Reindeer Sled share (TeamSledEntity.java, TeamSledItem.java)
  quality/                    crop quality: the quality component, the loot modifier, food values
  item/AnimalFeedItem.java, feature/AnimalFeeding.java  animal feed and what it does
  livestock/                  the livestock barn: the Feeding Trough and the stackable Silo
  drying/                     the Drying Rack, its drying recipe type and the dried goods
                              (client/DryingRackRenderer.java draws what lies on a rack)
  corn/                       corn, the Corn Crib that dries it, and the kernels, cornmeal, cornbread, popcorn and
                              caramel corn made from it
  vineyard/                   the Grape Trellis and its vines, the grapes, wild grapes from vines, the Wine Press and
                              its pressing recipe type, the juices
  dairy/                      the Butter Churn, its churning recipe type, the Cheese Press and the cheese wheels;
                              CulturedDairy.java has buttermilk, yogurt, kefir and sour cream
  sourdough/                  the Sourdough Starter jar (StarterState.java is its feed, rise, hungry and dead
                              lifecycle), Levain and the sourdough loaves, bagels and pretzels
  proofing/                   the Proofing Basket and the proof on risen dough; BreadQuality.java judges a
                              batch's bronze, silver or gold from proofing, ingredients and oven heat
  pastry/                     Puff Pastry, croissants, danishes, cinnamon rolls, banana bread and the Honey Cake
  cake/                       sponges, Frosting, Sprinkles, layer, birthday and wedding cakes, slices and the Cake
                              Stand; CakeDecor.java is a cake's flavour, frosting, piping and sprinkles
                              (client/CakeClient.java tints them, client/CakeStandRenderer.java draws the stand's cake)
  cookie/                     cookie doughs, the Cookie Cutter and its shapes, shortbread, gingerbread, oat cookies
                              and the Gingerbread House
  toast/                      the Toaster Rack, its toasting recipe type, toast and its toppings
                              (client/ToasterRackRenderer.java leans the bread on the rack's wires)
  sandwich/                   the Sandwich Board and the Sandwich item; SandwichContents.java is what a sandwich
                              holds, what it's called and how filling it is (client/KitchenClient.java tints it)
  spread/                     chickpeas and garlic, wild ones from grass, hummus, garlic butter, olive tapenade
                              and what goes on bread with them
  bakebook/                   BakingBook.java, the Almanac's baking chapter read from the recipes and sorted by
                              the reikosfarming:baking_book/<section> tags (brewbook/IngredientNames.java names
                              the ingredients for it and the brewing chapter)
  mill/                       the Windmill, the Water Wheel, Mill Shafts and the Grain Mill, its milling recipe
                              type and Flour; MillPower.java finds what turns a mill or press
                              (client/WindmillRenderer.java and WaterWheelRenderer.java turn the sails and wheel)
  ferment/                    the Fermentation Crock, its fermenting recipe type, the pickles, vinegar and wine
  maple/                      the Tree Tap and the Sap Boiler, maple syrup, maple sugar and taffy
  oil/                        the Oil Press, its oil_pressing recipe type, the oils and Oil Cake
  textiles/                   flax and cotton, the Weaving Loom and its weaving recipe type, linen and cotton cloth,
                              Rope and the Harvest Sack (HarvestSacks.java picks produce up into an open sack)
  denim/                      the Cotton Gin, Cotton Lint and Cotton Thread, Denim, Jeans and the Work Jacket, and work
                              clothes sparing farm tools (mixin/ItemStackMixin.java); mill/CrankMachineBlockEntity.java
                              is the crank-or-mill-power base it shares with the Seed Cleaner
  seedgrade/                  the Seed Cleaner, Select seed (a data component), the crops sown from it (a chunk
                              attachment) and Seed Screenings
  paper/                      hemp, the Paper Press and its paper_pressing recipe type, Seed Packets and Labels
                              (client/LabelRenderer.java draws a label's item and writing)
  bamboo/                     bamboo shoots and how a grove sends them up (mixin/BambooStalkBlockMixin.java), Bamboo
                              Poles, the Bamboo Trellis, the pole fence and gate, and Garden Stakes
  dyeing/                     indigo, madder and weld, the Dye Vat, the reikosfarming:dye_color component and the
                              reikosfarming:vat_dyes data map (client/DyeVatRenderer.java draws what soaks)
  cellar/                     root cellars: the Cellar Thermometer that checks the room (CellarScan.java) and the
                              Cellar Shelf (client/CellarShelfRenderer.java draws what's on it)
  bees/                       the Apiary, bee pollination, Beeswax and Beeswax Candles
  meadow/                     wildflowers, seed mixes and their sprouts, counting the flowers round a hive
                              (MeadowSurvey.java) and flavoured honey (mixin/BeehiveBlockMixin.java for beehives)
  fruit/                      greenhouse fruit: the Strawberry Plant, the Citrus Pot and its trees, the Potted Banana
                              Plant, and how they grow indoors and out (GreenhouseFruits.java); melons and cantaloupes
                              are vines in vineyard/
  planter/                    Window Boxes (how they hang, stand and join) and Planters, and the kitchen herbs
  preserve/                   the Salt Pan, herb oils, flavoured vinegars and salts, pickled peppers and garlic, and
                              seasoning food (SeasoningRecipe.java, the reikosfarming:seasoned component)
  teahouse/                   the Tea Kettle, the Teapot and its steeping recipe type, Teacups, the blends and teas,
                              and villagers who come by for tea (TeaGuests.java)
  pond/                       the Fish Feeder, breeding pond fish and fishing in a fed pond
  fishfarm/                   carp and trout, their fry and fry buckets, and Fish Food
  warmfish/                   catfish that scavenge bait and tilapia that graze algae (CatfishEntity.java,
                              TilapiaEntity.java), and warm water from the biome or pond heaters (WarmWater.java)
  koi/                        koi and their ten varieties (KoiVariety.java), how varieties cross, sport and throw back
                              (KoiBreeding.java), and Buckets of Koi named and priced by variety (client/KoiRenderer.java)
  crayfish/                   crayfish that walk pond beds (CrayfishEntity.java), the Crayfish Hide they shelter in and
                              breed by, and Fish Traps catching a pond's own crayfish (client/CrayfishModel.java)
  frog/                       frog legs, frogs eating crop pests (FrogHunting.java) and the Pond Lamp that feeds frogs
                              and tadpoles at night (mixin/TadpoleAccessor.java)
  butchery/                   the Butchery Block, the Cleaver, the butchering recipe type and the cuts of meat
  smokehouse/                 the Smokehouse, its smokehouse recipe type and the smoked meat and fish
                              (client/SmokehouseRenderer.java draws what hangs inside)
  woodlot/                    coppice stools, Firewood and woodpiles, the Charcoal Kiln and its charring recipe type,
                              the Charcoal Brazier, hotter fires on charcoal (HotFires.java) and Wood Ash
  basketry/                   willow stools, cuttings and withies, the Wicker Basket, Wicker Hamper, Wicker Chair
                              (SeatEntity.java seats you), the Egg Basket, eggs going off (EggFreshness.java) and
                              Rotten Eggs (client/WickerBasketRenderer.java heaps what's in a basket)
  coop/                       the chicken coop: the Nesting Box hens lay in (mixin/ChickenMixin.java) and the
                              Incubator, with its reikosfarming:hatches_into data map
  breed/                      animal breeds of cows, chickens, sheep, pigs, goats, horses, ducks, water buffalo, yaks,
                              alpacas, camels, turkeys, geese, guinea fowl, quail, peafowl and ostriches (AnimalBreed.java),
                              Blue and Brown Eggs, Angora mohair (Mohair.java, mixin/GoatMixin.java), and what each
                              breed is good at (client/BreedTextures.java and mixin/client pick their skins;
                              client/CamelBreedLayer.java draws camel coats and a Bactrian's two humps)
  genetics/                   animal genes (Yield, Hardiness, Growth, Temper stars), how young inherit them, and their
                              lineage (parents, generation, birthday)
  herd/                       Ear Tags, Name Collars and the Herd Book: the per-player herd book saved data, the book's
                              payload (client/HerdBookPages.java lays out its pages, client/HerdMarksLayer.java draws
                              tags and collars on any farm animal's head)
  pigfarm/                    the Pigsty, the Swill Trough, pigs wallowing in mud (PigWallowGoal.java) and litters
                              of piglets and twin kids (Litters.java); client/PigFarmClient.java draws the mud
  quail/                      quail, Live Quail, Quail Eggs and the Quail Cage (client/QuailCageRenderer.java draws the
                              birds, eggs and seeds inside)
  swan/                       swans that pair for life, guard young pond birds and carry cygnets (SwanEntity.java,
                              SwanGuardGoal.java), call ducks' alarm and decoy calls (CallDucks.java), and Pond Algae
                              (PondAlgae.java) grazed off the water (AlgaeGrazeGoal.java; client/SwanModel.java)
  pigeon/                     pigeons that fly and home (PigeonEntity.java), the Dovecote they roost in, Pigeon Eggs,
                              squabs and Pigeon Guano (client/PigeonModel.java, PigeonRenderer.java)
  gamebird/                   pheasants and partridges that flush (GameBirdEntity.java) and the Release Pen that rears
                              them (client/GameBirdModel.java; client/ReleasePenRenderer.java draws poults, eggs, seeds)
  guineapig/                  guinea pigs that wheek, popcorn and nibble grass (GuineaPigEntity.java), the Guinea Pig
                              Hutch and its bedding and manure (client/GuineaPigModel.java, GuineaPigRenderer.java)
  capybara/                   capybaras that soak, rest and flop (CapybaraEntity.java), calm the animals round them,
                              and carry small ones on their backs (RideCapybaraGoal.java, LoungeByCapybaraGoal.java)
  alligator/                  alligators that bask, swim, mate and guard their nests (AlligatorEntity.java), the Nest
                              Mound whose warmth decides the hatchlings' sex (NestMoundBlockEntity.java), and alligator
                              leather and its boots (client/AlligatorModel.java, AlligatorRenderer.java)
  bat/                        brown bats that roost in a Bat House by day and eat crop pests by night (BrownBatEntity.java,
                              BatHouseBlockEntity.java), and Bat Guano (client/BrownBatRenderer.java)
  swallow/                    barn swallows that nest under a roof, catch the flies off livestock and raise broods
                              (BarnSwallowEntity.java, SwallowNestBlockEntity.java), and the flies (Flies.java;
                              client/BarnSwallowModel.java, BarnSwallowRenderer.java)
  hedgehog/                   hedgehogs that sleep by day, roll up when threatened and eat the pests off crops at night
                              (HedgehogEntity.java, HedgehogForageGoal.java), and the Hedgehog House they live in
                              (HedgehogHouseBlockEntity.java; client/HedgehogModel.java, HedgehogRenderer.java)
  badger/                     badger clans that dig setts, forage crop pests at night and pile up spoil to sift
                              (BadgerEntity.java, BadgerForageGoal.java, BadgerSettBlockEntity.java; client/BadgerModel.java)
  mole/                       moles tunnelling under fields: molehills, grubs eaten, seedlings uprooted (MoleEntity.java),
                              the Mole Trap and Mole Chaser (client/MoleModel.java, MoleChaserRenderer.java)
  boar/                       wild boar sounders that root up the ground, raid ripe crops at night (BoarRaidGoal.java) and
                              charge, tameable piglets, tusks and bristles (WildBoarEntity.java; client/WildBoarModel.java)
  songbird/                   robins, cardinals and blue jays that come to a Bird Feeder, eat the bugs off crops by day,
                              sing to the farm animals and raise the alarm (SongbirdEntity.java, BirdFeederBlockEntity.java;
                              client/SongbirdModel.java, SongbirdRenderer.java)
  wildbird/                   what the wild birds below share: flying, perching, calling and going hungry (WildBird.java), and
                              the feeders they live at (FeederBird.java, FeederBlockEntity.java; client/WildBirdClient.java)
  raptor/                     red-tailed hawks, bald and golden eagles that circle over the fields and stoop on mice and moles
                              (RaptorEntity.java), and the Nesting Platform they build on and raise chicks in
                              (NestingPlatformBlockEntity.java; client/RaptorModel.java, RaptorRenderer.java)
  hummingbird/                four kinds of hummingbird that hover at flowers, pollinate trumpet-shaped blossoms and squabble
                              over the Nectar Feeder (HummingbirdEntity.java, NectarFeederBlockEntity.java;
                              client/HummingbirdModel.java, HummingbirdRenderer.java)
  woodpecker/                 downy, red-headed and pileated woodpeckers that cling to trunks, drum, and eat the bugs off crops
                              and fruit trees (WoodpeckerEntity.java), and the Suet Feeder (SuetFeederBlockEntity.java;
                              client/WoodpeckerModel.java, WoodpeckerRenderer.java)
  pondturtle/                 painted turtles, sliders and snappers that bask on logs, stack up, nest on the bank and shed
                              scutes (PondTurtleEntity.java), the Basking Log and their nests (PondTurtleNestBlock.java;
                              client/PondTurtleModel.java, PondTurtleRenderer.java)
  critter/                    raccoons that raid open stores at night and wash their loot (RaccoonEntity.java,
                              OpenStores.java), skunks that stamp and spray (SkunkEntity.java, SkunkedEffect.java, Skunk
                              Wash), opossums that play dead and carry joeys (OpossumEntity.java), and the Live Trap
                              (LiveTrapBlockEntity.java; client/RaccoonModel.java, SkunkModel.java, OpossumModel.java,
                              NightCritterRenderer.java, LiveTrapRenderer.java)
  bear/                       black and grizzly bears that raid hives and berries (BearRaidGoal.java), fish
                              (BearFishGoal.java), warn and charge (BearEntity.java), and sleep the winter in a Bear Den
                              (BearDenBlockEntity.java); Bear Spray and the Bear Bell (client/BearModel.java,
                              BearRenderer.java)
  predator/                   coyotes and bobcats that stalk small livestock at night (PredatorEntity.java,
                              CoyoteEntity.java, BobcatEntity.java), and the llamas, donkeys and mules that stand guard
                              (GuardLivestockGoal.java; client/CoyoteModel.java, BobcatModel.java,
                              PredatorRenderer.java)
  wilddog/                    African wild dogs that vote on a hunt (AfricanWildDogEntity.java), dholes (DholeEntity.java),
                              both big cats underneath; jackals (JackalEntity.java) and maned wolves
                              (ManedWolfEntity.java), both predators; and the Wolf Apple Bush (WildDogs.java;
                              client/CanineModel.java is what all the new dogs' models share)
  savanna/                    elephants, giraffes, zebras and rhinos (SafariAnimal.java and HerdAnimal.java are what they
                              share: warnings, trust, taking fright, keeping with the herd), their twice-daily drink
                              (WateringHoles.java, DrinkGoal.java) and the watering holes in the world
                              (WateringHoleFeature.java; client/SavannaClient.java, SafariModel.java, ElephantModel.java,
                              GiraffeModel.java, ZebraModel.java, RhinoModel.java)
  bigcat/                     lions, tigers, leopards and cougars: stalking, pouncing, sharing a kill and sleeping it off
                              (BigCatEntity.java), and the Scent Post (ScentPostBlock.java, AvoidScentGoal.java;
                              client/BigCatModel.java)
  plains/                     the rest of the savanna (Plains.java): hippos that soak and tip boats (HippoEntity.java),
                              crocodiles that bask, lurk and drag things in (CrocodileEntity.java), warthogs and their
                              burrow (WarthogEntity.java, WarthogBurrowBlockEntity.java), wildebeest that stampede and move
                              on (WildebeestEntity.java), gazelles (GazelleEntity.java), hyenas and cheetahs
                              (HyenaEntity.java, CheetahEntity.java, both big cats underneath), and Termite Mounds
                              (TermiteMoundBlock.java; client/PlainsClient.java, PlainsLayers.java, HippoModel.java,
                              CrocodileModel.java, WarthogModel.java, WildebeestModel.java, GazelleModel.java,
                              CheetahModel.java)
  highland/                   the high mountains (Highlands.java): condors that circle over failing farm animals
                              (CondorEntity.java) and the Condor Glider, vicuñas (VicunaEntity.java) and the Chaccu Rope that
                              rounds them up, chinchillas (ChinchillaEntity.java) and the Dust Bath (DustBathGoal.java), and
                              spectacled bears that shake fruit out of trees (SpectacledBearEntity.java)
  wildlife/                   keeps farm animals from being crowded out by all the wild ones (CommonAnimalsModifier.java)
  steppe/                     the steppe (Steppes.java): saigas (SaigaEntity.java), wild horses to win over
                              (WildHorseEntity.java), marbled polecats (MarbledPolecatEntity.java), great bustards
                              (GreatBustardEntity.java) and their nest, Feather Grass, Mare's Milk and Kumis
                              (client/HighlandSteppeClient.java has the renderers of both)
  jungle/                     monkeys that steal fruit (MonkeyEntity.java, FruitPicking.java), toucans that plant trees
                              (ToucanEntity.java), macaws that ride on your shoulder and talk (MacawEntity.java,
                              MacawTalk.java), sloths that hang upside down and grow moss (SlothEntity.java), and the Fruit
                              Table (FruitTableBlockEntity.java; client/MonkeyModel.java, ToucanModel.java, MacawModel.java,
                              SlothModel.java, WildAnimalRenderer.java, FruitTableRenderer.java)
  ape/                        what apes and lemurs share: troops, trust, grooming and eating sat down (PrimateEntity.java),
                              gorillas (GorillaEntity.java), chimpanzees that fish for termites (ChimpanzeeEntity.java),
                              orangutans that copy you (OrangutanEntity.java), ring-tailed lemurs (LemurEntity.java), and Ape
                              Nests (ApeNestBlock.java, NestGoal.java; client/PrimateModel.java, GorillaModel.java,
                              ChimpanzeeModel.java, OrangutanModel.java, LemurModel.java, Posture.java)
  rainforest/                 the rainforest floor: jaguars that hunt in the water (JaguarEntity.java), tapirs that plant
                              trees (TapirEntity.java), giant anteaters (AnteaterEntity.java), poison dart frogs
                              (DartFrogEntity.java), Bromeliads (BromeliadBlock.java) and what eats out of Termite Mounds
                              (MoundGoal.java; client/RainforestClient.java, RainforestLayers.java, TapirModel.java,
                              AnteaterModel.java, DartFrogModel.java)
  asianforest/                the Asian forests (AsianForests.java): gibbons that swing hand over hand and sing
                              (GibbonEntity.java), sun bears that lead you to honey (SunBearEntity.java), gharials that drive
                              fish into traps (GharialEntity.java, GharialNestBlock.java) and snow monkeys that bathe and
                              wash their food (SnowMonkeyEntity.java)
  hotspring/                  hot springs (HotSprings.java): the Hot Spring Vent that heats the water round it
                              (HotSpringVentBlock.java), the pools in the snow (HotSpringFeature.java) and Onsen Eggs
  southwilds/                 the South American wilds (SouthWilds.java): coatis that clean crops and dig things up
                              (CoatiEntity.java), peccaries that stand together (PeccaryEntity.java), maras and their nursery
                              (MaraEntity.java, MaraDenBlockEntity.java) and giant otters that keep the water safe
                              (GiantOtterEntity.java; client/ForestWildsClient.java has the renderers of both)
  island/                     the tropical islands (Islands.java, TropicalIslandPiece.java, IslandShape.java), coconut palms
                              (CoconutPalms.java and its blocks), giant tortoises that grow, sow and carry you
                              (GiantTortoiseEntity.java), coconut crabs that climb, steal and tidy up
                              (CoconutCrabEntity.java), blue-footed boobies and their nests (BoobyEntity.java,
                              BoobyNestBlock.java) and frigatebirds that lead you to land (FrigatebirdEntity.java;
                              client/IslandClient.java has the renderers)
  nocturnal/                  what's up at night: aardvarks and their burrows and cucumbers (AardvarkEntity.java,
                              AardvarkBurrowBlock.java, CucumberVineBlock.java), pangolins that roll up (PangolinEntity.java),
                              sugar gliders that glide, pollinate and keep watch (SugarGliderEntity.java, GliderWatch.java),
                              bushbabies that find gum (BushbabyEntity.java) and fruit bats that plant trees (FruitBatEntity.java;
                              client/NightForestClient.java, NightForestLayers.java, AardvarkModel.java, PangolinModel.java,
                              SugarGliderModel.java, BushbabyModel.java, FruitBatModel.java)
  forest/                     the shy grazers of the forest: okapi (OkapiEntity.java), bongos (BongoEntity.java) and duikers
                              (DuikerEntity.java), and what they share (ForestGrazer.java; client/ForestGrazerModel.java,
                              OkapiModel.java, BongoModel.java, DuikerModel.java)
  smallhunter/                weasels that live in woodpiles and hunt mice (WeaselEntity.java), wolverines that raid meat racks
                              or, fed, see predators off (WolverineEntity.java), and red pandas that keep bamboo groves
                              growing (RedPandaEntity.java; client/WeaselModel.java, WolverineModel.java, RedPandaModel.java)
  squirrel/                   squirrels that bury nuts and forget them (SquirrelEntity.java), the nut caches that come up
                              as saplings (NutCaches.java), acorns and the Squirrel Feeder (client/SquirrelModel.java,
                              SquirrelRenderer.java)
  beaver/                     beavers that fell trees and dam the water round their lodge (BeaverEntity.java,
                              BeaverLodgeBlockEntity.java), the pond planning (BeaverPonds.java), Beaver Dams and
                              Gnawed Stumps (client/BeaverModel.java, BeaverRenderer.java)
  otter/                      river otters that fish, dive and play (OtterEntity.java), and the Otter Holt larder
                              (OtterHoltBlockEntity.java; client/OtterModel.java, OtterRenderer.java)
  den/                        what burrowing animals share: a home block they go into out of the world and come out of
                              (DenBlockEntity.java, EnterDenGoal.java), and digging a new one (DigDenGoal.java)
  porcupine/                  porcupines that climb trees, gnaw bark and bristle (PorcupineEntity.java), their quills and
                              the Quill Mat (QuillMatBlock.java; client/PorcupineModel.java, PorcupineRenderer.java)
  chipmunk/                   chipmunks that stuff their cheeks with seeds (ChipmunkEntity.java) and store them in the
                              Chipmunk Burrow's larder (ChipmunkBurrowBlockEntity.java; client/ChipmunkModel.java)
  prairiedog/                 prairie dog towns with sentries, barks and jump-yips (PrairieDogEntity.java,
                              PrairieDogMoundBlockEntity.java; client/PrairieDogModel.java)
  reptile/                    lizards that eat crop pests (LizardEntity.java) and garden snakes that keep mice off
                              (GardenSnakeEntity.java), the Rock Pile they bask on and live in (RockPileBlockEntity.java)
                              and the Shed Snakeskin (client/LizardModel.java, GardenSnakeModel.java)
  crag/                       bighorn sheep whose rams crack horns (BighornEntity.java, RamBoutGoal.java), mountain goats
                              that rub their wool off on the bushes (MountainGoatEntity.java), both springing up ledges
                              (LedgeLeapGoal.java, Leaps.java), marmots that whistle and tell the weather
                              (MarmotEntity.java), snow leopards (SnowLeopardEntity.java) and the Shepherd's Horn
  desert/                     meerkats that keep watch, dig things up and mob snakes (MeerkatEntity.java), roadrunners that
                              race and bring presents (RoadrunnerEntity.java), tortoises (TortoiseEntity.java), and
                              rattlesnakes (RattlesnakeEntity.java) with the Snake Rattle, venom and Antivenom
                              (client/HighAndDryRenderer.java draws both packages' animals; their models are beside it)
  dune/                       the dunes (Dunes.java): fennec foxes that hear what's buried (FennecFoxEntity.java), jerboas that
                              sow the seeds in their cheeks (JerboaEntity.java), oryx that face down hunters and smell water
                              (OryxEntity.java), sidewinders (SidewinderEntity.java) and Tsamma Melons (TsammaVineBlock.java)
  wildcat/                    the small wild cats (WildCats.java) on a shared base of trust, a home and play
                              (SmallCatEntity.java): servals, caracals, lynx, Pallas's cats and sand cats, and the Feather Lure
                              (client/DuneCatClient.java has the renderers of both packages)
  shore/                      the water's edge: ShoreAnimal.java (swimming, breath, fish; seals and penguins share it) and Shores.java
  heron/                      herons that wade, spear fish, fly off and visit fish ponds (HeronEntity.java), and the Heron Decoy
  kingfisher/                 kingfishers that dive from a Kingfisher Perch (KingfisherEntity.java) and hurry a bobber's bites
                              (mixin/FishingHookMixin.java)
  seal/                       seals that bask, clap and bring gifts (SealEntity.java), and the floating Seal Raft
  penguin/                    penguins that march, toboggan, huddle and mind eggs (PenguinEntity.java), the Penguin Nest Box
                              and Penguin Guano (client/ShorelineClient.java has the models and renderers of all four)
  sealife/                    humpback and sperm whales and orcas (WhaleEntity.java), sharks (SharkEntity.java), manta rays to
                              ride (MantaRayEntity.java) and seahorses (SeahorseEntity.java) on a shared base of swimming,
                              hunting and feeding (SeaAnimal.java); krill and chum on the water (SeaBaitEntity.java), the
                              Seahorse Hotel, ambergris and Perfume (client/SeaLifeClient.java has every renderer)
  shorebird/                  seagulls that snatch food (SeagullEntity.java), pelicans, puffins and flamingos on a shared base of
                              flying and wariness (ShoreBird.java), and what's set out for them: the Hawk Kite, Dock Piling,
                              Puffin Burrow and Lawn Flamingo (client/ShoreBirdModel.java, HawkKiteRenderer.java)
  wetland/                    cranes that dance (CraneEntity.java), storks, shoebills, cormorants that fish for you and loons, on a
                              shared base of kinds, feeding and probing (MarshBird.java, DivingBird.java), and what's put up for
                              them: Paper Cranes, the Stork Nest, Cormorant Perch and Loon Raft (client/WaderModel.java,
                              MarshBirdModel.java, WetlandCaveClient.java)
  cave/                       salamanders and olms (on CaveCritter.java, in buckets), blind cave fish, the Salamander Log, and
                              glowworms on cave ceilings (GlowwormBlock.java, GlowwormFeature.java)
  showybird/                  hornbills, cockatoos, kookaburras, lyrebirds and birds of paradise on a shared base of perching, flitting
                              and showing off (LandBird.java, HollowBird.java, StageBird.java), the Nest Hollow a hen hornbill walls
                              herself up in (NestHollowBlockEntity.java), the Bird Stage and the Lyre
  cleanup/                    vultures and their Carrion Slab, secretary birds and their Thorn Nest, and dung beetles
                              (DungBeetleEntity.java); client/LandBirdModel.java is the base of all seven birds' models

  arctic/                     walruses (WalrusEntity.java), narwhals and belugas on a shared base that breathes at holes in the
                              ice (IceWhale.java), arctic hares (ArcticHareEntity.java), snowy owls (SnowyOwlEntity.java) and
                              their Owl Hummock, and the Alicorn Cup; ArcticLife.java has what they share
  reef/                       octopuses that take the colour of what they sit on (OctopusEntity.java) and their pot, jellyfish
                              (JellyfishEntity.java) and the lamp, stingrays, starfish that climb (StarfishEntity.java), hermit
                              crabs that swap shells (HermitCrabEntity.java), Tide Pools, the Conch and the Shell Wind Chime
  crawly/                     tarantulas (TarantulaEntity.java), scorpions (ScorpionEntity.java) and stick insects
                              (StickInsectEntity.java) on a shared base of dens, warnings and trust (CrawlyEntity.java),
                              leafcutter ants and their colonies (LeafcutterAntEntity.java, AntColonyBlockEntity.java) with ways
                              over walls and leaves (Surfaces.java), the Flat Stone, Ant Farm and Terrarium, and Climbing Boots
                              (client/CreepyCrawlyClient.java has the renderers)
  river/                      manatees (ManateeEntity.java), river dolphins, piranhas in shoals (PiranhaEntity.java), electric eels
                              and the Eel Tank that runs Grow Lights, sturgeon on the fish farm's base (SturgeonEntity.java), and
                              caviar that keeps its roe's quality (Caviar.java); RiverLife.java has what they share
  gamefish/                   bass, pike, perch and walleye on the fish farm's base (GameFishEntity.java) that weigh what they weigh
                              (FishSize.java, a data map) and go for a bobber (GameFishing.java has what happens on the hook), what
                              bites in fresh water (FreshwaterCatchModifier.java), the world's fishing records (FishRecords.java)
                              and the Fishing Record Board and Trophy Mount
  deepsea/                    anglerfish and the Angler Cap, giant squid (GiantSquidEntity.java), morays and their den, lobsters
                              (LobsterEntity.java) and the Lobster Pot on a rope from its buoy (LobsterPotBlockEntity.java,
                              LobsterBuoyBlock.java); DeepSea.java has what they share
  kelpcoast/                  sea otters (SeaOtterEntity.java), sea lions and their ball (SeaLionEntity.java), cuttlefish that take
                              any colour (CuttlefishEntity.java), sea urchins that cling and graze (SeaUrchinEntity.java, on
                              reef/ClingingAnimal.java, as the starfish are) and sunfish; KelpCoast.java has what they share
  coralreef/                  sea anemones (SeaAnemoneBlock.java) and the families of clownfish in them (ClownfishEntity.java),
                              lionfish, parrotfish and cleaner shrimp; CoralReef.java has what they share (client/KelpReefClient.java
                              has the renderers of both)
  woodland/                   the woods at home (Woodlands.java): roe deer that bark at monsters (RoeDeerEntity.java) and the
                              Deer Call, dormice and pine martens on a shared base (BoxSleeper.java) with the boxes they sleep
                              in (SleepBoxBlockEntity.java), cuckoos that lay in other birds' nests (CuckooEntity.java), the
                              Cuckoo Clock, and nightingales (NightingaleEntity.java, Birdsong.java)
  smallpet/                   small pets (SmallPets.java): hamsters (HamsterEntity.java) and the Hamster Cage that runs Grow
                              Lights, budgies that learn tunes (BudgieEntity.java, Tune.java) and canaries (CanaryEntity.java)
                              on a shared base (CageBird.java), the Birdcage, and aviaries (Aviaries.java,
                              AviaryFeederBlockEntity.java; client/WoodPetClient.java has the renderers of both)
  crossbreeding/              Crop Sticks, the crossbreeding recipe type, the hybrid crops, discovered crosses,
                              shiny mutations (Mutations.java)
  tractor/                    attachments for Reiko's Car Mod's Farm Tractor (plow, seeder, harvester, Hay Baler,
                              Combine, Sprayer Boom, Rotary Tiller, Mower, Tedder, and the rows of hay they leave): hitching,
                              working the ground, the seeder's and harvester's stores, the driver's key; and its
                              upgrades (Front Tank, Tractor Toolbox, Wing Kit, Work Lights, Tractor Cab, Front
                              Loader), and the Farm Trailer it tows
  wagon/                      the horse-drawn Farm Wagon (client/FarmWagonModel.java, FarmWagonRenderer.java)
  plough/                     horse-drawn tools on a shared base (HorseImplementEntity.java): the Horse Plough,
                              Horse Harrow (fine seedbeds) and Horse Seeder (client/HorseImplementsClient.java and
                              each tool's Model and Renderer)
  smithy/                     the Blacksmith's Forge and its forging recipe type, Steel Ingots, horseshoes and the
                              forged tractor parts (client/ForgeScreen.java is its screen)
  chute/                      the Loading Chute that drives a pen's animals into Reiko's Car Mod's Livestock Trailer
                              and lets them back out
  leather/                    tanning (Raw Hides, the Tanning Rack and Tanning Vat, Tanbark, Hide Rugs) and the
                              leather goods: the Harness, Leather Apron and Tool Belt (client/HarnessLayer.java)
  fieldstone/                 field stones turned up by tilling, stony ground slowing crops, Fieldstone blocks; the
                              tractor's Stone Picker is tractor/StonePicker*.java
  clippings/                  Mulch (farmland that keeps moist, with mixin/FarmBlockMixin.java) and Kindling from the
                              tractor's Hedge Cutter, which is tractor/HedgeCutter*.java
  drill/                      the hand-pushed Seed Drill (client/SeedDrillModel.java, SeedDrillRenderer.java)
  cart/                       hand-pushed carts (PushCartEntity.java, shared with the Seed Drill), the Wheelbarrow,
                              and tipping loads into stores and carts (Tipping.java)
  mixin/                      the mod's two mixins: a driver in a Tractor Cab isn't rained on, and rain is drawn
                              down to the cab's roof (client/CabWeather.java)
  client/AttachmentClient.java, AttachmentRenderer.java, *Model.java  the attachments' models, screens and key
  cooking/                    the dishes made from the hybrid crops
  mushroom/                   the Mushroom Bed, the mushrooms and Black Truffles that grow on it, the truffle stew,
                              spreading spores and the Spore Jar
  disease/                    crop diseases and pests: per-chunk crop health, spreading, syncing to clients
  item/SprayerItem.java, CropSprayItem.java  the sprayer and its refills
  client/DiseaseClient.java, client/particle/  the spores and bugs on sick crops
  client/QualityClient.java   the quality star on items and the tooltip line
  vault/                      the Seed Vault: block, storage, screen menu, packets, registration
  client/SeedVaultScreen.java the Seed Vault's labelled, sorted seed list
  sign/                       the Farm Sign: block, block entity and reading the rows (CropReading.java)
  client/FarmSignRenderer.java  the produce, counts and growth bar on a Farm Sign's faces
  villager/                   the Grocer villager: job site, profession and offers
  tavern/                     the Barkeep villager and the rare yeasts they sell
  baker/                      the Baker villager: job site, profession and offers
  bakeshop/                   Bread Shelves, the Bakery Counter and the villagers who buy from it
  market/                     the Market Stall: prices, market day and the villagers who come to buy
  datagen/                    data generators (./gradlew runData); left out of the mod's jar
  gametest/                   in-game tests; left out of the mod's jar
src/main/templates/META-INF/neoforge.mods.toml   mod metadata and dependencies
libs/                         Reiko's Car Mod and the two mods it needs, to build and test against
src/main/resources/           textures, models, lang files, recipes, tags
  assets/reikosfarming/models/item/  the items' 3D models: the shapes (shape/) that items share, each with its own
                              colours from textures/item/model/, and the machines' own models (mesh/). The data
                              generators skip an item that has a model here. ItemModelTests.java fails on any item
                              that's only a flat picture, but for the spawn eggs, which are flat like vanilla's
gradle.properties             versions, mod ID, name and licence
```

## Features

Everything the mod adds is in its own **Reiko's Farming** creative tab (the iron sickle icon):
the tools first, then the blocks, then the hybrid crops' seeds, produce and shiny seeds, then the dishes made from them.

### HarvestCraft tag fixes

When HarvestCraft 2 is installed, a built-in data pack, **HarvestCraft Tag Fixes**, makes its
crops behave like vanilla crops:

- **Bees** help HarvestCraft crops grow, and fruit on HarvestCraft trees (crop blocks go in
  `minecraft:crops`, tree fruit in `minecraft:bee_growables`).
- **Dry farmland** under a HarvestCraft crop stays farmland instead of turning back into dirt
  (`minecraft:maintains_farmland`).
- **Farmer villagers** pick up HarvestCraft seeds and plant them
  (`minecraft:villager_plantable_seeds`).
- Fills gaps in HarvestCraft's own tags: bok choy seeds go into `c:seeds`, avocado into
  `c:fruits`, and cucumber into `c:salad_ingredients`.

The pack is on by default in every world. Players can switch it off per world on the Data Packs
screen or with `/datapack disable "mod/reikosfarming:data/reikosfarming/datapacks/harvestcraft_tag_fixes"`,
or everywhere by setting `harvestcraftIntegration = false` in `config/reikosfarming-common.toml`.

The tag lists are made by data generation from HarvestCraft's registered blocks and items, and
saved in `src/generated/resources/data/reikosfarming/datapacks/harvestcraft_tag_fixes/`. After
updating the HarvestCraft versions in `gradle.properties`, run `./gradlew runData` to pick up new
crops, then `./gradlew runGameTestServer` to check them. Data generation stops with an error if
HarvestCraft isn't loaded, so it can't wipe the lists by accident.

### Right-click harvest

Right-click a ripe crop to harvest it and replant it in one go. It works on vanilla crops (wheat,
carrots, potatoes, beetroots) and every HarvestCraft 2 crop. The crop drops what it would drop if
broken, minus one seed used to replant it; for crops without a separate seed (carrots, potatoes,
HarvestCraft's crops) one of the harvested crops is used instead. A hoe with Fortune in your main
hand boosts the drops as usual.

- Sneak while right-clicking to use the item in your hand on the crop instead.
- Doesn't work in Adventure mode or on spawn-protected blocks, the same as breaking.
- HarvestCraft tree fruit is left to HarvestCraft Trees, which has its own right-click harvesting.
- Which crops count is the `reikosfarming:right_click_harvestable` block tag (it includes
  `#minecraft:crops`), so modpacks can add other mods' crops with a data pack. The block must be a
  vanilla-style `CropBlock`.
- Switch it off with `rightClickHarvest = false` in `config/reikosfarming-common.toml`.

### Sickles

Right-click a crop with a sickle to harvest and replant every ripe crop in a square around it,
using one durability per swing. Unripe crops are left alone, and clicking the farmland under a
crop works too. Sickles harvest the same crops as bare-hand right-click harvest and keep working
if that is switched off.

| Sickle | Reach | Durability | Recipe |
| --- | --- | --- | --- |
| Iron | 3×3 | 250 | three iron ingots and a stick (` II` / `  I` / `S  `) |
| Golden | 5×5 | 32 | same shape with gold ingots |
| Diamond | 5×5 | 1561 | same shape with diamonds |
| Netherite | 7×7 | 2031, survives lava | Diamond Sickle + netherite ingot + upgrade template at a smithing table |

- Each is repaired with its own material and can be enchanted at an enchanting table as well as
  with books (Unbreaking, Mending, and Fortune for extra crop drops). Gold enchants best, like
  vanilla gold tools, and piglins like the Golden Sickle.
- Recipes show up in the recipe book once you have the material.
- Each reach can be changed in `config/reikosfarming-common.toml` (`ironSickleRadius`,
  `goldenSickleRadius`, `diamondSickleRadius`, `netheriteSickleRadius`): 1 = 3×3, 2 = 5×5,
  3 = 7×7, 4 = 9×9.

### Scythes

A long blade on a two-handed snath, for mowing a meadow or cutting a field of grain in wide
sweeps. **Hold right-click** to swing it back (half a second), then **let go** to sweep it round
in a **half circle in front of you**, out to its reach. It works on the level you stand on and
one block up or down, so it follows a slope.

- It **mows** grass, tall grass, ferns and dead bushes (block tag `reikosfarming:scythe_cuts`),
  which drop what they would if you broke them (wheat seeds now and then).
- It **harvests and replants ripe grain** (block tag `reikosfarming:scythe_crops`): wheat, rice
  and sorghum, and with HarvestCraft 2 its barley, oats, rye, rice, sorghum, millet, quinoa,
  amaranth and alfalfa. Unripe grain, flowers, saplings and other crops are left standing: the
  sickles are for picking a patch of anything.
- It takes **both hands**: it only swings from the main hand, with the **off hand empty**. In the
  hands it's a full-size scythe (model `item/scythe_in_hand`: snath, two nibs and the blade, drawn
  from the item's own texture), held with both hands and its blade down on the ground in front;
  winding up swings it back to the side. In the inventory it keeps its flat icon.
- One sweep that cuts anything costs one durability. Enchantments as for the sickles (Unbreaking,
  Mending, and Fortune for more seeds and grain); gold enchants best and piglins like it.

| Scythe | Reach | Durability | Recipe |
| --- | --- | --- | --- |
| Iron | 2 blocks | 250 | three iron ingots over two sticks (`MMM` / `  S` / ` S `) |
| Golden | 3 blocks | 32 | same shape with gold ingots |
| Diamond | 3 blocks | 1561 | same shape with diamonds |
| Netherite | 4 blocks | 2031, survives lava | Diamond Scythe + netherite ingot + upgrade template at a smithing table |

- Each reach can be changed in `config/reikosfarming-common.toml` (`ironScytheReach`,
  `goldenScytheReach`, `diamondScytheReach`, `netheriteScytheReach`), from 1 to 6 blocks.

### Watering Can

Right-click a water source to fill the can (the water source stays). Then hold right-click while
looking at crops to water the 3×3 patch you're looking at:

- Farmland in the patch is fully hydrated, as if it were next to water.
- Each crop has a 25% chance per pour (five pours a second) to get an extra growth tick. That's
  the same tick that grows crops naturally, so stages aren't skipped, just reached sooner.
- A full can holds 100 pours, about 20 seconds of watering. The blue bar shows how much is left.
- Recipe: four copper ingots around a bucket (`C  ` / `CBC` / ` C `), unlocked by a copper ingot.

### Sprinkler

Place a sprinkler in water, for example the water hole in the middle of a classic 9×9 field.
Once a second it waters the 9×9 area around it (one block up and down): farmland is hydrated and
each crop has a 5% chance to get an extra growth tick, which makes crops grow about four times
as fast. Breaks with a pickaxe or by hand and drops itself.

Out of water it can drink from a tank instead: a [Rain Collector](#rain-collector), or another
mod's water tank, right below it or beside it, or one at the other end of
[Irrigation Pipes](#irrigation-pipes). It takes 2 mB a second and sprays while it has water. With
no water and no tank it does nothing.

With a [Compost Tea Brewer](#compost-tea) beside it or below it, or at the other end of its pipes,
it sprays Compost Tea over its field first, until all the farmland there has Growth Fertilizer.

- Recipe: copper head on an iron pipe (` C ` / `CIC` / ` I `), unlocked by a copper ingot.

Both work on the plants in the `reikosfarming:waterable` block tag: `#minecraft:crops`,
`#minecraft:saplings`, sweet berries, sugar cane, cocoa, bamboo, and HarvestCraft's crops and tree
fruit. The growth chances and the sprinkler's reach can be changed in
`config/reikosfarming-common.toml` (`wateringCanGrowthChance`, `sprinklerRadius`,
`sprinklerGrowthChance`).

### Rain Collector

An open wooden barrel that fills with water when it rains on it: 20 mB a second
(`rainCollectorRate`), up to 16,000 mB (16 buckets). You can see the water level inside.

- Right-click with a watering can to fill it (1,000 mB for a full can). Buckets and other mods'
  fluid containers fill from it and pour into it too.
- A sprinkler set on top of it, or beside it, drinks from it, so a field can be watered with no
  water source. A full collector keeps a sprinkler going for over two hours.
- Right-click with an empty hand to see how much water it holds. Comparators read how full it is.
  Pipes from other mods can pull water out or push it in.
- It only fills under the open sky, in biomes where it rains (not deserts or snowy biomes).
- Recipe: planks with iron ingots and a bucket (`P P` / `IBI` / `PPP`), unlocked by a bucket.

### Irrigation Pipes

Thin copper pipes that carry a Rain Collector's water to sprinklers further away, so one
collector can water several fields.

- Pipes join the pipes, tanks and sprinklers next to them, in all six directions, with a joint
  ring where two pieces meet. They go up, down and round corners, and can be buried under a field.
- A sprinkler drinks from a pipe right below it or beside it (a pipe beside it runs into its
  stem). A pipe above a sprinkler does not join it.
- Water reaches 64 pipes from a tank (`irrigationPipeLength`, counted along the shortest way).
  Pipes hold no water themselves: sprinklers drink straight from the nearest tanks, and move on to
  the next tank when one runs dry. Breaking a pipe cuts off everything past it.
- Hydroponic Trays on or beside a pipe fill themselves from it, the same way.
- Any water tank works at the far end: a Rain Collector or another mod's tank.
  Other mods' machines can also take water out of the pipes or pump it in; it goes into the tanks.
- They carry [Compost Tea](#compost-tea) from a brewer the same way. Water and tea don't mix: a
  sprinkler takes tea from the brewers and water from the water tanks.
- They carry [greywater](#greywater-kitchen-sink-wash-tub-and-mulch-basin) from sinks and tubs too,
  apart from the clean water: it only goes to Mulch Basins.
- Right-click a pipe with an empty hand to see how many tanks it reaches and how much water they hold.
- Recipe: three copper ingots in a row (`CCC`) make 8 pipes. Unlocked by a Rain Collector or a
  Sprinkler. Breaks with a pickaxe or by hand and drops itself.

### Compost Tea

A brew of Fertilizer steeped in water, made in a Compost Tea Brewer and sprayed over a whole field
by sprinklers. It works Growth Fertilizer into every farmland block the sprinkler reaches, so a
field gets fed without walking it with Fertilizer.

- Compost Tea Brewer: a wooden vat with a copper tap. Right-click with Fertilizer or
  [Vermicompost](#worm-composter-and-vermicompost) to put one in (it holds 16 of one kind; the
  `reikosfarming:compost_tea_ingredients` item tag), and pour in water with a bucket. Each Fertilizer steeps in a bucket of water into a
  bucket of Compost Tea in 30 seconds (`compostTeaBrewTime`). It holds 4 buckets of water and 4 of
  tea, and you can see the water or the tea inside.
- It tops its water up by itself, 250 mB a second, from a [Rain Collector](#rain-collector) or
  another water tank beside it or below it, or through [Irrigation Pipes](#irrigation-pipes).
- A [Sprinkler](#sprinkler) beside or on top of the brewer, or at the far end of pipes from it,
  sprays the tea first: each block of plain farmland in its reach, and each with Growth Fertilizer
  that has used up some harvests, gets a full Growth Fertilizer (3 harvests, `fertilizerHarvests`)
  for 20 mB (`compostTeaPerFarmland`), nearest first. A bucket feeds 50 blocks. Farmland with
  Quality or Yield Fertilizer is left alone. Once the field is fed it waters with water again, or
  with a little tea when there's no water. Sprinklers spraying tea show brown drops.
- Buckets take tea out (a Compost Tea Bucket) and pour it back in. Hoppers can put Fertilizer in,
  and other mods' pipes can take the tea out. Poured out, it's a brown liquid like water.
- Right-click with an empty hand to see what's in it and what it's doing. Comparators read how
  much tea it holds.
- Recipe: planks round a bucket, with two Fertilizer and a copper ingot (`PFP` / `PBP` / `PCP`),
  unlocked by Fertilizer. Breaks with an axe and drops itself and its Fertilizer.

### Water Tower

A big wooden tank on a timber trestle that stores rainwater for dry spells, and feeds the
[Irrigation Pipes](#irrigation-pipes) and sprinklers below it.

- **Water Tower Tanks** hold **32 buckets** each. Tanks set side by side or stacked join into one
  tower (up to 125 tanks, any shape), shown as one big tank with walls only round the outside.
  The water lies in it the way water does: the bottom layer fills first, then the next, and you
  can see it rise inside.
- Every tank open to the sky **catches rain**, 40 mB a second each (`waterTowerRainRate`), where
  it rains. Irrigation Pipes from a tank to [Rain Collectors](#rain-collector) **pump** their
  water up into the tower, a bucket a second through each joined tank, so collectors round the
  farm fill one big store.
- Pipes from the tower carry its water on like any tank's: to sprinklers, Hydroponic Trays and the
  Compost Tea Brewer. Buckets, watering cans and other mods' pipes and pumps use it too.
- **Water pressure:** a sprinkler fed by a tower whose bottom is **3 or more blocks** above it
  (`waterTowerPressureHeight`) reaches **one block further** each way (`waterTowerPressureRadius`),
  11x11 instead of 9x9.
- **Water Tower Stands** raise it up: stands side by side join into one frame with posts and cross
  braces only round the outside and a column under each stand in the middle; stacked, they make a
  taller trestle with the plank deck only on top.
- Right-click a tank with an empty hand to see how full the tower is. Comparators read it. A
  broken tank keeps its share of the water and puts it back when placed.
- Recipes: planks round an empty middle, with an iron ingot top and bottom (`PIP` / `P P` / `PIP`),
  make a tank; logs with sticks across (`L L` / `SSS` / `L L`) make 4 stands. Unlocked by a
  Rain Collector or Irrigation Pipe. Both break with an axe.

### Wells: Hand Pump and Windpump

Water from under the ground, for farms with no rain to collect.

- **Well Pipe**: sink a column of it straight down under a **Hand Pump** until it reaches the
  **water table**: sea level in wet lands, by rivers and on beaches (the
  `reikosfarming:shallow_water_table` biome tag), 8 blocks under sea level in most places
  (`wellWaterTableDepth`) and 24 under it in deserts, savannas and badlands
  (`reikosfarming:deep_water_table`, `wellDryWaterTableDepth`). A pipe that touches water finds it
  anywhere but the Nether. Right-click the pipe with more pipe to add a length at the bottom of the
  column, so you don't have to dig down to it.
- **Hand Pump**: right-click with an empty hand to work the handle. Each stroke lifts 250 mB
  (`handPumpStroke`) into its barrel (4 buckets) and pours it out of the spout into whatever holds
  water in front of it: a Water Trough, a tank, a barrel. Buckets, Watering Cans and glass bottles
  fill at it (pumping as they need), [Irrigation Pipes](#irrigation-pipes) carry its water to
  sprinklers and trays, and [Water Towers](#water-tower) and Water Troughs pull it through pipes like
  a Rain Collector's. Sneak and right-click to look down the well: how deep it goes and why it's dry
  if it is. Comparators read the barrel.
- **Windpump**: stand **Windpump Tower** sections on the pump (up to 32) with a **Windpump** on top.
  Its wheel turns in the wind like a windmill's sails, faster up high and in rain or storms, if the
  3x3 in front of it is clear and it's under the open sky, and works the pump by itself: up to
  40 mB a second (`windpumpRate`). Right-click it to see how it's doing.
- **Water Trough**: a long smooth stone trough, filled from a pump's spout, through pipes from a
  pump, Rain Collector or Water Tower (250 mB a second), or with buckets, Watering Cans and bottles.
  Farm animals within the Feeding Trough's reach (`troughRadius`) have a drink from it once a day
  (100 mB each, `waterTroughDrink`), and with animal care on they're happier for it all day.
- Recipes: three iron ingots in a column make 12 Well Pipe; a stick, two iron ingots, a bucket and an
  iron ingot (`SII` / ` B ` / ` I `) a Hand Pump; iron bars in an X make 4 Windpump Towers; iron
  ingots round a stick (` I ` / `ISI` / ` I `) a Windpump; smooth stone slabs (`S S` / `SSS`) a Water
  Trough. All break with a pickaxe.

### Greywater: Kitchen Sink, Wash Tub and Mulch Basin

Water used once in the kitchen or the bath, piped out to the garden to water the plants that aren't
eaten.

- **Kitchen Sink**: a cupboard with a basin and a copper tap. It fills itself with clean water (a
  bucket's worth) from an [Irrigation Pipe](#irrigation-pipes) or a tank under or beside it, once a
  second. Buckets, bottles and Watering Cans draw clean water from it, and a water bucket pours in.
  With an empty hand, **wash your hands** (100 mB; it puts out flames). Hold dyed things to **wash the
  dye out**: dyed wool, cloth, carpets and the other things the Dye Vat colours come out plain,
  leather armour loses its dye and a banner its top pattern (250 mB).
- **Wash Tub**: a galvanized tin tub you can see the water in. Fill it from a pipe below or beside it,
  or with a water bucket; once it's full, right-click with an empty hand to **take a bath**: it washes
  away a Hangover and flames and gives 5 seconds of Regeneration. Over a fire (a campfire, a brazier,
  lava; or beside one) it steams and it's a **hot bath**: it thaws the frost and keeps you warm like a
  hot drink (`warmthTime`).
- The used water runs out of the drain as **greywater**: into the pipe or tank under the sink or tub
  first, then beside it. Pipes carry it apart from clean water; with nothing to take it, it's gone
  down the drain. Sneak and right-click with an empty hand to see how much water it holds and where
  it drains.
- **Mulch Basin**: a block of soil topped with wood chips, set in the ground among the plants. Pipes
  bring it greywater (it holds 2 buckets, and darkens when wet). Every 5 seconds it keeps the
  farmland within 3 blocks wet (`mulchBasinRadius`), and gives the trees, hedges, flowers and fibre
  crops round it (the `reikosfarming:non_food_plants` block tag: saplings, flowers, hedges, coppice
  stools, bamboo, flax, cotton, hemp, the dye crops and HarvestCraft's fibre crops) a 25% chance of
  an extra growth tick (`greywaterGrowthChance`) for 5 mB each (`greywaterPerPlant`). **Food crops
  never get greywater**: farmland under them stays as it is. A greywater bucket pours in, and
  comparators read it.
- Recipes: copper ingot over smooth stone either side, on three planks (` C ` / `S S` / `PPP`), make
  a sink; iron ingots round a bucket (`I I` / `IBI`) a tub; two Coarse Dirt and a log make 2 Mulch
  Basins.

### Compost Toilet

A dry toilet that turns waste into compost for the trees and flowers, with no water at all.

- A wooden box seat with a lid and a bin of cover behind. Right-click with an empty hand to use it;
  the lid then stands open until you add a **scoop of cover**: Wood Ash, leaves, grass, ferns or moss
  carpet (the `reikosfarming:toilet_covers` item tag). A hopper or pipe above or beside it can put
  the cover in.
- After 8 uses (`compostToiletUses`) the chamber is full and rests for half a day
  (`compostToiletTime`, 12,000 ticks) to turn into **4 Humus** (`compostToiletYield`). Earthworms
  put in make it twice as fast. Take the Humus out with an empty hand, or with a hopper below it;
  then it's ready for the next batch. Comparators read how full it is, and 15 when the Humus is ready.
- **Humus** works like bone meal on the plants that aren't eaten (`reikosfarming:non_food_plants`):
  saplings, hedges, flowers and fibre crops. Food crops it leaves alone.
- Recipe: a wooden trapdoor over a composter between planks, on three planks (` T ` / `PCP` / `PPP`).
  Breaks with an axe.

### Produce Crate

A wooden crate for one kind of crop. It holds 32 stacks (2,048 carrots; a chest holds 27 stacks)
and shows what's inside, and how many, on its front, so a wall of crates reads like a market stall.

- Right-click holding a crop to put that stack in. Right-click again straight away to put in
  every matching crop from your inventory.
- Right-click with an empty hand to take a stack out. Sneak and right-click (empty hand, or
  holding the same crop) to take one.
- Hoppers, item pipes and other mods' machines can fill and empty it, and a comparator reads how
  full it is.
- Break it with an axe and it keeps its contents, like a shulker box; the tooltip shows them.
- It takes anything in the `reikosfarming:crate_storable` item tag: `#c:crops`, `#c:seeds`,
  apples, melon slices, sweet and glow berries, poisonous potatoes, and HarvestCraft's `#c:fruits`,
  `#c:vegetables`, `#c:berries`, `#c:nuts` and `#c:grain`. Silver and gold quality produce goes
  in too, as its own kind (a crate holds plain or gold carrots, not both), with a star on the
  label. Items with other extra data, such as a custom name, are left out so nothing is lost.
- Recipe: a chest framed with planks and sticks (`PSP` / `SCS` / `PSP`), unlocked by a chest.

### Farm Sign

A signboard for the head of a row that shows what's planted there and how ripe it is, on both
faces, so you can see from the path which rows are ready.

- **Stand it** at the head of a row, facing you: it reads the row running away from you behind
  it. Or **hang it** from a beam (place it against the underside of a block, such as a fence or a
  slab) over the row, and it reads the row beneath it and on ahead.
- It reads **16 blocks** of the row (the `farmSignLength` config, 1 to 64), stopping at a wall,
  and finds crops down to four blocks below it, so it works over sunken or raised beds too.
- It shows the crop's produce and name (or the sign's own name, if you name it in an anvil; it
  keeps its name when broken), **how many are ripe** ("6 of 10 ripe", or "All 10 ripe!" in
  green), how many are **sick** with blight or pests, in red, or else how far the row has grown,
  and a bar that fills from straw to green as the row grows.
- **Right-click** it to read 1, 3 or 5 rows side by side, centred on the sign.
- A **comparator** reads how much is ripe: 0 when nothing is, up to 15 when all of it is. Wire
  it to a lamp to see from afar when a row is ready.
- It looks again every two seconds. It reads anything that grows in stages: vanilla crops, nether
  wart, sweet berries, cocoa, and HarvestCraft's crops and fruit, which show their own produce.
- Recipe: any sign and any seeds, unlocked by seeds. Break it with an axe.

### Seed Bag

A leather bag that holds 8 stacks of one kind of seed and plants a 3×3 patch in one click.

- Fill it like a bundle: in your inventory, right-click seeds onto the bag, or pick up the bag
  and right-click it onto seeds. Right-click the bag with nothing held to take a stack out.
- Use it on farmland, or on a crop growing in farmland, to plant every empty spot in the 3×3
  around it. A nearly empty bag plants the middle first. The green bar shows how full it is.
- It takes anything in the `reikosfarming:seed_bag_seeds` item tag that plants a block:
  `#c:seeds`, `#minecraft:villager_plantable_seeds` (so potatoes and carrots too), and every
  HarvestCraft seed.
- Recipe: string over three leather (` S ` / `L L` / ` L `), unlocked by leather.

### Seed Vault

A cabinet of little labelled drawers for every seed you own. Most seeds look alike (HarvestCraft's
are all the same green sprout), so the vault lists each one by name on its own paper label.

- Right-click to open it. Each kind of seed gets a label with its name and how many there are,
  grouped under **Hybrids**, **Minecraft**, then each mod (such as Pam's HarvestCraft - Crops),
  and sorted A-Z, or by most first with the button at the top. The search box narrows the list.
- Shift-click seeds in your inventory to put them in, or press **Store all** to put in every seed
  in your inventory. Seeds on your hotbar stay where they are. Clicking the list while holding
  seeds puts them in too (right-click puts in one).
- Click a label to take a stack, right-click for half a stack, shift-click to send a stack
  straight to your inventory.
- It holds 1,024 of each kind (16 stacks; `seedVaultCapacity` in the config), with no limit on
  how many kinds.
- Hoppers, item pipes and other mods' machines can fill and empty it.
- Break it with an axe and it keeps its seeds, like a shulker box; the tooltip shows how many.
- It takes anything in the `reikosfarming:seed_vault_seeds` item tag, which is the Seed Bag's tag:
  every seed, plus potatoes and carrots. Seeds with a custom name or other extra data are left out
  so nothing is lost.
- Recipe: planks around paper, a chest and a seed (`PLP` / `PCP` / `PSP`), unlocked by seeds.

### Grocer villager

A villager who buys your silver and gold quality crops. A villager without a job who finds a
**Produce Crate** becomes a Grocer, the way a composter makes a Farmer. The Grocer wears a green
apron and a flat cap.

| Level | Buys | Sells |
| --- | --- | --- |
| Novice | 5 silver crops for 1 emerald (two different crops) | |
| Apprentice | 5 silver crops for 1 emerald | 6 Fertilizer for 1 emerald |
| Journeyman | 1 gold crop for 1 emerald (two different crops) | |
| Expert | 1 gold crop for 1 emerald | 2 Crop Spray for 1 emerald |
| Master | 1 gold hybrid crop (Sunroot, Butterspud and so on) for 2 emeralds (two of them) | |

- Each offer picks its crop at random, so every Grocer wants different things. Only crops you
  can actually harvest in silver or gold are picked: edible produce of the crops in
  `reikosfarming:quality_crops`, with no side effects (no wheat, Glowroot or chorus fruit). The
  `reikosfarming:grocer_buys` item tag (all of `#c:crops`) narrows it further for data packs.
- The offers only take produce of exactly that quality: plain or gold carrots won't fill a
  silver carrot offer.
- With Reiko's Economy installed, its trading screen shows the offers with cash prices
  ($10 per emerald) instead of emeralds.

### Seed Maker

A wooden grinder that turns crops back into seeds: one crop a second becomes two seeds (set by
`seedMakerSeedsPerCrop` in the config). HarvestCraft can already craft one crop into one seed;
the Seed Maker gives twice as many and works on its own.

- Right-click with crops to put them in. Right-click with an empty hand to take the seeds out
  (or the crops back, if no seeds are made yet).
- Hoppers can feed crops in from above or the sides and pull seeds out from below.
- It pairs crops and seeds by their shared tags: anything in `c:crops/<name>` becomes the seed in
  `c:seeds/<name>`. That covers every HarvestCraft crop, wheat, beetroot, melons and pumpkins.
  Carrots and potatoes are their own seed, so it leaves them alone.
- Recipe: an iron ingot over a grindstone in planks (` I ` / `PGP` / `PPP`), unlocked by any crop.

### Heirloom seeds

Save your own seed, and over the generations it gets better at what you grow it for.

- Craft up to eight seeds of one kind (or carrots or potatoes, which plant themselves) with a sheet
  of **Paper**: they come out as **Heirloom** seeds (special recipe `reikosfarming:seed_saving`). A
  gold-quality crop crafted with Paper gives two Heirloom seeds of its seed that already have a star
  of Flavor. Heirloom seed carries the component `reikosfarming:heirloom`; seeds of one line stack.
- Plant them by hand (seed bags, the Seed Vault and seeders take only plain seeds). The crop
  remembers its line (a chunk attachment). Harvest it ripe, by breaking it or right-click harvest, and
  it saves `heirloomSavedSeeds` (2) of its seeds as Heirloom seed again; a HarvestCraft crop, which
  drops no seeds, still saves one. Broken before it's ripe, it gives its one seed back.
- Each ripe harvest, with `heirloomTraitChance` (25%), the saved seed gains a star in a trait, up to
  three each: **Hardiness**, **Size** or **Flavor**. The trait the crop was grown for is four times as
  likely: in a snowy biome, on dry farmland or among sick crops, Hardiness; on fertilized or rich
  soil, Size; with bees or butterflies about, or a silver or gold harvest, Flavor.
- Hardiness: each star, `heirloomHardiness` (25%) of the blight, pests and frost that would have got
  the crop pass it by. Size: each star, `heirloomSize` (a fifth) more produce. Flavor: each star,
  silver and gold produce `heirloomFlavor` (half again) likelier.
- The seed's tooltip shows its stars; right-click a growing heirloom crop with an empty hand to see
  them. Block tag `reikosfarming:heirloom_crops` (all `minecraft:crops` and HarvestCraft's crops) says
  which crops can be saved.

### Seed Cleaner and Select seed

A fanning mill on four legs: it blows the chaff out of seed and sorts it by size, so the best seed
goes in the ground.

- Right-click with seed to fill its hopper (up to a stack of one kind; hoppers fill it too). Turn the
  crank with an empty hand: two turns (`seedCleanerHandTurns`) sort eight seeds. A Windmill above it,
  a Water Wheel beside it or a Mill Sweep on its shafts turns it by itself (`seedCleanerTime`, 80
  ticks a batch at full speed).
- Each seed comes out of one of three spouts: **Select** seed (`selectSeedShare`, a quarter),
  **Seed Screenings** (`seedScreeningsShare`, a fifth: broken seed, chaff and weed seed) or plain
  seed again. Sneak and right-click with an empty hand to take them, or put a hopper under it.
- Select seed is the same seed with the `reikosfarming:select_seed` component, called "Select Wheat
  Seeds" and so on. Heirloom seed sorts too, and keeps its line. Select seed isn't sorted again.
- A crop sown from Select seed, by hand, with the [Seed Drill](#seed-drill), the
  [Horse Seeder](#horse-seeder) or the tractor's seeder,
  remembers it (a chunk attachment, like heirloom crops). Each time it would not grow, it gets
  another chance (`selectSeedGrowth`, 15%), and harvested ripe it gives a quarter more produce
  (`selectSeedYield`). Then the spot forgets it: the seed it gives back is plain, ready to sort again.
  Seed bags and the Seed Vault keep to plain seed.
- Seed Screenings are chicken and duck food, compost, and four make an Animal Feed.
- Which seed sorts: item tag `reikosfarming:gradable_seeds` (`c:seeds` and HarvestCraft's seeds)
  that plants a crop in `reikosfarming:heirloom_crops`.
- Recipe: planks and iron bars over two sticks (`P P` / `PBP` / `S S`).

### Drying Rack

A low wooden table with a string mesh for drying the harvest in the open air. Dried goods are
quick, filling snacks and go into Granola Bars and Herbal Tea.

- Right-click with fruit, herbs, grain or kelp to lay one on it; it holds four, and they show on the
  mesh. Right-click with an empty hand to take the dried goods off, or sneak to take everything
  off. Empty-handed, it also says how long is left.
- What dries into what (`reikosfarming:drying` recipes, so data packs can add more):
  - fruit and berries (`reikosfarming:dryable_fruits`: apples, melon slices, sweet and glow berries,
    `c:fruits` and `c:berries`) into Dried Fruit, 2 minutes;
  - grain (`reikosfarming:dryable_grains`: wheat and `c:grain`) into Dried Grain, 2 minutes;
  - herbs (`reikosfarming:dryable_herbs`: dandelions and HarvestCraft's spice leaf, tea leaf and
    nettles) into Dried Herbs, 1 minute;
  - kelp into Dried Kelp, 1 minute.
- With HarvestCraft 2 Food Extended, grapes dry into its Raisins instead of Dried Fruit, so its
  raisin recipes work. With Food Core, raw beef, chicken, pork, mutton, rabbit and fish dry into its
  Jerky in 3 minutes.
- Drying is twice as fast in a hot, dry biome (desert, badlands, savanna) and again faster over
  heat: a lit campfire, fire or magma block one or two blocks below. Up to 3x in all.
- Rain or snow falling on it pauses drying. Under a roof it keeps going.
- Hoppers can lay things on it and take the dried goods off. Comparators read how many are dry.
  Broken, it drops what is on it.
- Granola Bar: 2 Dried Grain, a Dried Fruit and a honey bottle make 3. Fills 6.
- Herbal Tea: 2 Dried Herbs, sugar and water (in HarvestCraft's pot when Food Core is there,
  otherwise with a water bucket). Gives Regeneration for 10 seconds.
- Recipe: string over wooden slabs on sticks (`SSS` / `WWW` / `R R`), unlocked by any crop.

### Butchery Block

A chopping block of end-grain wood on spruce legs, for cutting meat into better pieces. It uses
vanilla pigs, cows and sheep: their porkchops, beef and mutton.

- Right-click with raw pork, beef or mutton to lay it on the block (up to 16 of one kind,
  `butcheryBlockCapacity`); hoppers can lay it on too. The top pieces show on the block. Right-click
  with an empty hand to take it all back.
- Right-click with a Cleaver (2 chops a swing) or any axe or knife (1 chop;
  `reikosfarming:butchering_tools`, with HarvestCraft's `c:tools/knife`) to chop. When a piece has
  had its chops it's cut up, the cuts pop out on top, and the tool wears by one.
- Cuts (`reikosfarming:butchering` recipes, so data packs can add more): a porkchop (4 chops) gives
  2 Raw Bacon and Raw Ribs, and half the time a Sausage Casing and Ground Meat; beef (4) gives a Raw
  Ribeye, Raw Ribs and Ground Meat; mutton (3) gives 2 Raw Lamb Chops, and half the time a Sausage
  Casing and Ground Meat.
- A Sausage Casing and 2 ground meat (`reikosfarming:sausage_meats`, also `c:groundmeats`) make 2
  Raw Sausages.
- Everything cooks: Cooked Bacon, Roast Ribs, Ribeye Steak (9 hunger), Cooked Lamb Chop, Cooked
  Sausage. Bacon, ribs and sausages hang in the Smokehouse for Smoked Bacon, Smoked Ribs and Smoked
  Sausage.
- With HarvestCraft Food Core, its Ground Pork, Ground Beef and Ground Mutton come off the block
  instead of Ground Meat, and with Food Extended raw sausages cook into its Sausage. The cuts are in
  HarvestCraft's tags (`c:rawpork`, `c:rawbeef`, `c:rawmutton`, `c:cookedpork`, `c:sausage` and so
  on), so its bacon and steak dishes take them.
- The Cleaver is a heavy iron weapon too (like an axe, slow). Recipe: two iron ingots over two iron
  ingots on a stick. The block: three logs over two sticks on each side.

### Tanning and leatherwork

Leather the old way: a hide off the animal, scraped on a rack, soaked in a vat, and dried.

- **Raw Hides**: cows, water buffalo, mooshrooms, horses, donkeys, mules, llamas and goats
  (`reikosfarming:hide_animals`) leave one Raw Hide when they die grown, in place of any leather.
  Turn `rawHides` off to keep vanilla's leather drops.
- **Tanning Rack**: two posts and two bars laced with string. Right-click it with a Raw Hide to lace
  it in, then with a **Fleshing Knife** to scrape it (four strokes; the knife wears by one each).
  Right-click with an empty hand to take the Scraped Hide down (sneak to take any hide down).
- **Tanning Vat**: a hooped wooden tub holding four hides. Fill it with a water bucket (or a fluid
  handler), then stir in its agent:
  - **Garden Lime** or **Wood Ash** (`reikosfarming:tanning_limes`) makes **lime water**, two
    strength a handful. It takes the hair off a Scraped Hide: a **Dehaired Hide**.
  - **Tanbark** (`reikosfarming:tanbarks`), one strength a piece, makes **tan liquor**. It tans a
    Dehaired Hide into a **Tanned Hide**, or a Scraped Hide, hair and all, into a **Tanned Pelt**.
    Strip an oak, dark oak, spruce, birch, acacia or mangrove log with an axe for Tanbark
    (`reikosfarming:tanbark_logs`, `tanbarkChance`).
  - Each hide takes `vatSoakMinutes` (4) and uses one strength; a spent vat stops until you stir
    more in. Liquors don't mix, and plain water does nothing. Right-click with an empty hand to take
    out what's done (sneak for every hide). An empty bucket empties a vat with no hides in it.
- Lace a Tanned Hide or Tanned Pelt back into the rack to dry for `hideDryingMinutes` (5), out of
  the rain (rain pauses it). A Tanned Hide dries into **3 leather** (`leatherPerHide`), a Tanned
  Pelt into a **Hide Rug**, a flat pelt to lay on the floor. A Raw Alligator Hide goes straight into tan
  liquor and dries into 2 Alligator Leather (see [Alligators and Nest Mounds](#alligators-and-nest-mounds)).
- Hoppers fill the vat and the rack and take finished leather, hides and rugs out of them, and both
  give a comparator signal for how much is done.
- **Leather goods**:
  - a **Saddle**: leather over leather, an iron ingot and leather, over two iron nuggets;
  - a **Harness** for a tame, grown horse, donkey or mule (`reikosfarming:harness_animals`). It
    walks a [Mill Sweep](#mill-sweep) and pulls a [Farm Wagon](#farm-wagon), a
    [Horse Plough](#horse-plough), [Harrow](#horse-harrow) or [Seeder](#horse-seeder) 25% faster
    (`harnessBoost`). Sneak and use shears to take it
    off; it drops if the animal dies.
  - a **Leather Apron**, worn on the chest: leather armour's protection, it takes half off burns
    from flames, campfires and magma (`reikosfarming:apron_guards`, `apronFireProtection`) and lets
    you reach into a hot Stone Hearth Oven without a Bread Peel. It dyes like leather armour.
  - a **Tool Belt**: click up to six tools onto it in your inventory, like a bundle
    (`reikosfarming:tool_belt_tools`). Carried anywhere in your inventory, it hands you the right
    tool when you start breaking a block with an empty hand or a tool that's worse for the job, and
    puts the one you held back on the belt.
- Recipes: the rack, sticks round a string (`S S` / `STS` / `S S`); the vat, two iron ingots over
  planks (`I I` / `P P` / `PPP`); the Fleshing Knife, a stick, an iron ingot and a stick (`SIS`);
  the saddle `LLL` / `LIL` / `N N`; the harness, leather, an iron ingot and leather over leather and
  leather over string, leather and string (`LIL` / `L L` / `SLS`); the apron, two strings over six
  leather (`S S` / `LLL` / `LLL`); the Tool Belt, leather, an iron nugget and leather over two
  leather (`LNL` / `L L`).

### Smokehouse

A little wooden shed on stone legs, with a slatted door and a brick chimney, that stands over a
campfire and slowly smokes meat and fish into food that keeps you going much longer.

- Put it on top of a lit campfire (or soul campfire), or one block above one
  (`reikosfarming:smokehouse_smoke_sources`). With no lit fire under it nothing smokes; nothing is
  lost either. Smoke rises from the chimney while it works. Over a lit
  [Charcoal Brazier](#woodlot-and-charcoal) it smokes half as fast again.
- Right-click with raw meat or fish to hang it on a hook; it holds six, and they show through the
  bars of the door. Right-click with an empty hand to take the smoked food down, or sneak to take
  everything down. Empty-handed, it also says how long is left.
- What smokes into what (`reikosfarming:smokehouse` recipes, so data packs can add more):
  porkchop into Smoked Ham, beef into Smoked Brisket, and chicken, mutton and rabbit into Smoked
  Chicken, Mutton and Rabbit, 2 minutes each; cod and salmon (from a Fish Feeder pond too) into
  Smoked Cod and Smoked Salmon, and any other raw fish in `c:foods/raw_fish` (tropical fish, other
  mods' fish) into Smoked Fish, 1.5 minutes. Pufferfish stays out. Raw trout from a fish farm
  smokes into Smoked Trout, and the Butchery Block's raw bacon, ribs and sausages into Smoked Bacon,
  Smoked Ribs and Smoked Sausage.
- Nothing spoils in Minecraft, so "long-lasting" means filling: smoked food fills as much as its
  cooked form and keeps you full about half as long again or more (saturation 1.0 to 1.2, like a
  golden carrot). Smoked Ham fills 8 with 19.2 saturation, against a cooked porkchop's 12.8.
- Smoked meat and fish are in `c:foods/cooked_meat` and `c:foods/cooked_fish`, keep in Produce
  Crates, and Smoked Ham is in `c:cookedpork`, which some HarvestCraft recipes ask for.
- Hoppers and pipes can hang things in it and take the smoked food out. Comparators read how much
  has smoked. Broken, it drops what hangs in it.
- Recipe: a brick over a chain between planks, on planks (` B ` / `PCP` / `PPP`), unlocked by a
  campfire, raw meat or raw fish.

### Woodlot and charcoal

Wood without felling trees, and a kiln that turns it into charcoal for hotter fires.

- **Coppicing**: right-click a sapling with an axe to cut it back to a **Coppice Stool**
  (`coppicing`), for oak, spruce, birch, jungle, acacia, dark oak, mangrove (a planted propagule)
  and cherry. Instead of one trunk it sends up a ring of shoots, then whips, then a crown of leafy
  poles taller than you: four stages in about a day in the light (`coppiceGrowthChance`; bone meal
  and greenhouses hurry it). Right-click the grown poles with an axe to cut them for 3 to 5
  **Firewood**, a log of its wood and up to 2 sticks
  (`reikosfarming:gameplay/coppice/<wood>` loot tables), and the stool grows them again for as long
  as you keep cutting. Broken, a stool gives itself (and its poles if they were grown), to plant
  elsewhere on dirt.
- **Firewood** burns in a furnace for 2 items (a plank burns for 1.5). Placed, it stacks into a
  woodpile, 4 to a row and 16 to a block, lying the way you face; sneak to place a new pile beside
  one. Woodpiles burn like planks. Three Firewood under a coal or charcoal and three sticks make a
  campfire.
- **Charcoal Kiln**: a steel ring kiln with a lid and two chimneys. Right-click with logs, Firewood
  or bamboo blocks to stack them in, up to 32 pieces (`kilnCapacity`), then light it with flint and
  steel (or a fire charge, or a dispenser). It needs no fuel: the load smoulders for 2 minutes
  (`kilnBurnTime`) with smoke rising from the chimneys, then chars through and goes out. A log or
  bamboo block makes a charcoal, two Firewood make one (an odd piece is left for next time), and
  every 8 pieces leave a **Wood Ash** (`kilnWoodPerAsh`, at least one a load). Right-click with an
  empty hand to take the charcoal and ash out, or sneak to take back wood that hasn't burned. It
  won't light with too little in it, or with no room left for the charcoal, and takes no more wood
  while it burns. Recipes are `reikosfarming:charring`, so data packs can add more. Hoppers and pipes
  put wood in while it's cold and take the charcoal and ash out; comparators read the charcoal.
  Recipe: `ITI` / `I I` / `ICI`, iron ingots round an iron trapdoor lid and a campfire.
- **Charcoal Brazier**: an iron basket on legs that burns charcoal (`reikosfarming:brazier_fuels`,
  also other mods' charcoal blocks), up to 16 (`brazierCapacity`), each for 2 minutes
  (`brazierBurnTime`). Right-click with charcoal to fill it and with flint and steel to light it;
  a shovel puts it out and keeps what's left; sneak with an empty hand to take the charcoal out.
  It goes out when the last piece burns away. Lit, it's a hotter fire under a Smokehouse, Sap
  Boiler, Brew Kettle or Copper Still: they work half as fast again (`brazierHeatBonus`). It also
  heats a Drying Rack and, like a furnace, spoils a root cellar. Standing on it burns. Recipe: iron
  bars in a basket (`B B` / `BBB`) on two iron ingot legs (`I I`).
- **Charcoal in a stove**: a Canning Stove or Bakery Oven works a quarter faster while charcoal
  (`reikosfarming:hot_fuels`) burns in its firebox (`charcoalStoveBonus`) than on wood or coal.
- **Wood Ash**: right-click a crop (or the farmland under it) to dust it and the crops round it
  (3×3): bugs are dusted off and kept off for half a day (`woodAshProtectTime`). It doesn't cure
  blight. Four Fertilizer round a Wood Ash make 4 Yield Fertilizer, and ash composts.

### Willow and basketry

Willow coppiced for withies, woven into baskets, a hamper and a chair, and an Egg Basket that keeps
eggs fresh.

- **Willow Cuttings** turn up in the grass of swamps and riverbanks, 1 time in 20 (`wildWillowChance`;
  the `reikosfarming:wild_willow_biomes` biome tag), and wandering traders sell them. Plant one on dirt,
  farmland or mud: it becomes a **Willow Stool** that shoots up withies in three stages
  (`willowGrowthChance`), but only with water within four blocks or mud under it. Bone meal hurries
  it. Cut the grown withies with shears or an axe for 5 to 8 **Willow Withies**, and now and then a
  cutting; the stool grows again. Broken, it gives back its cutting.
- **Wicker Basket**: 9 slots, and it keeps what's in it when you pick it up, like a shulker box, though
  it won't take another basket or a shulker box. What's in it shows in the top. Hoppers use it.
- **Wicker Hamper**: a lidded hamper that holds as much as a chest; broken, it spills what's in it.
- **Wicker Chair**: right-click to sit in it.
- **Eggs go off**: an egg keeps 7 Minecraft days (`eggFreshDays`, 0 turns this off; the
  `reikosfarming:eggs_go_off` item tag, `#c:eggs`), then turns into a **Rotten Egg** in your inventory
  or a chest you open. Its tooltip says how long it has left. Rotten Eggs can be thrown (whoever they
  hit feels queasy) or composted.
- **Egg Basket**: holds 4 stacks of eggs, and they never go off in it, carried or set down. Right-click
  a Nesting Box, Duck House or Quail Cage (the `reikosfarming:egg_nests` block tag) with it to gather
  all their eggs at once. Set down, right-click it with eggs to put them in, or with an empty hand to
  take a stack out; hoppers use it too.
- Recipes, all of withies: `W W` / `W W` / `WWW` a Wicker Basket, `WWW` / `W W` / `WWW` a Wicker
  Hamper, `W  ` / `WWW` / `W W` a Wicker Chair, and `W W` / `WHW` with wheat an Egg Basket. Withies,
  the hamper and the chair burn as fuel; cuttings, withies and Rotten Eggs compost.

### Vineyard: Grape Trellis, grapes and the Wine Press

Grape vines that climb wooden trellises and come back every year, and a press that squeezes
grapes and other fruit into juice.

- Grape Trellis: a wooden lattice. Stand it on dirt, grass or farmland and stack more on top (it
  turns to face you, or to match the one below). Four sticks in an X (`S S` / ` S ` / `S S`) make 4.
- Planting: right-click the bottom trellis with grapes (red or green). The vine grows in 4 stages
  in light 9 or brighter and climbs into the empty trellises stacked above it, so one planting
  fills a whole column. Bone meal grows it a stage.
- Picking: right-click ripe grapes for 2 or 3; the vine stays and ripens again. Sickles, the
  [Auto-Harvester](#auto-harvester) and the Farm Tractor's harvester pick them too. Grapes come
  out silver or gold like other crops.
- The vine is fed from its foot: Growth, Quality or Yield Fertilizer (or [Compost Tea](#compost-tea))
  in the farmland under the bottom trellis works for the whole column. Sprinklers, greenhouses and bees
  speed it up. Farmland under a trellis stays farmland.
- Shears cut a vine off its trellis (dropping ripe grapes), and the vine above it withers.
  Breaking a trellis brings down the ones stacked on it.
- Getting grapes: wild vines (the ones in jungles and swamps) drop a red or green grape 1 time in
  10 when broken (`wildGrapeChance`). With HarvestCraft 2 Crops, its grapes and grape seeds plant
  vines too, and vines give HarvestCraft's grapes, so there's only one kind of each in the game.
- Wine Press: a wooden tub with an iron screw. Right-click with fruit to fill it (up to a stack),
  then turn the screw: right-click with an empty hand, power it with a redstone pulse, or jump on
  it to tread the fruit. Every 4 turns (`winePressTurns`) the plate comes down and squeezes 3
  fruit into 2 juice. Right-click again to take the juice; sneak to take everything out. Hoppers
  put fruit in and take the juice out; comparators read how much juice is waiting.
- What it presses (`reikosfarming:pressing` recipes, so data packs can add more):
  - red and green grapes into Grape Juice and Green Grape Juice, or HarvestCraft 2 Food
    Extended's grape juices when it's installed (so its recipes that use them work);
  - with Food Core: apples, carrots, chorus fruit, glow berries, melon slices and sweet berries
    into its juices;
  - with Food Extended: its 43 fruit juices, from apricots to tamarind.
- Recipe: logs and an iron ingot over a plank tub (`LIL` / `P P` / `PPP`), unlocked by grapes or fruit.
- Grape juice ferments into Red and White Wine in a [Fermentation Crock](#fermentation-crock).

### Beeswax and Beeswax Candles

Honeycomb from an Apiary (or any beehive) melts down into Beeswax.

- Smelt honeycomb in a furnace, smoker or on a campfire for one Beeswax.
- Beeswax waxes copper blocks and signs the same way honeycomb does, so a hive's comb can be kept
  for candles without losing that use.
- A string over Beeswax makes two Beeswax Candles. They work like vanilla candles: up to four on a
  block, lit with flint and steel, put out by hand or water, and one can go on a cake.
- Rubbed on a fresh Cheese Wheel, Beeswax seals it so it ages twice as fast (see below).
- Honey bottles are already in `c:honey`, so the Apiary's honey goes into every HarvestCraft
  recipe that takes honey (Honey Muffins and the rest) without any change.

### Wildflower meadows and flavoured honey

Wildflower Seed Mixes sow meadows that feed bees, and the flowers round a hive flavour its honey.

- Five wildflowers: **White Clover**, **Lavender**, **Heather**, **Buckwheat** and **Fireweed**.
  Each grows wild in its own biomes (biome tags `reikosfarming:has_wild_<flower>`), goes in a flower
  pot, makes a dye (white, purple, magenta, pink, red) and counts as a small flower for bees.
- Two of a wildflower and wheat seeds make two of its **Seed Mix**; any three small flowers and
  wheat seeds make three **Meadow Seed Mix**, which sows a bit of everything (the five wildflowers
  and six vanilla ones). Wandering traders sell mixes too.
- Right-click grass or dirt with a mix (or fire it from a dispenser): sprouts come up on the open
  ground round about (`seedMixRadius` 2, each spot `seedMixChance` 50%) and bloom over time
  (`wildflowerBloomChance`) or with bone meal.
- A hive looks at the flowers within 8 blocks. With at least 6, its honey has a flavour: the flower
  that makes up at least half of them, or **Wildflower Honey** from a mix. A glass bottle (by hand
  or from a dispenser) draws that honey from an Apiary or any beehive, and Hive Frames filled there
  carry it (they drain into that honey). Block tags `reikosfarming:honey_flavors/<flavour>` say which
  flowers make what; vanilla sunflowers and this mod's ripe sunflowers make **Sunflower Honey**,
  citrus trees in blossom **Citrus Blossom Honey**.
- With 12 or more flowers an Apiary stands in a **meadow**: a wild bee moves in sooner, and bees
  sometimes bring back twice the nectar (`meadowHoneyChance` 25%).
- What each honey does when drunk: Wildflower heals a little, Clover is more filling, Lavender
  settles nausea and tipsiness (and hangovers), Heather gives Resistance, Buckwheat Absorption,
  Fireweed Fire Resistance, Sunflower Haste and Citrus Blossom Speed.
- Flavoured honeys are in `c:honey` and `c:drinks/honey`, so HarvestCraft's honey recipes take them;
  this mod's recipes that took a honey bottle take any (tag `reikosfarming:honey_bottles`). Each makes
  three sugar, and four make a honey block.

### Beekeeper's smoker and suit

- **Bee Smoker.** Load it with sticks, paper, wheat or dried kelp (`reikosfarming:smoker_fuel`) by
  clicking them onto it in your inventory; each piece is eight puffs, up to 64. Right-click to puff
  smoke where you aim: bees within 4 blocks (`smokerRadius`) calm down and won't pick a target for a
  minute (`smokerCalmTime`), and a smoked Apiary, beehive or bee nest acts as if it were over a
  campfire, so taking honey or comb, or breaking it, doesn't anger its bees and they stay inside.
  Recipe: iron, coal and leather over planks (` I ` / `ICI` / `PLP`), unlocked by honeycomb.
- **Beekeeper's Veil, Jacket and Trousers**, sewn at the Sewing Table from cloth and thread. Each
  piece stops some stings (40%, 35% and 25%); the whole suit stops every one.

### Bumblebees and mason bees

Two wild bees that work where honeybees won't.

- **Honeybees stay out from under glass.** A crop under Greenhouse Glass or in a shut Cold Frame is no
  longer pollinated by honeybees, their hives or Apiary queens' colonies (`honeybeesUnderGlass`, off by
  default, puts them back to work there). Bumblebees and butterflies still pollinate there.
- **Bumblebees** come on cool and mild days (biomes no warmer than 1.0), drizzle or not, to open
  ground with `insectFlowers` flowers in a 5x5 patch, up to `wildBeeLimit` (3) of each kind near each
  player. One in five (`bumblebeeQueenChance`) is a queen, half as big again. A Bug Net catches them as
  Bumblebees or Bumblebee Queens. A bumblebee flying about pollinates like a honeybee.
- **Bumblebee Box** (slabs over planks round wool, `SSS` / `PWP` / `PPP`). Right-click a Bumblebee
  Queen into it to start a colony. Every `bumblebeeBroodTime` (2 minutes) she raises a worker, up to
  `bumblebeeMaxWorkers` (8), while something is in flower within `bumblebeeRadius` (8) blocks; when
  nothing is, she lives on the box's sugar water: right-click Sugar (two feeds each) or a honey bottle
  (four, and the bottle comes back) onto it, up to 16 feeds. With nothing to eat a worker dies off
  each brood, and then the queen starves. Caught Bumblebees join a colony with room. A colony with
  workers pollinates every crop within `bumblebeeRadius`, under glass or not, and sends up to three
  foragers out on fine days. Right-click with an empty hand to see how it's doing.
- After `bumblebeeColonyLife` (two days) the colony ends, leaving young queens: one for every three
  workers, up to three (one if it has just two, none with fewer). Sneak-right-click with an empty hand, or a
  hopper below, takes them out for new boxes; a hopper can feed it Sugar. A broken box keeps its
  colony. A comparator reads the workers (15 with queens waiting). Wandering traders sometimes sell
  a Bumblebee Queen.
- **Buzz pollination.** Tomatoes, peppers, eggplants, blueberries, cranberries, kiwis and strawberries
  (`reikosfarming:buzz_pollinated`: the mod's hot peppers and strawberries, and HarvestCraft's) set an
  extra fruit at harvest half the time (`bumblebeeFruitSetChance`) with bumblebees about.
- **Mason bees** are solitary spring bees for orchards and early flowers. Wild ones come on dry days
  in mild biomes (0.3 to 1.0 warm). A **Mason Bee House** (slabs over planks round a bamboo cane,
  `SSS` / `PBP` / `PPP`) hangs on a wall, facing out from the face you click, and holds six **Nesting
  Tubes** (three paper or sugar cane in a column make six). Put in Mason Bees you caught or Mason Bee
  Cocoons, which hatch after `masonBeeHatchTime` (a minute); a bee lives `masonBeeLifespan` (a day).
- On dry days, with something in flower within `masonBeeRadius` (6) and mud, muddy mangrove roots or
  clay within 4 blocks (`reikosfarming:mason_bee_mud`), the bees wall up a tube with mud for each
  `masonBeeNestTime` (5 minutes) of a bee's work. A sealed tube ripens after `masonBeeCocoonTime`
  (10 minutes): sneak-right-click with an empty hand, or a hopper below, takes a ripe one out as a
  Sealed Nesting Tube, which opens (right-click) to three Mason Bee Cocoons
  (`masonBeeCocoonsPerTube`). Left in twice as long, its bees hatch in the house and chew the tube up.
  Broken, a house drops its tubes and cocoons; tubes still being filled come out empty.
- Mason bees pollinate within `masonBeeRadius`, though not under glass, and give **orchard blossoms**
  (citrus pots, strawberries, mulberry and sweet berry bushes, hedges, and HarvestCraft's fruit trees
  and berry bushes: `reikosfarming:orchard_blossoms`) a much bigger boost: half their failed growth
  rolls (`masonBeeOrchardChance`). Small flowers round a lived-in house seed themselves now and then
  (`masonBeeFlowerTime`, a minute, up to `masonBeeFlowerLimit` 24 in reach). Wandering traders
  sometimes sell cocoons.

### Butterflies and fireflies

Garden insects drawn to flower beds.

- **Butterflies** (Monarch, Cabbage White, Common Blue, Brimstone and Peacock) come on fine days to
  open ground with at least `insectFlowers` (3) flowers in a 5x5 patch (block tag
  `reikosfarming:butterfly_flowers`), in biomes at least `insectMinTemperature` (0.5) warm that don't
  snow. Every five seconds a spot near each player has an `insectSpawnChance` (25%) to draw one, up to
  `butterflyLimit` (6) within 32 blocks. They flit from flower to flower and perch a while; walk up on
  one without sneaking and it takes off. Wild ones leave at night or in the rain.
- Butterflies **pollinate** crops within `pollinationRadius` like bees do (`butterflyPollination`),
  which also counts toward Flavor in heirloom seed.
- **Fireflies** come out on warm, clear nights over flowers and long grass
  (`reikosfarming:firefly_plants`), up to `fireflyLimit` (12), blinking yellow-green, and are gone by
  morning. `butterflies` and `fireflies` turn either off.
- A **Bug Net** (string and a stick, ` SS` / ` SS` / `R  `, 128 uses) catches either: swing it at one,
  or right-click while looking at one within 4 blocks. Caught insects are items; right-click a block
  or the air to let one go. One you let go stays round that spot for good, day and night, so they
  can live in a greenhouse.
- Three fireflies in a glass bottle make a **Firefly Jar**, a light-12 lantern that stands or hangs
  and can be waterlogged. Right-click it with an empty hand to let the fireflies out and get the
  bottle back.

### Ladybugs, dragonflies, praying mantises and crickets

More garden insects, that come and go the way butterflies do (`insectSpawnChance`, `insectMinTemperature`), are caught in the
same Bug Net, and stay where they're let go. `gardenBugs` turns them off.

- **Ladybugs** (seven-spot, harlequin, yellow and pine) come to crops and flowers by day, up to `ladybugLimit` (6), and
  **praying mantises** (green, brown, and in the jungle and cherry groves, orchid), up to `mantisLimit` (2), to thick greenery.
- **Pest control**: each eats the pests off crops within 8 blocks (`gardenBugRadius`), up to 4 a day (`gardenBugAppetite`), and
  each one near a crop by day has a 40% chance (`gardenBugPestChance`) of eating new pests before they settle.
- **Bug Hotel** (three wooden slabs over bamboo, wheat and a log, over three planks): up to six ladybugs and mantises move in
  and stay for good. Ones already about move in by themselves, and each minute of a dry day one may check in
  (`bugHotelArrivalChance`, 0.3). Right-click it to see who's staying.
- **Dragonflies** (emperor, scarlet, gold-ringed and emerald) dart over open water by day, up to `dragonflyLimit` (5), stop dead
  in the air, and sit on reeds and lily pads. They catch the flies off livestock within 14 blocks.
- **Crickets** (field, house and bush) sing in the grass on warm nights, up to `cricketLimit` (5), faster the warmer it is. When
  a monster comes within 10 blocks, or someone walks up without crouching, they go quiet.
- **Cricket Cage** (string over bamboo, a cricket and bamboo, over three bamboo): stands or hangs, and sings at night. With a
  monster within `cricketCageRadius` (8) blocks it falls silent and gives a full redstone signal.
- An empty hand held out to a ladybug that's sitting still brings two minutes of Luck. A mantis turns its head to watch you, and
  rears up with its wings spread if you crowd it without crouching.

### Flower farming: cut flowers and the Florist's Bench

Six flowers grown on farmland for cutting: **Dahlia** (red), **Marigold** (orange), **Lily** (white),
**Carnation** (pink), **Delphinium** (blue) and **Sweet Pea** (purple).

- Picking a wild flower of the same colour now and then gives a Dahlia Tuber, Lily Bulb or seeds
  (`wildCutFlowerSeedChance` 8%, block tags `reikosfarming:gives_<flower>_seeds`); wandering
  traders sell them too. Each bloom makes a dye, and bees follow it like any flower.
- Cut a plant in full bloom with **shears** for three blooms: it goes back to buds and flowers
  again. Right-click with an empty hand (or a sickle) harvests and replants it like any crop.
- The **Florist's Bench** (string, paper, wooden slabs and fences): right-click with flowers to lay
  out up to six (cut flowers or any vanilla flower), then with paper or string to tie a **Bouquet**
  of three or more, or with vines or leaves to make a **Wreath** of four or more. Both are drawn in
  their flowers' colours (data map `reikosfarming:flower_color`). An empty hand takes the last flower
  back.
- Give a bouquet to a villager (right-click) for good gossip about you (cheaper trades), once a day
  each. A lovely bouquet, five flowers or more of three kinds, also wins a good word they never forget.
- A **Flower Vase** (bricks) holds a bouquet or a single flower. Wreaths hang on walls.
- The **Flower Press** takes up to four of one flower and presses them in half a day
  (`flowerPressTime` 12000 ticks) into **Pressed Flowers**, and a **Flower Frame** hangs on a wall
  with up to three.

### Butter Churn

A wooden churn with a dasher, for turning milk into butter.

- Right-click with a milk bucket to pour it in (you get the bucket back); it holds four buckets.
  Then right-click with an empty hand to plunge the dasher. Eight plunges churn one bucket into
  two Butter, which go straight into your hand. A redstone pulse plunges it too.
- Each churned bucket leaves two bottles of **Buttermilk** behind (`buttermilkCapacity`, 8 in the
  churn; more runs off). Draw it off with a glass bottle, or let a hopper put empty bottles in:
  it fills them and hands the full ones back out the bottom.
- With HarvestCraft 2 Food Core it churns Food Core's own Butter, so HarvestCraft's many butter
  recipes (`c:butter`) take it. Without Food Core it churns this mod's Butter, which is in
  `c:butter` as well. Churning is the `reikosfarming:churning` recipe type, so data packs can add
  more (each recipe says how many plunges it needs, and how much buttermilk it leaves).
- Hoppers and pipes pour milk in and take butter and empty buckets out. Comparators read how
  much butter is waiting. Broken, it spills its milk.
- Recipe: a stick over a planks bucket (` R ` / `P P` / `PPP`), unlocked by a milk bucket.

### Cheese Press and cheese wheels

A wooden press with an iron screw that makes whole wheels of cheese to age.

- Pour in four buckets of milk and it presses them into a fresh Cheese Wheel in a minute
  (`cheesePressTime`). Right-click with an empty hand to take the wheel out, or to see how long
  is left. Hoppers fill it and take the wheel out; comparators read how full it is.
- Put the fresh wheel down on a solid block and it ages through four stages into an Aged Cheese
  Wheel: about one Minecraft day in a bright room (`cheeseAgingChance`). It ages twice as fast in
  a dark cellar (light 7 or less, `cheeseCellarMaxLight`; open sky counts as bright), and twice
  again sealed with Beeswax, and twice again in a [root cellar](#root-cellar). Right-click a wheel
  with an empty hand to see its stage, how long is left and what would speed it up.
- Right-click an Aged Cheese Wheel with an empty hand to cut a slice of Aged Cheese; a wheel has
  four. Aged Cheese fills 4 and is in `c:cheese`, so HarvestCraft's cheese recipes (Grilled
  Cheese and many more) take it.
- Broken, a wheel keeps its stage and wax, and a cut wheel drops its slices.
- Recipe: sticks and an iron ingot over planks (`RIR` / `R R` / `PPP`), unlocked by a milk bucket.

### Cultured dairy: yogurt, kefir and sour cream

Milk cultured in a [Fermentation Crock](#fermentation-crock), with no water in it.

- The crock takes **bottles** of milk (`reikosfarming:culturing_milk`: Milk Bottles and Goat Milk
  Bottles from the [Milking Machine](#milking-machine), or a bucket poured into four bottles;
  HarvestCraft's Fresh Milk too). Eight at a time, like anything else in the crock.
- **Yogurt** wants warmth (`reikosfarming:ferments_warm`, `yogurtNeedsWarmth`): a lit campfire,
  furnace, smoker or Bakery Oven beside the crock, or a hot biome. Cold, it waits and says so,
  keeping its progress. Plain milk takes four minutes. A Yogurt kept back from the last batch in
  the seasoning slot cultures the next in one, and isn't used up. With HarvestCraft Food Core the
  crock makes its Yogurt (`c:yogurt`), for HarvestCraft's yogurt dishes and fruit yogurts.
- **Kefir Grains** culture milk into **Kefir** anywhere, in a minute. They aren't used up either,
  and grow by one each batch, up to a stack. Farmers (apprentice) and Wandering Traders sell them.
- A bottle of Buttermilk sours a crock of milk into **Sour Cream** (`c:cream`) in two minutes.
- Buttermilk and Kefir are drinks (`c:drinks/buttermilk`, `c:drinks/kefir`) that give their bottle
  back and chill in an Ice Box. Kefir settles Hunger and Nausea and cures a
  [hangover](#hangovers); Yogurt settles Hunger. They show in the Almanac's Brewing chapter.
- Dishes: **Honey Yogurt** (yogurt and a honey bottle), **Loaded Baked Potato** (baked potato,
  sour cream and cheese), **Smoked Salmon Bagel** (a bagel, smoked salmon and sour cream). The
  Bakery Oven bakes Buttermilk, flour and butter into four **Buttermilk Biscuits**.
- Yogurt, sour cream and the bottles sit on Pantry Shelves.

### Sourdough

A starter you feed and keep alive, for loaves, bagels and pretzels.

- **Sourdough Starter**: a glass jar, flour and water (a water bucket, or HarvestCraft's Fresh
  Water), shapeless. Set it on a counter. Right-click it with flour (`reikosfarming:starter_food`)
  to feed it once it has risen from the last feed (`sourdoughRiseTime`, 4000 ticks). A new
  starter wakes after three feeds (`sourdoughWakeFeedings`).
- Risen and bubbly, it gives a scoop of **Levain** to an empty hand. Fed ten times
  (`sourdoughEstablishedFeedings`) it's established and gives two scoops a rise.
- Left a day unfed (`sourdoughHungryTime`) it turns hungry, with grey hooch on top, and gives
  nothing until it's fed. Left five days (`sourdoughNeglectDays`, 0 = never) it goes moldy and
  dies; broken then, it gives back the jar. A [root cellar](#root-cellar) or a snowy biome slows
  it to a quarter, to keep it while you're away.
- You can see how it's doing: the paste rises and falls in the jar, bubbles when risen, and
  right-clicking it says how long it has. Comparators read it (15 risen, 0 dead).
- Name it in an anvil. Picked up, it keeps its name and how it's doing.
- Hoppers can feed it flour and take its levain.
- The Bakery Oven bakes Levain and two flour into two **Sourdough Loaves**, with seeds
  (`reikosfarming:bread_seeds`: sunflower, pumpkin, flax or HarvestCraft sesame) into **Seeded
  Sourdough**, with cheese into **Cheese Sourdough**. Levain, flour and sugar make three
  **Bagels**, Levain, flour and butter three **Soft Pretzels** (HarvestCraft Food Core's own Soft
  Pretzel when it's loaded). The loaves are in `c:bread` and `c:foods/bread`, so HarvestCraft's
  toast and sandwiches take them, and so does [kvass](#kombucha-and-kvass).
- A starter keeps count of its health: each feed on time adds to it, and feeding it hungry halves
  it. Its Levain comes out bronze from 6 (`sourdoughBronzeVigor`), silver from 12 and gold from 24.

### Proofing and bread quality

Dough rises before baking, and bread comes out bronze, silver or gold.

- **Proofing Basket**: a coil of sugar cane or bamboo (`C C` / `CCC`). Put in up to 8 Dough or
  Levain (`reikosfarming:proofable`) and it rises in 2 minutes (`proofingTime`), twice as fast
  next to a lit oven, furnace or campfire beside or under it (or in a hot biome), a quarter as fast in a
  root cellar or a snowy biome. Dough risen in the warm is **proofed in warmth**; left 6 minutes past risen
  (`proofingOverproofTime`, 0 = never) it **over-proofs** and slumps.
- An empty hand takes the risen dough; sneak to take it early, unrisen. You can watch it rise in
  the basket. Hoppers fill it from any side and take out only risen dough; comparators read how far
  it has risen (15 risen, 4 over-proofed).
- **Oven heat**: the Bakery Oven now heats up over a minute while it burns (`ovenHeatUpTime`,
  faster on charcoal) and cools when it goes out. A gauge under the arrow shows it. Flint and steel
  lights an oven with fuel and keeps it stoked until it's at full heat, so it's hot when the dough
  goes in.
- **Bread quality** (`breadQuality`): bread baked from Dough or Levain earns points for its proof
  (+1 proofed, +2 proofed in warmth, -1 over-proofed), for the quality of what went in (Levain from a
  healthy starter, silver or gold butter, cheese, seeds and the like; plain flour doesn't count) and
  for oven heat (+1 hot, +2 roaring). Loaves a Stone Hearth Oven bakes from dough earn the same
  (+1 for a hot dome, +2 searing), and its Herb and Boule Dough rise in a basket too. 1 point is
  bronze, 3 silver, 4 gold. Better bread fills more, like quality crops. Cakes and batter bake plain.
- **Grain quality** (`grainQuality`): wheat, rye, barley, oats and spelt (this mod's and
  HarvestCraft's, item tag `reikosfarming:quality_grains`) come out of a ripe crop **bronze**
  (`grainQualityBronzeChance`, 25%), silver or gold (the crop quality chances), more often on
  Quality Fertilizer or rich soil. Grain isn't food, so its quality shows as the star until it's made
  into something:
  - The Grain Mill grinds it into flour of the same quality (one quality in the tray at a time).
  - The crafting grid carries it on (a mixin on the crafting menu): dough, bread, cookies and flour
    crafted from grain, flour or dough (`reikosfarming:grain_goods`) take the average of their
    quality, plain 0, bronze 1, silver 2, gold 3 (`reikosfarming:takes_grain_quality` says what can).
    Two gold wheat and a plain one craft silver bread.
  - In the ovens, quality flour and dough count toward bread quality like any other ingredient (plain
    ones still don't), and a bake from quality flour with no dough, like a flatbread, is judged too.

### Grain flours and bread styles

Four more grains for the [Grain Mill](#windmill-and-grain-mill), and the breads the Bakery Oven
bakes from them and from plain dough.

- **Rye**, **Barley**, **Oats** and **Spelt** grow like wheat. Breaking grass or ferns now and then
  drops a grain (`wildGrainChance`, 0.03): rye in taigas, barley in plains, oats in forests, spelt
  in meadows and windswept hills (biome tags `reikosfarming:wild_<grain>_biomes`). Wandering
  Traders sell them too. With HarvestCraft 2 Crops loaded its rye, barley and oats take over: the
  grass and traders give its seeds, and ours stay out of the Almanac. HarvestCraft has no spelt,
  so that one is always ours.
- The Grain Mill grinds each into its own flour: **Rye Flour**, **Barley Flour**, **Oat Flour**
  and **Spelt Flour** (`c:flour/rye` and so on, all in `reikosfarming:grain_flours`), from ours or
  HarvestCraft's grain. They aren't in plain `c:flour`, so they don't stand in for wheat flour.
- All four malt in the Brew Kettle, go into mash for the still, and the Hay Baler and scythes take
  them like wheat.
- In the Bakery Oven: rye flour and dough make 3 **Rye Bread**; rye flour, Levain and sugar bake
  slowly into 2 dark **Pumpernickel**; oat flour, dough and honey make 3 **Oat Loaves**; oat flour
  and butter make 4 **Oatcakes**; spelt flour and dough make 3 **Spelt Loaves**; barley flour and
  cooking oil make 4 **Barley Flatbreads**.
- From plain dough: dough and flour make 3 **Baguettes**; dough, flour and oil 3 **Ciabatta**;
  dough, eggs, butter and sugar 2 **Brioche**; dough, oil and a herb (rosemary, thyme or basil) 2
  **Focaccia**; dough and yogurt 3 **Naan**; dough and oil 2 **Pita**; flour and oil 4
  **Flatbreads**. With HarvestCraft Food Extended loaded the oven bakes its Brioche Buns and Naan
  instead of ours.
- The loaves (rye, pumpernickel, oat, spelt, baguette, ciabatta, brioche) are in `c:bread`, so
  they toast on the [Toaster Rack](#toaster-rack-and-toast), start a sandwich on the [Sandwich
  Board](#sandwich-board-and-sandwiches), and go in HarvestCraft's toast and sandwiches and
  [kvass](#kombucha-and-kvass). Every one of these breads is in `c:foods/bread`.
- They all keep in a Bread Box and go stale outside one, but for the Oatcakes, which keep anywhere
  (`reikosfarming:never_stale`).

### Pastries and sweet breads

Baked in the Bakery Oven, two or four to a batch.

- **Puff Pastry**: dough folded round two butters (`c:dough` and `c:butter`, shapeless), two at a
  time. It bakes with an egg into **Croissants**, with chocolate into **Chocolate Croissants**,
  with jam or jelly and sugar into **Fruit Danishes**, and with cheese and sugar into **Cheese
  Danishes**.
- **Cinnamon Rolls**: dough, butter, ground cinnamon and sugar, four to a batch.
- **Banana Bread**: batter, two bananas and sugar (`c:crops/banana`): this mod's from a [Potted
  Banana Plant](#greenhouse-fruit-strawberries-melons-citrus-and-bananas), or HarvestCraft Trees'.
- **Honey Cake**: two batters, a honey bottle and an egg, baked into a cake you set down and eat a
  slice at a time, like a vanilla cake (seven slices, 3 food each; candles don't go on it). The
  honey bottle comes back.
- With HarvestCraft Food Extended the oven bakes its Croissant, Cheese Danish and Cinnamon Roll
  instead, for its recipes that use them.
- All of them sit on Pantry Shelves, and they're in `c:foods` (the banana bread in `c:foods/bread`).

### Toaster Rack and toast

An iron plate with four wire racks leaning together, for toasting bread over a fire.

- Set it on a lit campfire, a lit furnace, smoker or blast furnace, a Bakery Oven, a Canning Stove,
  a Charcoal Brazier, fire, magma or lava (`reikosfarming:toaster_heat_sources`; a brazier toasts
  faster).
  Right-click with bread to lean a loaf on a side, four at a time; each loaf toasts into two slices
  of **Toast** in 15 seconds. Right-click with an empty hand to take the toast off (sneak to take
  everything off), or to see how long is left.
- Toast left on over the fire for 30 seconds more (`toastBurnTime`, 0 = never) turns to **Burnt
  Toast**. With no fire below, nothing toasts and nothing burns.
- Anything in `c:bread` toasts (`reikosfarming:toastable_breads`), so sourdough and HarvestCraft's
  breads do too. Toasting is the `reikosfarming:toasting` recipe type, for data packs.
- A sandwich leaned on the rack toasts in 10 seconds, keeping its fillings.
- Toast (`c:toast`) is spread with butter for **Buttered Toast**, jam or jelly for **Jam Toast**,
  a honey bottle for **Honey Toast**, or butter, ground cinnamon and sugar for **Cinnamon Toast**.
  With HarvestCraft Food Core the rack makes its Toast, and with Food Extended the cinnamon toast is
  its own.
- Hoppers lean bread on empty sides and take toast off; comparators read how much is done.
- Recipe: two iron bars over an iron nugget, an iron ingot and a nugget (`B B` / `NIN`).

### Sandwich Board and sandwiches

A wooden board with a handle, to build sandwiches on layer by layer.

- Right-click with bread (`reikosfarming:sandwich_breads`: bread, toast, bagels, croissants,
  sourdough and HarvestCraft's breads) to start one, then with up to six fillings
  (`reikosfarming:sandwich_fillings`): cheese, cooked or smoked meat, bacon, sausage, cooked fish,
  vegetables, mushrooms, herbs, pickles, sauerkraut, kimchi, tofu, and HarvestCraft's fried and
  boiled eggs. Right-click with an
  empty hand to close it and take the **Sandwich**; sneak to take the top layer back off.
- A sandwich keeps what went in it, shown in its tooltip, and takes on its fillings' colours. It
  fills as much as its bread and fillings together, one more for each different filling (up to
  three more) and one more for being toasted (20 at most), and brings along any effects its
  fillings have. The more in it, the longer it takes to eat.
- It's named for what's in it: "Aged Cheese and Smoked Ham Sandwich", a **Stacked Sandwich** with
  three or more fillings, a **BLT** (bacon, lettuce and tomato, from HarvestCraft Crops), and
  toasted on the Toaster Rack or made on toast, a **Grilled Cheese**, a **Club Sandwich** (three or
  more fillings, one of them meat) or a "Toasted ..." one.
- Broken, the board drops what's on it.
- Recipe: a wooden slab and a stick (`#S`).

### Spreads and dips

Something to go with bread and toast: hummus, garlic butter, herb butter and olive tapenade.

- **Chickpeas** and **Garlic** are crops: plant them on farmland like potatoes. Wild ones drop from
  grass, chickpeas on savannas and garlic in forests (`wildChickpeaGarlicChance`, 0.03), and
  wandering traders sell them. Chickpeas are a legume for [crop rotation](#crop-rotation).
  **Olives** grow on an olive tree in a [Citrus Pot](#greenhouse-fruit-strawberries-melons-and-citrus).
- **Hummus** (`c:crops/chickpea` x2, garlic, lemon and cooking oil, makes 3), **Garlic Butter**
  (butter and garlic), **Olive Tapenade** (3 olives, garlic and cooking oil, makes 2) and the
  [Herb Butter](#window-boxes-planters-and-kitchen-herbs) are `reikosfarming:spreads`. Garlic
  and herb butter count as butter (`c:butter`) in other recipes.
- On bread: **Hummus Toast** and **Tapenade Toast** (toast and the spread), a **Hummus Plate**
  (hummus and a flatbread: pita, flatbread, barley flatbread or naan, `reikosfarming:dipping_breads`)
  and **Garlic Bread**, baked in the Bakery Oven from a loaf, baguette or stale bread with garlic
  butter (makes 2). Hummus and tapenade go in sandwiches; spreads go on Pantry Shelves.
- With HarvestCraft 2, its chickpeas and garlic grow and drop instead of this mod's (its wild
  seeds come from the grass), and Food Extended's Hummus and Garlic Bread are made instead of ours
  (the hummus by this mod's recipe too, without a cutting board).

### Baker villager

A villager who buys your good bread. A villager without a job who finds a **Bakery Oven** becomes a
Baker, in a white cap and a floury white apron.

| Level | Buys | Sells |
| --- | --- | --- |
| Novice | 2 bronze loaves for 1 emerald | 3 rye, barley, oat or spelt flour for 1 emerald |
| Apprentice | 1 silver loaf for 1 emerald | A Sourdough Starter (bronze levain) for 4 emeralds |
| Journeyman | 1 gold loaf for 2 emeralds | 3 of another of those flours for 1 emerald |
| Expert | 1 gold sourdough bake for 3 emeralds | An established starter (silver levain) for 8 emeralds |
| Master | 1 gold hearth loaf for 4 emeralds | An heirloom starter (gold levain) for 16 emeralds |

- Each offer picks its bread at random, so every Baker wants different things. Only bread that can
  come out of an oven bronze, silver or gold in your game comes up: what the Bakery Oven or the
  Stone Hearth Oven bakes from dough or levain. `reikosfarming:baker_buys` (everything that goes on
  display), `reikosfarming:baker_buys_sourdough` (sourdough loaves, bagels, pretzels, pumpernickel,
  the boule) and `reikosfarming:baker_buys_hearth` (the hearth loaves) narrow it for data packs.
- The flours come from `reikosfarming:baker_flours` (rye, barley, oat and spelt flour).
- The starters are awake, risen and ready for a scoop. Their vigor is just what their levain's
  quality needs (`sourdoughBronzeVigor`, `sourdoughSilverVigor`, `sourdoughGoldVigor`), and the
  silver and gold ones are established, with two scoops a rise. Fed on time, they stay that strong.
- With `breadQuality` off, the Baker buys plain bread instead.

### Bakery shop: Bread Shelves and Bakery Counter

Somewhere to show off and sell what the ovens bake, in every kind of wood.

- A **Bread Shelf** is a baker's rack with two boards sloping up to the back. It holds six stacks,
  three on each board, with the loaves leaning back so they show from across the room.
- A **Bakery Counter** is a glass case on a wooden cabinet, with six stacks in two rows: the back
  row on a raised step, the front row on the floor of the case.
- Both take anything in `reikosfarming:bakery_goods`: bread, pies, cakes, cookies, pastries, toast
  and sandwiches (everything a Bread Box keeps, and more). Right-click a spot to put something
  there, with an empty hand to take it back, and sneaking to take one. Hoppers put goods in and take
  them out, and comparators read how full they are.
- **Selling.** In the daytime, every `bakeryCustomerInterval` ticks (600), a counter with
  something to sell calls over the nearest grown-up villager within `bakeryCustomerRange` blocks
  (16) who hasn't bought anything today. The villager walks over and buys one thing, picked at
  random from the counter and the Bread Shelves within `bakeryShelfRange` blocks (4), and carries
  it home in its inventory, where bread helps a village grow.
- **Prices** are in hundredths of an emerald: `bakeryPricePerHunger` (3) for every hunger point the
  food fills, half as much again for bronze, twice as much for silver and three times for gold. A
  plain loaf of bread fetches 15, a gold one 72; a cake counts as 14 hunger points. A loaf left on
  display until it went stale sells as Stale Bread, and things that aren't food (breadcrumbs) don't
  sell. Every hundred makes an emerald in the till.
- **The till** holds 64 emeralds; a full till stops sales. Right-click the counter with an empty
  hand to empty it (then again to take goods out), or put a hopper under it.
- `bakerySales` turns selling off.
- Recipes: a Bread Shelf from sticks, two slabs and three planks (`RSR`, `RSR`, `PPP`); a Bakery
  Counter from five glass panes, two slabs and a plank (`GGG`, `G G`, `SPS`), each in one wood.

### Farmers' market: the Market Stall

A wooden stall with a striped canopy, where you set the prices and villagers come to buy on market
day.

- **The stall** is two blocks tall: a counter with three stepped rows of goods under a canopy. It
  holds nine stacks of anything villagers buy: crops, fruit and other food, eggs, wool, flowers,
  honeycomb, candles, cheese wheels, yarn, cloth and knitwear (not rotten flesh, spider eyes,
  poisonous potatoes or pufferfish: tag `reikosfarming:not_market_goods`). The goods stand on the
  steps with a paper price tag in front of each. Hoppers fill it from the top or sides.
- **Canopies** come in all 16 colours. Craft one from three wool of a colour, two sticks, two planks
  and a barrel (`WWW`, `R R`, `PBP`), or right-click a stall with a dye to dye it. A broken stall
  keeps its colour.
- **Prices.** Right-click the stall to open it. Each stack has a price card with `-`, `=` and `+`
  buttons (Shift for ×10, Ctrl for ×100), or scroll over the price. `=` goes back to the fair
  price, which follows what the goods are worth on the day. A price stays with its spot while you
  restock it with the same thing; putting something else there starts it at the fair price again.
  Prices show as cash when Reiko's Economy is installed (and its villagers use money), otherwise
  in emeralds.
- **What things are worth**, in hundredths of an emerald: food is worth `marketPricePerPoint` (1.5)
  for each point of hunger and saturation it fills, so a carrot is worth 10 and a loaf of bread 17.
  Bronze is worth half as much again, silver twice as much and gold three times. Cakes count as
  their slices. Bread that went stale is worth what Stale Bread is. Other goods are worth what the
  data map `reikosfarming:market_value` says (`{"price": 8}` for wool), and food listed there is
  worth whichever is more.
- **Buyers.** At the fair price every villager who stops buys one; a quarter off or more is a bargain
  and they buy two at once. Dearer than fair, fewer buy: half of them at twice the price, nobody at
  three times. The price card's colour shows which (green bargain, grey fair, then amber, orange and
  red), and hovering over it says how many sold and how many turned it down today.
- **Market day** comes every `marketDayInterval` days (3), counting the world's first day. From dawn
  to dusk the stall puts up bunting and rings a bell when it opens, and every
  `marketCustomerInterval` ticks (100) it calls the nearest grown-up villager within
  `marketCustomerRange` blocks (32), up to `marketCrowd` (3) at once. Each villager visits
  `marketVisits` stalls (2) a market day and buys up to `marketItemsPerVisit` things (3) a visit,
  carrying them home. If nothing is worth the price, it shakes its head and leaves.
- **The till** is the slot beside the goods: villagers pay into it in emeralds (with change kept as
  credit until it makes another emerald). Take them out, or put a hopper under the stall. A full
  till of 64 emeralds closes the stall until it's emptied. Comparators read how full the stall is.
- What sells is written in the stall owner's **Farm Ledger** under "Sold at Market".
- `marketSales` turns the market off.

### Griddle, Bamboo Steamer and breads from around the world

- **Griddle**: a cast iron plate for the top of a lit campfire, furnace, smoker, Bakery Oven,
  Canning Stove or Charcoal Brazier (`reikosfarming:griddle_heat_sources`, which takes in
  `toaster_heat_sources`). Right-click to lay things on it, four at a time; right-click with an
  empty hand to take off what's done (sneak to take everything off), or to see how long is left.
  It cooks **Masa Dough** (two corn kernels, wood ash and water, three at a time) into two **Corn
  Tortillas**, dough into two **Flour Tortillas**, Soda Bread Dough into two **Soda Farls**, cornmeal
  into two **Johnnycakes** and batter into two **Crumpets**. Recipe type
  `reikosfarming:griddle_cooking`. Recipe: three iron ingots over two nuggets (`III` / `N N`).
- Tortillas (`c:tortilla`) fold round cooked meat or fish and a vegetable into a **Taco**, with
  cheese as well into a **Burrito**, or round two cheeses into a **Quesadilla**.
- **Bamboo Steamer**: woven bamboo tiers that sit on a cauldron of water over a lit fire, up to three
  stacked (only the top one wears the lid). Four things to a steamer: dough steams into a **Steamed
  Bun**, a **Raw Pork Bun** (dough, pork and a sweetener) into a **Pork Bun**, **Raw Dumplings** (dough,
  a meat, fish or mushroom filling and a vegetable, four at a time) into **Dumplings**, and a **Raw
  Tamale** (masa, meat or cheese and a hot pepper) into a **Tamale**. Every 16 things steamed boil a
  level of water away (`steamerWaterUse`, 0 = never). Recipe type `reikosfarming:steaming`. Recipe:
  bamboo round a bamboo slab (`BSB` / `B B` / `BBB`).
- **Challah**: three dough, an egg and honey braid into two **Challah Braids**, which rise in a
  Proofing Basket and bake into Challah in the Bakery Oven or a hot Stone Hearth Oven. **Soda Bread**:
  two flour and buttermilk make two Soda Bread Doughs, for the same ovens (or the griddle, for farls).
- The Bakery Oven also bakes **Honey Cornbread** (two cornmeal, butter and honey, three a batch),
  **Jalapeño Cornbread** (two cornmeal, cheese and a hot pepper, three a batch) and **Corn Muffins**
  (batter, cornmeal and a sweetener, four a batch).
- With HarvestCraft Food Extended, masa cooks into its Tortilla, and the taco and quesadilla are its
  own. Challah and Soda Bread are in `c:bread`; the breads, tortillas, farls, johnnycakes, crumpets,
  buns and muffins are in `c:foods/bread`, and keep in a Bread Box.

### Cakes and decorating

- **Sponges** bake two at a time in the Bakery Oven from batter, a sweetener, an egg and butter, with
  a flavour: vanilla (**Vanilla Sponge**), cocoa powder (**Chocolate**), a carrot (**Carrot**), a
  lemon (**Lemon**), or cocoa powder and a beetroot (**Red Velvet**).
- **Frosting**: butter and two sugars whip into two. A dye colours it, in all 16 colours.
- **Sprinkles**: sugar and two dyes make four.
- A **Layer Cake** is two sponges of one flavour and a frosting. It's named after its flavour
  ("Chocolate Layer Cake"), frosted in its frosting's colour, and keeps what it's decorated with as
  a data component (`reikosfarming:cake`). Set it down and eat it a slice at a time, seven slices of
  3 food; cut, it shows its sponge and the frosting between the layers.
- **Decorating**: on a whole layer cake, a Frosting pipes a border in its colour (once) and
  Sprinkles go over its top. Pick-block and breaking a whole cake keep its decoration.
- **Birthday Cake**: a layer cake, three candles and sprinkles, or a candle used on a whole layer
  cake (up to three). Light it with flint and steel or a fire charge; use it to blow the candles out
  and make a wish: Luck for 3 minutes, once per cake (`birthdayWishTicks`, 0 for none). Cutting the
  first slice takes the candles out and leaves the layer cake.
- **Wedding Cake**: three layer cakes, a frosting and two flowers. Three white tiers piped and
  ringed with sugar flowers and a posy on top; using it serves twelve slices (4 food each), the top
  tier going first.
- **Cake Stand**: glass panes over a quartz slab, a porcelain plate under a glass dome. Put a cake on
  it (a layer cake, vanilla's cake or the Honey Cake); using it cuts a **Slice of Cake** into
  your hand, named after its cake and tinted like it; sneak with an empty hand to take the rest back,
  with its missing slices. A comparator reads how much is left.
- Cakes keep in a Bread Box, sell at a Bakery Counter (by the whole cake's food) and are in the
  Almanac's new **Cakes** section, with the Honey Cake and vanilla's cake.

### Cookies and biscuits

- **Doughs**: flour, butter and a sweetener make **Shortbread Dough**; flour, butter, molasses or
  honey and ground cinnamon or ginger make **Gingerbread Dough** (`reikosfarming:gingerbread_syrups`
  and `gingerbread_spices`; HarvestCraft's ginger counts); oats, flour, butter and a sweetener make
  **Oat Cookie Dough**.
- **Cookie Cutter**: four iron nuggets. Use it in the air to turn it to its next shape: round,
  heart, star or person. A dough and the cutter make four cut cookies in its shape, and the cutter
  comes back out of the grid.
- Cut cookies bake in the Bakery Oven (20 seconds) or on a warm Stone Hearth Oven (15 seconds) and
  come out in the shape they were cut: **Shortbread**, **Gingerbread** (iced, the gingerbread men
  with buttons) and **Oat Cookies**, named by shape ("Star Shortbread", "Gingerbread Man"). One
  batch is one shape. Cookies are in `c:foods/cookie`.
- **Gingerbread House**: five gingerbreads of any shape, a frosting and sprinkles. Set it down
  facing you: iced roof, chimney, candy canes by the door. Light the candle inside with flint and
  steel (light 8, its windows glow and the chimney smokes); sneak-use to snuff it. Eat it in four
  pieces, 3 food each.
- The Almanac's new **Cookies** section lists them, and cut cookies and doughs are with the doughs.

### Pies and quiches

- **Shortcrust Pastry**: two flour rubbed into butter, two at a time. Puff Pastry works as a crust
  too (`reikosfarming:pie_crusts`).
- A **Raw Fruit Pie** is two crusts, a sweetener and three of one fruit or berry
  (`reikosfarming:pie_fruits`); a **Raw Meat Pie** two crusts, a vegetable and two of one meat or
  fish (`pie_meats`); a **Raw Quiche** a crust, two eggs, cheese and one filling (`quiche_fillings`:
  a vegetable, mushrooms, a fresh herb, smoked ham, cooked salmon or bacon). Fillings don't mix.
- A pie keeps what it's filled with (data component `reikosfarming:pie_filling`), is named after it
  ("Sloe Pie", "Pork Pie", "Carrot Quiche", and a **Quiche Lorraine** with bacon) and is drawn in its
  colours, raw and baked.
- Raw pies bake in the Bakery Oven (50 seconds) or a hot Stone Hearth Oven (35 seconds). A pie that
  already exists comes out as that one: HarvestCraft's (its fruit pies, pot pies and quiches, looked
  up by name) or the oven's own Apple and Sweet Berry Pies.
- Set a baked pie down and eat it a slice at a time, four slices (2 food a slice for fruit, 3 for meat
  and quiche). A whole pie broken drops itself, filling and all. Pies are in `c:foods/pie` and keep in
  a Bread Box.

### Fryer: donuts, churros and fritters

A cauldron with a basket of iron bars, set on a fire and filled with oil from the
[Oil Press](#oil-press).

- Put the **Fryer** right on top of a lit campfire, Charcoal Brazier, furnace, smoker, Bakery Oven or
  Canning Stove (`reikosfarming:fryer_heat_sources`), like a Griddle. Right-click with Cooking Oil,
  Olive Oil, Sunflower Oil or HarvestCraft's (`c:cookingoil`) to pour it in: up to four bottles
  (`fryerOilCapacity`), each frying eight things (`fryerFriesPerOil`, 0 = never runs out). You see
  the pot fill.
- Over the fire the oil heats up in five seconds (`fryerHeatUpTime`; a Charcoal Brazier heats it
  faster) and bubbles; off the fire it cools. Only hot oil fries. Four things fry at once, floating
  in the oil: right-click with one to drop it in, with an empty hand to lift out what's done.
  Hoppers drop things and oil in from above and take out what's done.
- **Raw Donuts** (dough, an egg and a sweetener, three at a time) fry into **Donuts**; with
  HarvestCraft's Food Core it's its Plain Donut. Top one with a sweetener for a **Glazed Donut**,
  chocolate for a **Chocolate Donut**, jam or jelly for a **Jelly Donut**, or a sweetener and red,
  yellow and blue dye for a **Sprinkles Donut** (Food Core has its own chocolate and sprinkles ones).
- **Churro Dough** (flour, water, butter, a sweetener) fries into **Churros**, **Beignet Dough**
  (dough, milk, an egg, a sweetener) into **Beignets**, **Apple Fritter Batter** (batter, an apple, a
  sweetener) into an **Apple Fritter** (HarvestCraft's, with Food Extended), **Corn Fritter Batter**
  (batter, two corn) into **Corn Fritters**, and potatoes into **Fries** (HarvestCraft's with Food
  Core).
- Fried goods are `reikosfarming:fried_goods`, sell from a Bakery Counter, and have their own
  "From the Fryer" section in the Almanac's Baking chapter.

### Holiday breads

Breads for a time of year, which a Bakery Oven bakes only in their season by the real calendar (the
server's date), or by festive decorations.

- **Hot Cross Buns** (Easter: Ash Wednesday to Easter Monday), **Stollen** and **Panettone**
  (Christmas: 1 December to 6 January) and the **King Cake** (Carnival: 6 January to Mardi Gras).
  Easter is worked out for each year. Out of season the oven says "Out of season for" and waits; it
  looks again every second.
- With three of a holiday's decorations within six blocks of the oven (`holidayDecorations`,
  `holidayDecorationRange`) its breads bake any time. **Evergreen Garlands** and Wreaths are for
  Christmas, **Spring Garlands** for Easter and **Carnival Garlands** for Carnival
  (`reikosfarming:festive_decorations/<holiday>`). Garlands hang on a wall and run on in one long
  swag side by side. `holidayDecorations` 0 bakes them any time; `holidayCalendar` false goes by
  decorations only.
- **Hot Cross Bun Dough** (dough, dried fruit, cinnamon, a sweetener) bakes into four buns;
  **Stollen Dough** (dough, butter, dried fruit, nuts, a sweetener) and **Panettone Dough** (levain,
  an egg, butter, an orange or lemon, dried fruit) into one each. All three rise in a Proofing Basket,
  and Stollen and Panettone never go stale in a Bread Box.
- A **King Cake Ring** (two dough, butter, cinnamon, a sweetener, purple, green and yellow dye) bakes
  into a **King Cake**. Set it down and eat it a slice at a time, like a cake. One of the four slices
  hides the baby: whoever eats it gets a **Paper Crown** to wear and Luck for five minutes.
- The breads are in `reikosfarming:holiday_bakes/<holiday>` and have their own "Holiday Breads"
  section in the Almanac's Baking chapter.

### Milking Machine

A steel milk pail with a pulsator, a hose and four teat cups, that milks a pen of cows and goats by
itself.

- Right-click with empty buckets or glass bottles to load it (up to 16 of each). Every 3 seconds
  (`milkingMachineInterval`) it milks the nearest grown cow, mooshroom or goat within 4 blocks
  (`milkingMachineRadius`) on its own level or one up or down: a bucket of milk into a bucket, or four
  Milk Bottles (Goat Milk Bottles from a goat) into four glass bottles. Buckets go first. You see the
  hose reach out to the animal, which stands still while it's milked.
- The milk goes into whatever is under it (a chest, hopper, Butter Churn or Cheese Press), or waits
  in the machine (9 stacks); the cans beside the pail fill up as it does. When it runs out of empties
  it takes them from what's under it, so on top of a Cheese Press it keeps pressing cheese.
- A cow it milked rests for five minutes (`cowMilkRestTime`, 0 to turn it off) before it milks her
  again, and a goat waits for its milk to come back, as after hand milking. Animal Feed from a
  [Feeding Trough](#feeding-trough) or by hand ends both at once. Milking by hand is as it always was.
- With animal care on, sick animals give nothing, and happy ones silver or gold quality milk, as by
  hand. Milk it makes goes in the nearest farmer's [Farm Ledger](#farm-ledger).
- Right-click with an empty hand to take the milk out, or to see how many empties are left and how
  many animals are ready. Sneak-right-click takes the empties back. Hoppers and pipes put empties in
  and take milk out; comparators read how full it is. Broken, it drops what's in it. The entity type
  tag `reikosfarming:milking_machine_milks` says which animals it milks.
- A Milk Bottle drinks like milk (it clears effects) and gives the bottle back. A bucket of milk and
  four glass bottles make four bottles, and four bottles fill a bucket. They're in `c:milk` and
  `c:drinks/milk`, so HarvestCraft 2's milk recipes take them, and with Food Core a bottle crafts into
  two Fresh Milk.
- Recipe: dried kelp, a piston and dried kelp over an iron ingot, a bucket and an iron ingot
  (`KPK` / `IBI`), unlocked by a milk bucket.

### Windmill and Grain Mill

A windmill on a tower whose sails turn a pair of millstones at its foot, grinding wheat into flour.

- Build it as a column: a Grain Mill on the ground, Mill Shafts stacked on it (up to 16,
  `millShaftLength`), and the Windmill on top. The Windmill's sails turn on the side that faced you
  when you placed it, and sweep a 5x5 square in front of it: that square has to be clear of solid
  blocks (flowers and grass are fine) and have open sky above.
- The sails turn faster the higher the windmill stands: half speed at sea level, full speed 32
  blocks above it, one and a half times 64 above (and a quarter speed at most below sea level).
  Rain makes them a quarter faster, a thunderstorm half again. No wind blows in the Nether or the
  End. Right-click the Windmill with an empty hand to see the wind and whether a mill is turning.
- Grain Mill: right-click with wheat to fill its hopper (up to a stack); hoppers fill it too. At
  full speed it grinds one wheat into one Flour every 5 seconds (`millGrindTime`), with flour dust
  and a grinding sound while it works. Right-click with an empty hand to take the flour, or let a
  hopper under it; sneak to take everything out. Comparators read how much flour is waiting.
- No windmill? Turn the stones by hand: right-click with an empty hand, 8 turns a batch
  (`millHandTurns`).
- What it grinds (`reikosfarming:milling` recipes, so data packs can add more):
  - wheat into Flour (`c:flour`), which bakes into bread in a furnace, smoker or on a campfire;
  - with HarvestCraft 2 Food Core, HarvestCraft's own Flour instead, from everything its grinder
    takes (`c:flour_plants`: wheat, potatoes, barley, oats, rice, nuts and more), so it goes
    straight into HarvestCraft's dough and baking;
  - with Food Extended, corn into its Cornmeal;
  - a bone into 4 bone meal and sugar cane into 2 sugar, more than crafting gives.
- Recipes: Windmill, four wool sails on sticks around an iron ingot (`WSW` / `SIS` / `WSW`); Mill
  Shaft, two stripped logs end to end make 4; Grain Mill, a stick over smooth stone slabs over
  stone bricks (` R ` / `SSS` / `BBB`).

### Water Wheel

A wooden wheel that turns in a stream and drives a Grain Mill, Oil Press, Cane Press or Turning Bin
beside it, the way a windmill drives one under it.

- Place it on the bank of a stream, facing the machine: its axle points at the block you clicked.
  The wheel is 3 blocks across, standing across the axle, so its bottom row dips into the water.
- It needs **flowing** water running across under the wheel (still source water does nothing), or
  a waterfall down one side of it. The faster the flow, the faster it turns, up to one and a half
  times a windmill's full speed. Water running along the axle slips past it, and anything solid in
  the wheel's way stops it.
- Put the machine right against the axle, or run **Mill Shafts** on their side between them (up to
  16, `millShaftLength`): a Mill Shaft lies along whichever face you place it on, like a log.
- A machine with both a windmill above and a water wheel beside it takes the faster of the two.
- Right-click the wheel with an empty hand to see how fast it turns and what it drives, or why it
  isn't turning.
- Recipe: planks and sticks around an iron ingot (`PSP` / `SIS` / `PSP`).

### Mill Sweep

A horse-walked sweep for turning a mill where there's no wind and no stream.

- Put it **on top of** a Grain Mill, Oil Press, Cane Press, Pasta Maker, Tofu Press, Chocolate
  Grinder, Paper Press, Turning Bin or Grow Light, or under one, or run upright **Mill Shafts**
  between them. Its arm reaches 3 blocks out, and the animal walks the ring under the end of it,
  one block below the sweep.
- **Hitch** a donkey, mule or horse (`reikosfarming:mill_walkers`) by leading it up on a lead and
  right-clicking the sweep. It walks round and round by itself and the arm swings with it. Sneak and
  right-click to take it back on your lead. Led or carried more than 8 blocks off, or with the sweep
  broken, it comes loose and drops its lead.
- A **mule** turns the machine at full speed, a donkey or horse at three quarters, and a hungry one
  at half that. A sick one stands still, and so does any animal when something solid stands on its
  ring or in the arm's way. A machine with a windmill or water wheel too takes the fastest of them.
- Walking a sweep is **hard work**: a hitched animal gets hungry twice as fast (see animal care).
- Right-click it to see who's walking it, how fast and what it turns, or why it's still.
- Recipe: planks over a log, a Mill Shaft and a log, over a Mill Shaft (` P ` / `LML` / ` M `).

### Grain Augers, Conveyor Belts, Belt Splitters and Belt Sorters

Move the harvest from bin to mill without hoppers. The **Grain Auger** carries items up a tube,
uphill too, from what's behind its intake to its spout; the **Conveyor Belt** carries them along the
ground where you can see them (the Almanac's tools chapter has the details). Two more pieces go in a
line of belts like another belt:

- A **Belt Splitter** shares what comes along **evenly** between the ways out to its **left, ahead and
  right**: it takes each batch in shares, one for each way out (nine wheat with three ways out go
  three each), and sends them off in turn. A way out with nothing there, or that's full, is skipped;
  with every way full it holds the share until one has room. A way out can be a belt (which curves round from the
  splitter's side), a Grain Auger, a chest, a Silo or anything else that takes items.
- A **Belt Sorter** sends each item where it's set to go. Right-click the **left or right half** of it
  with an item to hang that item on the gate on that side, up to **four kinds a side**, and right-click
  with it again to take it off. Those items turn off to that side; everything else goes **straight
  on**. Players see the items hanging on its gates.
- Neither takes items in from its sides. Right-click one with an empty hand to see how it's set (or to
  take what's on it), and sneak and right-click to turn it. They carry animals along like a belt.
- Recipes: a Mill Shaft between iron ingots over a belt between iron ingots (`ISI` / `IBI`) for the
  splitter; the same with a comparator in place of the shaft (`ICI` / `IBI`) for the sorter.

### Oil Press

A wooden screw press that squeezes sunflowers, nuts and seeds into cooking oil, by hand or by the wind.

- Right-click with sunflowers (or other oily crops, or seeds) to fill its cage, up to a stack of one
  kind; hoppers fill it too. Turn the screw by hand, right-clicking with an empty hand, 8 turns a
  batch (`oilPressHandTurns`). Or stand it at the foot of a [Windmill](#windmill-and-grain-mill)
  tower instead of a Grain Mill, or beside a [Water Wheel](#water-wheel): the screw turns by itself,
  a batch every 10 seconds at full speed (`oilPressTime`), with oil dripping from the spout while it
  works.
- Right-click with an empty hand to take the oil, then the Oil Cake, or let a hopper under it;
  sneak to take everything out.
- What it presses (`reikosfarming:oil_pressing` recipes: an ingredient, how many a batch, the oil
  and a byproduct):
  - a sunflower, or one of HarvestCraft's canola, soybeans, peanuts, sunflower seeds or tree nuts
    (`reikosfarming:oil_crops`), into 2 Cooking Oil;
  - 4 small seeds (wheat, pumpkin, melon, beetroot, flax or cotton, `reikosfarming:oil_seeds`)
    into 1 Cooking Oil;
  - olives (from a Citrus Pot, or HarvestCraft 2 Trees' olive trees) into 2 Olive Oil;
  - with HarvestCraft 2 Crops, sesame seeds into 2 oil: Food Extended's Sesame Oil when it's
    there, otherwise Cooking Oil.
- With HarvestCraft 2 Food Core the press makes HarvestCraft's own Cooking Oil, so it goes straight
  into its recipes. This mod's Cooking Oil and Olive Oil are in `c:cookingoil` too, so HarvestCraft's
  recipes take them as well.
- Every batch leaves an Oil Cake: craft one into 2 Animal Feed, or compost it. Cooking Oil and
  Olive Oil burn in a furnace, 4 items' worth each.
- Recipe: an iron screw between two logs, over wooden slabs (` I ` / `LIL` / `SSS`).

### Fermentation Crock

A stoneware crock that pickles, sours and ferments what the farm grows.

- Pour in a bucket of water (or water bottles) for brine; pipes, rain collectors and other mods'
  tanks beside it top it up by themselves. Then right-click with up to 8 of one vegetable or fruit
  (`crockCapacity`). The lid goes on while it ferments, about two minutes (four for wine); a dark
  cellar (light 7 or less, `crockCellarMaxLight`) halves that, a [root cellar](#root-cellar) halves
  it again, and `fermentationSpeed` scales it.
  The lid comes off when the batch is done: right-click with an empty hand to take it out, or let a
  hopper under it. Right-click while it works to see how far along it is; sneak to empty it.
- What it makes (`reikosfarming:fermenting` recipes: an ingredient, an optional seasoning, whether
  it needs brine, and how long it takes):
  - beetroot in brine into Pickled Beets;
  - fruit in brine (apples, berries, melon, grapes, and everything HarvestCraft's pot sours,
    `c:vinegar_ingredients`) into Vinegar (`c:vinegar`);
  - Grape Juice and Green Grape Juice from the [Wine Press](#vineyard-grape-trellis-grapes-and-the-wine-press)
    (or HarvestCraft's), no brine needed, into Red Wine and White Wine. A glass of wine fills a
    little and gives a few seconds of Regeneration. Wine fermented again sours into Vinegar;
  - with HarvestCraft 2 Crops: cucumbers into Pickles, cabbage into Sauerkraut, and cabbage with a
    chili pepper, garlic, ginger, radish, scallion or spice leaf in too (one is used a batch) into
    Kimchi; with Food Extended, onions into Pickled Onions.
- Where HarvestCraft 2 has the same food, the crock makes HarvestCraft's, so its recipes take it:
  Vinegar and Pickled Beets with Food Core; Pickles, Pickled Onions and Kimchi with Food Extended.
  HarvestCraft has no sauerkraut or wine, so those are always this mod's.
- Two Vinegar in a water bottle make [Crop Spray](#crop-diseases-and-pests), no copper needed.
- Recipe: a wooden slab over a terracotta jar (` L ` / `T T` / `TTT`).

### Hot peppers and hot sauce

Four peppers, each a step hotter: **Jalapeño** (Mild), **Chili Pepper** (Medium), **Habanero** (Hot)
and **Ghost Pepper** (Extra Hot).

- Jalapeño seeds turn up in savanna and badlands grass, chili seeds in savannas and jungles, habanero
  seeds in jungles (`wildPepperChance` 3%, biome tags `reikosfarming:wild_<pepper>_biomes`), and
  wandering traders sell them. Plant them on farmland; a pepper gives its seeds back. The ghost
  pepper never grows wild: cross a ripe habanero with a ripe chili pepper on Crop Sticks.
- Eaten raw a pepper warms you (Warmth); the hot ones make you dizzy, and a ghost pepper keeps out
  the fire for a while. Peppers also season kimchi in the Fermentation Crock.
- Up to eight peppers ferment in brine in the crock into that pepper's **Mash**. Two mash, a vinegar
  and two glass bottles make two bottles of **Hot Sauce**; chili mash with a honey bottle makes mild
  **Sweet Chili Sauce**. The sauces are in `c:condiments/hotsauce`, so HarvestCraft's hot wings and
  the like take them.
- Craft a sauce with up to eight of one food to **spice** it (the bottle comes back): it fills you for
  longer and keeps you warm, and the hotter sauces add Speed, Haste and, Extra Hot, Fire Resistance.
  Spiced food says how hot it is on its tooltip; eating Hot food puffs smoke, Extra Hot a little fire.
  How hot an item is comes from the data map `reikosfarming:heat`.
- With HarvestCraft 2 Crops, its chili peppers grow, ferment and cross the same (they're Medium), and
  wild grass gives its chili seeds. With Food Extended, chili mash bottles its own **Hot Sauce**.

### Root spices: ginger, turmeric, wasabi and saffron

Four spices grown for their roots and threads.

- **Ginger**, **Turmeric** and **Wasabi** are planted from a piece of their own root on farmland, and
  dug up ripe for two or three more. Ginger and turmeric want warmth: where it snows they only grow
  under Greenhouse Glass (`spiceNeedsWarmth`). Wasabi only grows with water right beside it or its
  farmland, and at a quarter of the pace out in the open sun (`wasabiSunGrowth`): shade it with
  trees or a roof. Ginger and turmeric like slightly acid soil.
- Wild roots turn up in grass (`wildRootCropChance` 3%): ginger in jungles, turmeric on savannas,
  wasabi in cherry groves and old taigas (biome tags `reikosfarming:wild_<crop>_biomes`). Wandering
  traders sell all of them, and Saffron Corms.
- Ginger and turmeric dry on a Drying Rack and grind in a Grain Mill into two **Ground Ginger** or
  **Ground Turmeric** (`c:spices/ginger`, `c:spices/turmeric`). Ground ginger spices gingerbread,
  ground turmeric dyes yellow, and the two with Black Pepper make two **Curry Powder** for **Curry
  and Rice**. Two ginger, a sweetener and water brew two **Ginger Tea** (or one root in a Teapot,
  four cups), which settles nausea and hunger; ginger and sugar make **Candied Ginger**; ground
  turmeric, milk and a sweetener make **Golden Milk**.
- A **Grater** (two iron nuggets on a stick) grates a wasabi root into three **Wasabi Paste** and
  stays in the grid, a use more worn. Paste goes in **Sushi Rolls** (dried kelp, rice, raw fish) and
  **Sashimi** (raw fish and soy sauce).
- **Saffron Crocus**: plant a Saffron Corm on grass, dirt or farmland. It grows into a lilac flower
  with three red threads (`saffronGrowthChance`). Right-click to pick one thread at a time; when the
  last is gone the flower fades back to leaves and blooms again. Sickles, harvesters and golems
  leave it be, and a broken flower loses its threads, but a grown crocus dug up often gives a
  second corm (`saffronCormChance`). Wild crocuses grow on meadows. Saffron colours **Saffron
  Rice**, **Paella** (with shellfish, chicken or rabbit) and **Saffron Buns** (dough, in the Bakery
  Oven).
- With HarvestCraft 2 Crops its ginger grows instead of this mod's (wild grass and traders give its
  seed). With Food Extended the curry powder and candied ginger recipes make its own.

### Maple tapping: Tree Tap and Sap Boiler

Tap living trees for sap and boil it down into maple syrup and maple sugar.

- Put a Tree Tap on the side of an oak, birch, dark oak or spruce log (`reikosfarming:tappable_logs`)
  and hang an empty bucket on it. Sap only runs from a living tree: a trunk with its own leaves
  around the top, not a log wall or leaves you placed. The bucket fills a little at a time, about
  ten minutes on an ordinary tree (`sapFlowChance`); twice as fast on a maple (HarvestCraft 2 Trees'
  maple trees, or Biomes O' Plenty maple leaves) and twice as fast again in a cold biome.
- Right-click the tap with an empty hand to see how it's running, or to take a full Bucket of Sap
  down; right-click with an empty bucket to fill that one and leave the hung bucket to fill again.
  Hoppers can hang buckets and take the full ones. Comparators read how full the bucket is.
- Sap Boiler: a wide iron pan that sits over a campfire, fire, magma or lava
  (`reikosfarming:sap_boiler_heat_sources`). Pour in buckets of sap, up to 4 (`sapBoilerCapacity`),
  and it boils each one down into a Maple Syrup in 30 seconds (`sapBoilTime`), steaming as it goes.
  Put Maple Syrup in and it boils on into 2 Maple Sugar (`syrupSugarTime`); a Beet Syrup boils into
  2 Beet Sugar. Right-click with an empty hand to take the syrup, sugar or empty buckets out, or let
  a hopper under it; hoppers can pour sap in too.
- With HarvestCraft 2 Trees the boiler makes HarvestCraft's Maple Syrup, so its maple pancakes,
  waffles, oatmeal and bacon take it. This mod's Maple Syrup is in `c:crops/maple` either way.
- Maple Syrup is a drink; Maple Sugar is in `c:sugar`, so HarvestCraft's recipes take it, and it
  crafts into sugar. Maple Syrup and a snowball make 2 Maple Taffy.
- Recipes: Tree Tap, an iron ingot between two iron nuggets makes 2 (`NIN`); Sap Boiler, iron
  ingots round a bucket (`I I` / `IBI`).

### Sugar beets

A cool-country sugar crop, pressed and boiled down into Beet Sugar.

- Sow **Sugar Beet Seeds** on farmland; a ripe beet gives one to three **Sugar Beets** and some seeds.
  Seeds turn up in taiga and hill grass, and wandering traders sell them.
- Beets grow half again as fast where it's cool (`sugarBeetCoolBoost`), half as fast in deserts,
  savannas and badlands (`sugarBeetHeatGrowth`), and frost in snowy biomes never holds them back
  (block tag `reikosfarming:frost_hardy`). They like limed soil.
- The Cane Press squeezes two beets into a **Beet Syrup**, leaving **Beet Pulp** behind. The Sap
  Boiler boils the syrup on into two **Beet Sugar**, which crafts into sugar. Beet sugar and syrup
  are in `c:sugar`, and the syrup sweetens gingerbread. Beet Pulp makes two Animal Feed.

### Potato varieties

Russet, red and purple potatoes, each best for different dishes, and seed potatoes chitted for a head start.

- Lifting a ripe plant of plain potatoes now and then turns up a **Russet**, **Red** or **Purple Potato**
  (1 time in 25, `potatoVarietyChance`), and wandering traders sell them four for an emerald. Plant
  them like potatoes; they flower white, pink and violet, and are in `c:crops/potato`, so every
  potato recipe takes them.
- Each is best for its own dishes (item tags `reikosfarming:potato_dishes/russet`, `/red`, `/purple`):
  a floury russet for baked potatoes, fries and mash; a waxy red for salads, soups and stews; a
  purple for roast potatoes and chips. A dish made with only the potato best for it comes out
  silver (`potatoDishBonus`), whether it's crafted, fried, griddled or baked in the Stone Hearth Oven
  or Bakery Oven, and HarvestCraft 2's potato dishes count too. A baked potato remembers what it was
  baked from (furnace, smoker, campfire or hearth), and a baked russet is silver already.
- New dishes: **Mashed Potatoes** (bowl, two baked potatoes, butter, milk), **Potato Salad** (bowl,
  two potatoes, an egg, cooking oil), **Potato Chips** (a potato, oil and salt, two of them) and
  **Roast Potatoes** (two potatoes, oil and herbs in the Bakery Oven, three of them). With
  HarvestCraft 2 Food Core or Food Extended loaded the recipes make its own mashed potatoes, potato
  salad, chips and roast potatoes instead.
- **Chitting Tray** (wooden slabs around a sheet of paper): an egg-box of six cups. Right-click with
  potatoes to set one in (sneak to fill every cup), plain or a variety. Somewhere light
  (`chittingLight`, 9: a windowsill or under a lamp) and not out in the snow, each sprouts in half a
  day (`chittingTime`) into a **Chitted Potato**, which comes up two steps grown (`chittedHeadStart`)
  when planted. Right-click with an empty hand to take the chitted ones out (sneak for all), or to
  see how they're coming on. Hoppers fill the tray and take out the chitted ones.

### Flax and cotton

Two fibre crops to grow for cloth and rope.

- Flax and Cotton Seeds turn up now and then when you break grass or ferns without shears (1 time
  in 20, `wildFiberSeedChance`), half flax and half cotton. Plant them on farmland and grow them
  like wheat; flax flowers blue before it ripens gold, and cotton opens into white bolls.
- A ripe plant drops 1 to 3 Flax or Cotton (more with Fortune) and some seeds. Sickles, the
  Auto-Harvester, the Farm Golem and the tractor's harvester pick them like any crop, and right-click
  harvest replants them. They catch blight and pests like other crops. Fibre has no quality, since it
  isn't food.
- Flax and Cotton are in `c:fiber` (and `c:fiber/flax`, `c:fiber/cotton`), the seeds in `c:seeds`.
  Both compost; chickens eat the seeds.
- Without HarvestCraft 2 Crops, two fibre spin into a string. HarvestCraft has the same recipe.
- With HarvestCraft 2 Crops (and `harvestcraftIntegration` on), grass gives HarvestCraft's own flax
  and cotton seeds instead, and the Almanac lists only HarvestCraft's, so there's one kind of each in
  the game. HarvestCraft's flax and cotton weave on the loom, and its jute, kenaf, sisal and yucca
  fibre make rope.

### Weaving Loom

An upright wooden loom with a white warp, for weaving fibre into cloth.

- Right-click with flax or cotton to load it (up to a stack of one kind). Then throw the shuttle:
  right-click with an empty hand, or power it with a redstone pulse. Four throws weave three flax
  into a Linen, or three cotton into a Cotton Cloth. The cloth grows on the loom as you weave.
- Right-click with an empty hand to take the cloth off, or sneak to take everything off. It holds up
  to a stack of cloth before it stops.
- Weaving is the `reikosfarming:weaving` recipe type (fibre, how many, how many throws, and the
  cloth), so data packs can add more.
- Hoppers load fibre and take the cloth out. Comparators read how much cloth is waiting. Broken, it
  drops what's on it.
- Linen and Cotton Cloth are in `reikosfarming:cloth`. Eight sticks around a cloth make a Painting.
- Recipe: planks around a stick and a string (`PRP` / `PSP` / `P P`), unlocked by fibre.

### Cotton Gin and denim

A crank-turned spruce cabinet with iron ribs and saws in its throat, to clean raw cotton; and the
indigo twill, jeans and work jackets made from what comes out of it.

- Right-click with raw cotton (yours or HarvestCraft's, item tag `reikosfarming:seed_cotton`) to fill
  the hopper. Turn the crank with an empty hand: three turns (`cottonGinHandTurns`) gin four bolls into
  four **Cotton Lint**, and each boll gives back a cotton seed half the time (`cottonGinSeedChance`), of
  the boll's own mod, for sowing or the Oil Press. A Windmill, Water Wheel or Mill Sweep turns it by
  itself (`cottonGinTime`, 60 ticks a batch). Sneak and right-click with an empty hand to take the lint
  and seed, or put a hopper under it.
- Clean lint weaves faster: two lint in two passes of the [Weaving Loom](#weaving-loom) make a Cotton
  Cloth (three raw bolls take four). One lint spins into two **Cotton Thread** on the Spinning Wheel;
  thread sews like string and dyes in the Dye Vat.
- Three blue thread (dyed in the Dye Vat) weave into a **Denim** in six passes. Denim is cloth: it
  dyes, makes paintings and Harvest Sacks, and Farm Overalls sewn from it come out denim blue. The
  weaving recipe's `dyes_result` (default true) says whether the cloth takes its fibre's dye; denim's
  is false, so it stays indigo.
- On the Sewing Table: **Jeans** (4 Denim, 2 thread) and a **Work Jacket** (5 Denim, 3 thread). They
  wear like iron (armour 2 and 3), keep you warm (warmth 1 each), dye like leather, and fade paler as
  they wear. Thorns (berry bushes, hedges) can't scratch through Jeans. In both together, a farm tool
  (`reikosfarming:work_clothes_tools`: hoes, shears, sickles, scythes, the Fleshing Knife and the
  Cleaver) is spared each point of wear half the time (`workClothesToolSaving`).
- Recipe: a stick over planks, iron bars and an iron ingot (` S ` / `PBP` / `PIP`).

### Llama fiber

Llamas grow a soft fleece to shear.

- Shear a grown llama (or trader llama) for 2 to 4 Llama Fiber in its own color: cream and white
  llamas give natural fiber, brown and gray ones brown and gray fiber. A
  Shearing Station shears llamas too. Shearing doesn't anger an untamed llama.
- A shorn llama looks trim until its fleece grows back: by itself in ten minutes
  (`llamaFleeceRegrowTime`), or at once with a hay bale from your hand or a feed from a
  [Feeding Trough](#feeding-trough). Babies have no fleece yet.
- Llamas are farm animals now (animal care): they get hungry and eat wheat and hay bales from your
  hand, a sick llama grows no fleece, and a happy one gives one more fiber (very happy, two).
  Fiber goes in the shearer's [Farm Ledger](#farm-ledger).
- The [Weaving Loom](#weaving-loom) weaves two fiber into a Llama Cloth of the same color. Llama
  Cloth is in `reikosfarming:cloth`, so it makes paintings, Harvest Sacks, banners and beds.
- The [Dye Vat](#dye-crops-and-the-dye-vat) dyes fiber and cloth, and four fiber of one color craft
  into a block of wool of that color (natural fiber makes white wool).
- The entity type tag `reikosfarming:fleecy_llamas` says which animals grow fleece.

### Rope

- Three fibre or string in a column twist into two Rope.
- Rope hangs from the underside of a block and can be climbed like a vine or ladder. Right-click a
  hanging rope with more rope to lengthen it from the bottom (up to 64 blocks), so a well or a mine
  shaft takes one click per block. It can hang in water.
- Cut a rope and everything below it falls and drops.
- Five Rope make two Leads (` RR` / ` RR` / `R  `), no slime ball needed.

### Harvest Sack

A cloth sack tied with rope, for carrying the harvest.

- It holds 9 stacks of produce (`reikosfarming:harvest_sack_produce`: crops, fruit, vegetables,
  berries, nuts, grain, mushrooms and fibre, plain or silver or gold). Seeds stay out.
- Right-click to open it or tie it shut. While an open sack is in your inventory, produce you pick
  up goes into it first, and the rest into your pockets once it's full. Click items onto it in the
  inventory, like a bundle, to put them in or take them out.
- Sneak and right-click a chest, barrel, crate or anything with storage to empty it there.
- Its tooltip lists what's inside; the bar shows how full it is. Broken, it spills its contents.
- Recipe: a rope over cloth (` R ` / `C C` / `CCC`), unlocked by cloth.
- A [Dye Vat](#dye-crops-and-the-dye-vat) dyes it any color, contents and all.

### Hemp

A tall fibre crop for canvas, rope, oil and paper.

- Hemp Seeds turn up now and then when you break grass or ferns without shears in plains, meadows
  and taigas (1 time in 25, `wildHempChance`; biome tag `reikosfarming:wild_hemp_biomes`), and
  wandering traders sell a Seed Packet of 8 for 2 emeralds. Plant them on farmland and grow them
  like wheat; hemp grows taller than you before it goes to seed.
- A ripe plant drops 1 to 3 Hemp (more with Fortune) and some seeds. Every harvester picks it, and it
  catches blight and pests like other crops. HarvestCraft 2 has no hemp, so it's always this mod's.
- Hemp is in `c:crops/hemp`, `c:fiber/hemp` and `c:paper_plants/hemp`, the seeds in `c:seeds/hemp`:
  three Hemp weave into a **Canvas** on the [Weaving Loom](#weaving-loom), hemp twists into
  [Rope](#rope), the [Oil Press](#oil-press) presses the seeds for oil, and chickens eat them.
  Canvas is a cloth (`reikosfarming:cloth`), so the Dye Vat dyes it.

### Paper Press

A wooden vat under a screw press, for pressing pulp into paper, Seed Packets and Labels.

- Right-click with a water bucket to fill the vat (it holds 4 buckets); it also draws water from a
  pipe, tank or Rain Collector beside or under it. Right-click with hemp, sugar cane or bamboo to
  load the pulp.
- **Frames**: sneak and right-click with an empty hand to swap the frame on the vat: **sheet**,
  **packet** or **label**. Each batch takes a quarter bucket of water.
  - Sheet: 1 hemp makes 3 paper, 3 sugar cane 4 paper, 4 bamboo 2 paper.
  - Packet: 1 hemp, 1 sugar cane or 2 bamboo makes a Seed Packet. Load seeds as well (right-click
    with them): each packet is sealed round 32 of them (`seedPacketSeeds`).
  - Label: 1 hemp makes 8 Labels; 1 sugar cane or 2 bamboo makes 4.
  - With HarvestCraft 2 Crops, its other paper plants (`c:paper_plants`, like papyrus) work too.
- Turn the screw by right-clicking with an empty hand (4 turns a batch, `paperPressHandTurns`), or
  let a Windmill or Water Wheel turn it (`paperPressTime`). The plate comes down as it presses, and
  the pressed stack waits on the vat. Right-click with an empty hand to take it.
- Hoppers put pulp and seeds in and take what's made out. Comparators read how much is waiting to be
  taken.
- Pressing is the `reikosfarming:paper_pressing` recipe type (frame, pulp, how many, water and the
  result), so data packs can add more.
- Recipe: logs either side of an iron ingot, over planks (`LIL` / `L L` / `PPP`).

### Seed Packets

A paper packet sealed round a handful of seeds of one kind. Packets of the same seeds stack.

- **Sow with it**: right-click farmland to sow a 5 by 5 patch round where you click
  (`seedPacketRadius`). It sows what it can and keeps the rest for the next patch.
- **Tear it open**: right-click the air to tip its seeds into your inventory.
- Its tooltip says what's inside, and the icon shows the seeds through the window.

### Labels

A paper slip to stick on chests, barrels, crates or any block, showing what's inside.

- Right-click a block's side, top or underside to stick one on. Name it in an anvil first, and the
  name is written on it.
- Right-click it with an item to show that item on it (the item isn't used up), and with a dye to
  write in that colour. Sneak and right-click with an empty hand to take the item off.
- Right-clicking it with an empty hand opens the chest or barrel it's on. It sits flat on a chest's
  face, and over the latch on its front. Break the block, and the label comes off with it.

### Dye crops and the Dye Vat

Three old dye plants to grow, and a vat to color cloth with them.

- Indigo (blue), Madder (red) and Weld (yellow). Their seeds turn up now and then when you pick a
  flower of their color (1 time in 10, `wildDyeSeedChance`): cornflowers and blue orchids give
  indigo, poppies and red tulips madder, dandelions weld (the block tags `reikosfarming:wild_indigo`,
  `wild_madder` and `wild_weld`). Grow them like wheat; a ripe plant drops 1 to 3 Indigo Leaves,
  Madder Roots or Weld Flowers and some seeds. They're crops like any other: sickles, harvesters,
  the golem, right-click harvest, blight and pests. They're in `c:crops/<name>`, the seeds in
  `c:seeds/<name>`; both compost and chickens eat the seeds. HarvestCraft 2 has no dye plants, so
  these are always this mod's.
- One leaf, root or flower crafts into two blue, red or yellow dye.
- Dye Vat: pour in a bucket of water (or four water bottles; pipes and tanks beside it fill it too),
  then stir in dye by right-clicking, one at a time. Any dye works, one color at a time: each colors
  four pieces (`dyeVatClothPerDye`), and a dye plant straight from the field counts as two dyes
  (`reikosfarming:vat_dyes` data map, so data packs can add more). Then right-click with Linen,
  Cotton Cloth or a Harvest Sack (`reikosfarming:vat_dyeable`): up to 8 soak at a time, for 5
  seconds (`dyeVatSoakTime`), and come out as "Blue Linen", "Red Cotton Cloth" and so on, shown in
  their color. Right-click with an empty hand to take them out, or to see the bath; sneak to take
  out cloth early and get its dye back.
- The water isn't used up. In clear water, dyed cloth washes back to plain. An empty bucket scoops
  out the whole bath, dye and all, to change colors.
- Hoppers put cloth and dye in and take finished cloth out; comparators read how far it's soaked.
- Six dyed cloth over a stick make a banner of that color, and three on three planks a bed, for all
  16 colors.
- Recipe: planks and iron ingots (`P P` / `I I` / `PPP`), unlocked by cloth.

### Root cellar

A cool room dug into the ground, for keeping and ageing what the farm makes.

- Build a closed room in earth or stone and hang a Cellar Thermometer on a wall inside (it hangs
  on the side of the block you click). Every 5 seconds it checks the room: sealed from the outside
  (doors and trapdoors shut), at most 512 blocks of air (`rootCellarMaxSize`), at least half of its
  walls, floor and ceiling earth or stone (`rootCellarMinEarth`, block tag
  `reikosfarming:cellar_walls`: dirt, stone, bricks, deepslate, mud and more), nothing burning in it
  (`reikosfarming:cellar_heat_sources`: fire, lava, magma, lit campfires and furnaces), and not in
  the Nether. Then its column sits low and blue: the room is a root cellar. Orange means too warm,
  red means air gets in.
- Right-click the thermometer for a report: where the air gets in (with a puff of cloud), what
  warms it (smoke), how much of it is earth and stone, and what's kept in it. Comparators read 15
  for a root cellar, 7 for too warm, 0 for open.
- In a root cellar, Cheese Wheels age and Fermentation Crocks ferment twice as fast
  (`rootCellarAgingSpeed`), on top of what a dark cellar already does. A wheel or crock says so
  when you right-click it.
- Cellar Shelf: two boards with two spots each. Right-click a spot with crops to set them down
  there (a stack each), and with an empty hand to take them back. In a root cellar, plain
  potatoes, carrots, beetroot, apples and other keeping crops (`reikosfarming:cellar_produce`, with
  HarvestCraft's onions, garlic, turnips, squash and more) cure to silver quality in about ten
  minutes (`rootCellarCureTime`). Hoppers put things on and take off only what's done.
- Recipes: Cellar Thermometer, a glass pane over redstone over planks; Cellar Shelf, wooden slabs
  around two planks (`SSS` / `P P` / `SSS`).

### Drink quality and the Bottle Rack

Better ingredients and longer ageing make better drinks.

- Silver and gold quality carry through: quality grapes press into quality juice in the
  [Wine Press](#vineyard-grape-trellis-grapes-and-the-wine-press), quality juice and fruit ferment
  into quality wine and mash in the [Fermentation Crock](#fermentation-crock), and quality wine and
  mash distil into quality spirits. A Spirit Cask keeps the average quality of what's poured in.
- Bottle Rack: nine cubbies for bottles of wine, ale, mead, spirits and liqueur
  (`reikosfarming:rack_drinks`). Right-click a cubby with a bottle to lay it in, and with an empty
  hand to take it out; sneak to see how they're coming on. Each bottle gains a quality star every
  20 minutes (`bottleRackAgingTime`), up to gold: twice as fast in the dark, faster again in a
  [root cellar](#root-cellar). Hoppers lay bottles in and take out only gold ones.
- A silver drink's effects last half again as long; a gold drink's last twice as long and are a
  level stronger (`qualityDrinkBoost` turns this off). Tooltips say so.
- Recipe: planks crossed with sticks (`PSP` / `S S` / `PSP`).

### Tipsiness

Every alcoholic drink (`reikosfarming:alcoholic_drinks`) is a few units of alcohol: ale and cider
1, wine, mead, sake and liqueur 2, spirits and cocktails 3 (the `reikosfarming:alcohol` data map;
anything else in the tag counts 2). The dots under a drink's name show its strength.

- From 6 units you're Tipsy (a status effect): the view sways a little and your steps drift. At 10
  units it's Tipsy II, and at 14 Tipsy III, which brings Nausea too.
- A unit wears off every 30 seconds (`tipsySoberingTime`). Tea takes 2 units off, coffee 4, a milk
  bottle 3 and a bucket of milk (or goat milk) all of them.
- `tipsiness` turns it all off; `tipsyWobble` keeps the effect but drops the sway and the Nausea.
- A night's sleep sobers you right up.

### Hangovers

The morning after too much to drink.

- Have 10 units or more at once (`hangoverUnits`, Tipsy II) and you're Hungover once they've all
  worn off, or when you wake up after sleeping it off. 18 units or more makes it Hungover II.
- Hungover, you walk 15% slower, break blocks 20% slower and swing 10% slower (twice that at
  level II), for 5 minutes (`hangoverTime`).
- Coffee (anything in `reikosfarming:hangover_cures`) or a hearty meal cures it: food that fills
  8 hunger or more (`heartyMealNutrition`), such as a steak, a cooked porkchop, rabbit stew, a
  gold baked potato or most HarvestCraft meals. Milk cures it too, as it cures every effect.
  Drinks with alcohol in them never count.
- Sober up early with coffee, tea or milk and you're spared it.
- `hangovers` turns it off, and there are none with `tipsiness` off.

### Infusion Jar and liqueurs

A glass jar where spirits steep into liqueurs.

- Pour in up to four bottles of one spirit (any of `reikosfarming:spirits`), then a flavor for each
  bottle and, for most, a sugar each. In about two minutes (`infusionTime`), twice as fast in the
  dark, they steep into liqueur, which takes the quality of the spirit and the flavor. Right-click
  with an empty hand to take it out (a hopper can too); sneak to empty the jar.
- Coffee Liqueur from roasted coffee beans, Chocolate from cocoa powder or roasted cocoa beans,
  Honey from honey (no sugar), Herb from dried herbs or chamomile, Berry from berries, Vanilla from
  vanilla, Maple from maple syrup (no sugar), and Cream Liqueur from whiskey and a bottle of milk.
  Each gives two effects; they are in `reikosfarming:liqueurs` and `c:drinks/liqueur`.
- Recipes are `reikosfarming:infusing` (spirit, flavor, optional sweetener, colour, time, result).
- Recipe: a wooden button over a glass jar (` B ` / `G G` / `GGG`).

### Bar Counter and cocktails

A dark oak counter for mixing cocktails.

- Put up to four ingredients on it: spirits, liqueurs, wine, ale, juice, milk, sugar, eggs and
  more. Drinks served on ice need ice in the bucket: pour in ice (a block is 8 drinks,
  `barCounterIce`; packed ice nine times that), or keep an Ice Box beside the counter and it takes
  a block when it runs out. Right-click with an empty hand to mix, then with a Cocktail Glass to
  pour each serving. Sneak to take the last thing back.
- A fruit garnish (an apple, berries, grapes, a melon slice or citrus) on top makes the cocktail a
  quality star better than its ingredients. Iced cocktails come chilled.
- From the farm: Old Fashioned, Hot Toddy, Mulled Wine, Sangria, Alexander, Brandy Eggnog, Kir,
  Moonshine Espresso, Shandy, Berry Cobbler, Mudslide, Garden Cooler, Whiskey Coffee, Vanilla Flip,
  Mead Punch and Maple Nightcap. Rum Punch, Hot Buttered Rum, Espresso Martini, White Russian,
  Bramble, Gin Smash, Tequila Sunrise, Black Velvet, Mimosa, Snakebite, Spiced Cider, Sake Toddy
  and Whiskey Sour load once something fills `c:drinks/rum`, `vodka`, `gin`, `tequila`, `stout`,
  `sparkling_wine`, `lager`, `cider`, `sake` or citrus (`c:crops/lemon`, `c:crops/lime`).
- Recipes are `reikosfarming:cocktail` (up to four ingredients, whether it's iced, the result and
  how many servings).
- Recipes: Bar Counter, wooden slabs over planks around a barrel (`SSS` / `PBP` / `PPP`); four
  Cocktail Glasses from four glass (`G G` / ` G ` / ` G `).

### Barkeep villager and rare yeasts

A villager who buys your gold drinks. A villager without a job who finds a **Bar Counter** becomes
a Barkeep, in a red waistcoat and a long white apron, with a handlebar moustache.

| Level | Buys | Sells |
| --- | --- | --- |
| Novice | 1 gold beer or cider for 2 emeralds | 2 Brewer's Yeast for 1 emerald |
| Apprentice | 1 gold wine, mead or sake for 3 emeralds | Champagne Yeast for 4 emeralds |
| Journeyman | 1 gold spirit for 4 emeralds | Distiller's Yeast for 4 emeralds |
| Expert | 1 gold liqueur for 4 emeralds | Abbey Yeast for 6 emeralds |
| Master | 1 gold cocktail for 5 emeralds | Heirloom Yeast for 16 emeralds |

- Each offer picks its drink at random, so every Barkeep wants different things. Only drinks that
  can be made in your game come up: no fruit wine of a HarvestCraft fruit without that module, no
  cocktail whose recipe didn't load. `reikosfarming:barkeep_buys` (every alcoholic drink) narrows
  it for data packs. Plain and silver drinks don't fill a gold offer.
- The rare yeasts (`reikosfarming:rare_yeasts`) are only sold by the Barkeep. Right-click a batch
  with one while it ferments. Each batch takes one, and uses it up.
  - **Champagne Yeast**: a Fermentation Crock of anything that ferments into a drink with alcohol:
    wine, sparkling wine, cider, perry, mead, rice wine.
  - **Distiller's Yeast**: a Fermentation Crock of mash or wash for the Copper Still, so the
    spirit comes out better too.
  - **Abbey Yeast**: wort fermenting in an Ale Cask, beside any Brewer's or Lager Yeast. Every
    bottle drawn off that batch, young or aged, is better. It stays with the cask if it's broken.
  - **Heirloom Yeast**: any of those batches, two quality stars better.
- In a crock the batch ferments twice as fast (`rareYeastSpeed`) and comes out a quality star
  better: plain to silver, silver to gold. A crock emptied early (sneak-click) or broken gives the
  yeast back.

### Soju and baijiu

Two clear grain spirits from the Copper Still, and sorghum to make one of them.

- **Sorghum** grows on farmland like wheat, four stages to tall red seed heads. Grass in savannas
  sometimes drops it (`wildSorghumChance`, 5%). With HarvestCraft 2 Crops, its sorghum takes over:
  savanna grass drops HarvestCraft's seeds and everything below takes either (`c:crops/sorghum`).
- **Qu Cake**: Koji Rice (from the Koji Tray) and three wheat make three. Eight sorghum with a Qu
  Cake ferment dry in a Fermentation Crock (no water) into **Sorghum Mash**, one cake a batch. The
  mash keeps the sorghum's quality.
- **Soju**: three Rice Wine run through the Copper Still into a bottle (Health Boost). **Baijiu**:
  four Sorghum Mash into a bottle (Fire Resistance). Both age in a Spirit Cask into **Aged Soju**
  (Health Boost and Regeneration) and **Aged Baijiu** (Fire Resistance and Resistance), take a cask
  wood finish, and are `reikosfarming:spirits` (`c:drinks/soju`, `c:drinks/baijiu`), so they rack,
  pour into a Shot Glass and the Barkeep buys gold ones.
- **Fruit soju**: a Soju steeps in the Infusion Jar with green grapes, an apple or a melon slice and
  a sugar into Green Grape, Apple or Melon Soju (Health Boost and Speed, Absorption or
  Regeneration). They are liqueurs (`reikosfarming:fruit_sojus`).
- **Somaek**: Soju and any beer on the Bar Counter make two glasses, no ice.

### Kombucha and kvass

Light ferments from the crock with little or no alcohol, for the mug and the keg.

- **Kombucha Mother**: start one from tea, a sugar and a Vinegar (shapeless). Up to eight teas
  (`reikosfarming:kombucha_teas`, any of `reikosfarming:tea_drinks`) with a mother in the
  seasoning slot ferment into **Kombucha** (Haste). The mother isn't used up: a culture grows
  another beside it each batch, up to 16, to keep or give away. Fermenting recipes can now say
  `"culture": true` for a seasoning like that.
- Kombucha with berries ferments again into **Berry Kombucha** (Haste and Speed), with a honey
  bottle into **Honey Kombucha** (Haste and Regeneration). Kombucha also settles the stomach:
  drinking it takes away Hunger and Poison.
- **Kvass**: bread with a sugar (or HarvestCraft raisins) in a crock of water (Speed, one alcohol
  unit).
- They come in no bottle, like wine: serve them from a Keg into Mugs. They chill in an Ice Box and
  cure a hangover (`reikosfarming:low_alcohol_drinks`, in `mug_drinks` and `hangover_cures`;
  `c:drinks/kombucha`, `c:drinks/kvass`). They don't age on a Bottle Rack and the Barkeep doesn't
  buy them.

### Farmer's Almanac

An in-game book with a page for every crop in the world: what to plant, how many growth stages,
what it gives, how to get more seeds, and whether it fits in a Produce Crate or Seed Bag. It also
has pages on the basics and on this mod's tools, and a clickable index.

- The crop list is built from the game itself, so it covers vanilla, every HarvestCraft crop and
  tree fruit (with the sapling to plant), and crops from other mods, in any language.
- Recipe: a book and any seed.

#### Seed Catalog

The Almanac's **Seed Catalog** pages tick off every crop you have found, grouped by the mod it
comes from (Minecraft, Reiko's Farming, then each other mod). The title page shows how far along
you are ("Seed Catalog: 19 of 168 found"); click it to jump to the catalog, and click a crop in
it to go to its page.

- A crop is **found** the first time you carry its seed or its produce (for tree fruit, its
  sapling too), however you got it: farmed, traded, looted or from a chest. A line over the hotbar
  says when one is added. Each player has their own catalog, kept through death.
- **Fill a section** (every crop from one mod) for a gift of **4 each of Growth, Quality and Yield
  Fertilizer**. Each section gives its gift once.
- **Find every crop in the world** for the **Cornucopia**, a horn of plenty that is never used
  up: right-click a crop and every plant in the 5x5 around it grows, as with Fertilizer, with a
  5-second cooldown. It can't be crafted.
- The gifts are loot tables (`reikosfarming:gameplay/seed_catalog/section` and `.../complete`), so
  a data pack can change them. Crops a pack wants left out of the catalog go in the item tag
  `reikosfarming:seed_catalog_ignored` (their seed or their produce).
- Turn it off with `seedCatalog = false` in `config/reikosfarming-common.toml`;
  `cornucopiaRadius` (2, so 5x5) and `cornucopiaCooldown` (100 ticks) are there too.

#### Animal Checklist

The Almanac's **Animal Checklist** ticks off every kind of animal you have found: vanilla's, this mod's
and those of any other mod. The title page shows how far along you are ("Animals: 87 of 237"); click it
to jump to the checklist, then click a kind of country (Savanna, Wetlands, Ocean...) for its animals.

- An animal is **found** the first time you get a good look at it: in front of you, in plain sight and
  within 16 blocks (behind glass counts). Through a **spyglass** it can be 96 blocks away. A line over the
  hotbar says when one is added, and finishing a kind of country is told in chat. Each player has their own
  checklist, kept through death.
- Point at an animal's name in the book to see **where it lives**: the biomes that spawn it, or for one
  that isn't found wild, how to get it ("Comes to a Bird Feeder filled with seeds").
- Nothing is written out by hand: the animals and their biomes are read from the game, so a new animal is
  on the checklist from the start. An animal at home in five or more kinds of country is under "All Over",
  and one that no biome spawns is under "On the Farm".
- For data packs: the entity type tag `reikosfarming:animal_checklist_ignored` leaves an animal out, and
  `animal_checklist_extra` puts one on that the game doesn't count as an animal. The language key
  `animal_checklist.reikosfarming.hint.<namespace>.<path>` says where to look for one in place of its biomes.
- Turn it off with `animalChecklist = false`; `animalChecklistRange` (16) and
  `animalChecklistSpyglassRange` (96) set how near an animal has to be.

#### Brewing

The Almanac's **Brewing** chapter lists every drink you can make and how: beer and ale, mead, wine,
cider and perry, rice wine and sake, spirits, fortified wines and vermouth, liqueurs, cocktails,
kombucha and kvass, then tea, coffee, juice and the other soft drinks. The title page shows how
many there are ("Brewing: 158 drinks" with HarvestCraft); click it to jump to the chapter, then
click a kind in its contents.

- Each drink has a line for every way it's made: which machine, what goes in, how many, and
  whether it needs water, ice, the cold or the warm. A Spirit Cask's ageing and the Ale Cask's
  brews are there too.
- Nothing is written out by hand: the chapter is read from the recipes loaded in the world, so it
  shows only what can be made in your game (no cocktail whose citrus isn't there), the
  HarvestCraft versions where they take over, and any drink a data pack adds to the crock, still,
  Infusion Jar, Bar Counter, Wine Press or Tofu Press.
- An ingredient that can be several things is named by its tag: "Fruit", "Sugar or Raisins". A
  data pack names its own tags with a `tag.item.<namespace>.<path>` key in a language file.

#### Baking

The **Baking** chapter, after Brewing, does the same for everything from the ovens: loaves, other
breads, pastries, cakes, cookies, pies, pizzas, toast and sandwiches, spreads and dips, and the
doughs that go in. The title page shows how many there are; click it to jump there, then click a kind in
its contents.

- Each bake has a line for every way it's made: the Bakery Oven (what goes in and how many come
  out), the Stone Hearth Oven (and how hot it must be), the Toaster Rack, the crafting grid, a
  Sourdough Starter or the Sandwich Board, and a reminder to let dough rise in a Proofing Basket.
- It's read from the recipes too, so HarvestCraft's bakeware recipes and other mods' breads, pies
  and cookies show up by themselves. Where something goes is decided by the item tags
  `reikosfarming:baking_book/<section>` (`loaves`, `breads`, `pastries`, `cakes`, `cookies`, `pies`,
  `pizzas`, `toast`, `spreads`, `doughs`, `other`), which take in `c:bread`, `c:foods/bread`, `c:foods/pie` and
  `c:foods/cookie`; a data pack can add to them. Anything an oven or the Toaster Rack makes that's
  in none of them goes under **Other bakes**, and a recipe of another mod's kind names the block it
  shows in recipe viewers.

#### Farm Ledger

A book that keeps itself: every crop you pick, every egg, bucket of milk, tuft of wool and bottle
of honey you collect, and every animal you breed is written down, so you can see how the farm is
doing over time. Right-click to open it.

- The **title page** has your totals (crops picked, animal goods, animals raised), your best day,
  and clickable contents.
- **This week**: a tally bar for each of the last seven days, for crops and for animal goods, with
  the week's total, how it compares with the week before (up or down, in %) and what you picked or
  gathered most.
- **Best crops**: every crop you have picked since the ledger began, most first, with how many came
  out gold (★) and silver (✦) quality.
- **Animal goods** and **animals raised**: totals for each.
- **Daily log**: a table of the last days (28 by default): crops, goods and animals bred each day.
- What counts: ripe crops picked any way (by hand, right-click, sickle, the tractor's Harvester,
  a broken melon, pumpkin, cocoa pod or nether wart); seeds don't. Milking cows and goats, eggs
  from hens and ducks, wool from shearing, honey and honeycomb from hives, and babies from breeding.
  Things that happen by themselves (a hen laying, a Shearing Station, an Auto-Harvester or Farm
  Golem picking) go in the ledger of the nearest player within 64 blocks.
- Each player has their own ledger, kept through death. Extra blocks can count as harvestable crops
  through the block tag `reikosfarming:ledger_crops`.
- Recipe: a book and quill, wheat and an egg (shapeless), unlocked by a book and quill or the
  Almanac.
- Config in `config/reikosfarming-common.toml`: `farmLedger` (on/off), `farmLedgerDays` (28, how
  many days the daily log keeps, 14 to 365) and `farmLedgerRange` (64 blocks; 0 means things that
  happen by themselves are never written down).

### Compost Bin and Fertilizer

A wooden bin that works like the composter, but it rots crops and plant scraps into
**Fertilizer** instead of bone meal.

- Right-click with anything the composter takes (seeds, leaves, crops, food scraps), or with any
  crop that fits a Produce Crate, which covers every HarvestCraft crop and fruit. Each item has the
  same chance to raise the level as in a composter (crops without a value count 65% of the time).
- After 7 levels it rots for a second, then shows dark compost. Right-click with an empty hand to
  take out one Fertilizer.
- Hoppers can feed it from above and pull Fertilizer out from below. Comparators read how full
  it is.
- **Fertilizer** is bone meal for a whole 3x3 patch: use it on a crop (or the farmland under it)
  and every plant around it grows. It only feeds crops, saplings and other plants in
  `reikosfarming:waterable`, so it never spreads grass or flowers. Dispensers can use it.
- Recipe: planks in a U around dirt (`P P` / `P P` / `PDP`), unlocked by any crop.

### Worm Composter and Vermicompost

Earthworms turn crops and scraps into **Vermicompost**, which makes a patch of farmland rich for a
few harvests.

- **Earthworms** turn up now and then when you dig dirt, grass, coarse dirt, rooted dirt, podzol or
  mud, or till them with a hoe: 1 time in 20 (`earthwormChance`), twice as often in the rain. The
  blocks are the `reikosfarming:worm_soil` block tag; digging is a global loot modifier
  (`reikosfarming:earthworms`).
- **Worm Composter**: a wooden bin with a bedding of shredded paper. Right-click with an Earthworm
  to put it in (it holds 16), and with anything the [Compost Bin](#compost-bin-and-fertilizer) takes
  to feed them: each item counts for 1 to 4 scraps by its compost value, up to 64 scraps. Every 8
  scraps become one Vermicompost. 16 worms make one every 30 seconds (`vermicompostTime`), and
  fewer worms work slower, so one worm alone takes 8 minutes. With two or more worms, each
  Vermicompost also breeds a new worm, until the bin is full.
- Right-click with an empty hand to take out the Vermicompost (it holds 16) and see what's in it
  and how long the next one takes. Sneak with an empty hand to take a worm out. You can see the
  bedding, the scraps, the worms and the dark castings inside.
- Hoppers can put worms and scraps in and take Vermicompost out. Comparators read the
  Vermicompost. Broken, it drops itself, its worms and its Vermicompost.
- **Vermicompost**: use it on farmland or a crop, and the 3x3 patch of farmland around it becomes
  rich for 4 harvests (`vermicompostHarvests`). Crops on rich soil get an extra 20% growth roll
  (`richSoilGrowthChance`), come out silver or gold 1.5 times as often (`richSoilQualityMultiplier`)
  and never catch blight or pests (`richSoilKeepsCropsHealthy`). It is kept beside the soil, so it
  stacks with Growth, Quality or Yield Fertilizer on the same farmland. Using more tops the patch
  back up to 4. Dispensers can use it, and a [Compost Tea Brewer](#compost-tea) steeps it into tea
  like Fertilizer.
- Recipe: wooden slabs round paper and dirt (`S S` / `SPS` / `SDS`), unlocked by an Earthworm.
  Breaks with an axe.

### Crop rotation

Farmland remembers the last crop harvested on it, and a different crop next gives a bigger harvest.

- When a ripe crop is harvested, the produce gets a quarter more (`cropRotationBonus`, at least
  one more) if the last crop harvested on that farmland was a different one. The same crop again
  gets no bonus, and no penalty either. Shiny crops count as their plain selves.
- **Legumes feed the soil**: the crop after one gets twice the bonus (at least two more). The
  legumes are the `reikosfarming:legumes` block tag, which holds HarvestCraft's alfalfa, beans,
  chickpeas, jicama, lentils, peanuts, peas and soybeans.
- It adds to Yield Fertilizer, and it works however the crop is harvested: by hand, right-click,
  sickle, Auto-Harvester, Farm Golem or the tractor harvester. Happy-villager sparkles show when a
  rotation pays off.
- Farmland forgets when it is dug up or turns back to dirt.
- Right-click farmland with both hands empty to see what grew there last (and how many times in a
  row), its fertilizer and harvests left, and whether it is rich.
- Turn it off with `cropRotation`.

### Scarecrow

A straw scarecrow with a carved pumpkin head. Nothing tramples farmland within 8 blocks of it
(`scarecrowRadius` in the config): not mobs, animals or players. Rabbits stop eating carrots and
foxes stop eating sweet berries near it too. Other mobs behave as usual, so sheep still eat
grass and farmer villagers still harvest.

- It is a point of interest, like a villager's bed, so the game finds the nearest one quickly
  instead of searching blocks.
- Recipe: a carved pumpkin over a hay bale between two sticks, on a stick (` C ` / `SHS` / ` S `).

#### Scarecrow outfits

A scarecrow wears one hat and one coat. Right-click it with an outfit to dress it; the one it wore
in that place comes back to you. Sneak and right-click it with an empty hand to take its coat off,
then its hat. Right-click it with an empty hand to see how far it guards and what it wears.
Breaking it drops the outfits too.

| Outfit | Slot | What it does | Recipe |
| --- | --- | --- | --- |
| **Straw Hat** | hat | Guards twice as far (16 blocks), and so does its coat. | wheat around string (` W ` / `WSW`) |
| **Lantern Hat** | hat | Shines like a lantern (light 15): monsters don't spawn close by, and crops keep growing at night. | a lantern on brown wool (` L ` / `WWW`) |
| **Pest Poncho** | coat | Crops in its reach never catch pests, and pests already on them leave. Blight still needs the Sprayer. | green wool around Crop Spray (`WCW` / `WWW` / `W W`) |
| **Spooky Cloak** | coat | Monsters in its reach can't grief: creepers don't break blocks, endermen don't pick them up, ravagers don't trample crops. | black wool around a spider eye (`WEW` / `WWW` / `W W`) |

- The outfit is part of the scarecrow's block state (`hat`, `coat`), so it shows on the model.
- Monsters ask "can I grief?" often (some every tick), so whether a Spooky Cloak is near each one
  is looked up at most once a second, and again at once when a scarecrow is placed, dressed or
  broken.

### Greenhouse Glass

Clear glass with a green frame for greenhouse roofs and walls. A plant with greenhouse glass
anywhere up to 16 blocks above it, with nothing solid in between, is in a greenhouse:

- Its farmland stays wet without any water, so crops grow in any biome: deserts, the Nether or
  the End, as long as there is light (level 9 or more).
- Each time it tries to grow and fails, it gets another 25% chance (`greenhouseGrowthChance`), so
  it grows faster.
- Other glass doesn't count unless a data pack adds it to the `reikosfarming:greenhouse_glass`
  block tag.
- Recipe: 8 glass around bone meal makes 8 (`GGG` / `GBG` / `GGG`).

### Hydroponic Tray

A copper basin of water with clay pebbles in the bottom that grows crops without soil, indoors
or out. Every crop grows on it (`#minecraft:crops` and HarvestCraft's crops, through the
`reikosfarming:hydroponic_plants` block tag); flowers and saplings still need soil.

- Plant seeds on it like on farmland. With water in it, crops grow as on wet farmland, and each
  time one tries to grow and fails it gets another 25% chance (`hydroponicGrowthChance`).
- It holds 2,000 mB (2 buckets) and uses 5 mB each time its crop tries to grow
  (`hydroponicWaterUse`), about 100 mB for a crop of wheat. On a dry tray the crop stops growing.
- Fill it with a water bucket, or set it on or beside an Irrigation Pipe, a Rain Collector or
  another mod's tank: once a second it tops itself up from them. Trays side by side even their
  water out, so one pipe feeds a whole bed.
- Water only goes in. Pipes don't count trays as tanks, so sprinklers never drink a tray dry.
- The water level shows inside it. Right-click with an empty hand to see how much it holds.
  Comparators read it too.
- Recipe: copper ingots around a clay ball (`C C` / `CLC` / `CCC`) makes 2.

### Greenhouse Controller

A white cabinet with a screen that checks the greenhouse its screen faces and runs its climate.
Put it inside the greenhouse, or set it into a wall with the screen facing in.

- Every 5 seconds it spreads out from the block in front of its screen through everything air
  passes (air, crops, torches, water, open doors, trapdoors and gates). If that reaches open sky,
  the greenhouse isn't sealed. Over 8,192 blocks of air (`greenhouseMaxSize`) counts as open too.
- The screen shows **red** when it is open, **amber** when it is sealed but less than half the
  roof is Greenhouse Glass, and **green** when it works. Comparators read 0, 7 or 15, so an open
  door can ring an alarm.
- While it works, climate control gives every crop inside another 15% chance to grow each time it
  fails (`greenhouseControllerGrowthChance`), on top of the glass's own 25%. Several controllers in
  one greenhouse don't add up.
- Right-click with an empty hand for a report: whether it is sealed and where the air gets out
  (shown with puffs of cloud), the size of the room and its roof, the crops inside, how many are
  under glass, on wet farmland, in Hydroponic Trays, dry or too dark, and the growth bonus.
- Recipe: iron around Greenhouse Glass over copper and redstone (`III` / `IGI` / `CRC`).

### Cold Frame

A low wooden box of soil under a glass lid, for starting seedlings early and growing crops where it
snows.

- Plant seeds on it like on farmland: every crop that grows in a Hydroponic Tray grows here
  (`reikosfarming:cold_frame_plants`). The soil never dries out. The glass box stands round the
  crop, fence high, so animals can't trample or eat it; right-click harvesting and sickles reach
  the crop as usual.
- With the lid **shut**, a seedling (a crop in the first half of its growing) gets another 50%
  chance each time it tries to grow and fails (`coldFrameSeedlingChance`).
- Right-click with an empty hand to prop the lid open or shut it; a redstone signal opens it, like
  a trapdoor. A solid block on top leaves no room for the glass, so the frame stays open.
- In **hot biomes** (temperature 1 or more, `coldFrameOverheatTemperature`: deserts, savannas,
  badlands), a shut frame in the sun overheats by day and nothing in it grows until the lid is
  opened, night falls or it rains.
- **Frost**: in biomes cold enough to snow, crops out in the open grow at half speed
  (`coldBiomeGrowth`), don't grow at all while it snows, and each try during snowfall has a 10%
  chance (`frostBiteChance`) to nip an unripe crop back a stage. A shut Cold Frame, Greenhouse
  Glass or any roof shelters them. Turn it off with `frostInColdBiomes`; tag
  `reikosfarming:frost_tender` says which crops feel it.
- Recipe: three glass panes over planks, dirt and planks (`GGG` / `PDP`).

### Grow Lights

Copper lamps with a face of pink and violet lights, for growing crops underground, in a barn, or
through the winter.

- A Grow Light faces the way it's placed: hang it under a ceiling and it shines down, put it on a
  wall and it shines out. It shines on the crops in front of it, **1 to 6 blocks away**
  (`growLightReach`) and **2 to each side** (`growLightRadius`): a 5x5 bed under a hung light.
- It's lit by a **Windmill** on a column of Mill Shafts above it, or a **Water Wheel** whose shafts
  reach its side, like a [Grain Mill](#windmill-and-grain-mill). Lights that touch, in any
  direction, make a **string** that shares the power: each mill feeding it lights **16 lights**
  at full speed (`growLightsPerMill`; a windmill low down turns slower and lights fewer), the
  nearest to the power first. A redstone signal switches a light off and leaves its share to the
  others.
- Under a lit light, a crop that fails its own roll to grow gets another 20% chance
  (`growLightGrowthChance`), it's sheltered from frost in snowy biomes, and potted citrus,
  bananas and other greenhouse fruit count as indoors. It gives light 15, so crops grow even where
  it's dark.
- **Crops shut away from the sky** (no daylight reaches them at all: underground, or in a room with
  no windows) grow at **half pace** without a Grow Light over them (`sunlessCropGrowth`; 1 turns
  this off). Mushrooms and truffles don't mind. The `reikosfarming:needs_sunlight` block tag says
  which crops do.
- Right-click with an empty hand to see how many lights the string has, how many are lit and by
  what.
- Recipe: three copper ingots over an amethyst shard, glowstone dust and an amethyst shard
  (`CCC` / `AGA`) make 2. Breaks with a pickaxe.

### Greenhouse fruit: strawberries, melons, citrus and bananas

Fruit that grows all year under glass: at full pace under Greenhouse Glass, any roof or a shut Cold
Frame, at half pace in the open (`greenhouseFruitOutdoorGrowth`), and not at all out in snowy
biomes. Right-click a growing plant with an empty hand to see how it's getting on.

- **Strawberries**: plant a **Strawberry Runner** on grass, dirt or farmland. It grows leaves,
  flowers and berries (`strawberryGrowthChance`); right-click (or use a sickle, the Auto-Harvester
  or a Farm Golem) to pick 2 to 3, and it fruits again. A grown plant sends runners into empty
  farmland beside it (`strawberryRunnerChance`), and shears snip one off a flowering plant. Wild
  strawberries grow in forests and meadows.
- **Melons and cantaloupes** climb the Grape Trellis: right-click one with melon or **Cantaloupe
  Seeds**. A ripe vine gives 3 to 5 melon slices or 2 to 3 cantaloupes, which give their seeds.
- **Citrus**: a **Citrus Pot** (terracotta round some dirt) takes a **Lemon**, **Lime**, **Orange**,
  **Grapefruit** or **Olive Seedling**, or the fruit itself. The dwarf tree grows
  (`citrusGrowthChance`), blossoms (bees feed on it, for Citrus Blossom Honey) and fruits; picked, it
  gives 2 to 4 and fruits again. Breaking the pot gives the seedling back.
- **Bananas**: a **Banana Sucker** in an empty Citrus Pot makes a **Potted Banana Plant**. It grows
  (`bananaGrowthChance`), hangs a purple banana heart, then a bunch; cut, it gives 3 to 5 **Bananas**
  (`c:crops/banana`, `c:fruits/banana`), now and then a new sucker (`bananaSuckerChance`, 25%), and
  fruits again. Breaking it gives the pot and a sucker back. Suckers turn up in jungle grass and ferns
  (`wildBananaChance`, 2%). So Banana Bread bakes in any game.
- Wandering traders sell runners, cantaloupe seeds, seedlings and banana suckers. With HarvestCraft 2,
  its strawberries, cantaloupes and (with Trees) citrus fruit, olives and bananas are picked instead
  of this mod's; lemons and limes of either mod go in cocktails, and olives of either into olive oil
  and tapenade.

### Window boxes, planters and kitchen herbs

**Window Boxes** and **Planters** in all eleven woods, and a **Terracotta Planter**, for growing on
walls, sills and balconies.

- A window box hangs on the wall it's placed against, stands on the floor on little feet, or sits
  over a fence, wall or iron bars (block tag `reikosfarming:planter_railings`). Boxes side by side
  join into one long box. Recipe: planks, dirt and planks over two iron nuggets, for two.
- Plant herbs, flowers, crops or berry bushes straight into the soil: no hoe and no water needed, it
  stays moist. Saplings, nether wart, azaleas and bamboo shoots don't take (block tag
  `reikosfarming:not_for_planters`; `reikosfarming:planter_plants` lets others in).
- Five **kitchen herbs** grow on farmland like any crop, and twice as fast in a box or planter
  (`planterHerbBonus`): **Basil**, **Mint**, **Parsley**, **Rosemary** and **Thyme**. Their seeds turn
  up in wild grass where each likes to grow (`wildHerbChance`, biome tags
  `reikosfarming:wild_<herb>_biomes`), and wandering traders sell four for an emerald. Ripe mint creeps
  into an empty box or planter right beside it (`mintSpreads`).
- In the kitchen: **Mint Tea** (in HarvestCraft's pot when Food Core is there), **Pesto** (basil,
  cooking oil and cheese) and **Pesto Pasta**, **Herb Butter** (butter and any two herbs), and the
  **Mint Julep** and **Mojito** at the Bar Counter. Herbs dry on a Drying Rack and are in
  `c:herbs/<herb>`, `c:crops/<herb>` and `reikosfarming:fresh_herbs`.

### Herb preserves: oils, vinegars and salts

Keep the kitchen garden and the hot peppers in bottles and jars.

- **Salt Pan** (`B B` / `BBB` of bricks): set it out under the open sky and fill it with a water
  bucket. By day, out of the rain, the sun dries it a step each random tick or so
  (`saltPanDryingChance`, twice that in hot, dry biomes); after three it's a crust of **Salt**. Rake
  it up with an empty hand: two at a time (`saltPanYield`), three in beach and ocean biomes. With
  HarvestCraft 2's Food Core, the pan gives its Salt. Salt is in `c:salt`, so HarvestCraft's recipes
  take this mod's too.
- **Herb oils and flavoured vinegars** steep in the [Infusion Jar](#infusion-jar-and-liqueurs) like a
  liqueur: a bottle of cooking oil (`reikosfarming:infusing_oils`, any `c:cookingoil`) or of vinegar
  (`reikosfarming:infusing_vinegars`, any `c:vinegar`) with one herb each. Basil, rosemary, garlic or a
  hot pepper make **Basil**, **Rosemary**, **Garlic** or **Chili Oil**; mint, thyme, garlic or a hot
  pepper make **Mint**, **Thyme**, **Garlic** or **Chili Vinegar**.
- **Flavoured salts**: two salt with a herb (`reikosfarming:salt_herbs`), garlic or a hot pepper make
  two **Herb**, **Garlic** or **Chili Salt**; salt in the Smokehouse turns to **Smoked Salt**.
- **Seasoning**: craft any of the oils, vinegars or salts (`reikosfarming:seasonings`) with up to
  eight of one food. Each fills `seasonedNutrition` (1) more and a little more saturation, and says
  what it was seasoned with (component `reikosfarming:seasoned`); the bottle comes back. The chili
  ones are in `reikosfarming:hot_sauces` and the `reikosfarming:heat` data map instead (Chili Oil is
  Medium, the vinegar and salt Mild), so they spice food like a hot sauce.
- **Pickles**: hot peppers or garlic in a Fermentation Crock with a vinegar in the seasoning slot
  pickle into **Pickled Peppers** (Mild) and **Pickled Garlic**, no brine needed.

### Tea house: kettle, teapot and teacups

Brew tea properly and serve it, to yourself and to the village.

- **Tea Kettle** (copper and an iron nugget): fill it with a water bucket (four teapots' worth) or a
  water bottle (one) and set it on anything that heats a Toaster Rack
  (`reikosfarming:kettle_heat_sources`: a lit campfire, fire, magma, a lit furnace, the Bakery Oven,
  the Canning Stove or a Charcoal Brazier). It boils in `kettleBoilTime` ticks, faster over charcoal,
  and whistles. Sneak and right-click it empty-handed to lift it off: the water stays hot for
  `kettleStaysHot` ticks (component `reikosfarming:kettle_water`).
- **Teapot** (white terracotta and blue dye): put in one helping of loose tea, then pour on hot water
  from the kettle. It steeps (`teaSteepTime`) into four cups; right-click it with a Teacup to pour one,
  or empty-handed to take one. Sneak with an empty hand to pick it up, tea and all (component
  `reikosfarming:teapot_contents`). Comparators read how many cups are left.
- What steeps (recipe type `reikosfarming:steeping`: `tea`, `result`, optional `stewed`, `time`):
  Dried Tea Leaves into Tea, fresh tea leaves into **Green Tea**, Dried Chamomile into Chamomile Tea,
  mint into Mint Tea, Dried Herbs into Herbal Tea, and four **blends**: **Chai** (dried leaves,
  cinnamon and pepper; Absorption), **Earl Grey** (dried leaves and an orange or lemon; Night
  Vision), **Garden Tea** (mint, thyme and rosemary; Resistance) and **Bedtime Tea** (dried chamomile
  and mint: soothes like chamomile and counts as a night's rest, so no phantoms). Black and green tea
  left sitting `teaStewTime` ticks turn to bitter **Stewed Tea**. With HarvestCraft 2, its Hot Tea,
  Green Tea, Earl Grey and Chai Tea come out of the pot instead.
- **Teacups** (white terracotta and blue dye, for four) take any tea, coffee or cocoa
  (`reikosfarming:teacup_drinks`), poured from the teapot or on a crafting grid, and stand on tables
  like Mugs and Wine Glasses. A cup of tea works like the tea itself: it perks
  you up, warms you and soothes.
- **Guests**: in the afternoon, a teapot of tea with an empty Teacup set on a table beside it calls a
  villager over from up to `teaGuestRange` blocks away for a cup (`teaGuests`). They like whoever
  brewed it the better (`teaGuestGossip`, half again for a blend, `reikosfarming:blended_teas`), and
  sometimes leave an emerald by the cup (`teaGuestTipChance`). Each villager comes once a day.

### Bamboo grove

Vanilla bamboo, grown into a grove for shoots, poles and garden gear.

- **Bamboo Shoots**: where 4 or more grown canes (4 blocks tall or more) stand within 3 blocks of
  each other (`bambooGroveCanes`), the canes now and then send up a shoot on the ground nearby
  (`bambooShootChance`). Break a shoot to pick it (2 from a grown one), or leave it to grow
  (`bambooShootGrowthChance`, or bone meal) into a new cane. Plant shoots where bamboo grows.
- Shoots are vegetables (`c:vegetables/bambooshoot`): eat them raw, roast them in a furnace or
  smoker, or pickle them in the [Fermentation Crock](#fermentation-crock).
- **Bamboo Poles**: three bamboo in a column make 2 poles. Poles and string make:
  - the **Bamboo Trellis** (`P P` / ` S ` / `P P`, 4), which grows grapes, hops, melons and
    cantaloupes just like the Grape Trellis;
  - the **Bamboo Pole Fence** (`PSP` / `PSP`, 3), which joins other fences, and its **gate**
    (`SPS` / `SPS`);
  - **Garden Stakes** (a pole and a string, 3).
- **Garden Stakes**: stand one on the farmland beside a crop that likes a stake, and the crop gives
  a quarter more (`gardenStakeBonus`), at least one more, however it's picked. The crops are in
  `reikosfarming:stakeable_crops`: sunflowers, and HarvestCraft 2's tomatoes, peppers, eggplant,
  beans, peas, cucumbers, tomatillos, okra, blackberries, raspberries, kiwi and grapes.

### Mushroom Bed and Black Truffles

A wooden box of compost for a mushroom cellar. Right-click it with a brown or red mushroom or a
Black Truffle to plant it on top. It grows in four stages, like beetroot, but only in the dark:

- Mushrooms grow at light 7 or less (`mushroomMaxLight`), Black Truffles only at light 3 or less
  (`truffleMaxLight`). Open sky counts as full light day and night, so a bed needs a roof: a
  cellar, or a room with no windows and the lamps switched off. Torches give 14 next to them and
  1 less each block away.
- Each random tick in the dark, a mushroom grows a stage at a 35% chance (`mushroomGrowthChance`),
  so it ripens in about 10 minutes; truffles grow at half that, in about 20. Bone meal works too,
  in the dark only.
- Right-click a bed or a growing mushroom with an empty hand to see the light level and whether it is
  dark enough.
- They are picked like crops: right-click, sickles, the Auto-Harvester and the tractor's harvester
  all pick and replant them. A ripe mushroom gives 2 to 4 mushrooms, a ripe truffle 2 to 3
  truffles (Fortune adds more), and one goes back in.
- Ripe brown and red mushrooms turn up a Black Truffle 1 time in 20. That is how the first one is
  found.
- Black Truffles are food (3, 0.8) and can come out silver or gold like other produce. They are in
  `c:mushrooms` and `c:mushrooms/truffle`, the tags HarvestCraft 2 uses, so its mushroom dishes
  (risotto, lasagna, cream of mushroom and the rest) take them.
- **Truffle Mushroom Stew**: a bowl, a Black Truffle, a brown and a red mushroom. Food 10 (0.8); the
  bowl comes back.
- Mushrooms on beds don't catch blight, aren't watered and aren't tended by bees: they are left out
  of `#minecraft:crops` and listed in `reikosfarming:right_click_harvestable` directly. Mushrooms
  and truffles fit in Produce Crates.
- The Farmer's Almanac has a page for each, under "Plant: ... on a Mushroom Bed".
- Recipe: Fertilizer over dirt, in a box of planks (`PFP` / `PDP`).

#### Mushroom spores

- **Spreading**: a ripe mushroom or truffle left on its bed in the dark now and then drops spores
  on an empty Mushroom Bed within 2 blocks (and a block up or down), and a young one of the same
  kind sprouts there. Each random tick there is a 20% chance (`mushroomSpreadChance`), about once
  every 5 minutes; truffles spread at half that. Only beds dark enough for that kind count. Ripe
  ones give off a few drifting spores so you can tell.
- **Spore Jar**: carries spores to beds further away. Right-click a ripe mushroom or truffle to
  collect 4 beds' worth of spores; it drops back a stage instead of being picked. A jar holds one
  kind at a time, up to 16. Right-click a Mushroom Bed to sow the empty beds in the 3x3 patch
  around it, one spore each. The jar shows the colour of its spores, with a bar for how many are
  left. Right-click harvest leaves ripe mushrooms alone while you hold it.
- Recipe: a glass bottle and paper (shapeless).

### Auto-Harvester

An iron machine that harvests and replants ripe crops by itself. Every 2 seconds
(`autoHarvesterInterval`) it picks every ripe crop within 4 blocks (`autoHarvesterRadius`, a
9x9 square) on its own level and one block up or down, the same way right-click harvesting does,
and keeps what it picks in 18 slots.

- Right-click it to take everything out. Hoppers and pipes can pull from any side; nothing can be
  put in. Comparators read how full it is.
- A redstone signal pauses it, like a hopper: the lamp on its sides turns from green to red.
- When every slot is in use it stops and leaves the crops on the plant until you empty it.
- It works on everything right-click harvest works on (`reikosfarming:right_click_harvestable`),
  so every HarvestCraft crop too, and its harvest can come out silver or gold quality.
- Recipe: an iron sickle over a hopper in iron, with redstone (` S ` / `IHI` / `IRI`), unlocked
  by the iron sickle.

### Farm Golem

A helper made of a hay bale, in a burlap-sack head and a straw hat, that looks after a field by
itself. It walks to the nearest ripe crop, harvests and replants it, then on to the next, so it
works its way along the rows, and keeps the harvest in the basket on its back. Once the basket is
full, or nothing's ripe, it carries the harvest to a chest by its home.

- **Set it down** by right-clicking the ground with it. That spot is its home: it looks after the
  ripe crops within 10 blocks of it (`farmGolemRadius`, a 21x21 square), three blocks up or down.
  With nothing to do, it potters about by its home.
- **Storage:** it unloads into a chest, barrel, Produce Crate, Seed Vault or hopper within 4
  blocks of its home (the `reikosfarming:farm_golem_storage` block tag). It never puts the harvest
  in a composter, Compost Bin, Seed Maker or Silo. With no storage by its home, the harvest stays
  in its basket (18 stacks), and once that's full it stops and leaves the crops on the plant.
- It harvests the same way right-click harvesting does, so it works on vanilla crops, every
  HarvestCraft crop and the hybrid crops: the harvest can come out silver or gold, Fertilizer in
  the soil is used, and a shiny hybrid is replanted shiny.
- **Right-click** it to open its basket (the harvest only comes out) and see how many crops are
  ripe in its field and where the harvest goes. **Sneak and right-click** with an empty hand to
  pick it up, basket, name and all.
- **To move it** to another field, put it on a lead and walk it there: it stops work while it's
  on the lead, and where the lead comes off becomes its new home. Or pick it up and set it down
  again.
- It never tramples farmland. A **hay bale** mends 10 of its 40 health. Broken, it drops its
  basket and the hay bale it was made from.
- The produce it carries most of shows in its basket, heaped higher the fuller it is.
- Recipe: a carved pumpkin on a hay bale, iron ingots either side and two sticks for legs
  (` P ` / `IHI` / `S S`), unlocked by a hay bale or a carved pumpkin.

### Farm Dog

A sheepdog that looks after a farm: it herds stray animals into their pens and chases pests off
the crops. Farm Dogs live wild in plains, sunflower plains and meadows (the
`reikosfarming:spawns_farm_dogs` biome tag), alone or in pairs.

- **Taming:** feed a wild dog bones (`c:bones`); each bone has a one in three chance. A wild dog
  follows you while you hold a bone. A tamed dog starts out staying where it is.
- **Right-click** your dog to switch it between **stay**, **follow you** and **work**. A dog told
  to work looks after the farm within 16 blocks of that spot (`farmDogRadius`, a 33x33 square),
  four blocks up or down. **Sneak and right-click** it to hear how the farm is doing: how many
  strays and pens it sees, and how many crops have bugs or rabbits in them.
- **Herding:** a pen is any space fenced in around a **Feeding Trough** (fences, walls, fence gates
  or a two-high wall of blocks). Cows, mooshrooms, sheep, pigs and chickens (the
  `reikosfarming:farm_dog_herds` entity tag) outside a pen are strays. The dog circles round behind
  a stray and drives it, and any others of its kind close by, to the pen where that kind already
  lives (or an empty one, or the nearest). When the fence is in the way it runs ahead, opens the
  gate, and shuts it again once the animals are in. Animals already in a pen, or shut in anywhere
  else, are left alone.
- **Pests:** it sniffs the bugs off crops that have pests (blight it can't help with), and barks
  rabbits and foxes (`reikosfarming:farm_dog_chases`) out of the field. Rabbits kept in a pen are
  not pests.
- On a **lead** it stops work, and where the lead comes off becomes its new spot. It never
  tramples farmland.
- **Meat** (`reikosfarming:farm_dog_food`: raw and cooked meat and the smoked meats) heals it and
  breeds two tame dogs; the puppy belongs to the same owner, follows them, and takes a parent's
  coat. Puppies don't work until they've grown. Dye colours its collar.
- Three coats: black and white, red and white, and tricolour. It has 20 health.

### Working dogs: Great Pyrenees, Jack Russells and Bloodhounds

Three more dogs with jobs of their own. Bones, right-clicks, leads, collars and puppies work as with the
[Farm Dog](#farm-dog), and none of them herds or looks after crops.

- **Great Pyrenees** live wild in meadows, groves and snowy plains (`reikosfarming:spawns_great_pyrenees`), white or
  badger-marked. One at work lives with the farm animals within `guardianDogRadius` (24) blocks of its spot
  (`reikosfarming:guardian_dog_guards`): it lies down among them by day, walks round them at night, and when they
  move on, so does it (`guardianDogsFollowHerd`).
  - No wild animal picks one of its herd to hunt. Those that come near (`reikosfarming:guardian_dog_sees_off`) it runs at, barking.
    Small ones run at that. Wolves, bears, big cats and the like (`reikosfarming:stands_up_to_dogs`) have to be bitten first.
- **Jack Russell Terriers** live wild in plains, sunflower plains and birch forests (`reikosfarming:spawns_jack_russell_terriers`). One at
  work runs down mice, silverfish and endermites (`reikosfarming:terrier_catches`) within `terrierRadius` (16) blocks, and
  digs moles out and chases them off for good (`terriersDigOutMoles`). It leaves alone what has a name.
- **Bloodhounds** live wild in forests, dark forests and taiga (`reikosfarming:spawns_bloodhounds`), and find animals.
  - **Scent Rag** (any carpet and a string): rub it on an animal, and let your Bloodhound sniff it. It tracks down that very one,
    up to `bloodhoundRange` (160) blocks off, half that in the rain, and waits for you if you fall behind. There it bays, and the
    animal glows for `bloodhoundGlowTime` (600 ticks).
  - It finds the nearest animal of a kind from something of that kind: wool, a feather, an egg, leather, an antler. The
    `reikosfarming:scents` item data map says what smells of what; another mod can add to it.
  - At work it noses out raiders (`reikosfarming:bloodhound_routs`), even asleep, and sends them packing.
- **Dog Whistle** (two iron nuggets and a string): all your dogs and tame wolves within `dogWhistleRange` (64) blocks come to you.
  Sneak as you blow and they stay where they are.

### Pet dogs, the Dog Sled and the Ball

Eight breeds of dog that don't live in the wild, so they take no room from the wild animals:

- **A puppy of two tame wolves** is one of them `petBreedChance` (25%) of the time, by the coat of one of its parents: snowy wolves
  have Huskies, spotted ones Dalmatians, chestnut ones Golden Retrievers, woods ones German Shepherds, rusty ones Dachshunds, black
  ones Poodles, striped ones Pugs, pale ones Saint Bernards and Golden Retrievers, ashen ones Huskies and Saint Bernards. One in four
  is a surprise. Two of a breed have more of the same, and any two dogs can breed: a puppy takes after one parent.
- **Wandering traders** sometimes sell a puppy in a Wicker Carrier, for 12 emeralds (`tradersSellPets`). Let out, it's yours.

Bones, right-clicks, leads, collars and puppies work as with the [Farm Dog](#farm-dog). Each breed has work of its own:

- **Husky** (grey, black or red and white): pulls the Dog Sled, never freezes, and walks on powder snow. At work it digs the snow away
  within `huskyDigRadius` (7) blocks of its spot. On clear nights huskies howl together.
- **Dalmatian** (black or liver spots): puppies are white, and the spots come in as they grow. Beside your horse, it makes the horse
  `dalmatianHorseBoost` (15%) faster. At work it stamps out fires within `dalmatianFireRadius` (16) blocks, and whoever's burning.
- **Golden Retriever** (golden, cream, dark golden): at work within 4 blocks of a chest or any store with nine slots or more, it picks up
  what lies about within `retrieverRadius` (12) blocks, carries it in its mouth and puts it in.
- **German Shepherd** (black and tan, sable, black): goes for whatever attacks you. At work it goes for monsters within `guardDogRadius`
  (16) blocks. It barks at creepers, and they keep away from it.
- **Dachshund** (red, black and tan, liver and tan): at work it bolts badgers from their setts for good, and cleans silverfish out of
  infested stone, within `dachshundRadius` (16) blocks.
- **Poodle** (white, black, apricot): shears give it a show clip and then a sporting clip, with wool each time. The curls grow back in
  `poodleCurlTime` (24000 ticks). At work it dances, and farm animals within 10 blocks cheer up.
- **Pug** (fawn, black, silver): each villager that meets it thinks better of you once a day (`pugCharm`, 5), so prices drop. At work it
  makes the rounds of a village. It naps, and snores.
- **Saint Bernard** (red and white, mahogany): wears a barrel under its chin (shears take it off). Fill that with a spirit, a liqueur or a
  hot drink (`reikosfarming:rescue_keg_drinks`): 3 swigs a drink, up to 9. Badly hurt or freezing players get a swig, which mends and
  warms them: you while it follows you, or anyone within `rescueDogRadius` (20) blocks of its spot at work.

Things for them:

- **Dog Sled** (a lead, three sticks, a wooden chest and two iron ingots): place it and right-click it with your huskies following you, or
  lead dogs up to it. Up to six pull it, two by two. Drive it like a boat, standing on the runners: `dogSledSpeed` (13 blocks a second)
  over snow and ice (`reikosfarming:sled_glides_on`) with six huskies, two fifths of that with one, and a third of it over anything
  else. Other breeds in `reikosfarming:pulls_dog_sled` (Saint Bernards, German Shepherds, Great Pyrenees) pull 60% as hard. Sneak and
  right-click opens the basket (27 slots). Hit it to pick it up with its load.
- **Ball** (any wool and leather make two): throw it, and a dog or tame wolf that's following you brings it back.

### Pet cats

Six breeds of cat, found the same way: from two tame cats (`petBreedChance`) or a wandering trader. Tabbies have Maine Coons,
siamese cats Siamese, persians Persians, white and all-black cats Sphynxes, red and tuxedo cats Bengals, British shorthairs and
Jellies Scottish Folds, ragdolls Siamese or Persians, calicos Maine Coons or Scottish Folds.

They do whatever cats do: sit, nap on beds, keep creepers and mice away, bring presents, live in a Cat Basket, and chase a Feather
Lure. Each comes in three coats, and has something of its own:

- **Maine Coon**: big, with a ruff. It keeps mice from moving in within `maineCoonGuardRadius` (32) blocks, twice as far as other cats.
- **Siamese**: kittens are pale and darken as they grow, and cats that live in the cold are darker still. It yowls when monsters
  within `siameseWarningRadius` (20) blocks come for you, and they glow for ten seconds.
- **Persian**: a Grooming Brush gets Cat Fluff from it every `catFluffTime` (12000 ticks). Cat Fluff counts as down
  (`reikosfarming:down`) for pillows and quilts.
- **Sphynx**: hairless. It curls up by fires, furnaces and stoves within 8 blocks, and gives you Warmth when you're beside it. It
  wears a **Cat Sweater** (knitted from yarn like the other knits, dyeable; shears take it off).
- **Bengal**: spotted. Near water it catches a fish every `bengalFishTime` (6000 ticks) or so, for you or for the bank.
- **Scottish Fold**: folded ears, sits like a Buddha. Within 12 blocks of your bed when you wake, it has a present for you
  `foldGiftChance` (70%) of the time (loot table `reikosfarming:gameplay/scottish_fold_present`).

### Crop quality

Ripe crops sometimes give silver or gold quality produce. Each food item from a ripe crop has a
15% chance to be silver (`cropQualitySilverChance`) and a 5% chance to be gold
(`cropQualityGoldChance`). It works however the crop is harvested: by hand, right-click, sickle,
Auto-Harvester or Farm Golem.

- Silver fills you up a quarter more and gold half as much again (at least 1 and 2 more hunger
  points), with saturation to match. A gold carrot gives 5 instead of 3.
- Quality items show a silver or gold star in inventories and a line in their tooltip. Each
  quality stacks with itself, not with plain produce.
- Only food gets quality, and only plain food with no side effects: wheat, seeds and poisonous
  potatoes stay as they are. Replanting always uses a plain item when there is one.
- Quality Fertilizer triples both chances for its harvests, and soil made rich with
  [Vermicompost](#worm-composter-and-vermicompost) multiplies them by 1.5.
- Crops are picked by the `reikosfarming:quality_crops` block tag (`#minecraft:crops` and every
  HarvestCraft crop and tree fruit). It is done with a global loot modifier
  (`reikosfarming:crop_quality`), so no loot tables are replaced. Set both chances to 0 to turn
  it off.
- Quality items carry the `reikosfarming:quality` component and their own `minecraft:food`
  values, so food mods show the right numbers.

### Crop diseases and pests

Now and then a growing crop gets sick. There are two kinds, and you can tell them apart:

- **Blight** (pale grey spores drifting off the crop): the crop stops growing, and blight spreads
  quickly to the crops around it.
- **Pests** (little bugs buzzing around it): the crop stops growing and the bugs eat it back one
  stage at a time, until nothing is left. They move on to nearby crops more slowly than blight.

Right-click a sick crop with an empty hand to see what it has. Bone meal and fertilizer don't
work on sick crops.

Big fields of one crop are most at risk, as on a real farm. Each time a crop tries to grow it has
a small chance to get sick (`cropDiseaseChance`, 0.001), scaled by how many of the 8 crops around
it are the same crop. A crop with fewer than 3 of its own kind around it never gets sick by
itself, so fields planted in alternating rows of different crops stay healthy (a sick neighbour
can still pass it on). Blight spreads with `cropDiseaseSpreadChance` (0.2) each time a sick crop
would grow, pests at half that. It works on `#minecraft:crops` and every HarvestCraft field crop
(the `reikosfarming:disease_prone` block tag), not on tree fruit. Set `cropDiseases = false` to
turn it all off.

### Sprayer and Crop Spray

The cure. Right-click crops with the **Sprayer** to spray the 3x3 patch you're looking at: blight
and pests there are cured, and the crops stay safe from both for a Minecraft day
(`cropSprayProtection`, 24000 ticks), even next to sick crops.

- It holds 8 sprays, shown as a green bar. When it runs dry it refills itself from a bottle of
  **Crop Spray** in your inventory and gives the empty bottle back.
- Crop Spray is a copper and lime wash, like the Bordeaux mixture real farmers use: a water
  bottle, a copper ingot and bone meal (shapeless).
- Sprayer recipe: an iron wand over a glass bottle on a copper tank (`  I` / `CB ` / `CC `),
  unlocked by a copper ingot.

### Animal Feed

Feed made from crops, for farm animals: cows, mooshrooms, pigs, sheep, chickens, rabbits,
goats, horses, donkeys, llamas and camels (the `reikosfarming:eats_animal_feed` entity type tag).
Right-click an animal with it:

- **Babies** grow up faster: each feed skips a quarter of their 20 minutes of growing up
  (`animalFeedGrowth`), so four feeds grow up a newborn. Wheat and other foods skip a tenth of
  what's left.
- **Adults** that just had a baby can breed again sooner: each feed takes a quarter off the
  5 minute wait (`animalFeedCooldownCut`).
- **Adults** that are ready go into love mode, so feed breeds every one of these animals, whatever
  they normally eat. Horses, donkeys, llamas and camels must be tamed first, as usual.
- If it would do nothing (the animal is already in love), the feed isn't used.
- Recipe: any three crops and any seed make four (shapeless), HarvestCraft's included.

### Feeding Trough

A wooden trough that hands out Animal Feed by itself, for a pen of farm animals.

- Right-click with Animal Feed to fill it; it holds a stack. A hay bale from the Hay Baler is
  9 feed. Hoppers and pipes can fill it from any side but can't take the feed back out. Empty-handed, right-click shows how much is left.
  The feed in it rises in quarters, and comparators read how full it is.
- Every 2 seconds it gives one feed to an animal within 6 blocks (`troughRadius`, a 13x13 pen),
  on its own level and two blocks up or down:
  - first a grown animal that is ready to breed, but only when it will have a partner: another of
    its kind is already in love, or a second one is ready to feed next. So it breeds them two at a
    time and never wastes feed on an animal alone;
  - otherwise a baby, which grows up faster, as with hand feeding.
- It stops breeding a kind of animal once 16 of that kind are in its reach, babies included
  (`troughAnimalLimit`), so a pen doesn't fill up forever. It still feeds the babies.
- Animals still waiting to breed again are left alone to save feed; the trough breeds them as soon
  as they are ready.
- Troughs placed end to end join into one long trough. Broken, a trough spills its feed.
- Recipe: five wooden slabs in a U (`S S` / `SSS`), unlocked by Animal Feed.

### Rotational grazing: Pasture Gates and the Grazing Plan

Fence your pasture into paddocks and move the herd round them, so the grass gets a rest and the
animals stay healthy.

- A **Pasture Gate** works like any fence gate, and looks after the paddocks on both sides of it:
  the fenced ground an animal could walk to from it (`pastureReach`, 16 blocks each way). Ground
  that isn't fenced in, or has fewer than 4 patches of grass or dirt, isn't a paddock.
- Every 10 seconds each grown grazing animal in a paddock (cows, mooshrooms, sheep, goats, horses,
  donkeys, mules, llamas and camels, `reikosfarming:grazers`) may take a mouthful (`pastureBiteChance`):
  the best grass near it, tall grass cropped short, short grass to the turf and, when there's
  nothing better, the turf down to dirt. It fills the animal, more from tall grass.
- **Grass grows back** a step at a time: dirt greens over, turf grows short grass and short grass
  grows tall (`pastureRegrowth`), four times as fast while the paddock rests empty.
- **Fresh pasture** (60% grass or more) cheers its animals and halves their chance of falling sick;
  a paddock grazed **bare** (under 30%) makes them unhappy. Animals that graze one paddock for
  three days (`pastureWormTime`) pick up **worms** and may fall sick even when they're content,
  until the paddock rests a day (`pastureRestTime`).
- Sneak and right-click a Pasture Gate with an empty hand to see how both sides are doing: how
  much grass, how many animals, and how long it has been grazed or rested.
- A **Grazing Plan** keeps up to 8 gates: right-click a Pasture Gate with it to put it in the plan
  or take it out, and use it to read the plan: every paddock behind those gates, and which herd to
  move on to which rested paddock. Sneak and use it to clear it. Animals' status shows their
  paddock too.
- Paddocks only change behind Pasture Gates, so other pastures work as before. `rotationalGrazing`
  turns it all off.
- Recipes: a fence gate and white dye make a Pasture Gate; paper, a wooden slab and black dye make
  a Grazing Plan.

### Silo

A round metal tower that slowly turns spare crops into Animal Feed.

- Stack Silo blocks to build it as tall as you like (up to 64 work as one silo). The top block gets
  a red domed roof and the bottom one a stone footing; the ladders line up.
- Every block holds 256 crops and 256 feed (`siloCapacity`) and turns one crop into one feed every
  5 seconds (`siloFermentTime`). All the blocks work at once, so a taller silo holds more and
  makes feed faster. New crops are spread over the blocks evenly.
- It takes every crop in `reikosfarming:silo_crops` (all of `c:crops`, HarvestCraft's included),
  and hay bales as 9 crops each. Crops are only counted, so their quality is lost.
- Right-click with a crop to put the stack in; right-click again straight away to put in all of
  that crop you carry. Right-click with an empty hand to take out a stack of feed. Either way it
  shows how full it is.
- Hoppers and pipes reach the whole silo through any of its blocks: crops go in, feed comes out.
  A hopper under the silo pointing into a Feeding Trough makes a feed line. Comparators read
  how much feed is ready.
- Broken, a block keeps its crops and feed, like a shulker box.
- Recipe: six iron ingots around a barrel (`I I` / `IBI` / `I I`) make two, unlocked by Animal Feed.

### Corn Crib

A slatted wooden box on posts that dries fresh corn in the wind, for feed, cornmeal and popcorn.

- **Corn** grows like wheat on farmland (eight ages, four looks), and the first cobs turn up when
  you break grass or ferns (3%, `wildCornChance`; not with shears). Corn is food, and in
  `c:crops/corn`. With HarvestCraft 2 Crops loaded, its corn takes over: grass drops its corn
  seeds, and the mod's own crop leaves the Almanac.
- Right-click the crib with corn (anything in `reikosfarming:crib_corn`, which is `c:crops/corn`)
  to put the stack in. A crib holds 32 (`cornCribCapacity`); stack cribs into a tower for more
  room, and only the top one keeps its roof.
- All the corn in a crib dries together, in 4 minutes (`cornCribDryTime`, 4,800 ticks) with all
  four sides in the wind. Each side with a full block against it (another crib too) takes a
  quarter off; with every side shut it doesn't dry at all. Rain or snow halves the speed, and hot,
  dry biomes (deserts, savannas, badlands) double it. Corn put in part way through shares the
  drying done so far, so it adds to the wait.
- The crib fills up and turns from yellow to gold as the corn dries. Right-click with an empty
  hand to take out the Dried Corn, or to see how long is left and how many sides are open; sneak
  to empty it, fresh corn and all. Broken, it spills what's in it.
- Hoppers put corn in and take the Dried Corn out from underneath. Comparators read the Dried Corn.
- **Dried Corn** shells into **4 Corn Kernels** in a crafting grid, leaving the **Corncob** in the
  grid. A corncob burns as long as a plank and composts.
- **Kernels** feed chickens and pigs, and 2 make 3 Animal Feed. The Grain Mill grinds each one
  into **Cornmeal** (`c:cornmeal`), which bakes into **Cornbread** in a furnace, smoker or over a
  campfire. Kernels pop into **Popcorn** the same way, and 3 popcorn with sugar, maple sugar or
  molasses make 3 **Caramel Corn**. Without HarvestCraft, corn on the cob grinds into Cornmeal too.
- With HarvestCraft 2 Food Extended, the mill grinds kernels into its Cornmeal and the fire makes
  its Cornbread and Popcorn, so they go straight into its recipes. Cornmeal of either mod bakes.
- Recipe: sticks and wooden slabs (`SWS` / `S S` / `SWS`), unlocked by corn.

### Fish Feeder

A feed box on a post that turns any pond into a fish farm. Put it in the water or on the bank.

- Fill it with crops, seeds or Animal Feed (`reikosfarming:fish_food`): right-click with a stack,
  or feed it with a hopper. It holds 256. Empty-handed, right-click shows the food, the fish and
  how many more the pond has room for.
- Every minute (`fishBreedTime`) it uses one food to breed two fish of the same kind within 4
  blocks (`fishFeederRadius`), from 4 blocks below it to 2 above. A new fish of their kind hatches
  between them; tropical fish mix their parents' colours. It breeds the kind with the fewest fish
  first, so a mixed pond stays mixed.
- A pond has room for one fish per 4 water blocks in reach, up to 24 (`fishPondMaxFish`).
  A full pond stops breeding and saves the food.
- Pond fish are cod, salmon, tropical fish, pufferfish, carp, trout, catfish, tilapia and koi
  (`reikosfarming:pond_fish` entity tag). Bring the first pair in buckets.
- Fish Food in it also feeds the fry of farmed fish in the pond (see Fish farming below). Crops and
  seeds go to breeding first, so the Fish Food is kept for the fry.
- Fishing within a feeder's reach (`pondFishing`) catches one of the pond's own fish: one of the
  kind with the most, nearest the hook (never koi: `reikosfarming:ornamental_fish`). It always leaves a pair of each kind, and without spare fish you get the usual
  catch. Breeding and catching together make a steady fish supply.
- A fed pond grows **Pond Algae** (see Swans and call ducks below): once it covers half the open
  water (`pondAlgaeChokeShare`), the feeder breeds no more fish until it's cleared.
- Comparators read how full it is. Broken, it drops its food.
- Recipe: planks around a bowl on a wooden fence (`PBP` / ` F `), unlocked by catching a fish.

### Fish farming: carp and trout

Two farm fish to stock a pond with, raised from fry.

- Carp (golden, deep-bodied, with orange fins) live wild in rivers and swamps, and trout (olive
  with dark spots and a pink stripe) in rivers and taiga (`reikosfarming:spawns_carp`,
  `reikosfarming:spawns_trout` biome tags). Fish Traps catch them too: carp in ponds and swamps,
  trout in rivers.
- Fishermen sell a Bucket of Carp Fry (level 2, 3 emeralds and a bucket) and a Bucket of Trout Fry
  (level 3, 4 emeralds and a bucket); wandering traders sell both. A fry bucket holds three fry.
- Carp and trout a Fish Feeder hatches start out as fry, half the size of a grown fish. Fry only
  grow on Fish Food (`reikosfarming:fry_food`): a feeder with Fish Food in it feeds every fry in its
  pond one meal each time it would breed (one Fish Food for all of them), or right-click a fry with
  Fish Food to feed it by hand. After 5 meals (`fryMeals`) it's grown.
- Fry can't breed, aren't caught by pond fishing and drop nothing. A water bucket scoops up one fry
  (a Bucket of Carp Fry holding one), keeping the meals it has had; a grown fish goes in a Bucket of
  Carp or Bucket of Trout.
- Fish Food: okara or Oil Cake (`reikosfarming:fish_food_meals`) and two grain
  (`reikosfarming:fish_food_grains`: wheat, corn and the other mash grains, or anything in
  `c:grain`) make 4.
- Raw Carp and Raw Trout cook like cod and salmon, and raw trout smokes into Smoked Trout in the
  Smokehouse. They're in `minecraft:fishes`, `c:foods/raw_fish`, `c:rawfish` and `c:fishes`, so
  cats, ocelots and HarvestCraft's fish recipes take them.

### Warm-water fish: catfish and tilapia

Two more farm fish for the pond, for warm places or a heated pond.

- Catfish (grey-brown, flat-headed, with whiskers) live wild in swamps, mangrove swamps and rivers,
  and tilapia (silvery olive with a red-edged fin) in jungles, savannas and mangrove swamps
  (`reikosfarming:spawns_catfish`, `reikosfarming:spawns_tilapia` biome tags). Fish Traps in swamps
  catch catfish.
- Fishermen sell a Bucket of Tilapia Fry (level 2, 3 emeralds and a bucket) and a Bucket of Catfish
  Fry (level 3, 4 emeralds and a bucket); wandering traders sell both.
- They're raised from fry on Fish Food like carp and trout, but only in **warm water**: a pond in a
  biome at least as warm as plains (`warmWaterTemperature`, 0.8), or one with **pond heaters**
  (`reikosfarming:pond_heaters`: a lit campfire, a magma block or a lit Charcoal Brazier) in it or
  right beside it, one for every 16 water blocks the Fish Feeder reaches (`pondHeaterWater`). In a
  cold pond their fry don't eat and grown fish don't breed; the feeder's status says how many heaters
  the pond has and needs. Carp and trout don't mind the cold.
- Catfish are scavengers: they swim to bait thrown in the water within 3 blocks
  (`reikosfarming:catfish_bait`: earthworms, rotten flesh, spider eyes) and eat it, and a catfish fry
  counts it as a meal. You can feed bait to a fry by hand too. They school in twos.
- Tilapia breed fast: a pair hatches two fry at once (room permitting), and their fry grow up in 3
  meals (`tilapiaFryMeals`). Every minute or so (`tilapiaGrazeTime`) a tilapia grazes a patch of Pond
  Algae within 3 blocks off the water, which keeps a fed pond clear, and a tilapia fry counts it as a
  meal. Pond Algae can be hand-fed to fry too.
- Raw Catfish and Raw Tilapia cook in a furnace, smoker or campfire. Raw catfish fries into Fried
  Catfish in the Fryer, and Cooked Tilapia with a hot pepper and black pepper makes Blackened
  Tilapia. They're in the same fish tags as carp and trout.

### Koi ponds

Decorative fish, bred for their colours and sold to collectors.

- Koi come in ten varieties. Common: Chagoi (brown), Kohaku (white with red), Bekko (white with
  black) and Asagi (blue-grey with an orange belly). Uncommon: Sanke and Showa. Rare: Tancho (white
  with one red spot on the head), Ogon (metallic gold) and Shusui (blue with a red stripe). Legendary:
  Platinum Ogon.
- Master fishermen sell a Bucket of Koi Fry (6 emeralds and a bucket), and wandering traders sell
  it too: three fry of common varieties. There are no wild koi, but two carp a Fish Feeder breeds
  hatch a Chagoi koi now and then (`koiFromCarpChance`, 4%).
- Koi breed at a Fish Feeder and their fry grow on Fish Food like carp. A fry's variety comes from
  its parents: two different varieties make a fry like one or the other, or a cross
  (`koiCrossChance`, 25%): Kohaku and Bekko make Sanke, Sanke and Bekko make Showa. Two of the same
  variety now and then throw a sport (`koiRareChance`, 8%): Kohaku sport Tancho, Chagoi sport Ogon,
  Asagi sport Shusui and Ogon sport Platinum Ogon. A pair of rare koi can throw back to their plainer
  form.
- Koi are tame: they come to you for Fish Food, and right-clicking a grown koi with Fish Food feeds
  it. Right-click any koi empty-handed to see its variety and rarity.
- Koi aren't caught by pond fishing and drop no meat. Scoop them up in a water bucket instead: a
  Bucket of Koi is named after its variety ("Bucket of Kohaku Koi") and keeps it, and so does a
  scooped fry.
- Sell Buckets of Koi at a Market Stall: a common koi is worth 2 emeralds there, uncommon 3 times
  that, rare 8 times and Platinum Ogon 20 times.

### Crayfish and frog ponds

Wetland farming beside the fish ponds: crayfish raised on the pond bed, and frogs kept for their
legs and to eat the bugs on your crops.

- **Crayfish** live wild on the beds of rivers and swamps (`reikosfarming:spawns_crayfish` biome
  tag): red swamp crayfish in warm country, signal crayfish (with a white spot at each claw's hinge)
  where it's cool, and a rare blue one. They walk along the bottom rather than swim, and scuttle
  off when hurt. Scoop one up in a water bucket (a Bucket of Crayfish names its colour), or buy one
  from a fisherman (level 2, 2 emeralds and a bucket) or a wandering trader.
- **Crayfish Hide**: a short clay pipe laid on the pond bed. By day the crayfish within 6 blocks
  creep in and rest there. Each hide shelters 4 crayfish, young ones included (`crayfishPerHide`),
  and crayfish only breed while the hides around them have room, so more hides make a bigger pond.
  Right-click one to count the crayfish and places. Recipe: five bricks make two (`BBB` / `B B`).
- Crayfish breed on `reikosfarming:crayfish_food` (Fish Food, Earthworms, wheat, kelp, dried kelp
  and rice) by hand, or with a Fish Feeder by the pond, which breeds them with its fish (they're in
  `reikosfarming:pond_fish`). Their young take a parent's colour; one in fifty comes out blue.
- **Fish Traps** within 5 blocks of a crayfish pond catch the pond's own crayfish (their loot: Raw
  Crayfish, now and then bone meal), always leaving a breeding pair. Without spare crayfish a trap
  catches what the water gives as before.
- Crayfish Étouffée: a bowl, two Cooked Crayfish, butter (`c:butter`) and rice (`c:crops/rice`).
- **Frog legs**: frogs drop Raw Frog Legs (cooked if they died on fire, more with Looting), added
  to vanilla's frog loot by the `reikosfarming:frog_legs` loot modifier. Cook them in a furnace,
  smoker or on a campfire, fry them in the Fryer, or make Frog Legs Provençale from two cooked legs,
  Garlic Butter and parsley. They're in `minecraft:meat`, `c:foods/raw_meat` and
  `c:rawmeats/rawfroglegs`.
- Frogs breed, and tadpoles grow, on Earthworms as well as slime balls (`minecraft:frog_food`).
- **Frogs eat pests**: with crop diseases on, a frog goes after the bugs on crops within 6 blocks
  (`frogPestRadius`, 0 to turn it off) and snaps them up with its tongue, clearing the crop.
- **Pond Lamp**: a lantern hung from a post, lit from dusk to dawn, drawing moths down to the water.
  Every 30 seconds of darkness (`pondLampFeedTime`) the frogs and tadpoles within 6 blocks
  (`pondLampRadius`) feed: tadpoles grow faster, and each grown frog has a 1 in 4 chance
  (`pondLampBreedChance`) of coming into breeding condition, until there are 8 frogs and tadpoles
  (`pondLampMaxFrogs`). Right-click it to count them. Recipe: two sticks, two wooden fences and a
  lantern (`SS` / `FL` / `F `).

### Shellfish farming: oysters and mussels

Oysters and mussels grown on rafts moored in the sea.

- **Shellfish Raft**: a slatted deck that floats at the top of the water, with four lines hanging a
  block deep under it. Right-click the sea's surface with it to float it there (it only goes on
  still water with open air above). Recipe: three wooden slabs over two Rope (`SSS` / `R R`).
- Seed an empty raft by right-clicking it with an oyster or a mussel. The shellfish grow in three
  stages, a stage per random tick at `shellfishGrowthChance` (0.3), only in salt water
  (`reikosfarming:salt_water`: oceans, beaches, stony shores, mangroves) with at least
  `shellfishRaftDepth` (2) blocks of water under the raft. Oysters grow half again as fast in warm
  seas (`reikosfarming:warm_seas`) and half as fast in cold ones (`reikosfarming:cold_seas`);
  mussels the other way round. More than `shellfishRaftCrowdLimit` (4) other rafts within two
  blocks share out the food in the water, and grow at half pace.
- Right-click a raft to see how it's doing; right-click a ripe one with an empty hand to bring in
  3 to 5 oysters or 4 to 6 mussels. The lines stay seeded. Broken, it drops itself and its crop (or
  the shellfish it was seeded with).
- Wild oysters and mussels: sand, gravel or clay dug from under salt water turns one up now and
  then (`wildShellfishChance`, 0.08; oysters in warm seas and mangroves, mussels elsewhere), and
  Fish Traps catch mussels in the sea and oysters in warm seas.
- **Shucking Knife** (an iron nugget on a stick, `" N"` / `"S "`): hold right-click with oysters in
  your other hand or your pack to prise one open into a Shucked Oyster and an Oyster Shell, with a
  `pearlChance` (0.03) of a Pearl (`c:gems/pearl`, worth 1.50 at the Market Stall). It's in
  `c:tools/knife`.
- Shucked oysters are eaten raw, smoked into Smoked Oysters in the Smokehouse, fried in the Fryer
  into Fried Oysters, or poached two to a bowl with milk for Oyster Stew. Mussels steam open into
  Steamed Mussels over a campfire, in a smoker or a furnace; two with fries
  (`reikosfarming:fries`, HarvestCraft's too) make a bowl of Moules Frites.
- Two Oyster Shells crush into Garden Lime by hand, or one in the Grain Mill.

### Chicken coop: Nesting Box and Incubator

**Nesting Box.** A roofed plank box lined with straw. Hens within 8 blocks (`nestingBoxRadius`)
lay their eggs straight into the nearest box with room, instead of dropping them on the ground,
so eggs collect by themselves.

- It holds 64 eggs, and shows up to three in the straw. Right-click with an empty hand to collect
  them. Hoppers and pipes can take eggs out (only hens put them in). Comparators read how full it
  is. Broken, it drops its eggs. When every box nearby is full, hens lay on the ground as usual.
- Recipe: planks around wheat, open in the middle (`PPP` / `P P` / `PWP`), unlocked by an egg or
  a feather.

**Incubator.** A glass-sided box on a straw bed with a lamp under its lid. Every egg put in it
hatches, unlike a thrown egg's one in eight.

- Right-click with an egg to put it in; it holds four. The lamp lights up (light 10) while it has
  eggs. Each egg hatches after 2 minutes (`incubatorHatchTime`) into a chick that steps out in
  front (or beside, behind or on top if the front is blocked). Empty-handed, right-click shows how
  long until the next chick; sneak to take the eggs back.
- It waits while 24 chickens (`incubatorCrowdLimit`) are already within 8 blocks, so a coop never
  fills up past that by itself. A ready egg hatches as soon as there's room.
- What hatches from which egg is the `reikosfarming:hatches_into` item data map
  (`{"entity": "minecraft:chicken"}` for `minecraft:egg`), so data packs can add other eggs.
- Hoppers and pipes can put eggs in: a Nesting Box on a hopper pointing into an Incubator hatches
  the coop's eggs by itself.
- Recipe: a lantern between planks, glass panes at the sides, planks around wheat
  (`PLP` / `G G` / `PWP`), unlocked by an egg.

### Animal breeds

Cows, chickens, sheep, pigs, goats, horses, ducks, water buffalo, yaks, alpacas, camels, turkeys, geese, guinea fowl, quail,
peafowl and ostriches come in breeds, each with its own look and something it's good at. Half of those that spawn in the world (or from a spawn egg) are of a breed (`breedChance`, 0.5), and
animals already in a world get theirs the first time they're loaded after the update; the rest are
of no particular breed and work as in vanilla. Sneak and right-click one with an empty hand to see
its breed and what it's good at.

| Breed | Look | Good at |
| --- | --- | --- |
| Holstein cow | black and white | a Milking Machine milks her twice as often (half of `cowMilkRestTime`) |
| Jersey cow | fawn, dark muzzle | milk a quality step richer: silver from a content cow, gold from a happy one, so more butter and faster cheese |
| Angus cow | black, no horns | 1 or 2 more beef, and calves grow up twice as fast |
| Hereford cow | red with a white face | 1 more beef, and grazing fills it twice as fast |
| Leghorn hen | white, big red comb | lays half again as often |
| Araucana hen | golden, ear tufts | lays Blue Eggs, and is hardy (a quarter the chance to fall sick) |
| Marans hen | black with a copper neck | lays dark Brown Eggs, which villagers pay the most for |
| Orpington hen | big and buff | 1 more chicken and a feather, and crowding never upsets it |
| Merino sheep | thick crimped fleece | 1 more wool every shearing, and it grows back twice as fast on pasture |
| Suffolk sheep | black face and legs | 1 or 2 more mutton, and lambs grow up twice as fast |
| Jacob sheep | spotted fleece, black and white face | its first piece of wool and every other one after come off brown |
| Berkshire pig | black with white feet, face and tail tip | 1 or 2 more porkchops |
| Tamworth pig | ginger and bristly | grazing fills it twice as fast, and it's hardy |
| Large White pig | pale pink, pricked ears | a piglet more in every litter it has a part in |
| Old Spot pig | white with black spots, ears over its eyes | piglets grow up twice as fast, and crowding never upsets it |
| Saanen goat | white | her milk comes back twice as fast (half of `goatMilkRefillTime`, by hand or by machine) |
| Nubian goat | red-brown, dappled, dark ears and muzzle | milk a quality step richer, like a Jersey's |
| Angora goat | long white ringlets | grows Mohair: shear it (by hand or at a Shearing Station) |
| Boer goat | white with a red head and neck | kids grow up twice as fast, and half the time it has twins |
| Clydesdale horse | bay with a blaze and white feathered feet | 4 hearts more health, and hard work never makes it hungrier |
| Arabian horse | flea-bitten grey, dark muzzle | 15% faster |
| Appaloosa horse | spotted blanket over its hips, striped hooves | jumps 15% higher |
| Fjord horse | dun with a dark stripe through its mane | eats half as much, and is hardy |
| Khaki Campbell duck | khaki brown | lays half again as often |
| Pekin duck | big and creamy, orange bill | 1 more duck meat, and crowding never upsets it |
| Indian Runner duck | stands tall, fawn and white | 30% faster, and hunts crop bugs twice as far off |
| Muscovy duck | black with a white head and red face | lays without a swim, and is content without one |
| Call duck | tiny, with a big round head and a stubby bill, in grey, apricot or white | sounds the alarm at foxes, calls wild ducks down to the pond, and grazes Pond Algae (see Swans and call ducks) |
| Murrah buffalo | jet black, short horns curled tight | a Milking Machine milks her twice as often |
| Mediterranean buffalo | dark grey, horns sweeping back and up | milk a quality step richer: more butter, and a ball more mozzarella from gold milk |
| Carabao buffalo | pale grey, great crescent horns, white chevrons on the throat | a Buffalo Plough ploughs a strip 2 wider behind it, and ploughing never makes it hungrier |
| Jafarabadi buffalo | big and black, heavy horns drooping beside the neck | 4 hearts more health, and 1 or 2 more beef |
| Tianzhu White yak | pure white, pink muzzle | always white (natural fiber), and 1 more Yak Fiber at every shearing |
| Jiulong yak | big and black, white blaze | 3 hearts more health, and 1 or 2 more beef |
| Maiwa yak | black with white face, legs and skirt | milk a quality step richer, so more Yak Butter |
| Datong yak | dark brown, pale muzzle, no horns | calves grow up twice as fast, and crowding never upsets it |
| Huacaya alpaca | the fluffiest fleece, dense and crimped, in its own shade | 1 more Alpaca Fiber at every shearing |
| Suri alpaca | long, silky locks hanging past its belly, in its own shade | its fleece grows back in half of `alpacaFleeceRegrowTime` |
| Paco-Vicuña | vicuña fawn with a white belly, bib and legs | always fawn (natural fiber), hardy, and content with a single companion |
| Bactrian camel | two humps, dark brown and shaggy | 1 more Camel Hair at every shearing, and the cold never makes it miserable |
| Majaheem camel | black | her milk comes back twice as fast (half of `camelMilkRefillTime`, by hand or by machine) |
| Mahari camel | pale cream and sleek | 15% faster, ridden and in a dash |
| Bikaneri camel | big and red-brown | 4 hearts more health, a size bigger, and hardy |
| Broad Breasted White turkey | big and white, a broad breast | 1 or 2 more raw turkey, a size bigger, and poults grow up twice as fast |
| Narragansett turkey | banded black, steel grey and white | lays half again as often |
| Royal Palm turkey | white, each feather edged in black | drops feathers twice as often, and crowding never upsets it |
| Black Spanish turkey | glossy greenish black | grazing fills it twice as fast, and it's hardy |
| Toulouse goose | dark grey, barred, with a dewlap under its bill and a deep paunch | 1 or 2 more raw goose, a size bigger, and crowding never upsets it |
| Embden goose | tall and pure white, bright orange bill | sheds Goose Down twice as often, and goslings grow up twice as fast |
| Chinese goose | slim and brown, a dark stripe down its neck, a great black knob | lays half again as often, and guards half again as far round (`gooseGuardRadius`) |
| Pomeranian goose | white with a grey head, neck and saddle | grazing fills it twice as fast, and it's hardy |
| French guinea fowl | big and dark, thick with fine pearl spots | 1 or 2 more raw guinea fowl, a size bigger, and keets grow up twice as fast |
| Vulturine guinea fowl | bare blue head, no casque, cobalt breast, long black-and-white striped cape | sees trouble coming half again as far off (`guineaAlarmRadius`) |
| Crested guinea fowl | black, finely dotted blue, a curly black tuft for a casque | forages for ticks and crop bugs twice as far afield, and keeps ticks off twice as wide a ring (`guineaForageRadius`) |
| Jumbo quail | big and sandy, boldly streaked | 1 more raw quail, a size bigger, and chicks grow up twice as fast |
| Tibetan quail | dark chocolate brown | lays half again as often, in a Quail Cage too |
| Bobwhite quail | chestnut, white eyebrow and throat edged in black | grazing fills it twice as fast, and it's hardy |
| King quail | tiny, slate blue breast, chestnut belly, black-and-white bib | never shy (picked up without taming), crowding never upsets it, and a size smaller |
| Spalding peafowl | blue and green at once; the peahen bronze-green | a size bigger, and hardy |
| Black-Shouldered peafowl | dark, unbarred wings; the peahen pale cream, dark-flecked | drops feathers twice as often |
| Cameo peafowl | soft milk-chocolate brown; the peahen pale fawn | chicks grow up twice as fast, and crowding never upsets it |
| African Black ostrich | glossy black, snow-white plumes, grey neck; the hen dark grey-brown | sheds plumes twice as often, and crowding never upsets it |
| Red-Necked ostrich | pink-red neck and thighs | 4 hearts more health, a size bigger, and kicks half again as hard |
| Blue-Necked ostrich | blue-grey neck and thighs | a hen lays half again as often |

- Babies take after their parents: two of a breed always have another, and a mixed pair (or a
  breed and a common animal) has a baby of either parent's breed.
- **Blue and Brown Eggs** are eggs to every recipe that takes them by tag (`c:eggs`, `c:egg`), and
  bake a cake or a pumpkin pie. In an Incubator they hatch into Araucana and Marans chicks.
  Wandering traders sell two for an emerald. The Market Stall values them at 0.10 and 0.12 (a
  white egg 0.06).
- A breed's strengths work with animal care off too, except those about care itself (grazing,
  sickness, crowding).
- Horses keep vanilla's saddle and bridle: a breed's coat is drawn over the vanilla skin, in place of vanilla's white
  markings.
- A yak of a breed wears its breed's coat whatever coat it was born with, and is sheared for fiber in that colour: white for a
  Tianzhu White, black for a Jiulong, grey for a Maiwa and brown for a Datong. Calves of no breed take a parent's coat.
- Alpacas keep their shade as a Huacaya or a Suri (a Suri's fleece hangs in locks of it); a Paco-Vicuña is always vicuña fawn
  and its fiber fawn, and its crias take after that. Real alpacas come in two breeds, Huacaya and Suri; the Paco-Vicuña is a
  cross with the wild vicuña, bred for its fine fawn fleece.
- Camels keep vanilla's saddle, bridle and reins, like horses: a breed's coat is drawn over the vanilla skin. A Bactrian's two
  humps sit under a saddle's blanket, and its shaggy winter hair caps both. Each breed's hair grows in its own colour, though it
  all shears into the same tawny Camel Hair.
- A turkey of a breed wears its breed's plumage whatever colour it was born; its poults are fluffy and pale like any other's.
  So do geese, guinea fowl, quail, peafowl and ostriches of a breed, and their young look like any other's. A white peacock of
  a breed wears its breed's colours, so it drops ordinary Peacock Feathers. Emus come in no breeds.
- A quail in a Quail Cage keeps its breed: a Tibetan lays sooner there too, and each one is drawn in its breed's plumage and
  size.
- **Mohair**: an Angora goat grows 1 to 3 Mohair (more when it's happy), sheared with shears or by a Shearing Station.
  Its coat grows back in `mohairRegrowTime` (12000 ticks), or at once when it grazes (Animal Feed from a trough or by
  hand). Two spin into two Mohair Yarn on the Spinning Wheel (a fuzzy knit, in its own colour), two weave into a
  Woolen Cloth, four make a block of wool, and it takes dye in the Dye Vat. The Market Stall values it at 0.13.
- The breed is the entity attachment `reikosfarming:breed`, so a summon command can pick one:
  `/summon minecraft:cow ~ ~ ~ {"neoforge:attachments":{"reikosfarming:breed":"jersey"}}`.

### Pig farming: Pigsty, Swill Trough, wallowing and litters

- **Litters**: two pigs that breed have 2 or 3 piglets (`pigLitterMin`, `pigLitterMax`), one more with a Large White
  parent and one more if a parent lives at a bedded Pigsty, never more than 6. Each piglet takes after its parents and
  counts in the Farm Ledger as if it were bred on its own. Boer goats have twins half the time.
- **Swill Trough** (planks round an iron nugget): fill it with swill, by hand or with a hopper: vegetables, fruit,
  bread and pig food, and the kitchen's leftovers (Stale Bread, Spent Grain, Okara, Oil Cake, Beet Pulp, Buttermilk,
  Rotten Eggs), one serving each, 64 at most. Like a Feeding Trough it feeds pigs within `swillTroughRadius` (6) by
  itself: grown ones in pairs to breed, piglets to grow, and hungry ones a meal. A pig that ate swill within the last
  day gives `swillFedPork` (1) more porkchop. Comparators read how full it is.
- **Pigsty** (slab roof, plank walls, a hay bale): bed it with wheat (1 straw) or hay and straw bales (9), 32 at most.
  Pigs within `pigstyRadius` (6) live at a bedded sty: they're happier and have bigger litters. Every
  `pigstyBeddingTime` (6000 ticks) the pigs living there foul one straw into Manure; at 16 Manure the sty is too filthy
  to live in. Muck it out with a shovel (right-click) or a hopper underneath, which takes the Manure for the compost.
  Right-click it empty-handed to see its straw, Manure and pigs.
- **Wallowing**: pigs look for mud (or a paddy field) close by now and then and roll in it, coming out muddy for a few
  minutes. A pig that wallowed today, or lives at a sty, is happier (animal care).
### Animal genetics

Every farm animal (all those animal care looks after: `reikosfarming:cared_for`) has genes: stars,
from none to five, in four traits. Breed your best to your best and the herd gets better
generation by generation.

| Trait | Each star |
| --- | --- |
| Yield | a 1 in 10 chance of one more egg or wool (or fiber, hair) each time, and of milk a quality step richer |
| Hardiness | 15% less chance to fall sick (five stars: a quarter of the usual) |
| Growth | young grow up 20% faster (five stars: twice as fast) |
| Temper | settles 2 mood points happier |

- Animals that spawn in the world, or from a spawn egg, have a few stars here and there (most
  traits none or one, now and then two or three), and so do animals already in a world the first
  time they're loaded after the update. Animals made any other way start with none, and an animal
  of no stars works just as before.
- A young one takes each trait from one parent or the other at random. It may come out a star
  better (`geneImproveChance`, 0.25, or 0.35 when both parents are happy), or now and then
  (1 in 10) a star worse. Five is the most.
- Genes stack with breeds and animal care: a happy Jersey bred for Yield gives the best milk.
- `animalGenetics` (on) turns what genes do off: animals still keep and pass them on.
- The genes are the entity attachment `reikosfarming:genes`, and parents and birthday are
  `reikosfarming:lineage`.

### Ear Tags, Name Collars and the Herd Book

Number your animals, name them, and keep a book of the herd: who their parents are, their young,
their genes and everything they've given.

- **Ear Tags** (4 from an iron nugget, leather and yellow dye) go on any farm animal with a
  right-click, horses too (they're tagged, not ridden). It gets the next number in your Herd Book
  (#1, #2...), shown as its name until it's given one, and wears a tag in each ear. Dye tags like
  leather armour to tag in other colours, say one colour per family.
- **Name Collars** (leather, string and a gold nugget) name an animal: rename the collar in an
  anvil first, or it picks a farm name (Daisy, Clover, Bluebell...). It's drawn as a band round
  the neck with a little bell, and dyes like leather too.
- Sneak and use shears on an animal to take its collar off, and then its tag; you get them back.
  Its page stays in the book.
- Tagged and collared animals never despawn.
- Young born to a tagged parent are tagged into the same Herd Book when they're born, in their
  parent's tag colour, with their parents written in (`herdBookTagsYoung`, on).
- **Herd Book** (a book and quill, leather and an Ear Tag): right-click to read it. The first page
  has your herd's totals, best producer, best genes and how many generations it goes back; then a
  list of the herd linking to each animal's page: its breed and age, generation and birthday, its
  parents and young (links to their pages), its genes as stars, everything it has given (from the
  Farm Ledger's records: milk, eggs, wool and so on) and when it died or its tag came out.
- Right-click an animal with the Herd Book to turn to its page, or, if it isn't in your book, to
  look it over (its genes and breed) before you buy or breed it.
- Each player keeps their own Herd Book (saved with the world as `reikosfarming_herd_book`).

### Water buffalo

Wet-loving buffalo that plough paddies, and give rich milk for mozzarella and burrata.

- Water buffalo live in swamps, mangrove swamps and sparse jungle (`reikosfarming:spawns_water_buffalo`),
  on grass or mud. They're bred and tempted with wheat, sugar cane or rice
  (`reikosfarming:water_buffalo_food`), wade happily, and are farm stock like cows: fed at Feeding
  Troughs, herded by the Farm Dog, milked by the Milking Machine, cared for, grazing paddocks,
  leaving Manure, walking a Mill Sweep and riding in a Livestock Trailer. They drop 2 to 4 beef and
  some leather.
- They need a wallow every day, in water or mud: with animal care on, a buffalo that has wallowed
  in the last day is happier, and one that hasn't sulks. When it wants one it finds water or mud
  within 12 blocks and lies in it a while.
- **Buffalo Milk**: a bucket on a buffalo (or the Milking Machine) fills a Buffalo Milk Bucket. It
  works wherever milk does (`c:buckets/milk`, `c:milk/buffalomilk`), pours into four Buffalo Milk
  Bottles, and is richer than cow's milk: a bucket churns into 3 butter instead of 2, and makes two
  balls of mozzarella instead of one.
- **Buffalo Plough** (planks, two Rope, a stick and an iron ingot: `PPP` / `R R` / `" SI"`):
  right-click a grown buffalo with it to put it on. Led on a lead, the buffalo ploughs a strip
  `buffaloPloughWidth` (3) blocks wide behind it: dry grass or dirt into farmland, and mud, or ground
  right beside water, into a **Paddy Field**. Sneak and use shears to take the plough off. A buffalo
  gets hungry twice as fast while it ploughs.
- **Paddy Field**: flooded mud. Only rice grows in it (`reikosfarming:paddy_crops`: ours and
  HarvestCraft's), and grows faster than anywhere (`paddyGrowthChance`, 0.5). It never dries out,
  and trampling does it no harm. Broken, it drops mud.
- **Cheese Kettle** (copper ingots on two sticks: `C C` / `CCC` / `S S`): set it over a lit campfire
  or stove (`reikosfarming:cheese_kettle_heat_sources`, what heats a Fryer). Pour in up to four
  buckets of milk, sour them with vinegar or a lemon or lime (`reikosfarming:curdlers`), and the
  curds set in `cheeseKettleCurdTime` (600 ticks). Then right-click empty-handed
  `cheeseKettleStretches` (6) times to stretch the hot curds into Mozzarella: two balls for each
  bucket of buffalo milk, one for other milk, and one more for creamy milk from a happy animal.
- Mozzarella is cheese (`c:cheese`, `c:cheese/mozzarella`). Two Mozzarella and cream or a bucket of
  buffalo milk (`reikosfarming:burrata_creams`) make two Burrata, and Dough, Mozzarella and basil a
  Raw Margherita Pizza for the Stone Hearth Oven.

### Geese

Geese are farm animals that guard their patch and give down for pillows and warmer quilts.

- They live by rivers and in plains, meadows and swamps (biome tag `reikosfarming:spawns_geese`), in
  grey, white and brown, and breed on wheat, seeds and corn (`reikosfarming:goose_food`). Goslings
  take after a parent.
- **Guarding** (`gooseGuard`). A grown goose that sees a monster, fox or wild wolf within 8 blocks
  (`gooseGuardRadius`) honks the alarm, and the intruder glows through walls for 5 seconds
  (`gooseHonkGlowTime`). Then it runs at it, hisses and pecks: a little damage and a shove back.
  It won't go near a creeper, warden, ravager or the like (entity tag
  `reikosfarming:geese_keep_clear_of`): it keeps its distance and honks. Pets, players and other
  farm animals are left alone. Foxes and wild wolves learn to give grown geese a wide berth
  (`reikosfarming:afraid_of_geese`). Tags `reikosfarming:goose_intruders` and
  `reikosfarming:geese_ignore` change who counts as an intruder.
- A goose lays a **Goose Egg** every 10 to 20 minutes, into a Nesting Box nearby like a hen, and
  sheds **Goose Down** every 5 to 10; animal care applies (happy geese lay two and shed more, sick
  ones nothing). Goose Eggs cook like eggs (`c:eggs`, `c:egg`), bake a cake and hatch in an
  Incubator. Raw Goose roasts into Roast Goose.
- The Sewing Table has a **filling slot** for down. Two cloth, a thread and two down sew a
  **Down Pillow**; quilts sewn with four down are down-filled and give Warmth III instead of II.
  Right-click a bed with a pillow to put it at the head (sneak with an empty hand to take it back),
  under or over a quilt. Waking up on one in the morning gives **Well Rested** (a little faster
  digging and walking) for `pillowRestTime`. Put down on the floor, a pillow is a cushion.

### Swans and call ducks

Decorative pond birds that keep the water clear and look after the ducklings.

- **Swans** live wild in pairs on rivers, frozen rivers and swamps (`reikosfarming:spawns_swans`):
  mute swans (white, orange bill with a black knob), now and then a black swan (red bill), and
  whooper swans (yellow and black bill) where it's cold enough to snow. They eat and breed on wheat,
  seagrass and Pond Algae (`reikosfarming:swan_food`). Cygnets are grey and take after a parent.
- A swan **pairs for life**: wild pairs spawn together, and the first swan it breeds with becomes its
  mate. After that it only breeds with its mate, unless the mate is lost (gone, or more than 64
  blocks away). Mates keep near each other, and a cared-for swan is happier with its mate within 16.
- Swans glide about the pond, and **upend** to graze. **Cygnets ride** on a grown swan's back out on
  the water, two at a time (`cygnetRides`), and get down when it comes ashore.
- **Guarding**: a grown swan guards the young pond birds within `swanGuardRadius` (10), ducklings,
  goslings and cygnets alike (`reikosfarming:young_pond_birds`). A fox, wolf, ocelot or wild cat
  (`reikosfarming:pond_predators`) that comes near them is charged and beaten off with the wings, and
  so is anything that hurts a young bird or the swan, players included. Walk up close to cygnets
  without swan food in hand and the parents hiss and arch their wings at you as a warning. Foxes and
  the others keep clear of grown swans (`reikosfarming:afraid_of_swans`), but foxes now hunt the
  young pond birds they catch ashore, never in the water (`foxesHuntDucklings`).
- Swans are cared for (the water counts as grazing), ride in the Livestock Trailer and drop 0 to 2
  feathers.
- **Call ducks** are a duck breed (see Animal breeds): tiny, loud bantams in grey, apricot or white.
  A grown one keeps watch, and when it sees a pond predator within `callDuckAlarmRadius` (12) it
  sounds the alarm: the young pond birds near it run for the water, and grown swans within
  `swanAlarmRadius` (24) come to drive the trouble off. Out on the water it now and then calls a
  wild duck down to the pond (about once a day, `callDuckLureTime`), while there are fewer than
  `callDuckLureMaxDucks` (6) ducks within 16 blocks.
- **Pond Algae** is a mat of duckweed on still water. Each time a Fish Feeder breeds a fish there's a
  chance (`pondAlgaeChance`, 0.2) a patch starts on its pond; it spreads in the sun
  (`pondAlgaeSpreadChance`), never where it's cold enough to snow, and dies back in the shade. Once it
  covers half the pond the feeder stops breeding. Swans graze a patch within `swanGrazeRadius` (8)
  every `swanGrazeTime` (400 ticks), call ducks every twice that. It breaks by hand, composts, feeds
  ducks and swans, spreads with bone meal, and grows wild in swamps and mangrove swamps
  (`reikosfarming:has_wild_pond_algae`).

### Quail

Quail are small game birds kept in cages for lots of tiny eggs.

- Coveys live in plains, meadows and savannas (biome tag `reikosfarming:spawns_quail`), in speckled
  brown and now and then golden, tuxedo or white. They breed on seeds (`reikosfarming:quail_food`),
  and chicks take after a parent.
- A wild quail is shy and scurries off from anyone without seeds in hand. Feed it and it's tame for
  good (hatched, bred and spawn-egg quail are tame already). Right-click a tame quail with an empty
  hand to pick it up as a **Live Quail**, and right-click the ground to set it down again.
- A quail lays a **Quail Egg** every 2.5 to 5 minutes (`quailEggTime`), about twice as often as a hen,
  into a Nesting Box nearby or on the ground. Animal care applies (happy quail lay two, sick ones
  none), and Farm Dogs herd them.
- **Quail Cage** (wooden slabs, iron bars, wheat and planks): right-click with a Live Quail to put it
  in (four fit, `quailCageCapacity`) and with seeds to fill its feeder (64). Each grown quail eats a
  seed per egg and lays onto the tray (32 eggs). Right-click with an empty hand to collect them, or
  sneak to take a quail back out. Hoppers above or beside fill the feeder with seeds, hoppers below
  take the eggs, and comparators read the tray. Chicks grow up inside. Cages stack, and a broken one
  lets its quail out.
- Quail Eggs count as eggs (`c:eggs`, `c:egg`) and hatch into chicks in an Incubator. Boil them,
  pickle the boiled ones in brine in a Fermentation Crock, or devil three with parsley. Raw Quail
  roasts into Roast Quail, and roast quail with rosemary and thyme makes Herb-Roasted Quail.
  HarvestCraft 2 has no quail, so raw quail is in `c:rawmeats` for its recipes.

### Peafowl

Showy birds that display their tails and drop feathers for hat plumes and fans.

- Peafowl live in jungles (biome tag `reikosfarming:spawns_peafowl`), Indian blue, green and now and
  then white. A peacock trails a long train of eyed feathers; a peahen is a plainer bird, and a
  peachick downy buff. They eat and breed on seeds and corn kernels (`reikosfarming:peafowl_food`), a
  peacock with a peahen, and roost on fences, walls and trees at dusk (`reikosfarming:peafowl_perches`).
- Now and then, and far more often with a peahen nearby or when he's in love, a peacock raises his
  train in a shimmering fan, rattles it and turns slowly to show it off, calling loudly. Peahens
  turn to watch.
- A peacock drops a **Peacock Feather** (a **White Peacock Feather** from a white bird) about every
  ten minutes (`peacockFeatherTime`), and a peahen a plain feather. Animal care applies (happy birds
  drop two, sick ones none); they're fed at troughs, herded by the Farm Dog and ride in the Livestock
  Trailer.
- **Hat plumes**: craft a hat from `reikosfarming:plumed_hats` (Felt Hat, Knit Cap, the helmets)
  with one feather from `reikosfarming:hat_plumes` (peacock feathers, an ostrich plume, a plain
  feather) and it stands up from the band, drawn on players and armor stands. Craft the hat alone to
  take the feather out again.
- **Peacock Fan** (five train feathers around a stick): right-click a lit Stone Hearth Oven or Bakery
  Oven to fan its fire hotter, by 4% of all it can hold a wave (`fanHeat`), or the air for a flourish.

### Pigeons and the Dovecote

Pigeons that fly out to forage, home to a dovecote and leave guano you spread as fertilizer.

- Pigeons live wild on stony shores, windswept hills and round the plains and meadows (biome tag
  `reikosfarming:spawns_pigeons`), in blue bar, chequer, red and now and then white. They walk about
  bobbing their heads and pecking, take off with a clatter of wings and fly about their patch. Squabs
  take after a parent (1 in 20 comes out another colour).
- **Dovecote** (three wooden slabs over planks, a feather and planks, two planks for legs): set it on
  a post or a wall. A pigeon with no home moves into one with room (`dovecoteCapacity`, 6) within 32
  blocks, a spawn-egg or bred pigeon too, and an empty place loaded near a player draws a wild pigeon
  in now and then by day (`pigeonArrivalChance`).
- A dovecote's pigeons fly out to forage within `dovecoteRadius` (32) of it, peck up seeds spilled on
  the ground, and breed on seeds and corn kernels (`reikosfarming:pigeon_food`). At dusk and in the
  rain they fly home and go in to roost, their heads showing in the holes; in the morning they come
  out one at a time by a hole whose ledge is clear. Carry one off further than that and it flies home
  by itself, however far: once no player is near it for half a minute it's back in its dovecote.
- Every grown pigeon that roosts the night leaves **Pigeon Guano** (two, if it's happy) and may lay a
  **Pigeon Egg** (`pigeonLayChance`, 0.4; animal care applies). The morning after, eggs in a dovecote
  with room may hatch into squabs (`dovecoteHatchChance`), which stay in the nest until they're grown.
  Take the eggs out with an empty hand and scrape the guano out with a shovel, or let a hopper
  underneath take both (16 eggs, 32 guano at most).
- **Pigeon Guano** works Growth fertilizer into the 3x3 of farmland round where you use it, like a
  bag of Growth Fertilizer. Dispensers spread it, the Rotary Tiller mixes it in, and it composts.
- Pigeon Eggs cook and bake like eggs (`c:eggs`, `c:egg`) and hatch in an Incubator. Raw Squab roasts
  into Roast Squab. Pigeons are cared for, fed at troughs and ride in the Livestock Trailer.

### Pheasants, partridges and the Release Pen

Game birds that burst up from under your feet, and a pen to rear and let out your own.

- Pheasants live in woods and on plains and meadows (`reikosfarming:spawns_pheasants`), partridges in
  coveys on plains, meadows and savanna (`reikosfarming:spawns_partridges`). A ring-necked cock is
  copper and gold with a green head, red wattles, a white collar and a long barred tail; there are
  melanistic, golden and white ones too, and hens are mottled buff. Partridges come grey,
  red-legged and chukar. A flock or covey shares its colour.
- Both are shy. Come within `gameBirdFlushRadius` (6) on foot, not sneaking and with no seeds in
  hand, or let a dog, fox or cat near (`reikosfarming:flushes_game_birds`), and up they burst with a
  whirr of wings, fly off low and fast and glide down a good way off. A whole covey of partridges
  goes up at once. A hurt bird flushes too.
- **Release Pen** (fences round wheat, on planks): fill its feeder with seeds, corn or berries
  (`reikosfarming:game_bird_food`) and set pheasant or partridge eggs in its nest box. They hatch in
  `releasePenHatchTime` (4 minutes) while there's room (`releasePenCapacity`, 6), and the poults grow
  up on the straw in `releasePenGrowTime` (10 minutes), eating a seed each a minute; with the feeder
  empty they stop growing. Grown, they're let out over the side to live within `releasePenRadius`
  (24) of the pen.
- Pen-reared birds let you come twice as near, come back to the feeder when they're hungry, and the
  hens lay in the pen's tray. Wild birds move in round a pen with seeds in it too. Right-click with an
  empty hand to take the laid eggs, or sneak to take back the eggs setting in the nest; a hopper
  under it takes laid eggs, and one above fills the feeder and the nest. A wild hen with no pen lays
  only in a Nesting Box.
- They breed on their food, a cock with a hen, and they're cared for, fed at troughs, make manure and
  ride in the Livestock Trailer. Every bird drops a feather now and then, and a cock pheasant now and
  then a **Pheasant Tail Feather**, which goes on a hat as a plume (`reikosfarming:hat_plumes`).
- Pheasant and Partridge Eggs cook and bake like eggs and hatch in an Incubator. Raw pheasant and
  partridge roast. HarvestCraft 2 has neither, so the meats are in `c:rawmeats` for its recipes.

### Guinea pigs and the Guinea Pig Hutch

Small, chatty herd animals that live at a hutch and leave a gentle manure in its straw.

- Guinea pigs live wild in little herds in meadows and on the plains (`reikosfarming:spawns_guinea_pigs`),
  in agouti, tortoiseshell and white, Dutch, Himalayan, cream and roan; a wandering trader sometimes
  has one in a Wicker Carrier. They eat and breed on carrots, dandelions, wheat, parsley and leafy
  greens (`reikosfarming:guinea_pig_food`, HarvestCraft's lettuce, cabbage, kale, spinach and bell
  peppers too) and nibble down the grass, ferns and dandelions they stand in (`guineaPigNibbling`).
- They're herd animals: a cared-for guinea pig with no other within 8 blocks is lonely, unless a
  capybara keeps it company. Hold their food near them and they **wheek** for it, the rest joining in;
  a happy one, a pup most of all, now and then **popcorns**, a leap straight up with a twist. Pet one
  with an empty hand and it purrs (a better mood that day).
- **Guinea Pig Hutch** (three wooden slabs over planks, wheat and planks): guinea pigs within
  `guineaPigHutchRadius` (6) live at it and stay close. Bed it with wheat or a hay bale (worth nine,
  18 straw at most) and it cheers them up, and every `guineaPigHutchTime` (6000 ticks) the nearest
  `guineaPigsPerHutch` (4) grown ones leave their droppings in the straw as **Guinea Pig Manure** (none
  when sick, extra when happy), using up a straw. With 16 manure in it the hutch is too dirty to cheer
  anyone. Muck it out with a shovel, or let a hopper take the manure out and pipe bedding in;
  comparators read the manure.
- **Guinea Pig Manure** is gentle "cold" manure: it goes straight on the garden, working Growth
  fertilizer into the 3x3 of farmland round where you use it (dispensers spread it), and composts like
  Manure (`reikosfarming:manures`: a Turning Bin batch with it runs hot).
- Litters are one or two pups, two or three at a bedded hutch, and pups grow up in half the time.
  Guinea pigs are cared for, fed at troughs, ride in a Wicker Carrier or the Livestock Trailer, and
  drop nothing.

### Capybaras

Big, calm cavies for wet pastures that every other animal likes to be near.

- Capybaras live wild in groups in swamps, mangrove swamps and sparse jungle
  (`reikosfarming:spawns_capybaras`), in brown, russet and now and then dark. They eat and breed on
  sugar cane, melon, wheat and lily pads, and corn and rice (`reikosfarming:capybara_food`).
- They swim well and walk into water without a care. About once a day one goes looking for water to
  soak in and sits there a while; a cared-for capybara is happier for a soak each day, a little low
  without one, and unhappy where it's cold enough to snow. Hurt, it makes for the water.
- They often sit down to rest; pet one with an empty hand and it flops over on its side to be
  scratched, purring.
- Cared-for animals within `capybaraCalmRadius` (8) of a capybara are calmer and happier for it, and
  a lone alpaca or guinea pig counts it as company. Farm animals now and then wander over and lounge
  beside a resting one, and small ones (`reikosfarming:capybara_riders`: chickens, ducks, quail,
  rabbits, guinea pigs and frogs) climb onto its back, two at a time, and ride a while
  (`capybaraRiders`, `capybaraRideTime`). They hop off when their ride is over or it goes into the water.
- Capybaras are cared for, fed at troughs, graze paddocks, make manure, are herded by the Farm Dog and
  drop leather now and then (a Raw Hide).

### Rheas

South America's big birds, kept beside the ostriches and emus, whose cocks do the brooding.

- Greater rheas live wild on the plains, grey-brown with a black base to the neck, and now and then
  all white; the smaller Darwin's rheas, brown spotted with white, live on the cold windswept hills
  (`reikosfarming:spawns_rheas`). They breed on what the other big birds do (wheat, beetroot, melon,
  sweet berries), and when they're frightened they run off in sharp zigzags and leap an ordinary fence.
- **The cock broods.** A hen within 12 blocks of a grown, healthy cock with room gives him her Rhea
  Egg instead of laying it, and he sits down on the clutch, up to `rheaClutchSize` (8) eggs. After
  `rheaBroodTime` (12000 ticks, half a day) from his first egg the whole clutch hatches round him; while
  he's sick he just sits. He hisses and pecks at players within a couple of blocks of him, and at
  anyone who takes an egg from under him with an empty hand (`rheaGuardsNest`).
- With no cock about a hen lays into a Nesting Box, like an ostrich (`giantEggTime`, a quarter sooner).
  A Rhea Egg is a giant egg (`reikosfarming:giant_eggs`, `c:egg`): it makes a Giant Omelette, and it
  hatches in an Incubator.
- Rheas shed soft grey **Rhea Feathers**: pull one apart into two feathers, or tie three onto a stick
  for a Feather Duster (`reikosfarming:duster_plumes`, with the ostrich plume). Raw Rhea cooks into a
  Rhea Steak (`c:rawmeats/rawrhea`).
- Rheas are cared for, fed at troughs, herded by the Farm Dog, make manure and ride in a livestock
  trailer.

### Alligators and Nest Mounds

An alligator farm for the warm swamps: meat, the finest leather, and eggs hatched in a mound of
rotting leaves whose warmth decides whether they hatch bulls or cows.

- **Alligators** live wild in swamps and mangrove swamps (`reikosfarming:spawns_alligators`), dark
  olive with a cream belly, one in fifty an albino. They swim as easily as they walk and never drown.
  By day, in fine weather, one hauls out on a sunny bank to bask with its jaws open; at night, in the
  rain and after a good bask it goes back to the water. A cared-for alligator is happier for a bask
  that day, miserable in the snow, and finds its own food in the water.
- Each is a bull (bigger, and he bellows) or a cow. A bull and a cow breed on raw fish, chicken,
  rabbit or frog legs (`reikosfarming:alligator_food`), and then she's heavy with eggs: she makes for a
  Nest Mound with room within 16 blocks and lays three to five Alligator Eggs in it. With none in reach
  she heaps one up herself on a bank nearby (`reikosfarming:nest_mound_ground`, where mobs may change
  blocks), or at last lays them on the ground.
- **Nest Mound**: three leaves over three mud. Its rotting plants keep it warm: each handful of leaves,
  grass, ferns, vines, moss or mulch (`reikosfarming:nest_mound_fillings`) keeps it rotting for
  `nestMoundFillTime` (2400 ticks), a hay bale nine times as long, up to ten handfuls; a new one starts
  with four, and steams while it's fresh. The sun on it and a warm climate warm it more; snow country
  chills it. Right-click it to see its eggs, its warmth and how long it will keep rotting; put
  Alligator Eggs in by hand (8 at most), and sneak-click with an empty hand to take one out.
- Eggs develop for `nestMoundHatchTime` (12000 ticks) while the mound is anything but cold. Their sex
  follows the warmth, as a real alligator's does: a **hot** mound (fresh, in the sun, somewhere warm)
  hatches bulls, a **cool** one cows, a **warm** one either. Hatchlings are small and banded yellow, and
  take twice as long as other animals to grow up.
- A cow guards her mound while it has eggs in it, going for anyone within 4 blocks
  (`alligatorsGuardNests`). Hurt a hatchling and the grown alligators near it come for you; a hurt
  grown one bites back. Each calms down after ten seconds.
- **Goods**: Raw Alligator (`c:rawmeats/rawalligator`), cooked into an Alligator Steak or fried into
  Gator Bites in the Fryer, and a **Raw Alligator Hide**, which goes straight into tan liquor in a
  Tanning Vat (no scraping, no lime) and dries on the Tanning Rack into **2 Alligator Leather**
  (`c:leathers`). Four make **Alligator Leather Boots** (`L L` / `L L`): as tough as iron boots, and a
  third quicker through the water.

### Bat houses

Brown bats that sleep in a box on the barn wall by day and eat the bugs off the crops by night.

- **Bat House** (`SSS` / `PCP` / `P P`: three wooden slabs, four planks and a charcoal): a tall, flat,
  dark-stained box with a slanted roof, open at the bottom, its back board running on down as a
  grooved landing plate. Hang it on a wall, a tree or a post (its back goes against the block you
  click) with at least **2 blocks of open air** under it: the bats come and go through the slot at
  the bottom. Right-click it to take the Bat Guano, or with none to see how many bats live there and
  how many crops they've cleared of bugs. Broken, it lets its bats out (they find another house) and
  drops its guano. It offers the guano to item pipes from other mods (an extract-only
  `IItemHandler`); a hopper can't go under it, where the bats need the air.
- **Brown bats** (`reikosfarming:brown_bat`) are bats with a warm brown coat. Up to **6** live in
  a house. A bat from a spawn egg finds a house with room within 32 blocks by itself, and each
  minute of the night there's a 25% chance (`batArrivalChance`) that a wild one moves into a house
  with room within 48 blocks of a player. By day they roost inside, stored in the house (you can see
  them hanging in the slot). At night they fly out one at a time and hunt within **24 blocks**
  (`batHouseRadius`): a bat flies to a crop with pests (`CropDiseases`, `PESTS`) and eats the bugs
  off it, and otherwise flits low over the ground. At dawn they fly home.
- **On guard**: at night, bugs that would settle on a crop within `batHouseRadius` of a lived-in
  house are eaten first half the time (`batPestChance`), and bugs already on such a crop are eaten
  that often each time it tries to grow at night.
- **Guano and pups**: a bat back from a night out (at least a minute) leaves a Bat Guano, and one
  more if it ate bugs, up to 32 in the house. A morning with two or more bats inside has a 1 in 4
  chance of a pup.
- **Bat Guano** is a Yield fertilizer for a **5x5** patch (Pigeon Guano is Growth for a 3x3), for
  `fertilizerHarvests` harvests; dispensers spread it too. It composts (85%) and sells at a Market
  Stall.

### Barn swallows and flies

Barn swallows nesting under the barn roof that keep the flies off the livestock.

- **Flies**: on warm, dry days, grazing stock (`reikosfarming:gets_flies`: the animals that get
  ticks, plus oxen, musk oxen, alpacas and the mini cows, goats and pigs) pick up flies now and
  then, a 1% chance every 5 seconds (`flyChance`), twice that where they're crowded or within 4
  blocks of Manure lying on the ground, and a quarter of it within `swallowRadius` of a lived-in
  Swallow Nest. Never at night, in the rain or where it snows; breeds that shrug off ticks (zebu)
  shrug off flies too. A pestered animal has flies buzzing round it and is unhappier (mood -10,
  "pestered by flies") until night falls, the rain washes the flies off or a swallow catches them.
  Needs animal care (`animalFlies` turns flies off).
- **Swallow Nest** (`M M` / `MWM`: five mud and a wheat make two): a half cup of mud pellets. Stick
  it on the side of a wall; it needs a roof over it (no open sky straight above) for swallows to
  nest in it. It holds a pair. Right-click it to see how it's doing and how many flies its swallows
  have caught. Broken, its swallows leave.
- **Barn swallows** (`reikosfarming:barn_swallow`): glossy blue backs, rusty faces and long tail
  streamers. A swallow from a spawn egg finds an empty nest within 32 blocks, and each minute of a
  fine day there's a 25% chance (`swallowArrivalChance`) that a wild one comes to a nest with room
  near a player. By day they skim low over the fields within **16 blocks** of the nest
  (`swallowRadius`); one that sees an animal with flies within 20 blocks darts in over its back and
  snaps them up. At night and in the rain they go home and are stored in the nest.
- **Broods**: a pair lays 3 to 5 eggs on a morning (half the mornings, from the day after they pair
  up); they hatch the next morning. The parents bring the chicks the flies they catch, and the
  insects they take in the air: once fed 8 beakfuls a chick, the brood fledges as young swallows
  (duller, with short streamers), which look for an empty nest and fly off after a day if they find
  none with no player near.

### Hedgehogs and the Hedgehog House

The garden's night shift: small, shy and prickly, they eat the slugs and beetles off the vegetable beds.

- Hedgehogs live wild, one or two at a time, on the plains, in meadows and in the broadleaf woods
  (`reikosfarming:spawns_hedgehogs`): mostly brown, some darker, and one in thirty a pale blonde. By day
  they sleep, curled up under or beside leaves, a hedge, a bush, ferns, long grass or a bale
  (`reikosfarming:hedgehog_cover`); at dusk they wake and go snuffling about.
- **They eat pests, not crops.** At night a hedgehog makes for crops with pests on them within
  `hedgehogRadius` (12) blocks of its home, snuffles at each and eats the slugs and beetles off it, up to
  `hedgehogAppetite` (12) crops a night. It leaves blight alone, and never tramples farmland.
- **Hedgehog House** (three wooden slabs over planks, leaves and planks, with a gap in the bottom row):
  bed it with leaves, wheat or a hay bale (`reikosfarming:hedgehog_bedding`; a bale is worth nine and
  fills it). A homeless hedgehog within 24 blocks moves in, or a wild one wanders in some night where it
  rains (`hedgehogArrivalChance`, each minute of the night, for an empty house near a player). Its
  hedgehog sleeps inside by day, using up one handful of bedding a day, comes out at dusk and forages
  round the house; while it lives there, at night it often eats the pests about to settle on a crop
  within reach before they can (`hedgehogGuardChance`, 0.5). Right-click the house to see who's in,
  its bedding and how many crops it has cleared. Break it and whoever's inside comes out.
- **They roll up.** A dog, cat, fox, wolf, ferret, bear or alligator within 3 blocks
  (`reikosfarming:hedgehog_threats`), a player sprinting past, a blow or a grabbing hand makes one huff
  and curl into a ball of spines: curled, it takes a quarter of the harm and pricks whoever hits it.
  Crouch and hold out an empty hand and it snuffles at it instead.
- They eat and breed on earthworms and eggs (`reikosfarming:hedgehog_food`); never give one milk.
  Litters are two or three hoglets, three or four when a parent has a bedded house, and the hoglets
  sleep in their mother's house until they're grown and leave to find their own. A Wicker Carrier
  carries one home to the garden. Hedgehogs drop nothing.

### Badgers and the Badger Sett

Night foragers that live in clans under the ground, and dig out whatever's buried there.

- Badgers live wild, one or two at a time, in the broadleaf and dark woods and in meadows
  (`reikosfarming:spawns_badgers`): grizzled grey with the black-and-white striped face, now and then a
  ginger or a dark one. By day they sleep down in a **Badger Sett**, a low mound of earth with a tunnel in
  it. A homeless badger moves into a sett within 16 blocks with room (a clan is six at most), or at dawn
  digs a new one into soft earth (`reikosfarming:badger_diggable`; `badgerDigsSetts`, mobGriefing); with
  nowhere to dig it sleeps out, curled up.
- **They eat pests, not crops.** At dusk the clan comes out and forages within `badgerRadius` (16) blocks
  of the sett, eating the slugs and beetles off up to `badgerAppetite` (8) crops each a night. They leave
  the crops and blight alone, but now and then scrape a snuffle hole in the grass after worms, turning a
  grass block to dirt (`badgerScrapes`, at most three a night each).
- **The spoil heap.** Each night a badger comes home it digs out more earth in front of the sett (up to
  8): right-click the sett with a shovel or a brush (`reikosfarming:sett_sifters`) to sift one lot, for
  flint, clay, bones, iron or gold nuggets, an earthworm or an arrow, and now and then an old pottery
  sherd (`reikosfarming:gameplay/badger_sett_spoil`). Right-click with an empty hand to see who's home.
  Break the sett and its badgers come out; it gives dirt.
- A sett with two or more grown badgers asleep in it has a cub some mornings (`badgerCubChance`, 0.1),
  and badgers breed on earthworms and berries (`reikosfarming:badger_food`). A badger growls at a hand
  held out, bites back when it's hurt, and is the one animal that frightens a hedgehog into a ball. It
  drops nothing. The Badger Sett is in the creative tab, with no recipe.

### Moles, the Mole Trap and the Mole Chaser

The gardener's mixed blessing: they eat the grubs, and push up molehills in the lawn.

- Moles live underground under the plains, meadows and broadleaf woods (`reikosfarming:spawns_moles`):
  velvety black, one in forty cream. Each tunnels about its own patch, `moleTerritory` (8) blocks across
  from the middle, through the soil (`reikosfarming:mole_diggable`), a block every `moleTunnelTime` (40)
  ticks: you see the earth stir where it goes, never the mole. Now and then at night it comes up for a
  look about, and burrows again after a while.
- **Grubs and seedlings.** Crops in a mole's patch often never get pests: when pests would settle on one,
  the mole has eaten the grubs first (`moleGuardChance`, 0.25, day or night). But a mole tunnelling under
  a crop less than half grown sometimes uproots it, the seedling popping out (`moleUprootChance`, 0.2;
  mobGriefing).
- **Molehills.** It pushes up molehills as it goes, up to `moleMolehills` (6) at once, two blocks apart.
  They wear away in time; break one for 1 to 2 **Molehill Soil**, which rakes into farmland as a fine
  seedbed (as the Horse Harrow leaves), so the next crop sown there grows faster.
- **Mole Trap** (two iron nuggets, iron, a tripwire hook and iron): set it on the soil over a mole's
  runs. A mole in the patch tends to head for it, and one that tunnels under it is caught alive, with a
  snap and the flag going up. Right-click the sprung trap to lift it with the mole inside; right-click
  the ground somewhere else with it to let the mole go, and it starts a new patch there. Breaking a full
  trap lets the mole out where it stands. A mole caught above ground also goes in a Wicker Carrier.
- **Mole Chaser** (paper, an iron nugget and paper over two sticks): a little windmill on a stake. Its
  sails turn in the wind, faster in the rain and in storms, and moles won't tunnel within
  `moleChaserRadius` (8) blocks of it: one that comes near moves its patch away. Moles drop nothing.

### Wild boar

The farmer's old enemy from the woods: they root up the pasture and raid the fields at night.

- Wild boar roam the woods and the taiga (`reikosfarming:spawns_wild_boar`) in sounders of one to four,
  bristly brown, some dark and a few blond, the piglets striped. Sows and piglets keep together; boars,
  with their tusks, often go about alone.
- **Rooting.** About every `wildBoarRootTime` (2400) ticks a boar roots in the grass it stands on
  (`reikosfarming:mini_pig_rootable`), turning it to dirt, and one time in four digs something up:
  mushrooms, seeds, a potato or carrot, an earthworm, a stick, flint or a bone
  (`reikosfarming:gameplay/wild_boar_rooting`; `wildBoarRooting`, mobGriefing).
- **Raids.** At night a grown wild boar smells out ripe crops within 12 blocks it can walk to, noses at
  one and eats it, roots and all, up to `wildBoarAppetite` (4) a night (`wildBoarRaids`, mobGriefing).
  A fenced field is safe, and the Farm Dog chases them off.
- **Charging.** A grown boar charges whoever hurts it, and a sow anyone who comes near her piglets
  (`wildBoarCharge`); they calm down after a while. Otherwise they keep their distance from you, and
  won't take food from your hand.
- **Taming.** A wild piglet will: feed it carrots, potatoes, beetroot, apples or sweet berries
  (`reikosfarming:wild_boar_food`), and each time it may be won over (`wildBoarTameChance`, 0.34). Tame
  boar follow food, never charge or raid, and breed, their piglets tame too.
- **What they give.** 1 to 3 **Raw Wild Boar** (cooked if it died on fire), which roasts to **Roast Wild
  Boar** in a furnace, smoker or over a campfire, and is tagged as pork for other mods; 0 to 2 **Boar
  Bristles**; and a boar 1 or 2 **Boar Tusks**. Bristles over planks and a stick make a **Bristle
  Brush**, a Grooming Brush that lasts three times as long; two tusks over a wooden slab make a **Boar
  Tusk Mount** for the wall.
### Songbirds and the Bird Feeder

Robins, cardinals and blue jays at a feeder in the yard, eating the bugs off the crops and singing to the animals.

- **Bird Feeder** (`SSS` / `T T` / ` P `: wooden slabs, sticks and planks): a little tray under a
  pitched roof. Set it on a fence post or a block, or put it up under a branch or a beam and it hangs
  by a cord. Right-click it with bird food to fill it, up to a stack of one food; hoppers fill it too.
  Empty-handed, right-click it to see what's in it, which birds come and how many crops they've
  cleared; crouch and right-click to take the food back out. The seed heaped in the tray shows how full
  it is.
- **What each eats** (`reikosfarming:songbird_food/<bird>`): robins berries, fruit and earthworms (never
  seed); cardinals Bird Seed, sunflower seeds and other seeds; blue jays Bird Seed, sunflower seeds,
  peanuts, nuts and corn kernels. **Bird Seed**: sunflower seeds, wheat seeds and any seed make three.
  Robins don't stay where it's cold enough to snow, and blue jays only come where there are trees within
  12 blocks.
- **Visitors**: a feeder draws up to six birds. A bird from a spawn egg finds a feeder with food for it
  within 32 blocks, and each minute of the day there's a 25% chance (`songbirdArrivalChance`) that a wild
  one flies in to a feeder with food and room near a player; cardinals come in pairs, the red cock and the
  brown hen. Each bird eats a bite from the feeder every two minutes, pecks about the ground near it, and
  a robin tugs up worms. At night they roost in the trees, or on fences and walls nearby. A feeder left
  empty for half a day loses its birds; break it and they look for another.
- **Pest control**: by day the birds fly down on crops with pests on them within **16 blocks**
  (`songbirdRadius`) and eat the bugs off, and bugs that would settle on a crop within reach of a lived-in
  feeder are eaten first 35% of the time (`songbirdPestChance`).
- **Blue jays** are bullies at the feeder, chasing the smaller birds off while they eat, but they keep
  watch: a cat, ocelot, fox, ferret or phantom (`reikosfarming:songbird_predators`) near the feeder makes a
  jay scream; the other birds scatter for a while and the prowler glows for three seconds
  (`blueJayAlarms`).
- **Birdsong**: they sing, most of all at dawn, and cared-for farm animals within `songbirdRadius` of a
  feeder the birds ate at today are a little happier (mood +5, "cheered by birdsong").
- Songbirds drop a feather now and then. Bird Seed composts (30%) and sells at a Market Stall.

### Hawks, eagles and the Nesting Platform

A hawk circling over the wheat on still wings, then folding them and dropping on a mouse.

- **Nesting Platform** (`S S` / `PPP` / ` L `: sticks, planks and a log): a deck for the top of a tall
  post under the open sky. **4 blocks** above the ground round it, it suits a **red-tailed hawk**; **8
  blocks** up, an eagle: a **bald eagle** with water within 24 blocks, a **golden eagle** in the mountains.
  Right-click it empty-handed to see who would come or who lives there, what they've caught and how the
  nest and chicks are doing, and to take what's lying in it.
- **Moving in**: each minute of the day there's a 10% chance (`raptorArrivalChance`) that a wild one flies
  in to a platform near a player, and later its mate. Hawks and eagles also live wild
  (`reikosfarming:spawns_hawks`, `spawns_eagles`), and one with no home looks for a platform. A pair keeps
  others off for 32 blocks round.
- **The hunt**: by day a hungry one gets up over a mouse or a mole (`reikosfarming:hawk_prey`,
  `eagle_prey`) within **32 blocks** of its nest (`raptorRadius`) and stoops on it. A mole tunnelling under
  the turf is pulled out 35% of the time (`raptorMoleChance`). By day no new mouse moves in at a store that
  stands in the open within `raptorRadius` of a lived-in platform; barn owls and cats still see to the
  night and to the barn.
- **Fishing**: a bald eagle snatches wild fish out of the water, and with no chicks to feed it leaves one on
  the nest for you 40% of the time (`eagleShareChance`). It leaves ponds with a Fish Feeder alone unless
  `eaglesRaidFishPonds` is on.
- **The nest**: they carry nine sticks home, or you add some by right-clicking with them. A pair with a
  finished nest lays (hawks two or three eggs, eagles one or two), the eggs hatch the next day, every catch
  goes to the chicks, and after four meals each they fledge: brown young birds that go off to find a
  platform of their own. The parents dive at anyone who comes within 5 blocks of eggs or chicks; a hat
  takes the blow (`raptorsDefendNest`).
- **Hawk and Eagle Feathers** moult into the nest now and then. One makes **eight arrows** where a chicken's
  makes four, and goes on a hat as a plume.

### Hummingbirds and the Nectar Feeder

A whirr of wings, a flash of ruby, and a long bill in every pumpkin blossom.

- **Nectar Feeder** (` S ` / ` G ` / `IRI`: string, a glass bottle, iron nuggets and red dye): hang it under a
  branch or a beam or set it on a post, and fill it with up to four bottles of **Nectar** (a water bucket,
  two sugar and four glass bottles make four). The nectar shows in the glass; hoppers fill it too. Empty-handed,
  right-click it to see how full it is, who comes and how many blossoms they've set.
- **Visitors**: each minute of the day there's a 20% chance (`hummingbirdArrivalChance`) that a wild one finds
  a feeder with nectar near a player, twice that with flowers within 8 blocks. **Ruby-throated**, **rufous**
  and **Anna's** hummingbirds live in most places (only Anna's where it's cold enough to snow) and
  **violet sabrewings** in the jungle. A feeder holds four, and a male chases others off it. Left empty for
  half a day, it loses its birds.
- **Pollination**: they hover from flower to flower within **12 blocks** (`hummingbirdRadius`) and pollinate
  the plants there as bees do, glass roof or not. Crops with blossoms too deep for a bee
  (`reikosfarming:hummingbird_blossoms`: pumpkins, melons, peppers, beans, HarvestCraft's cucumbers, squashes
  and more) grow an extra stage 35% of the time a bird visits them (`hummingbirdBlossomChance`), and have the
  same chance of help each time they'd grow. `hummingbirdPollination` turns it off.
- Hold a flower or Nectar (`reikosfarming:hummingbird_lures`) and one may come to look at you. A male's throat
  is dark until he turns to face you and it flashes. At night they sleep on a twig in torpor, too deep to
  wake. Drinking Nectar gives ten seconds of Speed.

### Woodpeckers and the Suet Feeder

A drum roll across the farm at sunrise, and a red crest hitching up the old oak.

- **Suet Feeder** (`NBN` / `NPN`: iron nuggets, iron bars and a plank): hang it on a log, a post or a wall and
  fill it with up to four **Suet Cakes** (raw beef, mutton, pork, butter or peanut butter with two Bird Seed
  makes two; `reikosfarming:suet_fat`). Hoppers fill it too. Empty-handed, right-click it to see how full it
  is, who comes and how many bugs they've eaten.
- **Visitors**: each minute of the day there's a 20% chance (`woodpeckerArrivalChance`) that a wild one finds a
  stocked feeder near a player with trees within 12 blocks: a little **downy**, a **red-headed**, or in the
  big old woods a crow-sized **pileated**. A feeder holds three, and loses them after half a day empty.
- **On the trees**: they fly from trunk to trunk within **16 blocks** (`woodpeckerRadius`), cling to the bark
  propped on their tails, hitch up it and tap for grubs, now and then knocking some Mulch loose (15%,
  `woodpeckerChipChance`). They drum most of all in the morning, and at night sleep clinging to a trunk.
- **Pest control**: by day they fly down on crops with pests on them and eat the bugs off, and pests that would
  settle on a crop in reach of a lived-in feeder are eaten first 25% of the time (`woodpeckerPestChance`).
  Fruit trees and berry bushes there (`reikosfarming:woodpecker_orchard`), rid of borers, have a 15% better
  chance to grow (`woodpeckerOrchardChance`).

### Pond turtles and the Basking Log

Turtles hauled out in a row on a log in the sun, plopping into the water as you come near.

- **Pond turtles** live wild along rivers and in swamps (`reikosfarming:spawns_pond_turtles`), one or two
  at a time: painted turtles and red-eared sliders (more sliders where it's warm), and one in eight a
  big snapping turtle.
- **Basking**: on fine days a turtle hauls out every minute and a half or so to bask for a minute or more on a
  log, rock or mangrove root by the water (`reikosfarming:pond_turtle_basking_spots`) with the sky open
  above it, or on a **Basking Log** (a log with moss carpet on it makes two): float it on still water like
  a lily pad, or lay it on a bank. Where the spot's taken, turtles pile up on each other's backs, up to
  three high (snappers bask alone). Each minute of a fine day there's a 10% chance
  (`pondTurtleArrivalChance`) that a wild turtle comes to live by a Basking Log near a player, up to four
  within 8 blocks of it.
- **Shy**: a basking painted turtle or slider slips off into the water when a player comes within 6
  blocks without crouching, and any turtles on its back go with it. Feed it and it gets used to you.
- **Warmth**: a turtle that basked in the sun today is warm. Only warm turtles breed, warm hatchlings
  grow twice as fast, and warm turtles graze the algae off a pond.
- **Breeding and nests**: they eat earthworms, Pond Algae, seagrass, kelp and raw cod and salmon
  (`reikosfarming:pond_turtle_food`). Two warm turtles of a kind, a male and a female, breed; she goes
  looking for sand or earth (`reikosfarming:pond_turtle_nesting_ground`) open to the sky within four
  blocks of water, digs a nest and lays 3 to 6 eggs (if mob griefing is on). The eggs come along in the
  sun (`pondTurtleHatchChance`) and hatch into hatchlings of her kind. A nest broken is lost.
- **Scutes**: after a good bask in the sun, a painted turtle or a slider sheds a Turtle Scute 10% of the
  time (`pondTurtleScuteChance`).
- **Snappers** never slip away: a grown one bites a player who lingers right beside it, and bites back
  when hit (`snappingTurtlesBite`).
- Any pond turtle goes in a water bucket (its kind shows on the bucket). They drop nothing.

### Raccoons, skunks and opossums

The night's other visitors: a raccoon after your stores, a skunk you'd best not startle, and an opossum
that tidies up and plays dead.

- All three live wild, one or two at a time: raccoons in the woods, swamps and by rivers
  (`reikosfarming:spawns_raccoons`; grey, some darker, a few cinnamon), skunks on the plains, in meadows
  and the broadleaf woods (`reikosfarming:spawns_skunks`; striped, broad-striped or narrow-striped), and
  opossums in the woods, swamps and on the plains (`reikosfarming:spawns_opossums`; grey, dark or pale).
  By day they sleep under a bush, the leaves, long grass, a bale or by a log
  (`reikosfarming:night_critter_cover`); at dusk they wake and wander.
- **Raccoons raid open stores.** At night a raccoon looks within `raccoonRaidRadius` (16) blocks for a
  store with food in it (`reikosfarming:raccoon_raids`): a Produce Crate, a Nesting Box, a Pantry,
  Cellar or Bread Shelf, a Drying Rack or a Corn Crib. If it can walk there, it rummages a moment and
  makes off with one thing (`reikosfarming:raccoon_food`: crops, seeds, fruit, bread, cheese, corn, eggs,
  meat, fish, sweets), carries it to water within 8 blocks, washes it and eats it (no water, it just
  eats it); up to `raccoonRaidsPerNight` (3) a night. Keep stores behind a shut door or gate, or fenced
  in, and a crate's lid shut with anything solid on top (`reikosfarming:raccoon_lidded_stores`). A
  raccoon that's startled (a dog, a sprinting player, a blow, a grabbing hand) drops what it's carrying.
  Crouch and hold out an empty hand and it chitters at you instead. Off with `raccoonRaids`.
- **Skunks spray.** A skunk digs the grubs out of crops with pests within `nightCritterRadius` (12)
  blocks at night, eight crops a night. A threat within 4 blocks (`reikosfarming:night_critter_threats`:
  dogs, cats, foxes, wolves, ferrets, bears, alligators; a player sprinting, or walking up within 2
  without crouching) makes it stamp and raise its tail for two seconds, then turn and spray: a cone
  4.5 blocks long, and a cloud that hangs a few seconds. A blow or a grabbing hand gets sprayed at once.
  It then needs two minutes to spray again, and runs instead. Crouch and creep past and it lets you be.
  Off with `skunksSpray` (it only stamps and runs).
- **Skunked** lasts `skunkSmellTime` (180) seconds: a spell of nausea, animals within 6 blocks shy away
  from you, and villagers won't trade. Milk doesn't cure it; swimming wears it off three times as fast,
  and **Skunk Wash** (vinegar, wood ash and a glass bottle make two) takes it off at once: use it on yourself, or
  right-click an animal with it. The bottle comes back.
- **Opossums play dead.** A threat within 3 blocks, a blow or a grabbing hand and an opossum hisses,
  keels over and lies still for ten to twenty seconds, and anything hunting it loses interest; it gets
  up once all's been quiet for three seconds. It picks the ticks off livestock within
  `nightCritterRadius` and eats rotten flesh and rotten eggs lying about
  (`reikosfarming:opossum_scavenges`). Its joeys ride on its back, up to four, until they're grown.
- **Live Trap** (iron bars round a heavy weighted pressure plate, an iron nugget on top): bait it with
  something from `reikosfarming:raccoon_treats` (sweet berries, glow berries, corn, eggs, fish),
  `reikosfarming:skunk_food` (earthworms, sweet berries, eggs) or `reikosfarming:opossum_food` (apples,
  berries, eggs). At night a raccoon, skunk or opossum (or a bobcat, for raw chicken or rabbit) within 16
  blocks that likes the bait walks in,
  eats it and the door drops. Right-click the trap to see what's in it; throw wool, a carpet or canvas
  over it (`reikosfarming:live_trap_covers`) to keep a skunk calm. Break it and it keeps its animal, to
  carry far from the farm; sneak and right-click an empty hand on it to let the animal go (a skunk in an
  uncovered trap sprays you), to set the door again, or to take off the cover. A skunk in an uncovered
  trap sprays whoever breaks it, too.
- They eat and breed on what baits a trap for them: raccoon kits come three to five, skunk kits and
  opossum joeys four to six. The Farm Dog chases them off its fields, and guinea fowl and geese raise the
  alarm. None of them drop anything.

### Bears

After your honey, your berries and the river's fish. Give them room, and they'll mostly do the same for you.

- Black bears live in the woods, the taiga and swamps (`reikosfarming:spawns_black_bears`): most black, a
  quarter cinnamon, one in fifty a cream-white spirit bear. Grizzlies, bigger and humped at the shoulder, in
  the snowy taiga and plains, the old pine and spruce, groves, meadows and the windswept hills
  (`reikosfarming:spawns_grizzly_bears`): brown, silver-tipped or blond.
- **Raids.** By day a grown bear smells out honey and ripe berries within `bearRaidRadius` (16) blocks that
  it can walk to. It licks a beehive, bee nest or Apiary with honey in it clean (standing up to one on a
  post or a tree; the bees and the hive are left), and strips berry plants (`reikosfarming:bear_berries`:
  sweet berries, strawberries, mulberries, hedges, grapes and melons on trellises, and HarvestCraft's berry
  crops), which grow back. A fence, or a Farm Dog, keeps it off (`bearRaids`, mobGriefing).
- **Fishing.** It goes after wild fish near the bank, or stands in the shallows of a river or pond and
  watches (`bearCatchChance`, 0.4), and carries its catch ashore to eat. One time in three it leaves scraps:
  a bone meal. It leaves a Fish Feeder's pond alone. Honey, berries and fish all count as meals, and
  after `bearAppetite` (4) a day it's full.
- **Warnings.** A black bear runs from you. A grizzly you walk within 6 blocks of, or any sow with a cub
  within 8, stands up on its hind legs and huffs for three seconds. Back off and it drops back
  down; stay, and it charges, though it leaves off after a couple of blows. Any grown bear fights back when
  it's hurt. `bearsCharge` off and they never charge.
- **Bear Bell** (leather over two iron nuggets): carried anywhere in your pack it jingles as you walk, and
  bears hear you coming and move off before you're close. Crouch to keep it still.
- **Bear Spray** (two hot peppers and a glass bottle under an iron nugget): 12 puffs, each reaching 7
  blocks, that send off bears, coyotes, bobcats, wild boar, raccoons, skunks, foxes, wolves and other wild
  raiders (`reikosfarming:bear_spray_repels`) without hurting them. A sprayed bear keeps off for half a day.
- **Winter.** Where it snows, a bear puts on a little fat each day, and more with each meal. A fat one
  digs a **Bear Den** into the ground (`reikosfarming:bear_den_diggable`) and sleeps in it for
  `bearWinterDays` (3), a sow with her cubs. Right-click the den to see who's in it and for how long; hit or
  break it and you'll wake them, and they won't be pleased. When a sow without cubs wakes, she may come out
  with one or two (`bearCubChance`, 0.5). Bears go back to the same den the next time.
- Bears can't be tamed, led or bred by hand. They drop 2 to 4 **Raw Bear Meat** (cooked if it died on fire),
  which cooks to **Bear Steak**, and 1 to 3 leather, or a big Raw Hide for the Tanning Vat.

### Coyotes, bobcats and guard animals

Hunters in the dark, and a real job for the llama in the sheep pen.

- Coyotes roam the plains, savanna, desert, badlands and windswept hills in packs of one to three
  (`reikosfarming:spawns_coyotes`; grey, tawny or dark), and bobcats the woods, taiga, swamps and wooded
  badlands alone (`reikosfarming:spawns_bobcats`; tawny, grey or russet). By day they sleep under cover, like
  the raccoons. At night coyotes howl, and the ones that hear it answer.
- **Hunting.** At night one that's hungry looks within `predatorHuntRadius` (16) blocks for something small
  (`reikosfarming:predator_prey`: chickens, ducks, turkeys, quail, guinea fowl, pigeons, game birds, rabbits,
  guinea pigs, mice, squirrels; and the young of sheep, goats, pigs and deer,
  `reikosfarming:predator_young_prey`), creeps up on it and rushes the last few blocks, then eats the meat it
  drops. A bobcat, or a whole pack of coyotes, takes at most `predatorKillsPerNight` (1). Animals with a
  name tag are left alone (`predatorsSpareNamed`), and `predatorsHunt` turns hunting off.
- **Keeping them out.** A coyote only goes where it can walk: a shut fence is enough. A bobcat leaps a
  fence one block high, and back out again; two high, or a roof over the run, stops it.
- **Guard animals** (`reikosfarming:guards_livestock`: llamas, donkeys and mules). A grown one that isn't
  ridden, led or carried spots a coyote, bobcat or fox (`reikosfarming:livestock_predators`) within
  `livestockGuardRadius` (12) blocks, brays the alarm, runs at it and kicks it out.
- Dogs, wolves, iron golems and bears (`reikosfarming:predator_threats`) frighten them off just by being
  within 7 blocks, the Farm Dog chases them, and guinea fowl, geese and swans raise the alarm. Anything
  that sees one off, a blow or a puff of Bear Spray included, ends its hunting for that night. A player who
  isn't crouching makes one run and lie low for half a minute.
- A bobcat goes into a Live Trap baited with raw chicken or rabbit (`reikosfarming:bobcat_bait`), to be
  carried off. Coyotes are too wary for traps. Neither can be tamed, and neither drops anything.

### Savanna herds and watering holes

Elephants, giraffes, zebras and rhinos, and the pools they all come down to at dusk.

- They live on the savanna and the savanna plateau (`reikosfarming:spawns_elephants`, `spawns_giraffes`,
  `spawns_zebras`, `spawns_rhinos`), each in herds that share a coat: grey or dusty red elephants;
  reticulated, Masai and Nubian giraffes; plains, Grevy's and mountain zebras; white and black rhinos. A wild
  herd with a male in it now and then has a calf, up to eight (`wildHerdBirthChance`, 0.1).
- **Watering holes** (`reikosfarming:watering_hole`, in `reikosfarming:has_watering_holes`): shallow pools
  with muddy edges, trodden ground and trails. Twice a day, round dawn and from sunset, every animal walks to
  the water it knows, or the nearest within `wateringHoleRadius` (32), and drinks; the cats too. Any fresh
  water under the open sky with a bank it can stand on will do. Between drinks they keep to the country
  round it.
- **Elephants** drink and fill their trunks: three trunkfuls that put out fires, and once one trusts you,
  water your dry farmland. Wild ones smell out melons, pumpkins, sugar cane and ripe corn
  (`reikosfarming:elephant_treats`) within `elephantRaidRadius` (16) blocks and eat three a day. A fence
  stops them, and so does a beehive, bee nest or Apiary within 8 blocks of the crop (`elephantRaids`,
  mobGriefing).
- **Giraffes** browse high leaves (which stay on the tree, and drop what leaves drop) and splay their legs to
  drink. They see a big cat 32 blocks off, even a creeping one, and snort: the herds near run, and the cat
  gives up the hunt. One that trusts you makes the coyotes, bobcats and foxes it sees glow.
- **Zebras** bolt together. Five or more on the run dazzle: half of a cat's pounces miss. They kick.
- **Rhinos** charge dead straight and well past where you were, so step aside. Many carry an oxpecker, which sees
  anyone who isn't crouching 12 blocks off and puts the rhino on its guard. At midday they wallow in mud
  (`reikosfarming:rhino_wallows`).
- **People.** Within 6 blocks of an elephant or 5 of a rhino, more with a calf by, it turns and warns you for
  three seconds, and then it charges (`elephantsAndRhinosCharge`). A Bear Bell halves that, and Bear Spray
  turns them. Giraffes and zebras just keep away. Food by hand (`reikosfarming:elephant_food` and so on)
  wins one over one time in five (`safariTrustChance`): then it doesn't mind you, takes a lead, breeds and
  isn't hunted. None of them drop anything.

### Big cats and the Scent Post

- **Where.** Lions in prides on the savannas (`reikosfarming:spawns_lions`), tigers alone in the jungles
  (`spawns_tigers`; one in a hundred white), leopards in the jungles and on the high savannas
  (`spawns_leopards`; mostly black panthers in `black_panther_country`), cougars in the windswept hills, taiga
  and badlands (`spawns_cougars`).
- By day they sleep: a leopard up a tree on a bough, a tiger in a shallow pool if there is one, the others in
  the shade. Walk up to one without crouching and it wakes. Lions roar at dusk and before dawn, and the
  pride answers; cougars scream in the night.
- **Hunting.** From late afternoon till morning a grown cat that hasn't eaten for `bigCatHuntDays` (2) looks
  within `bigCatHuntRadius` (24) blocks for `reikosfarming:big_cat_prey` (zebras, deer, pronghorn, wild boar,
  rabbits, capybaras, peafowl; lions and tigers `big_cat_large_prey` too, elk and moose), creeps up, runs it
  down and pounces. A pride hunts together and shares the kill. Kinds with fewer than
  `bigCatsSpareHerdsUnder` (3) about are spared, and so is anything named, owned, led or won over, and any
  farm animal unless `bigCatsHuntLivestock` is on. `bigCatsHunt` turns hunting off.
- **People.** A lion or tiger with you within 7 blocks (10 or 11 of a cub) growls for three seconds before it
  comes at you, and leaves off after two blows; back away and it won't (`bigCatsAttack`). Leopards and
  cougars slip off before you're near. They all move off from a Bear Bell, and run from Bear Spray. A well-fed
  pair may have cubs (`bigCatCubChance`, 0.15). They can't be tamed, and drop nothing.
- **Scent Post.** A cat that has eaten leaves **Big Cat Dung**, which composts. String, dung and a fence post
  make a Scent Post: deer, elk, moose, rabbits, boar, foxes, raccoons, skunks, opossums, badgers, prairie
  dogs, porcupines, coyotes and bobcats (`reikosfarming:scent_post_deters`) won't stay within
  `scentPostRadius` (12) blocks. It fades over `scentPostDays` (8), and more dung freshens it. Your own animals
  don't mind it.

### Hippos, crocodiles, warthogs, wildebeest, gazelles, hyenas and cheetahs

The rest of the savanna: who's in the water, who's running, and who's laughing about it.

- They live on the savanna and the savanna plateau, warthogs and hyenas on the windswept savanna as well
  (`reikosfarming:spawns_hippos`, `spawns_crocodiles`, `spawns_warthogs`, `spawns_wildebeest`,
  `spawns_gazelles`, `spawns_hyenas`, `spawns_cheetahs`). Hippos and crocodiles only turn up near water.
- **Hippos** spend the day in the water with only eyes, ears and nostrils out, and graze at night. Come within 5
  blocks of one (6.5 in the water, 9 of a calf) and it gapes for three seconds, and then it charges
  (`hipposCharge`); a boat it tips over (`hipposTipBoats`). They're won over by hand like the other herds, and a
  whole melon (`reikosfarming:hippo_treats`) works three times as well as anything else they eat. Most
  mornings one leaves Manure (`hippoManureChance`, 0.5).
- **Crocodiles** bask on the bank with their jaws open on sunny days. After a while a plover hops in to pick its
  teeth; it sees anyone who isn't crouching 10 blocks off and flies up scolding, and the crocodile goes into the
  water. One that hasn't eaten for `crocodileHuntDays` (4) days takes a wild animal that comes to drink
  (`reikosfarming:crocodile_prey`) within 8 blocks: a lunge, a drag, and a roll (`crocodilesHunt`). People get
  hissed at for three seconds first (`crocodilesAttackPeople`); sneak to wrench loose, or hit it for 2 or
  more. The same animals are spared as with the big cats. A female looks after two or three hatchlings.
- **Wildebeest**: every `wildebeestMigrationDays` (4) days a wild herd walks to another watering hole at least 40
  blocks off, if there's one in loaded country, and the zebras and gazelles near it move there too. Five or more
  running within 16 blocks of each other are a stampede that tramples people, monsters and big cats, but no
  farm animals or fences (`wildebeestStampedes`).
- **Gazelles** stot at a hunter they've seen, and half the time it gives up (`gazelleStotChance`). On the run they
  jump clear of 45 in 100 strikes (20 of a cheetah's). They leap a fence, but not a Game Fence.
- **Warthogs** graze and dig on their knees, wallow at midday, and live up to five to a **Warthog Burrow**, which they
  dig (`warthogsDig`) or you make from five dirt round a Termite Soil. Frightened, up to seven bolt into the
  nearest within 24 blocks, and whatever comes to the hole (`reikosfarming:warthog_threats`) is gored and
  runs.
- **Cheetahs** hunt by day: they stalk to 16 blocks, sprint for five and a half seconds, and then pant for a
  minute. They take gazelles, warthogs and young animals, keep 12 blocks from lions, leopards and hyenas, and
  like to climb a Termite Mound, from where they see 12 blocks farther. One in twenty is a king cheetah.
- **Hyenas** live in clans led by a female, whoop and laugh at night, and run their prey down for up to 25
  seconds. Three or more drive a big cat off its kill, unless there are three lions on it (`hyenasStealKills`),
  and stand up to people; one alone runs. A hyena cracks a bone lying on the ground into five Bone Meal
  (`hyenaBoneMeal`).
- **Termite Mounds** stand about the savannas (`reikosfarming:has_termite_mounds`), two to four blocks high, full of termites, and
  grow back from the bottom block as long as it stands on earth (`termiteMoundGrowthChance`,
  `reikosfarming:termite_ground`). Each block breaks into one or two **Termite Soil**, which rubs into farmland
  like Yield Fertilizer, or composts. Silk Touch takes a piece whole.
- Wildebeest and gazelles drop Venison and leather, warthogs Raw Wild Boar and now and then a Boar Tusk. The
  others drop nothing, and cheetahs, hyenas and crocodiles can't be tamed.

### African wild dogs, dholes, jackals and maned wolves

Wild dogs from three continents. None can be tamed, none goes for people, and none drops anything. A Great Pyrenees, Bear Spray and
(for the first three) guard llamas and donkeys keep them off.

- **African wild dogs** live on the savanna in packs of four to six (`reikosfarming:spawns_african_wild_dogs`) and hunt by day, big
  game too. First they vote (`wildDogsVote`): whoever's for a hunt sneezes, and more than half have to. Then they run their prey
  down, for up to 45 seconds. The pups eat first. They're born, up to five at a time, only within 32 blocks of an
  [Aardvark Burrow](#aardvarks-pangolins-sugar-gliders-bushbabies-and-fruit-bats), and one grown dog stays home with them. They keep clear of lions.
- **Dholes** live in the jungles, four to six together (`reikosfarming:spawns_dholes`), hunt early and late, and whistle to
  each other. Four or more take on big prey (`reikosfarming:takes_a_pack_to_hunt`), and drive a tiger or leopard
  (`reikosfarming:dholes_rob`) off its kill (`dholesStealKills`). At noon they lie down in shallow water.
- **Jackals** live in pairs on the savanna, black-backed or side-striped, and golden in the desert (`reikosfarming:spawns_jackals`).
  At night they eat meat, fish and bones that lie about within 16 blocks (`reikosfarming:jackal_scraps`), or wait near a big cat
  for what it leaves (`jackalsScavenge`), and a pair that has eaten leaves your animals alone that night. Otherwise they hunt
  small livestock as coyotes do.
- **Maned wolves** live alone on the savanna and in the sparse jungle (`reikosfarming:spawns_maned_wolves`), come out at night, and
  spring on mice and rabbits (`reikosfarming:maned_wolf_prey`). Farm animals are safe from them. Come within 10 blocks without
  sneaking and one puts its mane up and roars.
  - It eats fruit too (`reikosfarming:maned_wolf_fruit`, `manedWolvesEatFruit`): Wolf Apples off the bush, and anything on a
    [Fruit Table](#monkeys-toucans-macaws-sloths-and-the-fruit-table) within 24 blocks. For three days after it has been to a
    table, no new mouse moves in within `manedWolfMouseRadius` (16) blocks of it at night.
  - **Wolf Apple Bushes** grow where it lives (`reikosfarming:has_wolf_apples`). Two seeds from an apple; pick it by hand, like the
    Juniper Bush (`wolfAppleGrowthChance`). A maned wolf that has eaten one may leave a seedling (`wolfAppleSowChance`, 0.35,
    mobGriefing). Wolf Apples make jam.

### Monkeys, toucans, macaws, sloths and the Fruit Table

Somebody's been at the bananas, and somebody else is laughing about it in the tree.

- All four live wild in the jungles (`reikosfarming:spawns_jungle_animals`): troops of white-faced
  **capuchins**, long-limbed **spider monkeys**, rusty **howlers** and little yellow **squirrel monkeys**; toco
  and keel-billed **toucans**; scarlet, blue-and-gold, hyacinth and military **macaws**; three-toed and
  two-toed **sloths**.
- **Fruit Table** (` L ` / `SSS` / `B B`: any leaves, bamboo slabs and bamboo): lay out up to 80 pieces of fruit
  and nuts (`reikosfarming:fruit_table_food`) in five heaps, by hand or by hopper. Empty-handed, right-click it
  to see how much is on it and how much has been eaten; crouch to clear it. In or near a jungle (jungle logs
  within 10 blocks), each minute by day there's a 15% chance (`jungleArrivalChance`) that two or three monkeys,
  a toucan or a pair of macaws come to a stocked one.
- **Monkeys** want three pieces of fruit a day each (`monkeyAppetite`). A hungry one goes to a stocked Fruit
  Table first; else it takes what's lying about, snatches a fruit out of your hand unless you're crouching
  (`monkeysSnatch`), or picks one off a ripe plant (`reikosfarming:monkey_raids`: berry bushes, hedges,
  trellises, strawberries, potted citrus and bananas, cocoa, HarvestCraft's fruit trees and berries) within 14
  blocks (`monkeyRaidRadius`, `monkeysRaid`). What else was ripe falls to the ground, and the plant grows on. It
  eats up a tree and may spit out a seed (`monkeySeedChance`).
- **Keeping them off**: a stocked Fruit Table, a fence two blocks high, a scarecrow, or a dog.
- **A monkey of your own**: crouch and hold out fruit; each piece has one chance in three of winning it over. A
  tame one never steals. It picks the ripe fruit within 8 blocks of you and tosses it to you. Babies ride on
  their mother's back, and howlers howl at sunrise.
- **Toucans** swallow a fruit whole and drop the seed within 8 blocks, and 30% of the time
  (`toucanSproutChance`) its own tree comes up (the `reikosfarming:sprouts_into` data map: oaks from apples,
  jungle trees from cocoa beans, mulberry bushes, and HarvestCraft's fruit trees).
- **Macaws** are won over with nuts (`reikosfarming:squirrel_food`), one chance in three each. A tame one sits,
  follows or rides on your shoulder, and talks (`macawsTalk`): it calls out thieves
  (`reikosfarming:macaw_alarms`) nearby, rain on the way and night coming on. Each moults a **Macaw Feather** in
  its own colours about once a day (`macawFeatherTime`), sooner after nibbling at clay
  (`reikosfarming:macaw_clay_licks`): two dyes, a plume for a hat, or any other use of a feather.
- **Sloths** hang under leaves and logs (`reikosfarming:sloth_perches`). Once a day one climbs down to leave
  Manure at the foot of its tree (`slothManure`). Moss grows in its coat, two layers at the most
  (`slothMossTime`): brush or shear it for Moss Carpet. Crouch and right-click one with an empty hand to carry
  it on your back; crouch and right-click under a branch, or the ground, to put it down.

### Gorillas, chimpanzees, orangutans and ring-tailed lemurs

A silver back in the bamboo, and somebody sunbathing on the plateau.

- **Where.** **Gorillas** and **orangutans** in the deep jungles (`reikosfarming:spawns_gorillas`,
  `spawns_orangutans`), **chimpanzees** at the edges too (`spawns_chimpanzees`), **ring-tailed lemurs** in the sparse jungle
  and on the high savannas (`spawns_lemurs`). All but orangutans live in troops: they keep together, groom each other, and
  take fright together. A small baby rides on its mother's back. None of them drop anything.
- **Trust.** They aren't pets, but one fed by hand (`reikosfarming:gorilla_food`, `chimpanzee_food`, `orangutan_food`,
  `lemur_food`) has a 34% chance (`apeTrustChance`) of coming to trust people, and its whole troop does with it. Crouch and
  hold food out and they come to you. Trusting ones take a lead, and two of them fed have a baby. A wild troop has babies by
  itself, up to eight animals.
- **Gorillas.** Come within 6 blocks of the silverback, or 7 of a baby, and he roars and beats his chest. Back off, crouch, or
  hold food, and that's that. Otherwise he charges and stops just short; if he has to do it again within a minute he hits you,
  once (`gorillasCharge`). Hurt one of the family and he goes for you. A silverback that trusts you sees off wolves, foxes,
  coyotes, bobcats, raccoons and big cats (`reikosfarming:gorillas_see_off`) within 20 blocks (`silverbackGuardRadius`).
- **Chimpanzees** pant-hoot at sunrise. One with a twig fishes in a Termite Mound within 16 blocks. Give a trusting one a stick
  and it tosses you what it catches, 12 Termites to a stick. It also picks the ticks off farm animals within 12 blocks.
- **Orangutans** sit out the rain under a big leaf. One that trusts you copies you: for every ripe crop you harvest within 14
  blocks of it, it picks another within 7 blocks of yours, replants it and tosses you the harvest (`orangutanCopies`, 1).
- **Lemurs** sunbathe in the early morning, and males have stink fights with their tails. By day crops within 5 blocks of one
  are pollinated (`lemurPollinationRadius`). A trusting troop yaps at anything dangerous, and it glows for 10 seconds.
- **Ape Nests.** Each evening a grown gorilla, chimpanzee or orangutan bends itself a nest of leaves on dirt or logs
  (`reikosfarming:apes_nest_on`, never on a field; `apesBuildNests`). It goes brown and rots away over a few days, and 35% of
  the time (`apeNestSproutChance`) a jungle plant comes up in it (`reikosfarming:ape_nest_sprouts`). Shears take one whole.

### Jaguars, tapirs, giant anteaters, poison dart frogs and termites

What goes on under the trees.

- **Jaguars** (`reikosfarming:spawns_jaguars`; one in ten black) live like the other big cats, and by the same settings: they
  sleep by day, in the shallows if there are any, hunt at night, growl before they come at you (within 6 blocks, 10 of a cub)
  and leave farm animals and anybody's animals alone. They also hunt in the water (`reikosfarming:jaguar_prey`: tapirs,
  capybaras, alligators, turtles and wild fish), and bite twice as hard there.
- **Tapirs** (`reikosfarming:spawns_tapirs`), black and white or brown, are shy, and nap at noon. A frightened one runs for
  water two blocks deep within 14 blocks and hides in it with its nose out. One that eats fruit, off the ground or out of your
  hand (`reikosfarming:tapir_food`), leaves Manure 2400 ticks later (`tapirSeedTime`), and if a tree grows from that fruit
  (the `reikosfarming:sprouts_into` data map), its sapling comes up on the spot.
- **Giant anteaters** (`reikosfarming:spawns_giant_anteaters`) lick Termite Mounds out, clean the pests off crops within 10
  blocks (`anteaterPestRadius`) and eat silverfish and endermites (`reikosfarming:anteaters_eat`). Within 4 blocks one rears
  up and hisses, and if you stay it swipes (`anteatersSwipe`). They eat Termites and Earthworms out of your hand
  (`reikosfarming:anteater_food`).
- Tapirs and anteaters come to trust you the way the savanna's herds do (`safariTrustChance`).
- **Termite Mounds** (see the plains' animals) stand where the jungle opens out as well. Use a stick on one for **Termites**: up
  to three helpings a block, that come back with time (`termiteRegrowChance`); break it, and you get the ones in it along with
  the soil. Make a mound from four clay balls, four dirt and a helping of Termites (`CDC` / `DTD` / `CDC`). Termites are chicken
  food, and roast in a furnace, a smoker or on a campfire.
- **Poison dart frogs** (`reikosfarming:spawns_poison_dart_frogs`): blue, golden, strawberry, green and bumblebee. Touching one
  bare-handed poisons you, for 4 to 12 seconds (`dartFrogsPoison`). Use arrows on one and up to four come back as Arrows of
  Poison, once every 6000 ticks (`dartFrogArrowTime`). They lick pests off crops within 6 blocks (`dartFrogPestRadius`).
- Two frogs fed Termites have a tadpole. It rides on its parent's back to a **Bromeliad** within 14 blocks, and a froglet
  climbs out of the pool there after 6000 ticks (`dartFrogTadpoleTime`). It isn't poisonous until it has eaten Termites or
  bugs. Bromeliads grow wild in the jungles (`reikosfarming:has_bromeliads`), stand on dirt or logs, and make red dye.

### Okapi, bongos and duikers

Three shy animals from the edge of the jungle, and good reasons to make friends with them.

- **Where.** **Okapi** in the jungle and the sparse jungle (`reikosfarming:spawns_okapis`), **bongos** in the sparse and the
  bamboo jungle (`spawns_bongos`), **duikers** in all of it (`spawns_duikers`). They live alone, in pairs or in small families,
  run from people who don't crouch or hold food, and lie down for the night. They come to trust you the way the savanna's herds
  do (`safariTrustChance`), all come to a Salt Lick, and leave nothing behind when they die.
- **Okapi** (`reikosfarming:okapi_food`: leaves and fruit) hear a hunter within 14 blocks (`okapiHearing`), creeping or not, and
  when one runs every other herd within 16 blocks runs too. A calf drops flat instead, and no hunter finds it. They pull leaves
  off trees; the leaves stay, and 35% of the time (`okapiBrowseDropChance`) something the tree drops comes down. Give one that
  trusts you charcoal (`reikosfarming:okapi_charcoal`) and 2400 ticks later (`okapiEarthTime`) it leaves two **Dark Earth**, which
  rubs into farmland like Quality Fertilizer.
- **Bongos** (`reikosfarming:bongo_food`: wheat, carrots, vines, ferns, sugar cane and bamboo) wallow in mud by day. Rub white
  wool or carpet on one that trusts you while it's wet, from rain, water or a bucket of it, and it comes away red, four times a
  day (`bongoDyeUses`).
- **Duikers** (`reikosfarming:duiker_food`: fruit and mushrooms) are blue, striped or red. A frightened one dives into the
  nearest undergrowth within 14 blocks (`reikosfarming:duiker_cover`; `duikersHide`) and lies flat for 10 seconds. Nothing hunts
  it there, unless it's trodden on. They nibble mushrooms (`reikosfarming:duiker_mushrooms`) without harming them, and 35% of the
  time (`duikerMushroomChance`) another comes up in the shade within 4 blocks, up to six of them.

### Aardvarks, pangolins, sugar gliders, bushbabies and fruit bats

The night shift.

- **Where.** **Aardvarks** and **bushbabies** on the savannas (`reikosfarming:spawns_aardvarks`, `spawns_bushbabies`),
  **pangolins** there and in the sparse jungle (`spawns_pangolins`), **sugar gliders** in forests, the sparse jungle and on the
  savanna plateau (`spawns_sugar_gliders`), **fruit bats** in jungles and mangroves (`spawns_fruit_bats`). All of them sleep by
  day, and none of them drop anything.
- **Aardvarks** (`reikosfarming:aardvark_food`: Termites and Aardvark Cucumbers) dig themselves an **Aardvark Burrow** in open
  ground (`reikosfarming:aardvark_diggable`, never by a field; `aardvarksDig`), sleep the day in it, and bolt down the nearest one
  within 24 blocks from anything in `reikosfarming:aardvark_threats`. There's room for three in a burrow, and pangolins move in
  too. Make one from five dirt round an Aardvark Cucumber (`DDD` / `DCD`).
- **Aardvark Cucumbers** grow in small patches on the savannas (`reikosfarming:has_aardvark_cucumbers`). They can't be planted.
  An aardvark that eats one, out of your hand or off a ripe vine within 12 blocks, leaves Manure 2400 ticks later
  (`aardvarkSeedTime`), and a new vine comes up there. A ripe vine gives 2 or 3 and grows more. They count as cucumbers
  (`c:crops/cucumber`), so they pickle.
- **Pangolins** (`reikosfarming:pangolin_food`: Termites and Earthworms) don't run. They roll up into a ball for 5 seconds or
  more: a tenth of any blow gets through, and mobs and big cats give up on them. On a slope the ball rolls off downhill
  (`pangolinsRollDownhill`). At night they lick the pests off crops within 10 blocks (`pangolinPestRadius`), eat silverfish, and
  turn infested stone back into plain stone (`pangolinsCleanStone`). A pup rides on its mother's tail, and is safe inside the
  ball with her.
- **Sugar gliders** are tamed with anything sweet (`reikosfarming:sugar_glider_food`), one time in three. At night they glide
  from tree to tree, up to 14 blocks, and crops within 5 blocks of one that's awake are pollinated
  (`sugarGliderPollinationRadius`). A tame one rides on your shoulder; when you fall it lets go and glides down. At night, on
  your shoulder or awake within 8 blocks of you, it barks at monsters within 12 blocks (`sugarGliderWatchRadius`), and they glow
  for 6 seconds.
- **Bushbabies** are tamed with fruit or gum (`reikosfarming:bushbaby_food`). Every night a tame one goes to an acacia
  (`reikosfarming:gum_trees`) within 12 blocks and leaves you a lump of **Acacia Gum**; a wild one does 25% of the time
  (`bushbabyGumChance`). Gum works for slimeballs in leads, sticky pistons and bale wrap, and with two sugar and a fruit makes six
  **Gumdrops**.
- **Fruit bats** hang in the trees by day, all together. Anybody running underneath sends the lot up. At night up to three turn
  up at a Fruit Table with fruit on it, wherever it isn't snowy (`fruitBatArrivalChance`, each minute), and one takes a fruit out
  of the hand of anybody within 12 blocks who isn't running. For every fruit it drops two seeds within 24 blocks
  (`fruitBatSeedRadius`), and 35% of them (`fruitBatSproutChance`) come up as a sapling of the fruit's own tree (the
  `reikosfarming:sprouts_into` data map). Half the time there's Bat Guano under where it slept (`fruitBatGuanoChance`).

### Weasels, wolverines and red pandas

Small animals with a big opinion of themselves.

- **Weasels** live in fields, woods and snow (`reikosfarming:spawns_weasels`; in snowy biomes they're white
  ermines with a black-tipped tail). Each minute there's an 8% chance (`weaselArrivalChance`) that one moves
  into a pile of Firewood (`reikosfarming:weasel_homes`) within 10 blocks of a food store. No mouse moves in at a
  store within 12 blocks of it (`weaselRadius`), and it hunts mice and rabbits (`reikosfarming:weasel_prey`),
  dancing in front of them till they can only stare.
- A weasel takes an egg a night at the most from a Nesting Box it can get at (`weaselsTakeEggs`). Feed it an egg,
  raw chicken or raw rabbit (`reikosfarming:weasel_food`) and it leaves them be that night; a shut gate keeps it
  out. It goes into a Live Trap for the same food.
- **Wolverines** live in the taiga and the snow (`reikosfarming:spawns_wolverines`), and see off coyotes,
  bobcats, wolves, foxes and even bears (`reikosfarming:wolverine_sees_off`) within 12 blocks. At night one
  takes up to two pieces of meat from Drying and Curing Racks (`reikosfarming:wolverine_raids`,
  `wolverinesRaidMeat`): it eats the first and buries the second, to be dug up again.
- Hand one any meat (`reikosfarming:wolverine_food`) and it stays round that spot for 3 days
  (`wolverineTrustDays`): it leaves the racks alone, sees off predators, and digs up a bone, an antler or a
  truffle now and then (the `gameplay/wolverine_finds` loot table). Bear Spray sends it off; hit it, and it hits
  back.
- **Red pandas** live in bamboo jungles, cherry groves and groves (`reikosfarming:spawns_red_pandas`) and eat
  bamboo leaves. Where one's been at a cane in a grove, a shoot comes up 35% of the time
  (`redPandaShootChance`). Startled, it stands up with its arms in the air; frightened, it's up a tree. Bamboo
  or a bamboo shoot (`reikosfarming:red_panda_food`) wins it over, one chance in three each, to sit, follow and
  breed.

### Squirrels and the Squirrel Feeder

Busy, bushy-tailed tree folk who bury nuts all over, forget most of them, and so plant the woods.

- Squirrels live wild in the woods (`reikosfarming:spawns_squirrels`): grey ones and the bigger, rusty fox
  squirrels in the broadleaf woods, now and then a black one, and small red squirrels with ear tufts in the
  pine and spruce (`reikosfarming:red_squirrel_biomes`). A dog, cat, fox, wolf or ferret
  (`reikosfarming:squirrel_threats`), or a player sprinting or striding up to one without a nut in hand,
  sends it chattering up the nearest trunk. Crouch, or walk up with a nut in hand, and it lets you come close.
- **Acorns** now drop from oak and dark oak leaves (4% of the time). Press one into the top of soil to plant
  an oak sapling; it composts, and it counts as a nut (`c:nuts/acorn`).
- **They bury what they can't eat.** A squirrel picks up the acorns and nuts it finds lying about
  (`reikosfarming:squirrel_food`, which takes in `c:nuts`, so HarvestCraft's nuts too). A hungry one sits up
  and nibbles it; otherwise it carries it off and buries it in the soil within `squirrelCacheRadius` (8)
  blocks. Later, hungry, it digs some of its caches up again. Break the ground where one dug and you may find
  the nut.
- **The forgotten ones come up as trees.** A cache left for `squirrelSproutDays` (2) days comes up as its
  nut's sapling `squirrelSproutChance` (0.35) of the time, otherwise it rots. Which sapling is the data map
  `reikosfarming:sprouts_into`: an acorn an oak, and with HarvestCraft Trees its acorns, almonds, cashews,
  chestnuts, hazelnuts, pecans, pine nuts, pistachios and walnuts their own trees.
- **Squirrel Feeder** (three wooden slabs over planks, a nut and planks, then three planks): right-click it
  with acorns or nuts to fill it (hoppers can too), or crouch with an empty hand to take them back.
  Squirrels take from it and bury the nuts round about, so a feeder stocked with one tree's nuts plants a
  wood of that tree. Right-click it to see how many nuts are left, how many the squirrels have taken and how
  many have come up as saplings. A stocked feeder near a player draws in a wild squirrel now and then by day
  where there are trees about (`squirrelArrivalChance`, 0.15 a minute; not once four are round it).
- They breed on nuts and acorns, and a kit takes after one parent (a grey pair now and then has a black
  kit). A Wicker Carrier carries one home to the feeder. Squirrels drop nothing.

### Beavers, dams and new ponds

The builders of the riverbank: they fell trees, dam the water, and make ponds and wetlands where there
were none.

- Beavers live wild in families along rivers and in swamps (`reikosfarming:spawns_beavers`): mostly
  brown, dark ones more often in the cold, and one in forty pale. They're out from dusk till dawn and sleep the day away inside their lodge,
  out of the world. A wolf, polar bear, dog or alligator (`reikosfarming:beaver_threats`) makes one slap its
  tail on the water and dive.
- **Beaver Lodge** (stick, mud, stick over mud, a log, mud, over log, mud, log): a two-block mound of sticks
  and mud. Set it in still water at the surface. A homeless wild pair builds a lodge of its own in quiet
  water at least 48 blocks from another (`beaverBuildLodges`), and an empty lodge near a player draws in a
  wild pair now and then at night (`beaverArrivalChance`, 0.1 a minute). Right-click it with sticks or logs
  to give the family timber, or with an empty hand to see who's home and how the pond is coming on.
- **The pond.** At night the family raises the water round its lodge by one block, over the low banks within
  `beaverRadius` (10) blocks, up to `beaverPondSize` (48) blocks of new water. First it dams every way the
  raised water would run out, with **Beaver Dams** of sticks and mud built up from the bed; then the pond
  fills a little at a time. The flooded grass turns to mud, and in time reeds (sugar cane) come up along the
  new banks and lily pads on the water. Only soil, sand and grass are flooded
  (`reikosfarming:beaver_floodable`): where the water would reach a crop, a sapling, a fence or the like,
  they dam it off instead. Water that's already deep is left as it is.
- **Timber.** Each dam section takes timber: a stick is one section, a log four. The family gnaws down wild
  trees round the pond for it (`beaverFellTrees`): only real trees, with their own leaves and no more than
  24 logs, never one with leaves a player set. The trunk goes into the dam, now and then a log is left for
  you, and a **Gnawed Stump** stays behind (it gives sticks, or itself with Silk Touch). The leaves fall and
  drop saplings, so the wood grows back.
- Beaver Dams craft too, four from sticks and mud in a checkerboard, for building your own.
- They breed on saplings, willow withies and cuttings, and apples (`reikosfarming:beaver_food`); the kits
  live in the lodge with their family. Beavers drop nothing.

### River otters and the Otter Holt

Sleek, playful fishers of the rivers and lakes.

- Otters live wild along rivers and in swamps (`reikosfarming:spawns_otters`): dark brown with a pale
  throat, some nearly black, and one in forty a pale silvery fawn. They're about by day and curl up on the
  bank at night, by their holt if they have one. A wolf, polar bear, dog or alligator
  (`reikosfarming:otter_threats`) sends them into the water.
- **They fish.** An otter chases down the wild fish swimming near it (`reikosfarming:otter_prey`: cod,
  salmon, tropical fish, carp, trout, catfish and tilapia, never koi) and catches them in its jaws. It leaves
  the fish in a Fish Feeder's pond alone unless `otterRaidFishPonds` is on. With no fish about it dives to
  the bed, and `otterDiveCatchChance` (0.25) of the time comes up with a fish, a crayfish or a mussel (loot
  table `reikosfarming:gameplay/otter_catch`). A hungry otter eats its catch floating on its back or sat on
  the bank.
- **Otter Holt** (cobblestone, dirt, cobblestone over dirt, a raw fish, dirt, over cobblestone, dirt,
  cobblestone): set it in a bank with its mouth to the water. A homeless otter within 24 blocks moves in, up
  to four to a holt, or a wild one comes to an empty holt by the water near a player now and then by day
  (`otterArrivalChance`, 0.15 a minute). A fed otter that lives there brings home `otterShareChance` (0.5) of
  the fish it catches and leaves them in the holt's larder. Right-click it with an empty hand to take the
  fish and see who lives there; hoppers can take them out too.
- **They play.** Fed and free by day, an otter slides down the bank on its belly into the water again and
  again, juggles a pebble in its paws, or romps and tumbles with another otter.
- They breed on raw fish and crayfish (`reikosfarming:otter_food`), and a pup takes after its parents and
  lives in their holt if there's room. Otters drop nothing.

### Porcupines, quills and the Quill Mat

Slow, short-sighted and thoroughly prickly tree climbers.

- Porcupines live wild on their own in the woods, broadleaf and pine (`reikosfarming:spawns_porcupines`):
  dark mostly, one in three brown, one in sixty white. By day one climbs a tree within 10 blocks (three
  blocks of clear trunk at least, eight at most) and dozes, hugging the trunk; at night it comes down.
- **They gnaw bark.** Each night a porcupine gnaws the bark off up to two logs of a wild tree, one with leaves
  of its own: the log is left stripped and a **Tanbark** drops for the tanning vat. Logs a player built with
  are never touched. Off with `porcupineGnawsTrees`, and with the `mobGriefing` game rule.
- **They bristle.** A dog, wolf, fox or polar bear within 5 blocks (`reikosfarming:porcupine_threats`), or a
  player walking up within 2.5 without crouching, makes one stop, put its quills up and turn its back.
  Whatever hits it or blunders into it then is pricked, and an animal that was after it lets it be.
- **Porcupine Quills** are shed about every `porcupineQuillTime` (12000) ticks, twice as often by one that has
  been to a Salt Lick. Crouch up to a calm one with a Grooming Brush for one or two more, once a day. A quill,
  a stick and a feather make four arrows, and a quill does for a feather in a Book and Quill.
- **Quill Mat** (three quills over three wooden slabs make six): lay it round a garden or before a store.
  Raccoons, skunks, opossums, badgers, wild boar, rabbits, foxes, wolves, deer, elk, moose and prairie dogs
  (`reikosfarming:quill_mat_deters`) won't set foot on it. Monsters don't know better: it pricks and slows them, and
  a barefoot player who doesn't crouch. Farm animals step over it unharmed.
- They breed on apples, berries and acorns (`reikosfarming:porcupine_food`). A porcupine drops one to three
  quills.

### Chipmunks and the Chipmunk Burrow

Tiny, striped, and forever carrying off seeds.

- Chipmunks live wild in the woods (`reikosfarming:spawns_chipmunks`): chestnut ones, a smaller greyer kind in
  the pines (`reikosfarming:least_chipmunk_biomes`), and one in fifty blonde.
- **They stuff their cheeks.** By day a chipmunk picks up the seeds and nuts it finds lying about
  (`reikosfarming:chipmunk_food`: anything in `c:seeds`, and what squirrels eat) once they've lain there for five
  seconds, and every `chipmunkForageTime` (600) ticks or so rummages in the long grass and comes up with what
  the grass would drop. Up to eight go in its cheeks, which swell up for all to see. Hand it some and it
  crams those in too.
- **Chipmunk Burrow** (two moss carpets with a seed or nut between, over three dirt): three chipmunks live in
  one. With its cheeks full a chipmunk runs home and empties them into the larder, nine slots of it.
  Seeds dropped within ten blocks of the burrow bring it back from wherever it has wandered off to.
  Right-click the burrow with an empty hand to take the seeds out and see who lives there; hoppers can take
  them too. One with no burrow within 24 blocks digs its own (`chipmunkDigsBurrows`, never by a tilled
  field), and an empty burrow near a player and near trees draws in a wild one by day
  (`chipmunkArrivalChance`, 0.15 a minute).
- They sleep down there at night, and bolt down it when a dog, cat, fox, wolf, ferret or raccoon
  (`reikosfarming:chipmunk_threats`) or a running player comes near. They breed on seeds and nuts, go in a
  Wicker Carrier, and drop only what's in their cheeks.

### Prairie dog towns

Plump little diggers of the open plains, and a farm's best lookouts by day.

- Prairie dogs live wild on the plains and savannas, three to five at a time
  (`reikosfarming:spawns_prairie_dogs`): sandy, one in four grey, one in sixty white.
- **They dig towns.** Four live in a **Prairie Dog Mound**. A homeless one digs its first, and when a town is
  full someone digs another nearby (`prairieDogsDig`), up to `prairieDogTownSize` (6) mounds; never by a
  tilled field. Mounds within 24 blocks of one another join up underground, so one that goes down here may
  come up there. Where two grown ones slept there's sometimes a pup in the morning (`prairieDogPupChance`,
  0.15).
- **One stands sentry**, bolt upright on a mound, and sees danger 14 blocks off: a monster, a dog, wolf, cat,
  fox, ferret, badger or raccoon (`reikosfarming:prairie_dog_threats`), or a player running. It barks,
  everyone within 20 blocks dives down the nearest hole, and a monster it barked at glows for five seconds
  (`prairieDogAlarmGlow`). When it's safe again the first one up flings itself back with a "yip!", and the
  whole town joins in.
- They graze the grass and leave crops be, greet each other with a kiss, and turn bare dirt round their mounds
  (`reikosfarming:prairie_dog_greens_over`) back to grass. Feed one grass, ferns, dandelions, carrots or wheat
  (`reikosfarming:prairie_dog_food`) and the town trusts you for a day.
- Start a town with a mound of your own (grass over dirt between two coarse dirt) set on the plains: a wild pair
  moves in by day now and then (`prairieDogArrivalChance`, 0.1 a minute), or bring some in a Wicker Carrier.
  Right-click a mound to see how many live in it and in the town. Prairie dogs drop nothing.

### Lizards, garden snakes and the Rock Pile

The cold-blooded help: they want the sun first, and then they go to work.

- **Rock Pile** (a stone, smooth stone, cobblestone or fieldstone slab over three cobblestones or field
  stones): set it where the sun gets to it, by the crops or the stores. A wild lizard or garden snake moves in on a fine
  day (`reptileArrivalChance`, 0.15 a minute, near a player; not where it snows). Up to four lizards and two
  snakes live in one. Right-click it to see who does, how many crops they've cleared and mice they've caught.
- They go in at night, in the rain, and when a cat, fox, ferret, badger, hedgehog, raccoon or owl
  (`reikosfarming:reptile_threats`) or a player walking up frightens them; crouch, or hold out something they
  eat, and they stay. Each comes out cold and basks for fifteen seconds on its pile or on any stone in the
  sun (`reikosfarming:reptile_basking_spots`) before it hunts.
- **Lizards** (`reikosfarming:spawns_lizards`): fence lizards and blue-tailed skinks on the plains and in the
  woods, green anoles in jungles and swamps, collared lizards in deserts and badlands. A warm one snaps the
  pests off crops within `lizardRadius` (10) blocks, eight crops a day (`lizardAppetite`), and by day in fine
  weather a pile with lizards living in it eats `lizardPestChance` (0.35) of the pests about to settle round it.
  They run up walls. Hurt, one drops its tail and gets away; the new one takes a day to grow.
- **Garden snakes** (`reikosfarming:spawns_garden_snakes`): garter, green and corn snakes, one in forty pale.
  They're harmless. A warm one hunts the mice at your stores and swallows them whole, with a lump to show for
  it, and one living in a pile keeps mice from moving into the stores within `snakeGuardRadius` (12) blocks.
- **Shed Snakeskin:** a snake sheds its skin about every `snakeShedTime` (18000) ticks, sooner after a mouse.
  Hang it on the side of a block within 5 blocks of a store and mice won't move in there either. It
  composts too.
- Lizards breed on earthworms and spider eyes (`reikosfarming:lizard_food`), snakes on earthworms, eggs and raw
  fish (`reikosfarming:garden_snake_food`). Both go in a Wicker Carrier and drop nothing.

### Herons and the Heron Decoy

- Herons live wild along rivers and in swamps (`reikosfarming:spawns_herons`): great blue herons, grey herons
  and white great egrets, more of those where it's warm.
- **They fish.** A hungry heron wades into water one block deep (or stands on the edge of it), keeps quite
  still, and spears whatever comes within reach of its bill (`reikosfarming:heron_prey`: the wild fish, and mice on
  land), then tips its head back and swallows it. With nothing about for half a minute it makes do with a minnow.
- **Fish ponds.** With `heronRaidFishPonds` on, a heron also takes fish from a Fish Feeder's pond, one a meal
  (every five minutes at most), never leaving fewer than 4 grown fish of a kind, and never fry, koi or a fish with a name.
  Now and then by day one flies in to a well-stocked pond near a player (`heronVisitChance`, 0.05 a minute)
  and goes on its way again later.
- **Heron Decoy** (two planks, two sticks and two feathers): no heron lands or fishes within
  `heronDecoyRadius` (12) blocks of one. It stands on the bank or in the shallows.
- **They're wary.** A heron croaks and flies off, to other water if it can, when a player comes within
  `heronFlushRadius` (8) blocks, unless they're crouching or holding raw fish; and from a wolf, bear, fox, dog or
  alligator (`reikosfarming:shore_animal_threats`). One fed raw fish by hand trusts people from then on.
- At night it roosts on one leg. Herons breed on raw fish (`reikosfarming:shore_animal_food`); the grey chicks can't
  fly. Herons drop nothing but the fish they're carrying.

### Kingfishers and the Kingfisher Perch

- Kingfishers live wild along rivers and in swamps (`reikosfarming:spawns_kingfishers`): belted ones, slate
  blue with a crest (the hen has a rusty band), and common ones, bright blue and orange.
- **Kingfisher Perch** (three sticks, two logs and a moss carpet): set it with at least 6 blocks of open water within
  4 blocks. A homeless kingfisher within 24 blocks moves in, or a wild one flies in by day
  (`kingfisherArrivalChance`, 0.2 a minute), up to two to a perch, one on the post and one on the branch. Right-click it to
  see who lives there.
- **They dive.** By day a kingfisher watches the water from its perch and every half a minute or so dives into it.
  `kingfisherCatchChance` (0.5) of the time it comes up with a minnow, beats it on the perch and swallows it. It never
  takes a real fish. At night it sleeps on the perch.
- **They show you the fish.** Within 8 blocks of a perch with a kingfisher, the wait for a fish to come to a bobber runs
  `kingfisherFishingBonus` (0.25) faster, as much as rain speeds it.

### Seals and the Seal Raft

- Seals live wild on beaches, stony shores and the frozen ocean (`reikosfarming:spawns_seals`): harbor seals, grey seals, and
  in the cold harp seals, with their white pups.
- **At sea** a seal swims in three dimensions, comes up for air, and when it's hungry chases down wild fish
  (`reikosfarming:shore_animal_prey`; never in a Fish Feeder's pond, and never one with a name). Under the ice and short of
  breath, it scrapes a breathing hole up through it (`sealBreathingHoles`, and the `mobGriefing` game rule).
- **Ashore** it humps along slowly and basks for a minute or three, on a raft or on sand, gravel, stone, snow or ice
  by the water (`reikosfarming:shore_ground`). Wolves, bears, foxes, dogs and alligators send it into the water.
- **Gifts.** Feed one a raw fish and it claps, and `sealGiftChance` (0.6) of the time dives and brings you something off
  the bottom (loot table `reikosfarming:gameplay/seal_gift`: kelp, shellfish, shells, prismarine, now and then a pearl or a
  nautilus shell), once every five minutes at most. They breed on raw fish.
- **Seal Raft** (three wooden slabs, two strings and two logs): it floats on still water like a Basking Log. On open water
  in an ocean, beach, river or shore biome (`reikosfarming:shore_animal_coasts`) near a player, a wild seal comes to live on it
  (`sealArrivalChance`, 0.1 a minute).

### Penguins and the Penguin Nest Box

- Penguins live wild in colonies: emperors and gentoos on snowy beaches, ice spikes and the frozen ocean
  (`reikosfarming:spawns_penguins`), African penguins on warm beaches (`reikosfarming:spawns_african_penguins`).
- They march in single file behind whoever's going somewhere, toboggan on their bellies over snow and ice
  (`reikosfarming:penguin_slides`), go to sea by day to fish, and come ashore at night, or in a snowstorm, to huddle.
- **Eggs.** A pair bred on raw fish doesn't have a chick at once: one of them minds an egg for `penguinBroodTime`
  (6000 ticks), an emperor on its feet, the others sat on a pebble nest. It goes twice as fast in a huddle of three or more, or
  at a nest box.
- **Penguin Nest Box** (three wooden slabs over four planks and gravel): on the coast with water within 12 blocks. Homeless
  penguins within 16 blocks move in, or a wild pair comes (`penguinArrivalChance`, 0.1 a minute). Each morning each of them
  leaves a Penguin Guano in it with `penguinGuanoChance` (0.75), up to 4: take it with an empty hand, or with a hopper.
- **Penguin Guano** works like Quality Fertilizer on a 3×3 of farmland (dispensers and the Rotary Tiller spread it too), and
  composts.

### Bighorn sheep, mountain goats and the Shepherd's Horn

Up where the grass gives out, and no ledge is too high.

- **Bighorn sheep** live on the windswept hills, stony peaks and in the badlands
  (`reikosfarming:spawns_bighorn_sheep`), three to five together, brown, tan or dark; rams have great curled
  horns, ewes short spikes. **Mountain goats** live on the snowy slopes and the peaks
  (`reikosfarming:spawns_mountain_goats`), white and shaggy, and powder snow doesn't freeze them.
- **They're wary, and they leap.** A wild one keeps 9 blocks from you (half that if you crouch), and a wolf,
  coyote, bobcat, bear or snow leopard (`reikosfarming:mountain_animal_threats`) sends the whole herd bolting
  for the highest ground about. They spring up ledges two and three blocks high and up to four off
  (`mountainAnimalsLeap`), and step down eight; but never over a fence, a wall or a gate.
- **Winning one over.** Hold out food (`reikosfarming:bighorn_sheep_food`: wheat, grass, ferns;
  `reikosfarming:mountain_goat_food`: wheat, ferns, moss, leaves) and it lets you come near. Each mouthful wins
  it over `mountainTameChance` (0.33) of the time. From then on it's farm stock like a deer: fed at troughs,
  herded by the Farm Dog, cared for, grazing paddocks, leaving Manure, and it breeds.
- **Rams clash.** Two grown rams near one another settle it once a day at most (`bighornRamsClash`): they draw
  apart, glare, rear up and charge, two to four times. It does them no harm, but `bighornHornChance` (0.35) of
  the time a clash knocks the tip off a horn, a **Bighorn Horn**. It grows back in three days.
- **Shepherd's Horn** (a copper ingot beside a Bighorn Horn, leather under it): blow it and the grazing stock within
  `shepherdsHornRadius` (32) blocks (`reikosfarming:answers_shepherds_horn`: sheep, cattle, yaks, bison,
  buffalo, oxen, musk oxen, reindeer, alpacas, mini cows and goats, and any bighorn or mountain goat that trusts you)
  comes to you and keeps with you for half a minute. (Vanilla goats think for themselves, and won't.)
- **Mountain Goat Wool.** When its winter coat is ready to come away (`mountainGoatWoolTime`, 18000 ticks;
  twice as fast on a day it has been to a Salt Lick) a mountain goat rubs against a tree, bush or fence
  (`reikosfarming:mountain_goats_rub_on`) and leaves a tuft or two there. One that trusts you can be brushed with a
  Grooming Brush instead. A tuft spins into two **Mountain Goat Yarn** (very warm, and knits last three times
  as long); two weave into Woolen Cloth, four make white wool.
- They drop leather (a Raw Hide with the Tanning Rack's rules) and one or two mutton.

### Marmots and snow leopards

The mountain's watchman, and what it watches for.

- **Marmots** live in meadows, cherry groves, windswept hills and stony peaks (`reikosfarming:spawns_marmots`):
  yellow-bellied, hoary or chocolate brown. A family of up to five lives in a **Marmot Burrow** (a flower
  between two cobblestones over three dirt), which one with no home within 24 blocks digs for itself
  (`marmotsDig`). By day they graze, sunbathe and box, and one stands sentry on the burrow.
- **The whistle.** The sentry sees danger 15 blocks off (`reikosfarming:marmot_threats`: eagles, hawks, wolves,
  foxes, cats, dogs, bears and the rest, and monsters) and whistles: the marmots dive down their holes, bighorn sheep
  and mountain goats in earshot bolt, and a snow leopard that's been given away gives up for the night.
- **The forecast.** Marmots go in half a minute before it rains. Right-click a burrow they live in and they
  tell you: rain any minute, rain before nightfall, rain tonight, or fair till tomorrow.
- **Snow leopards** live alone in the groves, snowy slopes and frozen and jagged peaks
  (`reikosfarming:spawns_snow_leopards`), and are rare. They hunt at night like a bobcat, and leap a fence
  one block high as easily; but it's bighorns, mountain goats, marmots, deer, sheep and goats they're after
  (`reikosfarming:snow_leopard_prey`), and once they've crept near enough they spring up to 7 blocks. One kill
  lasts `snowLeopardHuntDays` (3) days. Guard llamas and donkeys, the Farm Dog, geese, guinea fowl, Bear Spray and a
  Snake Rattle all see one off; `predatorsHunt` and `predatorsSpareNamed` go for them too. They never harm people, can't be
  tamed, and drop nothing.
- Marmots breed on flowers and carrots (`reikosfarming:marmot_food`), which also win the family's trust for a day,
  and go in a Wicker Carrier. An empty burrow near you, where they'd live wild, draws a pair in by day
  (`burrowArrivalChance`, 0.1 a minute), and a pair that slept in one may have young in the morning
  (`marmotPupChance`, 0.15).

### Meerkats, roadrunners and tortoises

Good company in a dry place.

- **Meerkats** live in the desert and on the savanna (`reikosfarming:spawns_meerkats`), tan, grey or red, up to six
  in a **Meerkat Burrow** (a worm, spider eye, egg or melon slice between two sand over three sandstone). It works as a
  Marmot Burrow does (`meerkatsDig`, `meerkatPupChance`, `burrowArrivalChance`). Of a morning they stand in a
  row and sun themselves; one always keeps watch, and barks (`reikosfarming:meerkat_threats`).
- They dig for grubs in sand, dirt and gravel (`reikosfarming:meerkat_diggable`; the ground isn't harmed), and
  `meerkatFindChance` (0.3) of the time something else turns up: flint, bones, clay, seeds, gold nuggets, now and then
  a pottery sherd or an emerald (loot table `reikosfarming:gameplay/meerkat_digging`).
- One by itself hides from a rattlesnake. Two or more grown ones gang up on it, or on a silverfish, endermite or cave spider
  (`reikosfarming:meerkats_mob`) and nip it till it's gone. Venom does nothing to them.
- **Roadrunners** live in the desert and the badlands (`reikosfarming:spawns_roadrunners`). One races anybody who
  sprints, rides or drives by. It hunts rattlesnakes, mice, silverfish and endermites
  (`reikosfarming:roadrunner_prey`), and runs from coyotes and other hunters. Feed one raw chicken, rabbit or beef, a worm
  or a spider eye and for a day it brings you presents (`roadrunnerGiftChance`, 0.5 every two minutes it's
  near you; loot table `reikosfarming:gameplay/roadrunner_gift`).
- **Tortoises** live in the desert and on the savanna (`reikosfarming:spawns_tortoises`): desert tortoises, big sandy
  sulcatas and a few star tortoises. Frightened or hit, one shuts itself in its shell for six seconds, where only a fifth
  of a blow gets through and nothing pushes it about. It crops grass, ferns, dandelions and dead bushes
  (`reikosfarming:tortoise_grazes`, mobGriefing) and never a crop, and leaves a Manure every `tortoiseDroppingMeals`
  (3) meals. A young one sheds a Turtle Scute when it's grown.
- All three breed on what they eat, go in a Wicker Carrier, and drop nothing.

### Rattlesnakes, the Snake Rattle and Antivenom

It would much rather be left alone, and it says so.

- Rattlesnakes live in the desert and the badlands (`reikosfarming:spawns_rattlesnakes`): diamondbacks and
  red ones. Within 4.5 blocks of you one coils up and rattles. Back off or crouch and that's all. Stay
  within 2.5 blocks for `rattlesnakeWarningTime` (50 ticks), or hit it, and it strikes: one heart, and six seconds of
  poison. `rattlesnakesStrike` off and it only rattles.
- It swallows mice, one every quarter of a day. Roadrunners hunt it, and meerkats drive it off.
- **Snake Venom:** crouch and use a glass bottle on a calm one. It has more in a quarter of a day, and till then
  its bite has no poison in it.
- **Antivenom** (Snake Venom and a honey bottle; the honey's bottle comes back): ends poison at once and lets
  none take hold for five minutes, whoever's it is. Use it on an animal to dose that instead.
- **Snake Rattle:** half the snakes that die leave one, and roadrunners bring them. Shake it (64 times) and the wild
  raiders within 10 blocks (`reikosfarming:snake_rattle_scares`: whatever Bear Spray repels, and rabbits) leave
  what they're at and run.

### Fennec foxes, jerboas, oryx and sidewinders

The animals of the dunes (`reikosfarming:spawns_fennec_foxes`, `spawns_jerboas`, `spawns_oryx`, `spawns_sidewinders`).

- **Fennec foxes** come out at night. Food out of your hand (`reikosfarming:fennec_food`: raw chicken and rabbit, eggs, berries,
  Earthworms, Tsamma Melons) wins one over `fennecTrustChance` (0.34) of the time. Then an empty hand has it come along with you, or
  stay where it is and live there.
  - One that trusts you hears suspicious sand and gravel (`reikosfarming:fennec_hears`) within `fennecHearing` (16) blocks and up to
    six up or down. It runs over, digs at it, and sits by it for ten seconds. It shows you each one once.
  - Every `fennecDigTime` (12000 ticks) it digs something up out of plain sand (loot table `reikosfarming:gameplay/fennec_digging`).
  - It eats mice, silverfish, endermites and scorpions (`reikosfarming:fennec_prey`), and at night the pests off crops within
    `fennecPestRadius` (10) blocks.
- **Jerboas** come out at night too, and flee in zigzags. Seeds out of your hand go into one's cheeks, up to 16 of one kind, and win
  it over `jerboaTrustChance` (0.34) of the time. It picks up seeds lying within 8 blocks as well, and sows them one by one on empty
  farmland within `jerboaSowRadius` (8) blocks (mobGriefing). An empty hand gets back what's left from one that trusts you.
- **Oryx** come in three kinds: Arabian ones in the desert, gemsbok on the savanna (`reikosfarming:has_gemsbok`) and scimitar oryx in
  the badlands (`has_scimitar_oryx`). They lie down round noon, and drop Venison and hides.
  - An oryx lowers its horns at any hunter (`reikosfarming:oryx_sees_off`) within nine blocks for two seconds, and then runs it
    through for 3.5 hearts and sends it off for the night. One that trusts you does it as far off as a guard llama would
    (`livestockGuardRadius`).
  - Led on a lead, one that trusts you smells the water table when it's at most `oryxWaterDepth` (48) blocks down, paws the ground, and
    a message says how deep it is.
- **Tsamma Melons** grow wild in the desert and the badlands (`reikosfarming:has_tsamma_melons`), on sand, terracotta, dirt or
  farmland, and never need water. Pick a ripe vine by hand for one or two; it goes on growing. They settle Weakness, Mining Fatigue
  and Hunger, make two seeds each, and the seeds can be roasted. An oryx eats ripe ones within ten blocks (mobGriefing), and
  `oryxSowChance` (0.5) of the time a new vine comes up nearby.
- **Sidewinders** are rattlesnakes in all else: the same warning, bite, Snake Venom and Snake Rattle. They leave a trail of marks on
  sand that lasts half a minute, and by day they dig themselves in (`sidewindersBury`).

### Servals, caracals, lynx, Pallas's cats and sand cats

The small wild cats (`reikosfarming:spawns_servals`, `spawns_caracals`, `spawns_lynx`, `spawns_pallas_cats`, `spawns_sand_cats`). They
sleep by day and hunt by night, and none of them drops anything.

- **Winning one over:** raw meat or fish (`reikosfarming:wild_cat_food`) out of your hand works `wildCatTrustChance` (0.25) of the time.
  Each game with a Feather Lure adds 0.15, up to four of them. From then on it lives within 16 blocks of where it is. An empty hand
  has it sit, and that's its home from now on, or get up again. It leaves livestock and pets alone, guard llamas
  leave it alone too, and two that are fed have kittens.
- **Feather Lure** (a stick, a string and a feather): twitch it, and every cat within 12 blocks comes to play. House cats, barn cats and
  ocelots (`reikosfarming:plays_with_lure`) come too. Kittens that play grow up sooner.
- No new mice move into a store within `wildCatRadius` (16) blocks of a small wild cat at night, wild or not.
- **Servals** hunt mice, moles and rabbits (`reikosfarming:serval_prey`) with a high pounce. One in twelve is black.
- **Caracals** leap up to `caracalLeapHeight` (8) blocks and swat phantoms and vexes (`reikosfarming:caracal_swats`) out of the air for
  five hearts.
- **Lynx** walk on powder snow, are a quarter faster on snow, and keep foxes, coyotes, bobcats, raccoons, weasels and other wild
  servals and caracals (`reikosfarming:lynx_rivals`) `lynxGuardRadius` (24) blocks off while they're awake.
- **Pallas's cats** can't be won over. While you look at one from within 12 blocks it lies flat and won't move; within three it runs,
  unless you crouch. Raw meat or fish on the ground brings one out at night: it eats a piece, settles there, and every
  `pallasFluffTime` (12000 ticks) leaves one or two **Pallas's Cat Fluff** for it, which fill pillows and quilts as Down does.
- **Sand cats** hunt rattlesnakes, sidewinders, scorpions and mice (`reikosfarming:sand_cat_prey`), and can't be poisoned.
- Wild servals, caracals and lynx take poultry and other small livestock as bobcats do (`wildCatsTakePoultry`).

### Whales, sharks, manta rays and seahorses

- They live wild in the sea, each in its own (`reikosfarming:spawns_humpback_whales`, `spawns_sperm_whales`, `spawns_orcas`,
  `spawns_great_white_sharks`, `spawns_hammerhead_sharks`, `spawns_reef_sharks`, `spawns_manta_rays`, `spawns_seahorses`): the
  big ones where it's deep, reef sharks, manta rays and most seahorses where it's warm. They need water all round them to
  turn up, and the big ones are rarer than squid and dolphins. One that's been fed by hand or named stays; the rest come and go.
- **Krill and chum.** Krill comes out of Fish Traps in the sea; any raw fish and bone meal make two chum. Use either on
  water to scatter a cloud of it, thicker with each handful. Everything within 40 blocks that likes it comes to feed, and every 5
  seconds there's a chance (`seaBaitLureChance`, 0.25) that one comes in from further off, of a kind that lives in that sea and
  has the depth it needs (humpbacks 9 blocks, sperm whales 14, orcas 7, great whites 6, hammerheads and manta rays 5, reef
  sharks 4). Krill is for humpbacks, manta rays and seahorses; chum for sharks, orcas and sperm whales.
- **Whales** come up to blow three times, then lift their tails and go down again. With a player to see it, one leaps
  out of the water now and then (`whaleBreachChance`, 0.3 a minute).
  - A **humpback** sings, and lunges up through krill with its mouth wide open. What's left feeds the sea: within
    `whaleFeedsSeaRadius` (8) blocks, kelp and seagrass (`reikosfarming:fed_by_whales`) grow, and the shellfish on
    Shellfish Rafts come on a stage.
  - A **sperm whale** hunts squid (never one with a name) and comes to chum. After a meal it leaves a lump of **Ambergris**
    `ambergrisChance` (0.2) of the time, which floats up. It sells for a fortune, or makes **Perfume** with a glass bottle and
    three cut flowers: six puffs, each worth five minutes of better prices from villagers.
  - **Orcas** hunt wild fish in packs. One fed raw fish by hand swims along with you, and you swim faster within 12 blocks of it.
- **Sharks** circle a swimmer or a boat for a while, fin out of the water, then lose interest. They bite back when they're hit;
  otherwise only a great white bites, and only a swimmer below half their health (`sharksBite`). None of them bites somebody
  carrying a **Shark Tooth Necklace** (three Shark Teeth and three string), nor whoever has fed it raw fish or chum by hand. A
  shark fed by hand sheds a **Shark Tooth** `sharkToothChance` (0.5) of the time, once every five minutes at most. Sharks flee
  orcas.
- **Manta rays** somersault through krill and leap now and then. Feed one krill by hand, then use an empty hand on it to
  ride: it swims where you look, and you can breathe under water while you're on it.
- **Seahorses** come in five colours and hold on to weed (`reikosfarming:seahorse_holds`) with their tails. A water bucket picks
  one up. Pairs dance at dawn. Bred on krill, or `seahorseBroodChance` (0.25) of the time after a dance by their hotel, the
  father carries the eggs for `seahorseBroodTime` (2400 ticks) and lets out two to four young.
- **Seahorse Hotel** (four sticks, four string and seagrass): room for six seahorses. Under water in the sea near a player, a
  wild pair moves into an empty one (`seahorseArrivalChance`, 0.15 a minute). While anyone lives there, Fish Traps within 8 blocks
  make their catches `seahorseTrapBonus` (0.25) sooner.

### Seagulls, pelicans, puffins and flamingos

- They live wild on the coast and beyond (`reikosfarming:spawns_seagulls`, `spawns_pelicans`, `spawns_puffins`,
  `spawns_flamingos`). They fly off when a player walks up, unless they're crouching or holding something the bird likes, and
  from anything in `reikosfarming:shore_animal_threats`. One fed by hand trusts people from then on.
- **Seagulls** (herring, laughing and great black-backed) want what you eat. With `gullsStealFood` on, a hungry one swoops
  on food in a player's hand under the open sky, or on food lying on the ground, takes one piece and flies off with it. Walk up
  to it or hit it, and it lets go. It leaves you be while you crouch, are indoors, or are near a Hawk Kite. It never takes what's in
  `reikosfarming:seagulls_leave` (golden apples, for one).
  - Give a gull a live oyster or mussel and it flies up and drops it to crack it: an oyster leaves its shell, with a pearl
    `gullPearlChance` (0.2) of the time, and a mussel bone meal.
  - **Hawk Kite** (two paper, a feather, string and a stick): it flies over its stake, and no gull comes within
    `hawkKiteRadius` (16) blocks.
- **Pelicans.** A brown one dives for wild fish from the air, a white one scoops them up as it swims; neither ever takes one from
  a Fish Feeder's pond. A pelican that's had enough keeps up to three fish in its pouch. Feed it a raw fish by hand, and from then
  on an empty hand gets you what's in there.
  - **Dock Piling** (two logs and string make four): stack them up out of open water, and a wild pelican comes to live on the
    top one (`pelicanArrivalChance`, 0.1 a minute by day).
- **Puffins** (Atlantic and tufted) fly down under the water after sand eels and bring home a billful, which makes a puffling by
  the burrow grow faster. They never take real fish. Pairs rattle their bills together.
  - **Puffin Burrow** (three short grass, five dirt and wheat): on the coast, with water within 12 blocks, a wild pair moves in
    (`puffinArrivalChance`, 0.1 a minute by day). Each morning up to three patches of grass or crops within 4 blocks of a
    lived-in one may grow (`puffinGreenChance`, 0.6 each), and there may be an egg (`puffinEggChance`, 0.3), which hatches the
    next morning.
- **Flamingos** sift the shallows with their heads upside down, rest on one leg, and three or more of them dance together. Each
  krill from the hand makes one a shade pinker, up to scarlet; without, it fades a shade every three days, back to pink. In the
  morning one sheds a **Flamingo Feather** `flamingoFeatherChance` (0.2) of the time, the two brightest shades twice as often: it's
  a feather in any recipe, or makes pink dye.
  - **Lawn Flamingo** (pink dye, two planks and two iron nuggets): somewhere warm, by water one block deep, a flock of three
    flies in to keep it company (`flamingoArrivalChance`, 0.1 a minute by day).

### Cranes, storks, shoebills, cormorants and loons

- They live wild in the wetlands and beyond (`reikosfarming:spawns_cranes`, `spawns_storks`, `spawns_shoebills`,
  `spawns_cormorants`, `spawns_loons`), and are as wary as the birds of the shore. One fed by hand trusts people from then on.
- **Cranes** (sandhill, whooping, red-crowned and grey crowned; fed on `reikosfarming:crane_food`: grain, rice, corn) dance in
  pairs, now and then by day, and once a day when one of a pair is fed: a bow, a leap with their wings out, a stick tossed in the
  air. Whoever is within 16 blocks and sees a dance to its end gets two extra hearts for `craneBlessingTime` (6000 ticks). Rice in a
  Paddy Field with a crane within 10 blocks grows `craneRiceBonus` (0.35) of the times it might not have.
  - **Paper Cranes** (three bamboo, string, two paper and red dye): by shallow water under the open sky, a wild pair comes to live
    there (`craneArrivalChance`, 0.1 a minute by day).
- **Storks** (white, or one pair in four black; fed on `reikosfarming:stork_food`: Earthworms and raw fish) clatter their bills
  with their heads thrown right back, and hunt what's in `reikosfarming:stork_prey` (mice, silverfish, endermites).
  - **Stork Nest** (eight sticks and wheat): at least 4 blocks over the ground round it, a pair moves in (`storkArrivalChance`,
    0.1 a minute by day). Within `storkRadius` (32) blocks of a lived-in one, animals in `reikosfarming:stork_brings_twins_to` have
    twins `storkTwinChance` (0.25) of the time.
- **Shoebills** stand still in the shallows and fall on passing fish. Crouch within 7 blocks of one and it bows, and trusts you.
  With `shoebillStares` on, monsters it sees within 10 blocks are slowed and weakened.
- **Cormorants** (great, double-crested and pied) dive for wild fish, never in a Fish Feeder's pond, and stand with their wings held
  open to dry. Feed one a raw fish and it's yours: every `cormorantCatchTime` (2400 ticks) or so, with you within 32 blocks, it brings
  you a fish. After seven it wants one itself before it goes on. It fishes from a boat it's riding in, too.
  - **Cormorant Perch** (five logs and two string make two): by open water, a wild one comes to live on it
    (`cormorantArrivalChance`, 0.1 a minute by day).
- **Loons** (common, red-throated and Pacific) can hardly walk and only take off from water; their chicks ride on their backs. At
  night they wail, and with `loonsCalmPhantoms` on, every player within 48 blocks who hears it counts as rested for phantoms.
  - **Loon Raft** (three of seagrass, kelp, grass or vines, two string and four logs): it's put on water, like a lily pad. With
    plenty of open water round it a pair comes to live there (`loonArrivalChance`, 0.1 a minute by day).

### Salamanders, olms, blind cave fish and glowworms

- **Salamanders** live in the dark near water, all over the overworld (`reikosfarming:spawns_salamanders`): cave salamanders under
  the ground, fire salamanders in forests, tiger salamanders elsewhere. Wild ones come and go like bats; one that's been fed, scooped
  up in a water bucket or has a home stays. They eat `reikosfarming:salamander_food` (Earthworms, spider eyes). Mushroom crops within
  8 blocks of one grow `salamanderMushroomBonus` (0.35) of the times they might not have.
  - A fire salamander is fireproof and lies on lit campfires. Feeding one gives Fire Resistance for `salamanderFireTime` (1200 ticks).
  - A cave salamander climbs walls.
  - **Salamander Log** (four logs, three moss blocks, moss carpets or vines, and rotten flesh): somewhere damp (water within 6 blocks,
    rain, or `reikosfarming:salamander_damp_ground` beside it) up to three move in, day or night (`salamanderArrivalChance`, 0.1 a
    minute).
- **Olms** live in dark water deep down (`reikosfarming:spawns_olms`), one in twelve of them black. Their gills flare and glow when a
  monster is within `olmSenseRadius` (16) blocks, whatever's between them, and an empty hand asks one what it feels. A water bucket
  scoops one up. They eat `reikosfarming:olm_food` (Earthworms, Bat Guano).
- **Blind cave fish** (`reikosfarming:spawns_blind_cave_fish`) are farmed like carp and trout, but only grow and breed where neither
  sky nor lamps make it brighter than `caveFishMaxLight` (7). Fry eat Bat Guano as well as Fish Food; wandering traders sell them.
  Eating a Cooked Cave Fish makes everything alive within 24 blocks glow for `caveFishSenseTime` (200 ticks).
- **Glowworms** cover patches of cave ceiling over water below y 52 (`reikosfarming:has_glowworms`). They hang from any solid ceiling
  where the light is 7 or less, and give off light 3 to 5. Over water they grow longer threads and spread (`glowwormSpreadChance`,
  0.1). A block broken or placed, an explosion, a note block, an instrument or an arrow landing within `glowwormHearing` (8) blocks
  puts them out for 8 to 16 seconds.
  - Shears on them give one to three **Glow Silk**: string in any recipe, or a glow ink sac with an ink sac. A Bug Net, shears that
    break them, or Silk Touch takes them whole.
  - A lit patch over a pen catches the flies off farm animals up to 6 blocks under it.

### Hornbills, cockatoos, kookaburras, lyrebirds and birds of paradise

- They live wild in the woods, savannas and jungles (`reikosfarming:spawns_hornbills`, `spawns_cockatoos`, `spawns_kookaburras`,
  `spawns_lyrebirds`, `spawns_paradise_birds`), fly from perch to perch (`reikosfarming:bird_perches`: leaves, fences, walls, logs)
  and are as wary as the birds of the shore. One fed by hand trusts people from then on.
- **Hornbills** (great and rhinoceros in the jungle, yellow-billed on the savanna; fed on `reikosfarming:hornbill_food`: fruit,
  berries, melon) help themselves to a Fruit Table as well. Once a pair with a Nest Hollow has been fed, the hen walls herself up in
  it with her egg. Every `hornbillForageTime` (1200 ticks) or so her mate brings her a piece of fruit, off a Fruit Table within 24
  blocks or out of the woods (loot table `gameplay/hornbill_foraging`), and you can hand her some through the slit. After
  `hornbillBroodMeals` (6) and `hornbillBroodTime` (6000 ticks) she comes out with a chick, and `gameplay/hornbill_midden` falls out:
  seeds, berries, cocoa beans and saplings.
- **Cockatoos** (sulphur-crested and red-tailed black in the woods, galahs and Major Mitchell's where it's dry; fed on
  `reikosfarming:cockatoo_food`: seeds and nuts) dance to a jukebox, note block, goat horn or Lyre within 12 blocks. With
  `cockatoosCheerAnimals` on, that lifts the mood of farm animals within 10. In a tree they snip off a stick, sapling or apple every
  `cockatooTwigTime` (4800 ticks) or so (`gameplay/cockatoo_twigs`); the leaves stay.
- **Kookaburras** (laughing in the woods, blue-winged where it's hot; fed on `reikosfarming:kookaburra_food`: raw meat and
  Earthworms) laugh at dawn and dusk. If one laughs at any other time, rain comes within `kookaburraRainWarning` (2400 ticks). They
  hunt what's in `reikosfarming:kookaburra_prey` (mice, silverfish, endermites), and one within 10 blocks of a crop eats a pest
  `kookaburraPestChance` (0.35) of the time before it settles. With `kookaburrasStealMeat` on, one that nobody has fed takes meat off
  a campfire now and then.
  - **Nest Hollow** (seven logs and a feather): at least 2 blocks over the ground, a pair of one of the three moves in, whichever
    live in that biome (`nestHollowArrivalChance`, 0.1 a minute by day).
- **Lyrebirds** (superb in the woods, Albert's in the jungle; fed on `reikosfarming:lyrebird_food`: Earthworms, spider eyes)
  remember the last six voices they've heard within 12 blocks, animals, bells and anvils, and sing them back; foxes and the like within
  14 blocks run from the voice of something fierce. `lyrebirdsMimic` turns that off. Raking over the ground they turn up
  `gameplay/lyrebird_raking` every `lyrebirdRakeTime` (3600 ticks) or so. A cock drops a Lyre Plume after `lyrePlumeChance` (0.15) of
  his displays.
  - **Lyre** (two Lyre Plumes, two string and three planks): play it and every angry animal within `lyreCalmRadius` (12) blocks calms
    down, bees and bulls and wolves. Monsters have no ear for music.
- **Birds of paradise** (greater, superb and Wilson's; fed on `reikosfarming:paradise_bird_food`: fruit) display for their hens by day.
  Whoever watches one to the end from within 10 blocks gets Luck for `paradiseLuckTime` (3600 ticks), and a villager who does restocks,
  once a day. A cock drops a Paradise Plume after `paradisePlumeChance` (0.15) of his displays.
  - **Bird Stage** (a stick, three leaves and three dirt): with trees within reach, a cock and two hens come to dance on it
    (`birdStageArrivalChance`, 0.1 a minute by day), in the jungle mostly birds of paradise, elsewhere lyrebirds.
- Both plumes go on hats, like a peacock's (`reikosfarming:hat_plumes`).

### Vultures, secretary birds and dung beetles

- **Vultures** (turkey vultures nearly everywhere, griffons in the mountains, lappet-faced where it's dry, king vultures in the jungle;
  `reikosfarming:spawns_vultures`) circle over the place where a player died till their things are picked up, and over farm animals that
  are sick or wounded, within `vultureWatchRadius` (48) blocks. They eat rotten flesh that has lain about for 5 seconds and raw meat that
  has lain for a minute (`reikosfarming:carrion`), and leave Bone Meal `vultureBoneChance` (0.6) of the time. With one within 24
  blocks, farm animals have only `vultureSicknessFactor` (0.5) of their chance to fall sick. Hit one and it throws up on you.
  - **Carrion Slab** (three stone, two bones and rotten flesh): holds up to four pieces of carrion. Under the open sky, somewhere that
    isn't cold, vultures come to live by it while there's meat on it (`vultureArrivalChance`, 0.15 a minute by day).
- **Secretary birds** (`reikosfarming:spawns_secretary_birds`, savannas and sunflower plains) walk about by day and kick what's in
  `reikosfarming:secretary_bird_prey` to death: rattlesnakes, spiders, mice, silverfish, endermites. Garden snakes are let be. Venom
  does nothing to them, and a snake from `reikosfarming:snakes` they've killed always leaves its skin. A morning in seven or so
  (`secretaryQuillChance`, 0.15) a grown one drops a **Secretary Quill**: a feather for a Book and Quill, or for twelve arrows. Fed on
  `reikosfarming:secretary_bird_food` (raw chicken and rabbit, Earthworms).
  - **Thorn Nest** (six sticks, two dead bushes, cacti or sweet berries, and grass or wheat): at least 4 blocks over the ground, under
    the open sky, in `reikosfarming:secretary_birds_nest_in`, a pair moves in (`secretaryBirdArrivalChance`, 0.1 a minute by day) and
    keeps `secretaryBirdRadius` (24) blocks round it clear.
- **Dung beetles** (sacred scarabs where it's hot, rainbow scarabs elsewhere, gazelle beetles everywhere) turn up near grazing livestock
  (`dungBeetleChance`, 0.15 a minute, up to `dungBeetleLimit`, 4). One rolls dung, or a Manure that's lying about, into a ball and
  pushes it backwards to poor farmland within 12 blocks, which stays rich for `dungBeetleHarvests` (2) harvests. In the rain it can't
  steer. A Bug Net catches one. `dungBeetles` turns them off.

### Condors, vicuñas, chinchillas and spectacled bears

The animals of the high mountains, each in its own biomes (`reikosfarming:spawns_condors`, `spawns_vicunas`, `spawns_chinchillas`,
`spawns_spectacled_bears`).

- **Andean condors** go round and round high up and hardly beat their wings. One sees a farm animal that's sick or badly hurt from
  `condorWatchRadius` (48) blocks off and circles over it, without ever touching it; one that you've fed makes it glow, too.
  - Hungry, it comes down to meat left on the ground (`reikosfarming:condor_food`, rotten or not), and `condorPlumeChance` (0.35) of
    the time leaves a **Condor Plume**. He has a comb, and a young one is brown for its first days grown up.
  - **Condor Glider** (four plumes, two bamboo and a rope): held in either hand, it carries you down slowly and along the way you're
    looking, without fall damage. A fire, a lit campfire or lava up to 20 blocks straight below lifts you up again. Crouch to drop.
    It wears by one a second in the air, and Condor Plumes mend it.
- **Vicuñas** live in herds, and one whistle sets them all running. No wild one lets you near its fleece, so it takes a chaccu:
  - **Chaccu Rope** (two ropes, a dye and two sticks make six): it joins up like a fence, and only vicuñas mind it. With it on all
    sides within 10 blocks (fences and walls may fill in, but half of it has to be rope) they stand still for you.
  - Shears take one **Vicuña Fiber**, or two inside the rope, and a happy tame one gives more. A wild one shorn in the ring is tame
    from then on `vicunaCalmChance` (0.35) of the time; food by hand (`reikosfarming:vicuna_food`) wins them over as well. The fleece
    takes `vicunaWoolTime` (48000 ticks) to grow back, half that on days with a Salt Lick visit, and the Shearing Station shears tame ones.
  - One fiber spins into two **Vicuña Yarn**. Knitwear from it is three warmth a piece warmer, like qiviut, and lasts twice as long.
  - The whole herd leaves its dung on one heap, so a tame herd's Manure is all in one place.
- **Chinchillas** sleep by day and bound about at night. Hit one and it slips out of a tuft of **Chinchilla Fur** and is off
  (`chinchillasSlipFur`), until the fur has grown back (`chinchillaFurTime`, 12000 ticks). Fed by hand
  (`reikosfarming:chinchilla_food`), one in three times it trusts you, and can be brushed for its fur. They ride in a Wicker Carrier.
  - **Dust Bath** (five bricks and some dust): it holds four baths' worth of dust, and sand or Wood Ash
    (`reikosfarming:dust_bath_dust`) fills it by two. A chinchilla that has bathed in the last day gives two furs. By day the farm's
    scratching birds (`reikosfarming:dust_bathers`) take one each, and are happier for it. A comparator reads the dust.
  - **Fur Earmuffs** (four furs and a leather): three warmth, the most of anything for the head.
- **Spectacled bears** are shy, live on fruit (`reikosfarming:spectacled_bear_food`) and never attack. No two have the same face.
  - Every `spectacledBearShakeTime` (6000 ticks) one gets up against a tree and shakes it: up to 20 of its leaves drop what they'd
    drop if they decayed, with some fruit besides (loot table `reikosfarming:gameplay/spectacled_bear_shake`). The leaves stay. It
    eats one fruit, and `spectacledBearSeedChance` (0.35) of the time one of the tree's saplings comes up nearby.
  - A stranger within 6 blocks, or a hunter (`reikosfarming:spectacled_bear_threats`) within 9, sends it up the nearest tree. One
    fruit in four tames it; then an empty hand has it sit or follow, and two that are fed have a cub.

### Saigas, wild horses, marbled polecats and great bustards

The animals of the steppe (`reikosfarming:spawns_saigas`, `spawns_wild_horses`, `spawns_marbled_polecats`, `spawns_great_bustards`).

- **Saigas** are sandy, and white and woolly in the snow. A wild herd moves on every `saigaMigrationDays` (3) days, `saigaTwinChance`
  (0.65) of the calves are twins, and where they graze **Feather Grass** comes up (`saigaSowChance`). They drop Venison and leather.
  - Feather Grass also grows wild (`reikosfarming:has_feather_grass`), spreads with Bone Meal, composts, and feeds horses too.
- **Wild horses** live in bands with a stallion, who kicks out at any wolf, coyote or big cat that comes near.
  - Nobody can ride one until it has eaten out of a hand `wildHorseGentleMeals` (5) times. Then it's broken in like any horse, and
    can be stabled, shod, harnessed and padded, but it won't wear armor. In winter they paw thin snow off the grass
    (`wildHorsesPawSnow`, mobGriefing).
  - A Glass Bottle on a tame mare with a foal within 12 blocks gives **Mare's Milk**, every `mareMilkTime` (6000 ticks). It's milk in
    any recipe but the churn's. In the Fermentation Crock it sours into **Kumis**, which settles Weakness and Mining Fatigue; with a
    bottle of Kumis as the seasoning (it isn't used up) the next batch takes a quarter of the time.
- **Marbled polecats** come out at night and hunt mice and moles (`reikosfarming:polecat_prey`). No mouse moves in within
  `polecatRadius` (12) blocks of one at night. Come within 3.5 blocks of one that doesn't know you and it bristles for two and a half
  seconds, and then it sprays like a skunk (`polecatsSpray`). One fed raw meat or eggs (`reikosfarming:polecat_food`) settles down
  where it was fed.
- **Great bustards** would sooner run than fly. By day they pick pests off crops within `bustardPestRadius` (12) blocks.
  - **Bustard Nest** (five Feather Grass and a wheat): in open, level grass under the sky, a wild pair comes to live by it
    (`bustardArrivalChance`, 0.1 a minute by day).
  - Every `bustardDisplayTime` (8000 ticks) he turns himself into a ball of white feathers, and a hen who sees it lays an egg, in a
    nest or in a scrape of her own. Up to three eggs hatch after she has sat on them for `bustardHatchTime` (12000 ticks). Seeds,
    wheat and Earthworms (`reikosfarming:bustard_food`) win them over.

### Walruses, narwhals, belugas, arctic hares and snowy owls

They live wild where it's frozen, each in its own biomes (`reikosfarming:spawns_walruses`, `spawns_narwhals`, `spawns_belugas`,
`spawns_arctic_hares`, `spawns_snowy_owls`).

- **Walruses** lie in heaps on the frozen shore and the sea ice, pale when they come out of the water and pink once they've been in
  the sun. Hungry, one dives and roots in the sea bed (`reikosfarming:walrus_digs`) for shellfish and shells, and
  `walrusShareChance` (0.35) of the time some of it floats up to the top. Bulls square up to each other and nobody's hurt; hurt
  one yourself and the herd stands by it (`walrusesFight`). Feed one shellfish or raw fish by hand (`reikosfarming:walrus_food`),
  then use an empty hand on it, and it whistles.
- **Narwhals and belugas** swim under the ice, and break a hole in it with their heads when they need to breathe, as walruses do
  (`arcticAnimalsBreakIce`, mobGriefing). Chum brings them in, and one fed raw fish by hand trusts you from then on.
  - Two tusked **narwhals** cross tusks, and `narwhalTuskChance` (0.3) of the time a **Narwhal Tusk Tip** snaps off and floats up. A
    narwhal that trusts you swims ahead of your boat and breaks the ice for it.
  - **Alicorn Cup** (a tusk tip, a gold ingot and two gold nuggets): fill it with water and drink, 64 times, and everything bad
    that ails you goes. What does you good stays.
  - **Belugas** sing. One that trusts you fetches what you drop in the sea and brings it to you (`belugasFetch`), and the bubble
    rings they blow are a breath of air to a diver. Calves are grey, and grow up white.
- **Arctic hares** are white in the snow and grey away from it, and take `arcticHareMoultTime` (12000 ticks) to change. Each time
  they do, they leave a tuft of Rabbit Fur; brush more out of one that trusts you (`reikosfarming:arctic_hare_food`). They dig in
  the snow for food, and `arcticHareFindChance` (0.3) of the time turn something else up. One that sees a hunter
  (`reikosfarming:arctic_hare_threats`) thumps, and they all bolt.
- **Snowy owls** hunt mice (`reikosfarming:snowy_owl_prey`) by day, and leave an Owl Pellet `snowyOwlPelletChance` (0.5) of the time.
  - **Owl Hummock** (two moss carpets, a feather and three dirt): in the open where it's cold, a wild pair comes to live on it
    (`snowyOwlArrivalChance`, 0.1 a minute by day). He's white, she's barred. While they live there no mouse comes near your stores
    within `snowyOwlGuardRadius` (32) blocks by day; barn owls have the nights. She lays up to three eggs
    (`snowyOwlEggChance`, 0.35 a morning) and sits on them, he brings her mice, and they hatch on a morning she doesn't lay.

### Reefs and tide pools

Octopuses, jellyfish, stingrays, starfish and hermit crabs, and the shells they leave about.

- They live wild in the sea and along it (`reikosfarming:spawns_octopuses`, `spawns_jellyfish`, `spawns_stingrays`,
  `spawns_starfish`, `spawns_hermit_crabs`).
- **Octopuses** take the colour of whatever they sit on. Hurt one and it jets off behind a cloud of ink (`octopusInkBlinds`).
  - **Octopus Pot** (seven bricks and string): on the sea bed, a wild octopus moves in (`octopusPotChance`, 0.12 a minute). It goes
    out to feel about under the rocks, and `octopusFindChance` (0.5) of the time brings something home: shells, bottles, nuggets, now
    and then a pearl. Take it out with an empty hand, or a hopper.
- **Jellyfish** drift through every sea, five kinds of them by how warm it is, and glow at night. They sting (`jellyfishSting`),
  except whatever's in `reikosfarming:sting_proof`. A water bucket picks one up.
  - **Jellyfish Lamp** (four copper ingots and three glass): tip a Bucket of Jellyfish into it, and it drifts about in there and lights
    the room, 12 to 15 bright by its kind.
- **Stingrays** bury themselves in the sand of warm, shallow seas with only their eyes showing. Tread on one and it stings
  (`stingraysSting`); sneak, and it swims off instead. They dig up shells (`reikosfarming:stingray_digs`). One that's fed shellfish
  by hand comes and circles you. Once a day, `stingraySpineChance` (0.3) of the time, one sheds a **Stingray Spine**, which poisons
  eight arrows.
- **Starfish** come in five colours and creep up walls. Pick one up with an empty hand and stick it on any side of a block, in water or
  out of it. One that's hurt loses an arm and grows it back in `starfishArmTime` (12000 ticks).
- **Hermit crabs** live in empty seashells, and need a bigger one each time they've grown: **Turban**, **Whelk**, **Moon Shell**, then
  **Conch**. Drop a shell near one, or hand it over, and it moves house and leaves you the old one. A Flower Pot does too. They eat up
  dropped food (`reikosfarming:hermit_crab_food`), and dig up shells in sand.
  - Blow a **Conch**, and every sea animal within `conchCallRadius` (48) blocks that trusts you comes.
  - **Shell Wind Chime** (three shells, `reikosfarming:sea_shells`, three string and a stick): hung under a block, it starts to stir
    five minutes before the rain, and chimes more and more as it gets nearer.
  - Two shells make one Garden Lime.
- **Tide pools** lie along beaches and stony shores (`reikosfarming:has_tide_pools`). Seven cobblestone, sand and seagrass or
  kelp make four **Tide Pool** blocks, and pools side by side join up. By the sea (`reikosfarming:tide_pool_shores`) and under the
  open sky, starfish and hermit crabs come to them (`tidePoolArrivalChance`, 0.1 a minute, up to four), and at dawn and at dusk
  the tide leaves shells and other things in them (`tidePoolFindChance`, 0.4).

### Creepy-crawlies

Tarantulas, scorpions, leafcutter ants and stick insects, and glass tanks to keep them in.

- Each kind lives in its own country (`reikosfarming:spawns_tarantulas`, `spawns_scorpions`, `spawns_stick_insects`,
  `has_leafcutter_nests`, `has_flat_stones`).
- **Tarantulas** (red-kneed, rose hair, goliath, cobalt blue and pink-toed) dig a burrow ringed with silk
  (`reikosfarming:tarantulas_dig_in`, setting `tarantulasDig`), sit in the mouth of it by day, and hunt at night. Come too near and one
  rears up; stay there and it kicks itchy hairs at you (`tarantulaHairs`), or, if it's a cobalt blue, bites. **Itchy** wears off, or
  washes off in water. Every four meals it lies on its back and sheds a **Tarantula Molt**.
  - **Tarantula Burrow** (four string round coarse dirt): put one by a field, and a tarantula will take it.
  - Spiders won't attack anyone with a tarantula in their hand.
  - A pair makes an egg sac, which hatches in `tarantulaEggTime` (6000 ticks).
  - **Climbing Boots** (four molts, two string and leather boots): walk into a wall and climb it, crouch to stay put, and slide down
    slowly.
- **Scorpions** (emperor, deathstalker and bark) lie under a stone by day. The emperor pinches and the other two sting
  (`scorpionsSting`), once their tail has been up for two seconds. They glow in the moonlight and under a lit Grow Light. A pair
  dances, and the young ride on their mother's back for `scorpionYoungTime` (6000 ticks).
  - One that trusts you gives a drop of **Scorpion Venom** to a glass bottle every `scorpionVenomTime` (6000 ticks): it poisons eight
    arrows, makes Antivenom with a Honey Bottle (`reikosfarming:venoms`), or Crop Spray with a Water Bottle.
  - **Flat Stone** (two cobblestone slabs, or lying about in warm country): click it to turn it over. Something moves in again once
    it's been laid back (`flatStoneRestockChance`, 0.05 a random tick), and where scorpions live it's a scorpion
    `flatStoneScorpionChance` (0.2) of the time. If not, it's a cricket, a worm or the like.
- Both eat silverfish, mice, and at night the pests off up to `crawlyAppetite` (6) crops within `crawlyPestRadius` (10) blocks. Feed one
  crickets, worms or raw chicken (`reikosfarming:crawly_food`), and `crawlyTrustChance` (0.34) of the time it trusts you. Then an empty
  hand picks it up. Creep, and they don't mind you. A Bug Net catches any of them.
- **Leafcutter ants** live in **Leafcutter Nests** in the jungle and the savanna. By day, when it's dry, up to `leafcutterWorkers` (10) of
  them walk out in file to leaves and flowers (`reikosfarming:leafcutters_cut`) within `leafcutterReach` (16) blocks, over the ground,
  up trunks and along the undersides of leaves, and carry pieces home. Trees come to no harm. With nothing else to cut they set crops
  back (`leafcuttersCutCrops`). Four pieces and `antFungusTime` (1200 ticks) make an **Ant Fungus**, and every other time a Humus.
  - Take the fungus crouching. Otherwise three soldiers come out and bite (`soldierAntsBite`), but not through boots.
  - Dig up a nest for its **Leafcutter Queen**, who starts another on any earth, or lives in an **Ant Farm** (six planks, two glass panes
    and dirt). Feed that by hand or hopper: a block of leaves or a flower is two pieces.
- **Stick insects** (twig, green, leaf and spectre) cling to leaves and trunks, sway in a breeze no one else feels, and drop and play
  dead when they're knocked. Out in a tree they drop **Frass** every `stickInsectFrassTime` (6000 ticks), which works like Growth
  Fertilizer, and now and then a **Stick Insect Egg**. An Incubator hatches those, and so does a Leafcutter Nest: the ants take a dropped
  egg for a seed, carry it in and mind it for `stickInsectHatchTime` (2400 ticks).
- **Terrarium** (three iron bars, two glass, two planks and sand): room for one of them. It eats a meal every `terrariumMealTime` (4800
  ticks), by hand or from a hopper above, and a hopper below takes what it makes. A tarantula spins String, sheds a molt every three
  meals, and gives a comparator a stronger signal the nearer someone walks within `terrariumSenseRadius` (8) blocks. A scorpion has a
  drop of venom after each meal, and is a lamp when it glows. A stick insect makes Frass and eggs.

### River animals

Manatees, river dolphins, piranhas, electric eels, and sturgeon you raise for caviar.

- They live wild in rivers, swamps and jungle water (`reikosfarming:spawns_manatees`, `spawns_river_dolphins`, `spawns_piranhas`,
  `spawns_electric_eels`, `spawns_sturgeon`), manatees along warm coasts and sturgeon in cold seas too.
- **Manatees** graze on seagrass, kelp, lily pads and Pond Algae (`reikosfarming:manatees_graze`, `manateesGraze`, mobGriefing), and
  up to three crops within `manateeFeedsCropsRadius` (8) blocks grow a stage for it. Fed greens (`reikosfarming:manatee_food`), one
  rolls over for a belly rub when you use an empty hand on it. Algae grows on its back; a Brush gets it off as Pond Algae, and it's
  back after `manateeAlgaeTime` (24000 ticks).
- **River dolphins** are born grey and turn pink. One fed raw fish drives a second fish onto your hook `riverDolphinCatchChance` (0.5)
  of the time, for eight catches, and `riverDolphinGiftChance` (0.35) of the time it dives for a present
  (`reikosfarming:gameplay/river_dolphin_gift`). Piranhas leave people alone with one within 12 blocks.
- **Piranhas** are shy by themselves. Three or more go for whoever's hurt in the water with them, and for monsters (`piranhasBite`), but
  not for `reikosfarming:piranhas_leave`. They strip raw meat thrown in to them (`reikosfarming:piranha_food`), and leave a bone
  `piranhaBoneChance` (0.4) of the time. Fed, they're peaceful for 6000 ticks. A **Piranha Jaw** (one in five) works as shears.
- **Electric eels** hum when anything comes close, and then shock everything in the water round them (`electricEelsShock`). Leather
  boots, felt or socks (`reikosfarming:insulated_footwear`) keep it out, and one you've fed leaves you alone. Just after a shock, a
  water bucket picks one up.
  - **Eel Tank** (five copper ingots, three glass and redstone): tip a Bucket of Electric Eel into it. Each raw fish keeps it charged for
    `eelTankTime` (12000 ticks), by hand or hopper. Charged, it gives a redstone signal, and lights the Grow Lights that touch it, as
    many as a mill at full speed. A Bucket gets the eel out.
- **Sturgeon** are farm fish: fry from fishermen and wandering traders, or two fed grown ones, need `sturgeonFryMeals` (10) meals of
  Fish Food, by hand or from a Fish Feeder. A grown female is full of roe after `sturgeonRoeMeals` (6) more: an empty hand strokes two or
  three **Sturgeon Roe** out of her and she's none the worse. The more she has given, the better its quality; a golden sturgeon's is
  always gold.
  - Roe and salt make **Caviar**, as good as its roe. Flour, an egg, milk and butter make **Blini Batter**, the Griddle makes three
    **Blini** of it, and two of those, caviar and sour cream make two **Caviar Blini**.
  - Raw Sturgeon cooks, and smokes in the Smokehouse.

### Game fish: bass, pike, perch and walleye, and fishing records

- They live wild in rivers, swamps, taiga lakes and ponds (`reikosfarming:spawns_largemouth_bass`, `spawns_northern_pike`,
  `spawns_yellow_perch`, `spawns_walleye`), rarer in ponds. All four are farm fish: buckets, fry (from fishermen and wandering
  traders), Fish Food and the Fish Feeder work as for trout and carp.
- Each has a weight, and is as big as it weighs. Two big parents have bigger fry.
- **A fish you can see is one you can catch.** One that sees a bobber within `gameFishLureRange` (7) blocks may go for it, and then
  it's that fish you reel in. The biggest are the wariest. They swim off from people within 4.5 blocks, but not from anyone who's
  sneaking.
  - **Bass** lie in the shade of `reikosfarming:fish_cover` (lily pads, logs, jetties) by day. At sunrise and sunset they feed, and leap.
  - **Pike** hang in `reikosfarming:fish_weed` and shoot at `reikosfarming:pike_prey`: perch, tadpoles, and the fry of any farm fish but
    koi (`pikesHunt`). One that has eaten isn't hungry for `pikeHungerTime` (12000 ticks). They leave fish with a name alone.
  - **Perch** go about in schools and bite all day. A pike spits one with its fin up out more often than not.
  - **Walleye** keep to deep water by day and hunt the shallows at night, when their eyes shine. They bite at night and in the rain.
- In fresh water a rod catches a freshwater fish `freshwaterCatchChance` (0.75) of the time it would have been one of
  `reikosfarming:sea_catches` (cod, tropical fish, pufferfish). The loot tables are
  `reikosfarming:gameplay/freshwater_fishing/{river,swamp,pond}`. Fish Traps in fresh water catch them too.
- **Weights**: any fish in the item data map `reikosfarming:fish_size` is weighed when it's landed with a rod (`weighFish`), and you're
  told how big it was. Luck of the Sea makes for bigger ones. About one in twenty weighs 2.6 times an ordinary one or more: that's a
  **trophy**, which keeps its weight, who caught it and the day, doesn't stack, and sells for up to 40 times as much at the Market Stall.
- **Fishing Record Board** (seven planks, any raw fish and black dye): two blocks wide and two high, on a wall. It shows the biggest of each fish in
  `reikosfarming:record_fish` caught in this world and who caught it. Use it to see your own best and how many you've had. Every board
  shows the same records. A new record is announced in chat (`fishRecordMessages`). Set `fishWeightsInPounds` to read pounds and ounces.
- **Trophy Mount** (four planks and a copper ingot): use a trophy on it to hang it up, and an empty hand to take it down. Any fish with an
  `entity` in `fish_size` can go on it.
- Food: all four cook. Raw Pike smokes in the Smokehouse, Raw Perch fries in the Fryer, Cooked Bass with butter and a lemon makes Lemon
  Butter Bass, and Cooked Walleye, a baked potato, soybeans and a bowl make a Shore Lunch.

### The deep sea: anglerfish, giant squid, morays and lobsters

- They live wild in the sea (`reikosfarming:spawns_anglerfish`, `spawns_giant_squid`, `spawns_morays`, `spawns_lobsters`), anglerfish
  and giant squid at least 18 blocks down in the deep oceans.
- **Anglerfish** draw little fish to their light and swallow them. Shears take it off, still shining: a **Glowing Lure**, that grows back
  in `glowingLureTime` (6000 ticks). The male is the little one that hangs on to her: feeding one without a mate brings one
  `anglerfishMateChance` (0.35) of the time, and fed again with him there, she has young. A water bucket holds her.
  - **Angler Cap** (a leather cap, a lure and a copper ingot): with your head under water, you have Night Vision.
- **Giant squid** come up nearer the top at night. One you hurt wraps its arms round you and drags you down (`giantSquidsGrab`); three
  more blows, or five seconds, and it lets go in a cloud of ink. It leaves 6 to 12 **Raw Calamari**, ink, and `squidBeakChance` (0.35)
  of the time its **Squid Beak**. Sperm whales hunt them, and one that trusts you makes Ambergris of a beak you feed it. Squid and
  glow squid leave calamari too. Grill it, or fry it in the Fryer.
- **Morays** sit in holes by day and hunt by night. **Moray Den** (seven stone and seagrass or kelp): under water in the sea, but not a
  cold one, a wild one moves in (`morayArrivalChance`, 0.1 a minute). Feel about in there and it bites, unless you've fed it.
- **Lobsters** walk the bottom of the sea, spiny ones in warm water (`reikosfarming:spiny_lobster_waters`), which march in line in the
  rain. `rareLobsterChance` (0.06) of the time one is blue, gold, calico, split down the middle, or pearl. An empty hand gets pinched;
  crouch and it's yours. Fishermen buy two for an emerald, and pay nine for a blue one. A female that's been fed with a male
  carries her eggs under her tail for 6000 ticks; two in a tank of your own do for a lobster farm.
  - **Lobster Pot** (four sticks, three string, a plank and cobblestone): use it on the sea, from the shore or a boat, and it sinks to the
    bottom, up to `lobsterPotRope` (40) blocks down, on a rope from its **buoy**. Bait it with fish or shellfish
    (`reikosfarming:lobster_food`) at the buoy or the pot, up to a stack, and it catches something every `lobsterPotTime` (6000 ticks) or so,
    until it holds `lobsterPotCapacity` (4). Deep water, lobsters close by and a moray's den within eight blocks (`morayPotBonus`, 0.3) make it
    quicker, and other pots close by slower. Take the catch at the buoy with an empty hand. Some of it isn't lobster
    (`reikosfarming:gameplay/lobster_pot`). A dye paints the buoy, breaking it hauls the pot up, and hoppers and comparators work on the pot.
  - Cooked, it's for a **Lobster Roll** (with bread and butter) or a **Lobster Bisque** (with milk, a carrot and a bowl).

### The kelp coast: sea otters, sea lions, cuttlefish, sea urchins and sunfish

- They live wild in the sea (`reikosfarming:spawns_sea_otters`, `spawns_cuttlefish`, `spawns_sea_urchins`, `spawns_sunfish`), sea otters
  in cool water and sunfish away from the coast; sea lions lie on beaches and stony shores (`spawns_sea_lions`).
- **Sea otters** float on their backs. A hungry one dives for a sea urchin, or digs on the bottom
  (`reikosfarming:gameplay/sea_otter_dive`), and hammers what it finds open on a stone on its belly. Give one a shellfish or an urchin
  (`reikosfarming:sea_otter_food`) and it trusts you: `seaOtterShareChance` (0.5) of the time it throws you what's inside. At night they
  wrap themselves in kelp and hold paws; a pup rides on its mother. Kelp within `seaOtterKelpRadius` (8) blocks grows faster.
- **Sea lions** come in two kinds: California and Steller's. One you've fed raw fish takes a **Beach Ball** (three leather, a slimeball,
  and red, yellow and blue dye), balances it on its nose and tosses it back, and each villager within ten blocks who sees it tips an
  emerald `seaLionTipChance` (0.5) of the time, once a day at most. They race boats, leaping, and haul out on a Seal Raft too.
- **Cuttlefish** turn the colour of what they hover over, and one you've fed shellfish turns the colour of the block or dye you hold up.
  They hypnotize small fish with moving stripes. A Glass Bottle takes a **Bottle of Sepia** from one that trusts you, every `sepiaTime` (6000 ticks):
  it's three Brown Dye, or **Black Pasta** with pasta, garlic and a bowl. Hurt, it shoots off in a cloud of ink.
  - **Cuttlebone**: used on a hen it has her lay within ten seconds, and it does other birds good (`reikosfarming:cuttlebone_birds`). It
    makes three Bone Meal, or two Garden Lime in the Grain Mill.
- **Sea urchins** (purple, red, green, and long-spined ones in warm water) cling to any side of a block and eat the kelp and seagrass near
  them (`reikosfarming:sea_urchins_graze`, `seaUrchinsGraze`, mobGriefing), a piece every `seaUrchinGrazeTime` (2400 ticks). They prick bare
  feet and hands (`seaUrchinsPrick`); crouch, and an empty hand picks one up. A Shucking Knife opens it for one **Uni**, or three if it has
  had three meals of kelp, from you or by itself. Two full ones side by side make a third. Uni, rice and dried kelp make two **Uni Nigiri**.
- **Sunfish** bask on their sides at the top of the water, eat jellyfish, and itch. A Grooming Brush gets the lice off, for `sunfishItchTime`
  (24000 ticks), and brings you Luck for `sunfishLuckTime` (6000 ticks). Two fed krill (`reikosfarming:sunfish_food`) have five fry.

### The coral reef: clownfish, lionfish, parrotfish and cleaner shrimp

- They live wild in warm and lukewarm oceans (`reikosfarming:spawns_reef_fish`), and all of them go in a water bucket.
- **Sea anemones** (green, purple, pink, golden and white) grow in beds there (`reikosfarming:has_sea_anemones`), and wandering traders sell
  them. Under water one opens and stings what doesn't belong in the sea (`anemonesSting`); out of it it stays shut. It splits in two now and
  then with clownfish in it (`anemoneSplitChance`), or one time in three when it's fed raw fish, up to six close together. One makes two dye.
- **Clownfish** (four kinds) live up to four to an anemone, the mother the biggest, then the father, then the rest. If she goes, the next in
  line takes her place. The pair bump the mask of whoever comes close, till they've been fed (`reikosfarming:reef_fish_food`). Feed both, and
  they have two or three young. In a warm sea wild ones move into an empty anemone (`clownfishArrivalChance`, 0.15 a minute).
- **Lionfish** turn their spines on you when you come close. Swim into one, or hit it with a bare hand, and it hurts and poisons
  (`lionfishSting`), unless you crouch or have fed it. They corner little fish and swallow them. Cooked Lionfish is good food, and a
  **Lionfish Spine** (`lionfishSpineChance`, 0.5) poisons eight arrows or makes Antivenom.
- **Parrotfish** crunch coral, and `parrotfishSandChance` (0.5) of the time it comes out as a block of Sand. Living coral isn't harmed. Dead coral
  blocks they wear down to sand (`parrotfishWearChance`, 0.1 a bite, mobGriefing) or clean, so that living coral beside it grows back over
  it (`parrotfishRestoreChance`, 0.15). Drab ones turn bright after eight bites. They sleep in a bubble, and leave a Slimeball of it
  `parrotfishSlimeChance` (0.25) of the time.
- **Cleaner shrimp** wave hurt fish over and heal them, and rid sunfish of their lice. Keep still beside one under water and it gives you
  back a heart (`cleanerShrimpHeal`) and takes away one bad effect, then rests for `cleanerShrimpRestTime` (1200 ticks).

### Roe deer, dormice, pine martens, cuckoos and nightingales

The animals of a European wood.

- They live wild in forests and birch woods (`reikosfarming:spawns_roe_deer`, `spawns_dormice`, `spawns_pine_martens`, `spawns_cuckoos`,
  `spawns_nightingales`), roe deer and cuckoos in meadows too, and pine martens in the taiga.
- **Roe deer** are red in summer and grey where there's snow. One barks at a monster it can see within 16 blocks
  (`roeDeerBarkAtMonsters`), which shows it up through the trees for six seconds and warns the other wild grazers; one that trusts you
  stands its ground. A fawn lies flat and still. A buck's antlers grow, harden and come off over `roeAntlerTime` (48000 ticks), and leave
  two **Roe Antlers**. While they're hard he chases a doe round a tree, and flowers and mushrooms (`reikosfarming:roe_ring_plants`) come up
  in the ring (`roeDeerMakeRings`, mobGriefing). Feed them apples, berries, flowers or acorns (`reikosfarming:roe_deer_food`).
  - **Deer Call** (a Roe Antler, sugar cane and string): blow it and deer within `deerCallRadius` (32) blocks come to look at you
    (`reikosfarming:comes_to_deer_call`: roe, fallow and mule deer, elk, moose and reindeer).
- **Dormice** sleep all day, and day and night where it's cold enough for snow (`dormiceHibernate`). An empty hand picks up a sleeping one.
  Won over with berries or acorns (`reikosfarming:dormouse_food`), one drops off when its owner goes to bed near by. Wake up in the morning
  within 8 blocks of a sleeping dormouse, or with one in your pocket, and you have Absorption and Haste for `dormouseRestTime` (6000 ticks).
  - **Dormouse Box** (three wooden slabs, five planks, leaves): on a trunk or a wall. One sleeps there by day, and `sleepBoxLarderChance`
    (0.6) of the time brings something home from its night out (`reikosfarming:gameplay/dormouse_larder`). Take it with an empty hand, or
    with a hopper. In the woods a wild one moves into an empty box `sleepBoxArrivalChance` (0.15) of the time each minute.
- **Pine martens** hunt mice and grey squirrels through the treetops (`pineMartensHunt`, `reikosfarming:pine_marten_prey`), never red
  ones, and where a grey one went a red one may come (`redSquirrelReturnChance`, 0.5). They eat sweet berries off the bush, and
  `pineMartenSowChance` (0.35) of the time plant a new one (mobGriefing). Jam, honey, eggs and berries win them over (`reikosfarming:pine_marten_food`).
  - **Marten Den Box** (three slabs, two planks, wool, three logs): like a Dormouse Box, for a pine marten, that sleeps there at noon
    (`reikosfarming:gameplay/marten_larder`).
- **Cuckoos**: the first one you hear in a day brings Luck for `cuckooLuckTime` (6000 ticks) if you have an emerald or gold on you
  (`reikosfarming:cuckoo_lucky_coins`). A hen takes an egg out of a Nesting Box with a clutch in it and leaves a **Cuckoo Egg**
  (`cuckoosLayInNests`, `cuckooEggTime`). Left there it hatches in `cuckooHatchTime` (12000 ticks) or so, and one of your hens
  (`reikosfarming:fosters_cuckoos`) feeds the chick, that grows faster for it. A cuckoo within reach of a crop keeps
  `cuckooPestChance` (0.35) of the pests off it by day. Fed on worms or spider eyes, one may leave a **Cuckoo Feather**
  (`cuckooFeatherChance`, 0.35), a hat plume like the others.
  - **Cuckoo Clock** (a clock, a Cuckoo Feather, four planks, two chains, leaves): on a wall it calls the hour, one to twelve times, and
    gives a redstone signal while the cuckoo's out. A comparator reads the hour. Use it to be told the time, sneak to keep it quiet.
- **Nightingales** sing at night. No phantoms come within `nightingaleQuietRadius` (32) blocks of one that has sung in the last two minutes.
  One that has been fed by hand gives whoever's hurt within `nightingaleSongRadius` (16) Regeneration with each phrase.
- Farm animals within 16 blocks of a singing nightingale, canary or aviary are happier for a day, as they are for songbirds at a feeder.

### Hamsters, budgies, canaries and the aviary

- **Hamsters** live on the plains (`reikosfarming:spawns_hamsters`), and are up at night. One picks up seeds, nuts and acorns lying within
  10 blocks (`hamstersGather`, `reikosfarming:hamster_gathers`) and carries up to 32 in its cheeks. Fed by hand it trusts you: use an empty
  hand to have what's in its cheeks, and again to pick it up. Cream, banded, silver grey and white ones come from breeding.
  - **Hamster Cage** (five iron bars, an iron ingot, three planks): put in a hamster and up to 64 seeds, by hand or with a hopper. At night a
    seed keeps it running for `hamsterWheelTime` (1200 ticks). Meanwhile the cage gives a redstone signal and lights the Grow Lights that
    touch it, eight of them. A comparator reads how full the bowl is. Sneak and use an empty hand to get the hamster out.
- **Budgies** live in flocks in the savanna, the badlands and the desert (`reikosfarming:spawns_budgies`). One that has been fed seeds by
  hand learns the tune it hears from a note block within 12 blocks, up to 12 notes, and whistles it back. Wild ones are green; yellow,
  blue, white and violet ones come from breeding, by the rules real budgies follow.
- **Canaries** live in flower forests and cherry groves (`reikosfarming:spawns_canaries`) and sing by day. Three carrots or peppers
  (`reikosfarming:canary_color_food`) turn a yellow or variegated one orange for `canaryColorTime` (48000 ticks).
- **Birdcage** (four gold nuggets, two iron bars, a stick and paper): use it on a budgie or canary that knows you. It stands or hangs. Use it, or
  give it a redstone signal, and the bird sings or whistles its tune. Sneak with an empty hand to open the door.
  - A canary in one, on the wall or in your inventory, warns of monsters within `canaryAlarmRadius` (16) blocks through any wall, and of lava
    within 5. The placed cage gives a redstone signal for that, and a comparator reads how near it is.
- **Aviary**: a room no bird can get out of, of at least 18 blocks and at most `aviaryMaxSize` (2000), with an **Aviary Feeder** (two seeds, a
  bowl, three planks and a fence) in it. **Aviary Mesh** (five sticks and four iron nuggets make eight), glass, bars and anything solid
  keep birds in (`reikosfarming:aviary_walls`), and so does a shut **Aviary Door** (six mesh make three). Use the feeder with an empty
  hand: it says how the aviary's doing, or shows you the hole.
  - Birds in there (`reikosfarming:aviary_birds`) stay down off the roof and feed themselves from the feeder. Each minute one drops a feather
    `aviaryFeatherChance` (0.25) of the time, and with four seeds and 12 blocks of room for each bird a pair has a chick
    `aviaryBreedChance` (0.15) of the time (`reikosfarming:nests_in_aviaries`: budgies, canaries and nightingales).
  - With three kinds of bird they sing the sun up, and everybody within 24 blocks has Haste for `aviaryChorusTime` (3600 ticks).
- Wandering traders sell hamsters, and budgies and canaries in their cages.

### Asian forests and hot springs: gibbons, sun bears, gharials and snow monkeys

Each lives in its own biomes (`reikosfarming:spawns_gibbons`, `spawns_sun_bears`, `spawns_gharials`, `spawns_snow_monkeys`).

- **Gibbons** (white-handed, yellow-cheeked and siamang) swing hand over hand from anything in `reikosfarming:gibbon_holds`: leaves, logs,
  wooden fences and slabs, chains and iron bars. On the ground they walk upright. Fruit wins them over.
  - At first light a family sings. If they trust you, monkeys keep off the crops within `gibbonSongRadius` (24) blocks for a day, and farm
    animals that heard it are in a better mood.
  - Every `gibbonFruitTime` (6000 ticks) one that trusts you brings something down from the treetops
    (`reikosfarming:gameplay/gibbon_fruit`), onto a Fruit Table or into your hands.
- **Sun bears** lick the honey out of full wild bee nests (`sunBearsRaidNests`; hives they leave alone) and drop a Honeycomb for whoever's
  near. Give a tame one honey (`reikosfarming:sun_bear_honey`) and it leads you to the nearest wild bee nest within 64 blocks. Clawing at a
  tree it leaves a Nest Hollow `sunBearHollowChance` (0.35) of the time.
- **Gharials** eat fish and never go for anyone. Up to three in the water within `gharialTrapRadius` (16) blocks make Fish Traps fill 12%
  sooner each. A pair buries its eggs in sand, gravel, clay or mud by the water (`reikosfarming:gharial_nest_ground`). In the sun they hatch
  over a few stages (`gharialHatchChance`, 0.3 a random tick), and the hatchlings ride on their father's back.
- **Snow monkeys** sit in hot springs, throw snowballs, and get snow on their fur. Sit still in the water beside one and it may come to
  trust you. Then hand it up to eight roots (`reikosfarming:snow_monkey_washes`): it washes them and brings them back, each a step better in
  quality `snowMonkeyWashChance` (0.5) of the time.
- **Hot springs** steam in the snowy biomes and the cherry groves (`reikosfarming:has_hot_springs`). The **Hot Spring Vent** on the bottom
  makes all the water within four blocks hot: it never freezes, warms you through, and heals half a heart every `hotSpringHealTime` (100
  ticks). Dig one up, or make it from a Magma Block and four **Spring Sinter** (which also comes as stairs and slabs).
  - Eggs dropped in (`reikosfarming:cooks_in_hot_springs`) are **Onsen Eggs** thirty seconds later.
  - A vent keeps warm-water fish warm, too.

### South American wilds: coatis, peccaries, maras and giant otters

Each lives in its own biomes (`reikosfarming:spawns_coatis`, `spawns_peccaries`, `spawns_maras`, `spawns_giant_otters`).

- **Coatis** go about in a band, tails in the air, and are tamed with fruit, eggs, worms or termites (`reikosfarming:coati_food`). A tame
  one has the pests off crops within `coatiPestRadius` (10) blocks, and digs something up every `coatiDigTime` (4000 ticks;
  `reikosfarming:gameplay/coati_dig`). Rubbed with mint (`reikosfarming:coati_rubs`), it keeps ticks off every animal within 8 blocks for a
  day.
- **Peccaries** (collared, white-lipped and Chacoan) eat the tops off cactuses (`peccariesEatCactus`), and `peccaryCactusChance` (0.35) of
  the time a new one comes up nearby. Three or more grown ones face down a big cat, and a herd that trusts you sees coyotes, foxes and
  wolves off your livestock. They drop Raw Wild Boar and leather.
- **Maras** pair for life and share a nursery, the **Mara Den** (five dirt and Short Grass, or dug by a mother: `marasDig`). They graze the
  grass down and leave Manure `maraManureChance` (0.15) of the time.
- **Giant otters** live in families. Three or more together go for whatever is dangerous in the water (`giantOttersMob`,
  `reikosfarming:giant_otters_mob`). A family that trusts you swims with you, keeps biters off, and shares its catch
  `giantOtterGiftChance` (0.35) of the time.

### Tropical islands: coconut palms, giant tortoises, coconut crabs, boobies and frigatebirds

- **Tropical islands** (`reikosfarming:tropical_island`) lie in the warm and lukewarm oceans (`reikosfarming:has_structure/tropical_island`),
  about one to every 26 by 26 chunks of open sea: an old lava hill, sand, a mud hole, palms, cactus and flowers, with shallow water all round.
  The animals below come with the island and don't turn up in any biome, so the beaches are no more crowded than before. Each island
  has a hoard (`reikosfarming:chests/robber_crab_hoard`) buried in the sand by a palm.
- **Coconut palms** are five to eight logs tall with fronds that lean out from the top. The coconuts ripen a stage at a time
  (`coconutGrowthChance`, 0.2 a random tick). Pick the brown ones by hand, or wait till they drop (`coconutsFall`). A coconut planted on
  sand or earth comes up as a palm. The wandering trader sells them.
  - A coconut splits into two **Coconut Halves** and leaves **Coir**: three make two Rope, two make String. An eaten half leaves its
    shell, which burns. The Oil Press gets Cooking Oil out of coconuts, and the trunk saws up into jungle planks.
- **Giant tortoises** (domed, dark and saddlebacked) get a year older each day (`giantTortoiseYearsPerDay`) and grow for a hundred of them.
  They eat grass, flowers, fallen fruit and the tops off cactuses (`reikosfarming:giant_tortoise_grazes`, `giant_tortoise_food`); a
  saddleback reaches a block higher. Every third meal leaves Manure, and `giantTortoiseSeedChance` (0.35) of the time a flower comes up
  there, or a cactus on sand (`reikosfarming:giant_tortoise_sows`).
  - Sneak and use an empty hand to scratch its neck: it stretches up and shuts its eyes, and you see how old it is. Fed or scratched three
    times it trusts you. One of twenty or more carries you, slowly, where it likes, or where you look while you hold its food.
  - Frightened, it shuts itself up in its shell, and hardly anything gets through. Two males settle who's right by who reaches higher.
- **Coconut crabs** are up at night. They climb palms, snip off the coconuts and hammer them open. A wild one carries off
  `reikosfarming:coconut_crab_treasures` lying about (`coconutCrabsTakeThings`). A coconut tames one `coconutCrabTameChance` (0.34) of the
  time. With a chest or barrel by the spot you set it down at (`reikosfarming:coconut_crab_chests`), it picks up everything lying within
  `coconutCrabTidyRadius` (12) blocks each night and puts it in.
  - One may move in by your own palms on a warm shore (`reikosfarming:coconut_crabs_come_in`, `coconutCrabArrivalChance` 0.05).
- **Blue-footed boobies** have bluer feet the more fish they've had. They drop on fish from ten blocks up, and one that trusts you brings
  you its catch. He dances for her, and if his feet are blue enough she lays an egg, which hatches with one of them on it
  (`boobyHatchChance`, 0.15 a random tick). Sneak three times while he dances for you, and he trusts you and may have a present
  (`boobyPresentChance` 0.5, `reikosfarming:gameplay/booby_present`).
  - The **Booby Nest** gets a ring of guano with boobies about (`boobyGuanoChance`). Scrape it off with a shovel: **Seabird Guano** works
    Growth fertilizer into a 5x5 of farmland.
- **Frigatebirds** chase birds that are carrying fish till they let go (`frigatebirdsRob`, `reikosfarming:frigatebird_victims`). Hold up a
  fish under the open sky and one takes it out of your hand, and trusts you. Gulls steal nothing within `frigatebirdGullRadius` (32) blocks
  of it, and what a gull has got away with it brings back.
  - Fed out on a warm sea it leads you to the nearest island (`frigatebirdsLeadToIslands`), and by day one may come over by itself
    (`frigatebirdVisitChance`, 0.25 a minute; `reikosfarming:frigatebirds_visit`).

### Kangaroos

Mobs of them, hopping across the savanna and the red desert, with joeys looking out of their mothers' pouches.

- **Greys** live in the savanna and **reds** in the badlands and the desert (`reikosfarming:spawns_kangaroos`,
  `reikosfarming:red_kangaroos_live_in`), two to five together: a rust-red buck and smoky blue does. One in 60 of either is
  white.
- They hop: two blocks at a time at their ease, over four when they bolt, as far as the way ahead is clear. To graze they get
  down on all fours, propped on the tail. In the heat of the day, and at night, they lie about on their sides, in the shade.
- **Wary**: the first to see a wolf, a dog, a bear, a coyote, or someone running or walking up on them thumps the ground, and
  the mob within 20 blocks is off. Crouch, or hold something they eat (`reikosfarming:kangaroo_food`: grass, ferns, wheat,
  carrots, apples, sweet berries), and they let you come. Each time you feed one there's a 34% chance it trusts people for good.
- **Boxing**: two bucks square up now and then, up on their toes, and nobody's hurt. A buck you've hurt kicks back
  (`kangaroosKick`).
- **Joeys**: feed a buck and a doe. The joey is in the pouch for `joeyPouchTime` (8000 ticks), then climbs out, and hops back
  in when its mother takes fright, and to sleep, till it's too big. If she dies it tumbles out. A Milk Bottle brings a joey on,
  and it trusts you for good.
- An ordinary fence doesn't hold them; a **Game Fence** does. They leave 1 to 3 **Raw Kangaroo**, which cooks to **Kangaroo
  Steak**, and leather, or a hide for the Tanning Vat.

### Koalas and eucalyptus trees

- **Eucalyptus trees** grow in stands in the savanna (`reikosfarming:grows_eucalyptus`), tall and straight or spreading, or
  from a sapling, which the leaves drop, and the wandering trader sells for five emeralds. The pale, rosy wood makes planks,
  stairs, slabs, fences and gates.
- The leaves also drop **Eucalyptus Sprigs** (12%, more with Fortune). Three press into a bottle of **Eucalyptus Oil** in the
  Oil Press. Rubbed into the coat of an animal that gets flies, it sends off the ones there and keeps more from settling for a
  day; and with a water bottle it makes Crop Spray.
- **Koalas** live up the trees in `reikosfarming:koala_trees` that are rooted in dirt and clear on one side. All day they sleep,
  hugging the trunk near the top; at night they shift about, bellow, and eat, dropping a sprig 40% of the time
  (`koalaSprigChance`). Once in a while one climbs down and goes to another tree.
- **A grove of your own**: each minute there's a 10% chance (`koalaArrivalChance`) that a koala moves in by a player's trees,
  if three or more eucalyptus stand within 10 blocks of one another. There's one koala to every three trees.
- They eat sprigs and nothing else: hold one out and a koala within 8 blocks climbs down to you. Two fed ones breed, and the
  joey rides on its mother's back.

### Wombats

- They live in the savanna and the windswept hills (`reikosfarming:spawns_wombats`), brown, dark, grey or sandy. By day a
  wombat sleeps in its burrow, up to three to each, and at dusk it comes out to graze. Homeless, it moves into a burrow within
  20 blocks or digs one (`wombatsDig`) in earth away from tilled fields. The **Wombat Burrow** can be made too: five dirt
  round something a wombat eats. Right-click it to see who's in.
- Frightened, a wombat dives down the nearest burrow. A blow from behind does it only a quarter of the harm.
- **Wombat Cubes**: a wombat with a burrow leaves one to three, most nights (`wombatCubeChance`, 0.8), within 6 blocks of it,
  in up to three piles of up to four. Used on a crop or farmland, one works like Growth Fertilizer on a 3x3 of farmland; they
  compost, too, or can be stacked for show.
- Carrots, potatoes, beetroots, grass and hanging roots (`reikosfarming:wombat_food`) bring them to you, and breed them. The
  joey rides in the pouch, as a kangaroo's does.

### Platypuses

- They live along rivers and in swamps (`reikosfarming:spawns_platypuses`), and dig a burrow in the bank within 3 blocks of the
  water. The **Platypus Burrow** can be made too (three moss carpets over mud, clay and mud) and set by any pond; up to four
  live in one. They're out from late afternoon to early morning, and all day when it rains.
- **Foraging**: about once a minute (`platypusForageTime`) one dives to the bottom and noses about in the mud, eyes shut, and
  turns something up (loot table `reikosfarming:gameplay/platypus_forage`): worms and crayfish, which it eats, or clay, flint,
  seagrass, nuggets and now and then an emerald, which it lets go for you.
- **Eggs**: fed on earthworms, crayfish or crickets (`reikosfarming:platypus_food`), a pair lays one or two eggs in the burrow.
  They hatch after `platypusEggTime` (6000 ticks).
- **Venom**: hit a male bare-handed and he spurs you: Poison for 5 seconds, Weakness and Slowness for 10 (`platypusVenom`).
- Near a Grow Light or soul light (`reikosfarming:platypus_glows_by`) its fur glows blue-green, as a real one's does under
  ultraviolet light.

### Big reptiles and the Heat Lamp

Pythons, iguanas, chameleons and Komodo dragons. All four live by warmth.

- **Warmth**: lying in the sun, or under a lit Heat Lamp, a reptile warms through in 10 seconds and stays warm for 8000 ticks. A
  cold one is slower. They look for a warm spot by themselves.
- **Heat Lamp** (a chain over copper, redstone, copper, over glass): hang it from a ceiling. Lit, it warms the floor within two
  blocks of under it, up to five blocks down, whatever the hour or the weather, and gives light. Right-click it to turn it off
  or on.
- **Eggs**: a female lays her clutch in earth, sand or gravel (`reikosfarming:reptile_nesting_ground`). It hatches once it has
  been warm for `reptileEggTime` (12000 ticks) in all, in the sun or under a lamp. In the cold it waits. Right-click it to see how
  far along it is. Dug up and set down again somewhere warmer, it keeps that.
- **Trust**: each time one is fed by hand while it's hungry there's a 34% chance it trusts people for good. With
  `bigReptilesHunt` on, wild pythons and Komodo dragons hunt; ones that trust people leave everything but mice alone.
- **Carrying them**: crouch and right-click a python, an iguana or a chameleon that trusts you with an empty hand. A python lies
  round your shoulders, an iguana sits on one, and a chameleon on your head. Crouch and right-click a block to set it down.

**Pythons** (`reikosfarming:spawns_pythons`) are mostly green tree pythons in the jungle, Burmese in mangrove swamps and royal on the
savanna, and one in 30 is an albino.

- They have no venom. A hungry one slides up to something small (`reikosfarming:python_prey`), coils round it and swallows it
  whole. The bulge moves down it for 12000 ticks, faster while it's warm, and then it sheds a Snakeskin half the time
  (`pythonShedChance`).
- They eat raw chicken and rabbit (`reikosfarming:python_food`). No mouse moves in at a store within 10 blocks of one that trusts
  people. A female coils round her own eggs and keeps them warm.

**Iguanas** (`reikosfarming:spawns_iguanas`: jungles, mangrove swamps, and beaches and stony shores) are green, blue or red, and by
the sea black marine iguanas.

- Hit one from close by and it cracks its tail at you.
- **Stiff with cold**: a cold one in a snowy place, or out in the open at night or in the rain, goes stiff and falls over
  (`iguanasStiffen`). Crouch, pick it up with an empty hand, and take it somewhere warm: it thaws, and trusts whoever did that.
- They eat melon, apples, berries, flowers and seaweed (`reikosfarming:iguana_food`). Every third meal from the hand leaves Manure.
- **Marine iguanas** dive for seagrass and kelp, warm up again in the sun, and sneeze out a pinch of **Salt** 60% of the time
  (`iguanaSaltChance`).

**Chameleons** (`reikosfarming:spawns_chameleons`: jungles) are veiled, panther or Jackson's chameleons.

- One takes on the colour of the block it's on. It goes dark when it's cold or scared, bright when it's courting, and pale while
  it sleeps at night.
- **Pest control**: it clears the pests off up to `chameleonAppetite` (8) crops a day within `chameleonRadius` (10) blocks, with a
  tongue that reaches 4.5 blocks. From your head it does the same for the crops you walk past.
- They eat crickets and earthworms (`reikosfarming:chameleon_food`).

**Komodo dragons** (`reikosfarming:spawns_komodo_dragons`: sparse jungle and high savanna) are the biggest lizards there are.

- Come within 5 blocks of a wild one and it blows up its throat and hisses. Stay for 3 seconds without crouching and it comes
  for you (`komodoDragonsBite`). Its bite is venomous: Poison, Weakness and Slowness.
- It smells meat on the ground (`reikosfarming:komodo_dragon_food`, rotten flesh too) from 24 blocks off and clears it up, and
  hunts `reikosfarming:komodo_dragon_prey` when there's none.
- `komodoTrustMeals` (3) meals, each when it's hungry again after two minutes, win it over. Other predators keep away from it.
- A female with no other Komodo dragon within 16 blocks can lay by herself.

### Tasmanian devils

- They live in dark forests, old birch woods and windswept forests (`reikosfarming:spawns_tasmanian_devils`). By day one sleeps in
  a Wombat Burrow with room for it, if there's one within reach. At night it clears up meat and bones off the ground.
- **Bones**: give it one, or leave one lying about, and it crunches it up into `tasmanianDevilBoneMeal` (5) Bone Meal.
- **Scream**: at whatever hurts it, and at any fox, coyote or wild dingo within `tasmanianDevilScreamRadius` (10) blocks, which
  runs for it.
- Something sweet (`reikosfarming:tasmanian_devil_sweets`: sugar, cookies, candy) sends it whirling round and round for 6 seconds.
- Raw meat (`reikosfarming:tasmanian_devil_food`) wins it over 34% of the time, and breeds it. The joey rides in the pouch.

### Echidnas

- They live in the savanna, the wooded badlands and the windswept forest (`reikosfarming:spawns_echidnas`). One in 40 is white.
- Frightened, one digs in and rolls up: only 15% of any blow gets through, and whoever hits it by hand is pricked for it.
- **Pest control**: it noses out the pests on crops within `echidnaRadius` (10) blocks. 25% of the time (`echidnaTillChance`) it
  leaves the farmland there rich, as Vermicompost does.
- Earthworms and crickets (`reikosfarming:echidna_food`) breed them. The puggle stays in the pouch till its spines come through.
- Now and then up to six of them walk in a train, nose to tail.

### Cassowaries

- They live in jungles (`reikosfarming:spawns_cassowaries`): southern, dwarf and northern ones.
- Come within 5 blocks of a wild one and it lowers its head and booms. Stay for 3 seconds without crouching or holding fruit and
  it leaps up and kicks (`cassowariesKick`).
- **Fruit** (`reikosfarming:cassowary_food`) keeps it calm for a day. A minute after it has swallowed some, a sapling of the tree
  it came from comes up nearby 60% of the time (`cassowarySeedChance`), and otherwise it leaves Manure.
- Two fed ones breed. Hens lay **Cassowary Eggs**, big ones for any giant egg recipe or the Incubator, or for a cock to sit on, as a
  rhea does. The striped chicks follow him about.
- Their **Cassowary Plumes** make a Feather Duster.

### Kiwis

- They live in dark forests, old birch woods and old taiga (`reikosfarming:spawns_kiwis`), brown, spotted or, one in 30, white. By
  day they sleep. At night they whistle to each other and probe the ground.
- A probing kiwi takes the pests off the crop it's by, and 12% of the time (`kiwiWormChance`) turns up an **Earthworm** for you.
- Earthworms, crickets and sweet berries (`reikosfarming:kiwi_food`) win one over 34% of the time. Crouch, or it runs.
- Two fed ones have one egg between them, and the father sits on it for `kiwiEggTime` (12000 ticks). Take the **Kiwi Egg** out from
  under him with an empty hand to hatch it in an Incubator.

### Dingoes

- They live in the desert, the badlands and the savanna (`reikosfarming:spawns_dingoes`), up to three together. They hunt at night,
  as coyotes do, the young of sheep, goats and kangaroos among others, and howl to one another.
- Grown ones can't be won over. A **pup** can: each piece of raw meat (`reikosfarming:dingo_food`) has a 40% chance.
- One you've raised leaves your animals alone. Right-click it with an empty hand to make its home where it stands. It sees off
  whatever preys on livestock, and what comes after the crops (`reikosfarming:dingo_sees_off`), within `dingoWatchRadius` (24)
  blocks of there. Its own pups trust people from birth.

### Crossbreeding and hybrid crops

Six brand-new crops that only come from crossing two others.

**How to crossbreed.** Put **Crop Sticks** on empty farmland between two different **ripe**
crops. Each time the sticks get a growth tick there is a 20% chance (`crossbreedingChance`) that
a hybrid sprouts on them, if the two crops make a cross. Right-click the sticks to see whether
the pair next to them can cross.

- Sticks get a growth tick about once a minute. A **Watering Can** or **Sprinkler** gives them
  extra ticks, like it does crops. **Greenhouse Glass** above them gives two tries a tick.
  **Fertilizer** on them gives three tries at once. Plain bone meal does nothing.
- The parents must stay ripe and healthy: sick parents (blight or pests) don't count until they
  are sprayed, and an Auto-Harvester nearby will pick them before they cross.
- Any two of the four sides count, so one set of sticks can sit between up to four crops.
- Farmland under Crop Sticks doesn't dry out into dirt, as if a crop were on it.
- Players within 32 blocks see a message the first time they see a cross, and the Farmer's
  Almanac lists every cross they have found ("Crosses found: 4 of 7"). Discoveries are saved
  on the player and kept when they die.
- Recipe: four sticks make four Crop Sticks (`S S` / `S S`).

**The hybrids.**

| Hybrid | Parents | Food |
|---|---|---|
| Sunroot | Wheat × Carrot | 5 (saturation 0.6) |
| Butterspud | Wheat × Potato | 4 (0.6) |
| Rosy Spud | Potato × Beetroot | 4 (0.6) |
| Emberroot | Carrot × Beetroot | 4 (0.8) |
| Glowroot | Sunroot × Emberroot | 5 (0.8) and 30 s of night vision; glows (light 10) when ripe |
| Moonberry | Glowroot × Rosy Spud, or HarvestCraft Strawberry × Blueberry | 3 (0.6), quick to eat |

Each one is a normal four-stage crop (`<name>_crop`) planted from its own seeds
(`<name>_seeds`). Ripe, it drops 1 to 3 of its produce and 1 to 4 seeds; Fortune adds more.
Because the hybrids are in `#minecraft:crops`, `c:crops/<name>` and `c:seeds/<name>`, they work
with everything else in the mod: right-click harvest, sickles, the Auto-Harvester, watering,
crop quality (not Glowroot, which has an effect), diseases, Produce Crates, Seed Bags, the
Seed Maker, Animal Feed, composting and the almanac. Root hybrids are also in `c:vegetables` and
`c:foods/vegetable`; Moonberry is in `c:fruits`, `c:berries` and `c:foods/berry`.

**Shiny mutations.** Now and then a hybrid sprouts on the sticks as a rare **shiny** mutation:
5% of sprouts (`mutationChance`), doubled for each shiny parent (so 10% with one, 20% with two).
Every hybrid has a shiny form, `shiny_<name>_crop`, planted from **Shiny Seeds**
(`shiny_<name>_seeds`, which glint like an enchanted item). A shiny crop has gold leaves that
sparkle, and it is better in every way:

- It grows twice as fast as the plain hybrid.
- Ripe, it gives one more of its produce (2 to 4 instead of 1 to 3). The produce is the normal
  item, so it cooks, sells and stores like any other.
- Its silver and gold quality chances are doubled (`shinyQualityMultiplier`), on top of Quality
  Fertilizer.
- It never catches blight or pests (it is removed from `reikosfarming:disease_prone`).
- It glows a little once ripe (light 6; Glowroot keeps its 10).
- Its seeds are all shiny, so right-click harvest, sickles, the Auto-Harvester and the tractor's
  harvester replant it shiny. Seed Bags, the Seeder and the Seed Vault take Shiny Seeds too, but
  the Seed Maker always makes plain seeds.
- In crossbreeding it counts as its plain self, so a Shiny Sunroot and an Emberroot still make
  Glowroot, with a better chance that it comes up shiny.

Players within 32 blocks see a message when a shiny hybrid sprouts, and the Farmer's Almanac
lists the shiny forms they have seen ("Shiny hybrids seen: 2 of 6") and says on each hybrid's page
whether they have seen its shiny form.

**Crosses are data.** Each cross is a recipe of type `reikosfarming:crossbreeding` in
`data/<namespace>/recipe/`, so a data pack can add more:

```json
{
  "type": "reikosfarming:crossbreeding",
  "parents": ["minecraft:wheat", "minecraft:carrots"],
  "result": "reikosfarming:sunroot_crop"
}
```

A parent is a crop block ID or a block tag (`"#namespace:tag"`), in either order. The result
must be a crop block. A cross that uses another mod's crops should carry a
`neoforge:mod_loaded` condition, like the HarvestCraft Moonberry cross does.

### Hybrid dishes

Eight dishes cooked from the hybrid crops. With **HarvestCraft 2's Food Core** installed they're
made the HarvestCraft way: shapeless, with its cookware (which stays in the grid) and its pantry
items. Without it, each has a plain recipe of vanilla ingredients instead. Only one of the two
loads, so the recipe book never shows both. Recipes unlock once you have the hybrid.

| Dish | With HarvestCraft's Food Core | Without it | Food |
|---|---|---|---|
| Baked Butterspud | furnace, smoker or campfire, either way | | 6 (0.6) |
| Butterspud Mash | mixing bowl, 2 Butterspud, butter | 2 Butterspud, milk bucket or butter | 8 (0.7) |
| Sunroot Soup | pot, 2 Sunroot, stock | 2 Sunroot, water bucket | 8 (0.6) |
| Rosy Hash Browns | skillet, 2 Rosy Spud, cooking oil | 2 Rosy Spud, egg | 7 (0.7) |
| Emberroot Chili | pot, 2 Emberroot, cooked beef | 2 Emberroot, cooked beef | 10 (0.8) and 30 s of fire resistance |
| Glowroot Tea | pot, Glowroot, sugar, water | Glowroot, sugar, water bucket | 2 (0.4) and 3 min of night vision; drunk, and drinkable when full |
| Moonberry Pie | bakeware, 2 Moonberry, sugar, dough | 2 Moonberry, sugar, egg, wheat | 8 (0.3) |
| Hybrid Harvest Stew | pot, Sunroot, Butterspud, Rosy Spud, Emberroot, stock | the four hybrids, water bucket | 12 (0.9) |

Buckets come back empty. The hybrids are matched by their `c:crops/<name>` tags, and the
HarvestCraft pantry items by HarvestCraft's own tags (`c:butter`, `c:stock`, `c:cookingoil`,
`c:cookedbeef`, `c:sugar`, `c:dough`, `c:water`). The soups, stew and chili are in
`c:foods/soup`, the pie in `c:foods/pie`, the tea in `c:drinks`, and the rest in `c:foods`.

### Seed Drill

A hand-pushed planter for sowing big fields before you have a tractor. It sows **three rows** of
farmland at a time as you walk it forward, the same way the tractor's Seeder does.

- **Right-click the ground** with it to stand it there, facing the way you look.
- **Right-click it** to take hold of the handles: it stays in front of you and turns with you, and
  sows the empty farmland it rolls over from the seeds in its box. It only sows going forward, and
  skips spots where something is already growing. Right-click it again to let go; it also lets go
  if you ride, fly, teleport or leave.
- **Sneak and right-click** it to open its seed box (9 slots). It takes the same seeds as a Seed
  Bag, in any mix, and uses the first that grow on the spot. You can see the seeds in the box from
  outside. A hopper pointing into it fills it.
- **Hit it** to pick it up. It keeps its seeds, listed in its tooltip.
- Recipe: a stick at each top corner, planks either side of a barrel, and an iron ingot at each
  bottom corner (`S S` / `PBP` / `I I`), unlocked by a Seed Bag or wheat seeds.

### Wheelbarrow

A hand-pushed cart for hauling crops, sacks and bags about the farm before you have a wagon. Its
tub holds **18 stacks** (two rows).

- **Right-click the ground** with it to stand it there, facing the way you look. **Right-click it**
  to take hold of the handles: it rolls along in front of you and turns with you, as the Seed Drill
  does, and **gathers up loose items** it passes over, so it can follow the sickle down a row.
  Right-click it again to let go. Taking hold of it lets go of a Seed Drill, and the other way round.
- While holding it, **right-click with an empty hand** a chest, barrel, Produce Crate, Feeding
  Trough, Silo or anything else that holds items to **tip the load in**: as much as fits goes in,
  the rest stays in the tub. Right-click a Farm Trailer, Farm Wagon or chest minecart (entity tag
  `reikosfarming:takes_loads`) to tip it into that. With something in hand, or not holding the
  handles, chests open as usual.
- **Sneak and right-click** it to open the tub. It takes anything that may go inside other
  containers (not shulker boxes or another wheelbarrow). You can see the load in it from outside.
- **Hit it** to pick it up; it keeps its load, listed in its tooltip. A hopper under a parked
  wheelbarrow empties it, and a hopper pointing into it fills it.
- Recipe: planks at the top corners, three planks across, and a stick, an iron ingot and a stick
  (`P P` / `PPP` / `SIS`), unlocked by an iron ingot or wheat.

### Farm Tractor attachments: plow, seeder and harvester

Three attachments for the tow ball of the **Farm Tractor** from Reiko's Car Mod. Each works a
strip **three blocks wide** behind the tractor as you drive forward, once it's lowered. The
tractor takes one attachment at a time.

- **Plow**: tills the ground into farmland.
- **Seeder**: sows the empty farmland it passes over from the seeds in its seed box.
- **Harvester**: harvests and replants the ripe crops it passes over into its bin.

How they all work:

- **Hitch one** by right-clicking a Farm Tractor with it. The tractor must be one you can use
  (unlocked, yours, or you have its key) and have nothing on its tow ball. Only the Farm Tractor
  takes them.
- **Lower or raise it** from the driver's seat with **J** (*Lower/Raise Attachment or Horse Tool* in
  Controls, under Reiko's Farming). The plow can also be lowered and raised by right-clicking it.
  Each goes on raised.
- **Take it off** by sneaking and right-clicking it (it goes back into your inventory), or by
  hitting it (it drops). If the tractor is picked up or broken, the attachment drops too. A
  seeder or harvester that comes off keeps what it held, listed in the item's tooltip, and has
  it again when it's hitched back on.
- It only works going forward with someone driving: backing up or standing still does nothing.
- It respects spawn protection and claims: it won't change anything where the driver couldn't
  build.
- A trailer needs the tow ball too. Hitching one with the car mod's G key takes the attachment
  off and puts it in the driver's inventory (or drops it if there's no room).

**Plow.** Tills grass, dirt, coarse dirt, rooted dirt, paths, podzol and mycelium (the
`reikosfarming:plowable` block tag) into farmland, turning short grass, ferns and small flowers
under. It leaves crops, saplings and anything solid alone. Recipe: three iron ingots over three
iron hoes (`III` / `HHH`), unlocked by an iron hoe.

**Seeder.** Right-click it to open its seed box: nine slots that take the same seeds a Seed Bag
does (anything in `reikosfarming:seed_bag_seeds` that plants a crop, HarvestCraft's seeds
included). Lowered, it plants each empty spot it passes over with the first seeds in the box that
can grow there, one seed per spot, and leaves spots that already have something growing. It
doesn't plant anything on ground a crop can't grow on, so plow first. When the box runs dry it
says so. Recipe: planks, a hopper and planks over three iron ingots (`PHP` / `III`).

**Harvester.** Lowered, it harvests and replants every ripe crop it passes over, the same way
right-click harvesting does (any crop in `reikosfarming:right_click_harvestable`, with crop
quality), and keeps the produce in its 27-slot bin. Unripe crops are left to grow. Right-click it
to open the bin and take the crops out; nothing can be put in. When the bin has no empty slot it
stops harvesting and says so. Recipe: three iron sickles over an iron ingot, a chest and an iron
ingot (`SSS` / `ICI`).

### Hay Baler

A fourth Farm Tractor attachment, hitched, lowered and taken off like the others. It works the same
**three-block strip** behind the tractor, and makes **hay bales** (vanilla hay blocks).

- Lowered, it **cuts** short grass and ferns (`reikosfarming:baler_cuts`); tall grass and large
  ferns count twice. It also **harvests and replants** ripe wheat, and HarvestCraft's barley, oats
  and rye when they're loaded (`reikosfarming:baler_crops`). Unripe grain and other crops are left.
- Every **9** cuttings or grain make one bale. The bales go into its bale chamber (9 slots), then a
  Farm Trailer if one is hitched behind it, then the Tractor Toolbox; the spare seeds the grain
  gives go the same way. Players nearby see up to three bales riding on its chamber.
- It also picks up the **rows of hay** the [Mower](#mower-and-tedder) leaves, once they're dry, and
  their cuttings count double.
- When nothing has room for another bale it stops and says so. Right-click it to open the chamber
  and take the bales out; nothing can be put in. Taken off, it keeps what's in its chamber.
- A hay bale is worth **9 Animal Feed**: a Feeding Trough takes it as 9 feed, a Silo as 9 crops and
  a Horse Stall's manger as 9 meals (whole bales only, so none is wasted). Hoppers and pipes can
  feed bales into all three.
- Recipe: three iron ingots over shears, a piston and shears (`III` / `SPS`), unlocked by the plow
  or a hay bale.

### Bale Wrapper, Bale Stacker and haylage

Two more Farm Tractor attachments for the bales the Hay Baler makes: one wraps them into
**haylage**, the other clears them off the field in neat stacks. Hitched, switched on (lowered) and
taken off like the others. Neither takes a Wing Kit.

- **Bale Wrap** comes in rolls that wrap **8** bales each: two paper and a wax (Beeswax, honeycomb
  or a slimeball, `reikosfarming:bale_wrap_waxes`) side by side (`PWP`), white, or with black, green
  or pink dye on top for coloured wrap. Right-click a hay bale with a roll to wrap it where it stands.
- The **Bale Wrapper** runs on its own two wheels beside the tractor, on the right: a turntable
  under a satellite arm that swings the roll of film round the bale. Right-click it to load its bin
  (9 slots) with hay bales (`reikosfarming:wrappable_bales`) and rolls. Switched on with someone
  driving, it takes a bale from its bin, else a Farm Trailer it tows, else the Tractor Toolbox, wraps
  it in **2 seconds** with film from a roll in its bin (or the toolbox, or the trailer), and sets it
  down **two blocks to the right** of the tractor's line, tipped off the back of its table. The next bale waits
  on the table until there's room, so driving along leaves a neat line of bales. It says when it's out
  of bales, out of wrap, or has nowhere to put a bale down.
- A **Wrapped Bale** ferments in its wrap: in `haylageMinutes` (20, one Minecraft day), in four
  stages, it turns into a **Haylage Bale** in the same colour, with a red spray-painted tick on top.
  Right-click one with an empty hand to see how far it's got. Broken or picked up, a bale keeps its
  colour and how far it's fermented.
- A Haylage Bale is a hay bale (`reikosfarming:haylage_bales` is in `reikosfarming:hay_bales`), and
  worth **12 Animal Feed** where hay is worth 9: a Feeding Trough takes it as 12 feed, a Silo as 12
  crops and a Horse Stall's manger as 12 meals. Bales break a fall like hay, and compost like it.
- The **Bale Stacker** is a flat bed with a chain loader on its right that reaches down beside the
  tractor. Lowered and driven along a line of bales so they pass **two blocks to the right** (where
  the wrapper puts them), it lifts them onto its bed one at a time
  (`reikosfarming:stacker_bales`: hay and straw bales, wrapped bales and haylage), but never a bale
  out of a stack. Once it holds **12**, it tips its bed up and stands them on the ground behind it in
  a neat stack, **two by two and three high**, squared to the way it's heading. The front-loader key
  (B, when the tractor has no Front Loader, Snow Plow or Grain Cart) sets down what it carries early,
  as a shorter stack. It needs open, level ground behind it, and says so when there's none. Taken
  off, it keeps the bales on its bed.
- Recipes: Bale Wrapper `IPI` / `BSB` / `T T` (iron ingots, a piston, iron bars, a smooth stone slab
  and two of Reiko's Car Mod's tires); Bale Stacker `I I` / `BPB` / `T T`.

### Mower and Tedder

Two Farm Tractor attachments for making hay the proper way: **mow** the grass, let it **dry** in the
field, **turn** or **rake** it, then pick it up with the Hay Baler. Hitched, lowered (with the
attachment key) and taken off like the others, each works a **five-row strip** behind the tractor,
seven with a Wing Kit.

- **Mower**: its knife discs cut short grass and ferns, and tall ones (`reikosfarming:mower_cuts`,
  the same as the baler's), and lay each one down where it stood as a **Row of Hay**: a tuft makes a
  row of one cutting, a tall one a row of two. It leaves crops and flowers alone. Its discs spin under
  the hood while it's down and running.
- **Rows of hay** dry while it's light out, from fresh green through wilted and curing to **golden
  hay**: six minutes of daylight by default (`hayDryingMinutes`), and nothing at night. **Rain**
  soaks a row and knocks it back a stage, once a shower; a wet row drips, and dries off before it
  dries any further. Rows have no item: breaking one drops nothing, water washes them away, and dry
  hay burns like grass.
- **Tedder**: lowered over the rows, its four rotors of spring tines shake them out loose, so they
  dry **twice as fast** (drawn with gaps between the strands), and shake a wet row dry again.
  Right-click it to switch to **raking**: its windrow board drops, and it throws every row it passes
  in to its middle, laying them in **one thick windrow** of up to 16 cuttings a block (drawn as a
  heaped mound). A windrow dries only as fast as the greenest row raked into it. Right-click again to
  go back to tedding.
- The **Hay Baler** picks up rows of hay once they're **dry**, and cured hay packs **twice as
  tight** as grass baled green: each cutting in a dry row counts two towards a bale, so mown hay
  makes twice the bales. Rows that are still green are left to dry, and it says so once.
- Recipes: the Mower is three iron ingots over shears, a grindstone and shears (`III` / `SGS`),
  unlocked by the Hay Baler or a hay bale; the Tedder is three iron ingots over iron bars, a Reiko's
  Car Mod Tire and iron bars (`III` / `BTB`).

### Combine

A Farm Tractor attachment that harvests grain like a real combine: it **cuts, threshes and bags** it
in one pass. Hitched, lowered and taken off like the others, it works a **five-row strip** behind
the tractor (seven with a Wing Kit), and its reel turns, its auger spins and its straw spreader
throws chopped straw out of the back as it goes.

- Lowered, it **harvests and replants** ripe wheat, rye, barley, oats, spelt, rice and sorghum (and
  HarvestCraft's barley, oats, rye, rice, sorghum, millet, quinoa and amaranth when they're loaded),
  `reikosfarming:combine_crops`. Unripe grain and other crops are left.
- **Grain Sacks**: right-click the combine with empty sacks to load them onto its bagging platform
  (two rows of nine). The grain goes into the sacks, **256 to a sack**, and each sack holds **one
  grain of one quality**: plain, bronze, silver and gold wheat go into sacks of their own, so the
  quality the field rolled carries on to the Grain Mill, the flour and the bread. Players nearby see
  the filled sacks standing on the platform.
- The spare seeds, and grain with no sack left to go in, go loose on the platform, then a Farm
  Trailer hitched behind, then the Tractor Toolbox. When nothing has room it stops and says so.
  Right-click it to open the platform and take the sacks off.
- A **Grain Sack** in your hand: right-click to take a stack out, or sneak-right-click a chest,
  barrel or anything with an inventory to pour it in. A filled sack is named for what's in it
  ("Sack of Wheat") and shows its quality star; empty sacks stack to 16.
  Which grains go in sacks: `reikosfarming:sack_grains`.
- Recipes: three iron sickles over steel, a piston and steel, over steel, a chest and steel
  (`SSS` / `TPT` / `TCT`), unlocked by the Hay Baler or steel; Grain Sacks are four cloth and a
  string (`C C` / `CSC`), two at a time.

### Sprayer Boom

A Farm Tractor attachment that sprays a **nine-row strip** behind the tractor (thirteen with a
Wing Kit), hitched, lowered and taken off like the others. Its long boom folds up beside the tank
when it's raised, for the road, and sight gauges down the tank's sides show what's in it and how much.

- Its tank holds **8 buckets** of one of:
  - **water**: wets farmland and gives the crops on it a chance to grow, like a watering can (5 mB a block);
  - **[Compost Tea](#compost-tea)**: works Growth Fertilizer into farmland that needs feeding
    (20 mB a block, as from a sprinkler);
  - **Crop Spray**: cures blight and pests and keeps crops safe for a day, like the hand Sprayer
    (2 mB a crop);
  - **Growth, Quality or Yield Fertilizer**: works that fertilizer into the farmland (25 mB a block).
- Fill it by right-clicking it with a bucket of water or tea, a bottle of Crop Spray (250 mB) or
  Fertilizer bags (250 mB each, as many as fit). An empty bucket takes water or tea back out, or
  flushes anything else away. Other mods' pipes and pumps can fill it with water or tea.
- **Parked** beside a [Water Tower](#water-tower), Rain Collector, Compost Tea Brewer, Irrigation
  Pipe or pond, it fills itself with water or tea, a bucket a second.
- When it runs dry it tops up with more of the same from the Tractor Toolbox, then the Farm
  Trailer, giving back the empty buckets and bottles. Each block is sprayed once a pass.
- Taken off, it keeps what's in its tank, shown in its tooltip.
- Recipe: Irrigation Pipe, Sprayer, Irrigation Pipe over iron, a cauldron and iron (`PSP` / `ICI`),
  unlocked by the plow or the Sprayer.

### Rotary Tiller

A Farm Tractor attachment with a rotor of L-shaped steel tines under a wide red hood, spun by the
tractor's power take-off. It's hitched, lowered and taken off like the others, and works a
**five-row strip** behind the tractor (**seven** with a Wing Kit), wider than the plow's.

- Lowered, it **tills** grass, dirt and the rest of the plow's ground (`reikosfarming:plowable`) into
  farmland, chewing short and tall grass, ferns and small flowers under. Bare farmland it passes over
  is **worked over again**. It never touches crops, saplings or the farmland under them.
- Now and then the rotor turns up an **Earthworm**, as tilling with a hoe does (twice as often in the
  rain). Worms go into a Farm Trailer behind it, then the Tractor Toolbox, else they drop behind.
- **Compost hopper**: right-click the tiller to open its nine slots, or right-click it with compost
  to tip it straight in. As it tills, it **mixes the compost into every block of farmland** it works
  that wants it, new and old:
  - **Vermicompost** makes the soil **rich**, as it does spread by hand;
  - the Compost Bin's **Fertilizer** and barn **Manure** feed hungry farmland **Growth Fertilizer**,
    as Compost Tea does (farmland with Quality or Yield Fertilizer is left as it is);
  - **Growth, Quality or Yield Fertilizer** goes in as it does by hand, in place of any other.
  Vermicompost and a fertilizer stack, so with both in the hopper each block gets one of each. Each
  item covers **nine blocks**, the 3×3 a handful covers by hand; Manure, not yet rotted down, three.
  With several fertilizers in the hopper it uses the first that the soil wants.
- When the hopper runs dry it takes compost from the Tractor Toolbox, then the Farm Trailer, and
  says so once it has none left (it keeps tilling). Players nearby see the compost heaped in its
  hopper, the rotor spinning while it's down and soil flying off the back of the hood.
- Taken off, it keeps its hopper, and any compost already in its rotor, on the item.
- Recipe: an iron ingot, a hopper and an iron ingot over an iron hoe, a piston and an iron hoe
  (`IHI` / `OPO`), unlocked by the plow or Vermicompost.

### Stony ground and the Stone Picker

- Breaking new ground turns up **field stones** now and then: plowing, rotary tilling or hoeing
  grass or dirt into farmland lays one to three stones on it (`fieldStoneChance`, 8% a block), three
  times as often in hills, mountains and stony shores (`reikosfarming:stony_ground`).
- Nothing grows under them, and **crops next to one grow at half pace** (`stonyGroundGrowth`) until
  it's picked off. Break them by hand for a **Field Stone** each.
- **Stone Picker**: a Farm Tractor attachment with a reel of iron tines in front of a red bin on two
  wheels. It's hitched, lowered and taken off like the others, and picks up the stones in a
  **three-row strip** (five with a Wing Kit). The stones go into its 18-slot bin, then into a Farm
  Trailer behind it, then the Tractor Toolbox; it says so when they're all full. Right-click it to
  empty its bin. Players nearby see the stones heap up in the bin and the reel turning.
- **Fieldstone**: four Field Stones make a block of dry-laid Fieldstone, with stairs, slabs and
  walls in the crafting grid or a stonecutter. It also makes stone tools and furnaces, like
  cobblestone.
- Recipe: three iron bars over an iron ingot, a chest and an iron ingot (`BBB` / `ICI`), unlocked by
  the plow or a Field Stone.

### Hedge Cutter, Mulch and Kindling

A Farm Tractor attachment for hedgerows and field edges: an orange headstock on the drawbar with a
slewing post, and a jointed arm that reaches up and out to the side to hang an upright **flail
head** beside the tractor. It's hitched, lowered and taken off like the others.

- Lowered, and driven along a hedgerow, its flail trims a strip **two and three blocks out to the
  right** of the tractor (two to four with a Wing Kit's second head), from the ground up to **three
  blocks high**:
  - a **hedge** that has grown out since it was last cut (in blossom or berry) is cut back to leaf,
    as shears leave it, and its ripe berries or an elder's flowers are knocked off and kept;
  - **grass, ferns and vines** on the verge (`reikosfarming:hedge_cutter_greens`) and **dead
    bushes** (`reikosfarming:hedge_cutter_brush`) are cut down;
  - **leaves of trees** hanging over the edge are cut back (`hedgeCutterTrimsTrees`); leaves a
    player placed are never cut. Crops, flowers, saplings and young hedge whips are left alone.
- Right-click the cutter to **swing its arm round** behind to the tractor's left, and back.
- The clippings come out as **Mulch** and **Kindling** (loot tables
  `reikosfarming:gameplay/hedge_cutter/<hedge|leaves|greens|brush>`): a grown-out hedge gives two
  Mulch and a Kindling or two, a block of leaves a Mulch (sometimes a Kindling), grass and vines
  half a Mulch, a dead bush a Kindling or two. They go into a Farm Trailer behind it, then the
  Tractor Toolbox, else they drop at the foot of the hedge.
- Players nearby see the flails spinning while it's down, and the arm fold up when it's raised.
- **Mulch**: right-click farmland (or a crop on it), or let a dispenser do it, to mulch the 3×3
  around. Mulched farmland **keeps moist with no water near it** for three harvests
  (`mulchHarvests`); each ripe harvest of the crop on it uses one up, and the soil report shows how
  many are left. It composts (and feeds a Worm Composter), smoulders in a Bee Smoker, and two with
  two Coarse Dirt dig two Mulch Basins.
- **Kindling** burns in a furnace (one item) and a Stone Hearth Oven, smoulders in a Bee Smoker,
  and four char into a charcoal in a Charcoal Kiln.
- Recipe: two iron ingots and shears over an iron ingot, a piston and shears (`IIS` / `IPS`),
  unlocked by the plow or a hedge whip.

### Farm Tractor upgrades: Front Tank, Tractor Toolbox and Wing Kit

Upgrades for the **Farm Tractor** itself. Fit one by right-clicking the tractor with it (a tractor
you can use, as for attachments). A tractor takes one of each, whatever's on its tow ball. Take
one off by sneaking and right-clicking it, or by hitting it; if the tractor is picked up or
broken, it drops. Either keeps its fuel or what it held, listed in its tooltip.

**Front Tank.** Sits on a frame in front of the tractor's nose and carries **8 more buckets of
diesel**. Pour fuel into it by right-clicking it with a bucket (or any tank item) of the tractor's
fuel; once the tractor's own tank is full, fuel poured into the tractor goes into the front tank
too (where the car mod allows bucket fueling). Other mods' fluid tools and pipes can fill it as
well. Every second it checks the tractor's tank, and when a tenth of it or more is empty it tops
it up. Right-click it with anything else to read its gauge; the sight glass on its front shows
the level too. It adds to the car mod's Extended Fuel Tank kit from the Tuning Bench. Recipe: an
iron ingot, a bucket and an iron ingot over three iron ingots (`IBI` / `III`).

**Tractor Toolbox.** A lidded box behind the seat with **27 slots** for anything (except things
that can't go inside other containers, like shulker boxes or another toolbox). Open it by
right-clicking it, or by sneaking and right-clicking the tractor with an empty hand, as with other
vehicles' trunks in the car mod. It works with the attachments: a **harvester** whose bin is
full carries on into the toolbox, and a **seeder** whose box runs dry sows seeds kept in the
toolbox. Recipe: three iron ingots over an iron ingot, a chest and an iron ingot (`III` / `ICI`).

**Wing Kit.** A pair of folding wings for an attachment, each a block more of toolbar with one
more row of blades, openers or cutter. Right-click a hitched plow, seeder or harvester with it (or
the tractor it's on) to bolt them on, and it works a strip **five blocks wide** instead of three.
On a [Sprayer Boom](#sprayer-boom) they reach out to **thirteen rows**, and on a [Rotary
Tiller](#rotary-tiller) to **seven**. The wings fold up when the attachment is raised, for the road. They stay on the attachment when
it comes off, shown in its tooltip. Recipe: three iron ingots over two iron hoes (`III` / `H H`).

### Farm Tractor roof upgrades: Work Lights and Tractor Cab

The car mod's Farm Tractor already has headlights for the road and a sunshade roof. These two go
with them, fitted the same way as the other upgrades (right-click the tractor; sneak-right-click
or hit to take off). A tractor takes one of each.

**Work Lights.** A bar of four lamps on the back of the roof that light the field **behind the
tractor and to each side**, where the plow, seeder or harvester is working. They come on in the
dark while the engine runs (when the car mod's real headlights are on in its config), and the
light moves with the tractor and goes out behind it. Right-click them to switch them off or on.
Recipe: three of the car mod's Car Lights over an iron ingot, redstone and an iron ingot
(`LLL` / `IRI`).

**Tractor Cab.** Glass all round the seat, under the roof: a windscreen with a wiper, a door each
side and a back window. **Rain and snow stop at the roof**, and the driver **stays dry**: the
game doesn't count them as out in the rain. Inside, the rain sounds muffled. Recipe: four of the car mod's
Car Windows between four iron ingots (`IWI` / `W W` / `IWI`).

### Farm Tractor Front Loader

A pair of loader arms on posts beside the seat, with a steel bucket three blocks wide reaching
past the tractor's nose (and past a Front Tank, so the two fit together). It moves dirt, gravel,
sand, clay, mud, snow and hay bales about the farm. Fit it like the other upgrades: right-click a
Farm Tractor with it; sneak-right-click the bucket or hit it to take it off. It keeps its load.

- From the seat, **B** (or the key you choose under Controls) works it. With the bucket **down**,
  drive forward into a pile and it **scoops it up**, three blocks wide and two high from the
  wheels up, until it holds **27 blocks**. Grass, paths and farmland come up as plain dirt. It
  never digs below the wheels, only scoops going forward, and only with someone driving.
  What it scoops is the block tag `reikosfarming:loader_scoops` (`loader_scoops_as_dirt` for the
  ones that come up as dirt).
- **B** raises the bucket. With a load in a raised bucket, **B tips it out** in front: into a cart
  that takes loads (a Farm Trailer, Farm Wagon, Wheelbarrow or chest minecart), or a block that
  holds items (a chest, a Feeding Trough, which takes the hay bales as feed, a Silo, a stall's
  manger), or else **onto the ground**, three blocks wide and three deep, filling holes and the
  lowest spots first and heaping up to three blocks high. Pressed again, the empty bucket goes down.
- **Right-click the bucket** to see what's in it and take things out by hand.
- Recipe: iron ingots at the top corners, pistons below them, and an iron ingot, a cauldron and an
  iron ingot (`I I` / `P P` / `ICI`), unlocked by a plow or a Front Tank.

### Farm Tractor Snow Plow

An orange blade three blocks wide on a push frame bolted to the tractor's nose, set at an angle so
the snow it pushes slides off one end. It goes where the Front Loader goes, so a tractor takes one
or the other (a Front Tank still fits with it). Fit it like the other upgrades: right-click a Farm
Tractor with it; sneak-right-click the blade or hit it to take it off.

- From the seat, **B** (the Front Loader's key, or the one you choose under Controls) lowers and
  raises the blade. With it **down**, driving forward pushes **fallen snow and powder snow** off a
  strip three blocks wide (at the wheels and a block above, and a drift deep enough to drive on
  top of) into a **bank** beside the strip, up to two blocks high. Where the bank's full or can't
  go (a wall, water) the blade pushes the snow along until there's room. It never touches anything
  but snow (block tag `reikosfarming:snow_plow_clears`); snow blocks you've built are left alone.
- It throws to the **right**; **right-click the blade** to angle it to throw to the **left**
  (and back), to keep a road's bank on its verge whichever way you drive.
- Snow on a road costs Reiko's Car Mod's cars nearly half their grip; a cleared road gives it back.
  A cleared field can be plowed straight away.
- Recipe: orange dye either side of a piston over a curved blade of iron (`OPO` / `I I` / `III`),
  unlocked by a plow, a Front Tank or a snowball.

### Farm Trailer

A trailer for the **Farm Tractor**, to haul crops and crates to and from the fields.
It holds **54 stacks**, as much as a double chest.

- **Hitch it** by right-clicking a Farm Tractor with it (one you can use). It goes on the tow ball,
  or, if the tractor has a plow, seeder or harvester on, on the hitch at the back of that, so you
  can harvest and haul at once. The car mod's own trailers need the tow ball to themselves.
- It **follows** the tractor on its own wheels, swinging out behind on turns and pushed round when
  you back up, though it never folds further than 80 degrees.
- **Right-click** it to open its bed. You can see the load heaped in it from outside: the kinds it
  carries most, piled higher as it fills.
- With a **harvester**, crops go into the harvester's bin first, then the trailer once the bin is
  full (then the Tractor Toolbox). A **seeder** whose box runs dry sows seeds from the trailer.
- **Unhitch it** by sneaking and right-clicking it, or from the driver's seat with **J** when
  there's no attachment on (J raises and lowers an attachment when there is one). It stays parked
  where it is. **Back the tractor up** to its coupler to hitch it again, slowly and in line.
- **Pick it up** by sneaking and right-clicking it while it's parked, or by hitting it. It keeps
  its load, listed in its tooltip, and has it again when it's put down. Right-click the ground with
  it to park it there.
- A **hopper** under a parked trailer empties it, and hoppers, pipes and other mods' machines can
  fill it from any side, so it can unload into a chest or a row of Produce Crates.
- Recipe: planks, a chest and planks over three iron ingots, with a car mod Tire at each back
  corner (`PCP` / `III` / `T T`), unlocked by a Tire or a plow.

### Grain Cart

A big towed cart for the **Farm Tractor**, with its own **unloading auger**, to carry grain from the
combine to the silo. Its red, hopper-bottomed bin holds **108 stacks**, twice a Farm Trailer, but only
loose crops, grain and seeds (`reikosfarming:grain_cart_loads`).

- It **hitches, follows, parks and is picked up** just like a Farm Trailer, and a tractor tows one
  or the other. Behind a harvester or **Combine**, it fills once their own bins are full.
- **Right-click** it to open its bin: two chests' worth of slots side by side, a gauge of how full it
  is, and the **auger button**.
- The auger lies folded across the front while you drive. **Swing it out** with the button, or from
  the driver's seat with **B** (the Front Loader's key) when there's no Front Loader or Snow Plow on.
  It lifts, swings round and reaches out over the **left side**, and pours the bin out of its spout,
  16 items every tenth of a second (`grainCartUnloadBatch`), into whatever is **under the spout**: a
  Farm Trailer, Farm Wagon or another cart driven alongside, or a Silo, chest, Grain Auger intake or
  anything else that takes items from above. Grain streams out of the spout as it pours.
- With nothing under the spout it **waits** rather than spill on the ground; the screen says what
  the auger's doing. Press B again to fold it.
- A **hopper** under a parked cart empties it too, as it does a trailer.
- Recipe: an iron ingot, a Grain Auger and an iron ingot, over a chest, a hopper and a chest, with a
  car mod Tire at each back corner (`IAI` / `CHC` / `T T`).

### Livestock Trailer and Loading Chute

Reiko's Car Mod already has a **Livestock Trailer**, and the **Farm Tractor** tows it: back the
tractor up to its coupler and press **G**. It carries **6 cows, 3 horses or 12 chickens**, and with
this mod also **ducks, turkeys, geese, quail and rabbits** (the car mod's `reikocars:livestock`
entity tag). Lead animals up its ramp, or move a whole pen at once with a Loading Chute.

- **The Loading Chute** goes in a pen's fence, its mouth facing out (it faces you when you place
  it). It works as fence, so animals can't slip past it.
- **Back the trailer up** to the chute's mouth, ramp first, and stop. Right-click the chute: its
  gate lifts, the trailer's ramp comes down and the pen's animals walk up the chute and into the
  trailer, one after another, until the pen is empty or the trailer is full.
- **Hold an animal's food** while you right-click to load only the animals that eat it: a carrot
  loads just the pigs, wheat the cows and sheep.
- **Sneak and right-click** with an empty hand to let the trailer's animals down the chute into the
  pen behind it.
- The pen is everything inside the fence behind the chute, up to **12 blocks** each way
  (`loadingChuteRadius`). Animals on a lead stay where they are. If the trailer drives off, the
  chute stops and shuts its gate.
- Animals in a trailer **aren't fed by Feeding Troughs**, and the Farm Dog leaves them be.
- Recipe: a fence, a fence gate and a fence over three wooden slabs (`FGF` / `SSS`), unlocked by a
  Feeding Trough or a fence gate.

### Blacksmith's Forge

A brick hearth with a bellows and a chimney, for working metal: steel, horseshoes, heavy-duty tractor
parts and mending tools.

- **Fuel**: coal or charcoal (`reikosfarming:forge_fuels`). It only burns while it has work. Coal
  brings it to **forging heat**; charcoal (a hot fuel, like in the Canning Stove and Bakery Oven)
  brings it to a **white heat**, where the work goes **twice as fast**. Metal can be worked from
  half heat; the gauge on its screen shows how hot it is. **Sneak-right-click** it to work the
  bellows for a quick burst of heat.
- **Forging** (the `reikosfarming:forging` recipe type: one or two ingredients, in either slot):
  - an iron ingot and a coal or charcoal make a **Steel Ingot** (in `c:ingots/steel`, so other
    mods' steel works too);
  - two ingots make a set of **horseshoes**: iron, steel or gold;
  - Reiko's Car Mod's spares with steel make **forged tractor parts**: a tire and 2 steel make
    **Steel-Belted Tires**, engine parts and 3 steel a **Forged Crankshaft**, brake pads and 2 steel
    **Hardened Brake Drums**, a body panel and 4 steel a **Steel Grille Guard**.
- **Mending**: a damaged tool or piece of armour with its own repair material (an iron ingot for
  iron, a diamond for diamond, and so on) is mended a quarter of the way (`forgeRepairShare`) for
  each one, without an anvil's cost in experience. Shears, flint and steel and the Ice Saw mend with
  iron. A mended tool moves to the output once it's whole.
- **Hoppers and pipes** put metal in from above and fuel from the sides, and take the work out
  below. Comparators read the output.
- Recipe: iron, leather and iron over bricks, a campfire and bricks, over three bricks (`ILI` /
  `BCB` / `BBB`).

#### Horseshoes

Right-click a **tame horse, donkey or mule** with horseshoes to shoe it (`reikosfarming:shoeable`).

| Shoes | Speed | Last about |
|---|---|---|
| Iron | +10% | 24,000 blocks |
| Steel | +15% | 64,000 blocks |
| Golden | +20% | 8,000 blocks |

- Shoes wear as the horse travels (ridden, pulling a Farm Wagon or on its own) and come off when
  they're worn through, which the rider is told. Getting on says how worn they are. They stack with
  the Horse Stall's happy-horse bonus. `horseshoeWear` sets how fast they wear (0: never).
- A set of the same kind won't go on over shoes that are less than a quarter worn; a different kind
  replaces them.

#### Forged tractor parts

Right-click a **Farm Tractor** with a forged part to fit it. Each one **halves the wear** on its part
of the tractor (`forgedPartWear`): Steel-Belted Tires the tires, the Forged Crankshaft the engine,
Hardened Brake Drums the brakes and the Steel Grille Guard the body. A tractor takes one of each.
They stay on until the tractor is picked up or wrecked, and then drop.

### Farm Wagon

A horse-drawn wagon for hauling crops and crates before you have a tractor. It holds **27 stacks**,
as much as a chest.

- **Hitch it** by riding a horse up to it and right-clicking it, or by leading a horse on a lead up
  to it. Or right-click a horse with the wagon in hand to put it straight into the shafts. Horses,
  donkeys, mules, camels, and skeleton and zombie horses can pull it (`reikosfarming:wagon_pullers`).
- It **follows** the horse on four wheels: the front axle and shafts turn with the horse and the
  bed swings round behind, so it takes bends the way a real wagon does. A horse in the shafts that
  nobody rides or leads stands still and waits.
- **Right-click** it to open its bed; the load shows heaped in it from outside.
- **Unhitch it** by sneaking and right-clicking it. It stays parked where it is; it also comes
  loose if the horse is led away too far or is gone.
- **Pick it up** by sneaking and right-clicking it while it's parked, or by hitting it. It keeps
  its load, listed in its tooltip. Right-click the ground with it to park it there.
- A **hopper** under a parked wagon empties it, and hoppers and pipes can fill it from any side.
- Recipe: planks, a chest and planks over planks, with a stick at each bottom corner around a lead
  (`PCP` / `PPP` / `SLS`), unlocked by a lead or a saddle.

### Horse Plough

A walking plough a horse pulls, to break ground into farmland before you have a tractor: an ash
beam over a little gauge wheel, a coulter, an iron share with a polished mouldboard that turns the
soil over to the right, two long handles, and a whippletree for the traces.

- **Hitch it** by riding a horse up to its nose and right-clicking it, or by leading a horse on a
  lead up to it. Or right-click a horse with the plough in hand to hitch it straight on. Horses,
  donkeys, mules, camels, and skeleton and zombie horses can pull it, once they're grown
  (`reikosfarming:plough_pullers`, which holds `reikosfarming:wagon_pullers`). An animal pulls a
  plough or a Farm Wagon, not both.
- It comes along **tipped up on its side**, so it doesn't plough up the way to the field, and
  follows the horse on its traces, swinging in behind it round a bend. A horse at the plough that
  nobody rides or leads stands still and waits.
- **Right-click** it, or press the tractor attachment key (**J**) in the saddle, to set the share
  in the ground; do it again to tip it back up.
- With the share in, going **forward** with someone riding or leading the horse, it ploughs a
  strip **two rows** wide (`horsePloughWidth`, 1 to 3): the row it's in and the row to its right,
  where the mouldboard throws the soil (at 3, the row to its left too). Grass, dirt, coarse and
  rooted dirt, podzol, mycelium and paths (`reikosfarming:plowable`) become farmland, with grass and
  flowers ploughed under; crops and anything else in the way are left alone, and so is claimed or
  spawn-protected ground. Like any new ground, it turns up field stones now and then.
- The horse **leans into the traces**: it walks 30% slower with the share in the ground
  (`horsePloughDrag`), and gets hungry twice as fast. A Harness makes up 25% of that.
- **The share wears** a little for every block it ploughs (`horsePloughWear`), 1024 blocks from
  new, shown as the plough item's durability. Worn blunt, it stops ploughing until it's mended with
  iron ingots at an anvil or a Blacksmith's Forge. Unbreaking and Mending go on it from a book.
- **Unhitch it** by sneaking and right-clicking it; **pick it up** by sneaking and right-clicking
  it again, or by hitting it. It keeps its wear. Right-click the ground with it to set it down there.
- Recipe: two sticks (the handles) at the top left, two planks (the beam) to their right, over two
  iron ingots and a lead (`S  ` / `SPP` / `IIL`), unlocked by a lead, a saddle or a Farm Wagon.

### Horse Harrow

A spike-tooth harrow to drag over ploughed ground behind the [Horse Plough](#horse-plough): two
square sections of ash bars bristling with iron tines, a lever on each, hung on chains from a draw
bar and a whippletree.

- **Hitch it, drive it and pick it up** just like the Horse Plough: ride or lead a horse, donkey,
  mule or camel up to it and right-click it, or right-click the animal with the harrow in hand.
  Sneak-right-click unhitches it, and again picks it up. An animal pulls one horse tool, or a Farm
  Wagon, at a time.
- **Right-click** it, or press **J** in the saddle, to stand the tines up to bite; do it again to
  lay them back, and it rides over the ground on its bars.
- With the tines down, going **forward** with someone riding or leading the animal, it harrows a
  strip **three rows** wide (`horseHarrowWidth`, 1 to 5): bare farmland, with nothing sown in it
  yet, has its clods broken up into a **fine seedbed**. Crops already growing, and claimed or
  spawn-protected ground, it rides over.
- **A fine seedbed** gives the crop sown in it a head start: whenever it would miss a growth tick,
  it has a 20% chance (`seedbedGrowthChance`) to grow anyway. It lasts until that crop is
  harvested ripe. Right-click the farmland with an empty hand and the soil report says
  *Harrowed to a fine seedbed*.
- It's hard work: the animal walks 15% slower (`horseHarrowDrag`) and gets hungry twice as fast. A
  Harness makes up 25% of that.
- Recipe: a stick, a lead and a stick over three planks, over two iron ingots (`SLS` / `PPP` /
  `I I`), unlocked by a lead or a Horse Plough.

### Horse Seeder

A grain drill a horse pulls, to sow a field the size the plough and harrow can make: a red seed
box with its lid propped open between two tall iron-tyred wheels, three seed tubes down to the hoe
openers, and a drag chain behind that covers the seed.

- **Hitch, drive, raise and lower it** like the Horse Plough and Harrow. Raised (as it comes),
  its openers are lifted clear of the ground.
- **Fill it** by right-clicking it with seeds, hitched or parked, or with a hopper pointing into
  it. Parked, right-click it with anything else to open its **seed box**: 18 slots, any mix of
  the seeds a Seed Bag or the tractor's Seeder takes. The seeds show in the open box.
- With the openers down, going **forward** with someone riding or leading the animal, it sows the
  empty farmland it passes over **three rows** at a time (`horseSeederWidth`, 1 to 5), each with
  the first seeds in the box that will grow there. Select seed sows as it does from a Seed Drill.
  An empty seeder says so once and sows nothing.
- It rolls along on its wheels, so it's light work: the animal walks 10% slower
  (`horseSeederDrag`) and doesn't get any hungrier.
- Picked up, it **keeps its seeds** in the item, listed in its tooltip.
- Recipe: planks, a barrel and planks over a stick, a lead and a stick, over two iron ingots
  (`PBP` / `SLS` / `I I`), unlocked by a lead, a Horse Plough or a Seed Drill.

### Horse Stall

A manger with a brush hook and a name plate, for the back wall of a horse's stall.

- A **tame, grown horse, donkey or mule** within 3 blocks (`stallRadius`) moves in, one to a stall.
  It stays in its stall; ridden or led away it's free, and once it's back within 16 blocks it walks
  home. Its name shows on the plate. Foals and llamas don't move in.
- **The manger** holds 64 meals. Fill it by right-clicking with hay bales (9 meals each), Animal
  Feed or wheat (1 each), or with a hopper or pipe. The horse eats a meal whenever it isn't well
  fed (with animal care off, whenever it's hurt), and a meal heals a hurt horse a little.
- **The brush**: right-click with a Grooming Brush to hang it on the hook. It brushes the horse
  once a day, wearing the brush a little each time.
- **Right-click** with an empty hand to see how the horse is doing, its speed in blocks per second,
  its jump height and health, and what's in the manger. Sneak-right-click takes the brush down,
  or with no brush, moves the horse out. Broken, the stall drops its brush and what's in the
  manger, and the horse is free. Comparators read how full the manger is.
- **Horses are farm animals now** (see animal care): they get hungry, a stall cheers them up, and a
  happy horse runs **5% faster** (very happy, **10%**), ridden or pulling a Farm Wagon. A hungry
  tame horse eats wheat, apples, sugar or hay from your hand even at full health.
- **Stable-bred foals**: when either parent lives at a stall, the foal's speed is the better of
  two rolls, plus a little for each happy parent, never past the fastest a vanilla horse can be.
  It tells the breeder how fast the foal is.
- Recipe: three wooden fences over planks, a hay bale and planks, over two planks (`FFF` / `PHP` /
  `P P`), unlocked by a saddle or a hay bale.

### Pack animals: donkeys and mules

- **Saddlebags**: right-click a tamed, grown donkey or mule with them to buckle them on, 18 slots
  instead of a chest's 15. Sneak and right-click it with an empty hand to look inside, or with
  shears to take them off, still packed (their tooltip lists what's in them). Hoppers and pipes
  reach into them, and a donkey that dies drops them with everything still inside. A donkey with a
  chest can't take bags, and one with bags won't take a chest.
- While it's **led** (on a lead, in a pack string or ridden), a donkey or mule in saddlebags picks
  up the harvest it walks over: crops, seeds, fruit, vegetables, berries, mushrooms, eggs, feathers,
  leather and wool (`reikosfarming:saddlebag_pickup`, `saddlebagPickup`). Tied to a fence post, it
  doesn't.
- **Pack strings**: while you lead a donkey or mule, right-click another with a lead to tie it on
  behind, nose to tail, up to 6 in a string (`packStringLength`). Each follows the one in front.
  Shears cut one loose; the ones behind stay tied to it.
- Donkeys and mules walk a [Mill Sweep](#mill-sweep) round too.
- Recipe: leather, rope and leather over leather and leather (`LRL` / `L L`).

### Room for every animal

A biome only has room for so many animals, and new land grows as many herds with this mod as without it. More kinds
of wild animals therefore don't make the country more crowded (shores, rivers and bare peaks, empty in vanilla, get
some of their own, but fewer than the plains have). They would leave fewer cows, sheep and pigs to find, though, so
the common animals keep their place, whatever else moves in.

- **Two in five** herds on land are still the common ones, in every biome that has them: cows, sheep, pigs, chickens,
  goats, horses and donkeys, armadillos in dry country, turtles on beaches and polar bears on the ice. Squid keep the
  same share of the big sea animals, and cod and salmon of the fish.
- Where they were rarer than that without this mod, they stay just as rare, and no biome gets an animal it
  didn't have.
- `commonAnimalShare` (0.4) sets the share; 0 leaves it all to chance. It takes effect when the world is loaded
  again, for land you haven't been to yet and for animals that turn up later.
- For data packs: the entity type tag `reikosfarming:common_animals` lists them, and the biome modifier
  `reikosfarming:common_animals` does the work after every other mod has added its animals.

## Working with Pam's HarvestCraft 2

HarvestCraft 2 for 1.21.1 NeoForge comes as four separate mods. All four are declared as
**optional** dependencies, so players can install any mix of them, or none.

| Module | Mod ID | Version tested | Download |
|---|---|---|---|
| Food Core | `pamhc2foodcore` | 1.0.2 | [Modrinth](https://modrinth.com/mod/pams-harvestcraft-2-food-core) |
| Crops | `pamhc2crops` | 1.0.0 | [Modrinth](https://modrinth.com/mod/pams-harvestcraft-2-crops) |
| Trees | `pamhc2trees` | 1.0.4 | [Modrinth](https://modrinth.com/mod/pams-harvestcraft-2-trees) |
| Food Extended | `pamhc2foodextended` | 1.0.0 | [Modrinth](https://modrinth.com/mod/pams-harvestcraft-2-food-extended) |

### In the dev environment

With `harvestcraft_in_dev=true` in `gradle.properties` (the default), Gradle downloads all four
modules from Modrinth and loads them in `runClient`, `runServer` and `runGameTestServer`. They are
never packed into this mod's jar. To test without them, set it to `false`, or run once with
`./gradlew runClient -Pharvestcraft_in_dev=false`.

### Use tags, not item IDs

The mod does not compile against HarvestCraft's code. Instead it uses the shared `c:` item tags
that HarvestCraft fills in. That keeps it working when HarvestCraft is missing, and also picks up
crops from vanilla and other farming mods that use the same tags.

| Tag | What is in it | Example from HarvestCraft |
|---|---|---|
| `c:crops`, `c:crops/<name>` | harvested crops | `c:crops/tomato` → `pamhc2crops:tomatoitem` |
| `c:seeds`, `c:seeds/<name>` | plantable seeds | `c:seeds/tomato` → `pamhc2crops:tomatoseeditem` |
| `c:fruits`, `c:fruits/<name>` | fruits (crops and trees) | `c:fruits/banana` |
| `c:vegetables`, `c:berries`, `c:nuts`, `c:grain` | groupings | `c:nuts/almond` |
| `c:tool_cuttingboard`, `c:tool_pot`, `c:tool_skillet`, `c:tool_saucepan`, `c:tool_bakeware`, `c:tool_mixingbowl`, `c:tool_juicer`, `c:tool_grinder`, `c:tool_roller` | Food Core cooking tools | `c:tool_cuttingboard` → `pamhc2foodcore:cuttingboarditem` |

Item IDs follow the pattern `pamhc2crops:<name>item` and `pamhc2crops:<name>seeditem`; crop
blocks are `pamhc2crops:pam<name>crop` and are ordinary vanilla `CropBlock`s, so anything that
handles vanilla crops handles HarvestCraft's too.

Worth knowing: HarvestCraft uses its own `c:fruits` / `c:vegetables` tags rather than NeoForge's
`c:foods/fruit` / `c:foods/vegetable`. On its own it also leaves its crop blocks out of
`minecraft:crops`, which the tag fixes above take care of.

In Java code, check before using a HarvestCraft feature:

```java
if (HarvestCraftCompat.isEnabled()) { ... }                      // any module, and not turned off in config
if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) { ... } // a specific module
```

In data files (recipes, loot modifiers, and so on), load a file only when HarvestCraft is present:

```json
{
  "neoforge:conditions": [
    { "type": "neoforge:mod_loaded", "modid": "pamhc2foodcore" }
  ],
  "type": "minecraft:crafting_shapeless",
  "ingredients": [ { "tag": "c:tool_cuttingboard" }, { "tag": "c:crops/tomato" } ],
  "result": { "id": "reikosfarming:example_item" }
}
```

## Releases

Publishing a release on GitHub runs the **Release** workflow, which builds the mod at the release's
tag and attaches the jar to the release. The jar's version number comes from `mod_version` in
`gradle.properties`, so bump it before tagging a new release.

## Sound credits

Many animals speak with real recordings: poultry, swans, pigeons and barn owls; oxen, buffalo, yaks, musk oxen, bison and the minis;
ponies and wild horses; every breed of dog and pet cat; ferrets, hamsters, guinea pigs, chinchillas and alpacas; elk, coyotes, bears,
lions, gibbons, kookaburras, loons and koalas. A few borrow the voice of a close relative (a yak's is a cow's, a chinchilla's a degu's).
They are shared under CC BY 4.0, CC BY 3.0, under CC0 or in the public domain. Everyone who recorded them is listed in
`src/main/resources/reikosfarming_sound_credits.md`, which ships inside the jar. CC BY recordings must stay credited: when one
is added, swapped or removed, change its line there too.

The wild mammals have real recordings too, from elephants and jaguars to otters, squirrels and moles. Relatives stand in here as
well: a mule deer bleats like a white-tailed deer, and a mouse is a pet rat played higher.

The frogs, reptiles, insects, crabs, fish, whales, dolphins and manatees have real recordings as well. Where nobody has shared one,
something close to it stands in: a crocodile growls like an alligator, and a gharial's snapping jaws are a ruler clapped on a table.
Animals that are silent in real life mostly are here too. Salamanders, pythons, iguanas and cleaner shrimps say nothing on their own.

Tigers, cheetahs, giraffes, gorillas, orangutans, dholes, dingoes, saigas, reindeer, red pandas, rhinos, meerkats, Tasmanian devils,
walruses and snowy owls speak with their own voices too. No free recording of about 25 other rare animals turned up, so a close
relative speaks for them (a snow leopard's voice is a tiger's, an okapi's a giraffe's); the credits say who stands in for whom.

Bongos, skunks, aardvarks, pangolins, echidnas, platypuses, sloths, jerboas, ostriches, rheas, frigatebirds and grown cassowaries have
stand-ins as well, and not always relatives: a hedgehog huffs for the pangolin, a hornbill booms for the ostrich, and a ground squirrel
played at half speed whistles for the sloth. Cassowary chicks peep with their own voices.

## Licence

Set to **All Rights Reserved** for now (`mod_license` in `gradle.properties`). Change it there,
and add a `LICENSE` file, if you want to open-source the mod.
