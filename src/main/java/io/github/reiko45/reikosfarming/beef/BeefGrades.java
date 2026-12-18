package io.github.reiko45.reikosfarming.beef;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.genetics.Genetics;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Marbled beef grades ({@link BeefGrade}). The beef a grown head of beef cattle ({@link Feedlots#BEEF_CATTLE}) gives is graded
 * by how marbled it is, which comes of:
 *
 * <ul>
 *   <li>its finish ({@link Feedlots}): up to {@value #FINISH_POINTS} points when fully finished;</li>
 *   <li>its breed ({@link Breeds#marbling}): 3 for a Wagyu, 2 for an Angus, 1 for a Hereford or a Highland;</li>
 *   <li>its mood: a point for a happy animal and two for a very happy one, but a point off for a hungry one and two off for a sick
 *       one;</li>
 *   <li>its genes ({@link Genetics}): a fifth of a point for every star of Yield.</li>
 * </ul>
 *
 * <p>{@value #SELECT_POINTS} points grade Select, {@value #CHOICE_POINTS} Choice and {@value #PRIME_POINTS} Prime; and a Wagyu
 * with {@value #A5_POINTS} grades A5, the very best. Fewer than {@value #SELECT_POINTS} is ordinary, ungraded beef.
 *
 * <p>Graded beef carries its grade as the {@code reikosfarming:beef_grade} component, with a bigger {@code minecraft:food} to
 * match, so it's more filling everywhere. The grade stays with it: cooked in a furnace, smoker, Smokehouse or over a campfire,
 * and cut on the Butchery Block into ribeye, ribs and ground meat. Villagers at a Market Stall pay more for it, and butchers buy it.
 */
public final class BeefGrades {
    /** The points a fully finished animal's finish gives its beef. */
    public static final double FINISH_POINTS = 5.0;
    /** The points each star of Yield gives. */
    public static final double YIELD_POINTS = 0.2;
    public static final double SELECT_POINTS = 2.0;
    public static final double CHOICE_POINTS = 4.0;
    public static final double PRIME_POINTS = 6.0;
    public static final double A5_POINTS = 8.5;

    /** How well marbled graded beef is. Ordinary beef has none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BeefGrade>> BEEF_GRADE =
            ModRegistries.DATA_COMPONENTS.registerComponentType("beef_grade",
                    builder -> builder.persistent(BeefGrade.CODEC).networkSynchronized(BeefGrade.STREAM_CODEC));

    /** The item model predicate raw beef and ribeye are drawn by: 0 for ordinary beef, up to 1 for A5 ({@link BeefGrade#modelValue}). */
    public static final ResourceLocation MODEL_PROPERTY = ReikosFarming.id("beef_grade");

    /** What beef cattle drop that's graded: raw and cooked beef. */
    public static final TagKey<Item> GRADED_DROPS = ItemTags.create(ReikosFarming.id("graded_beef"));

    private BeefGrades() {
    }

    static void register(IEventBus modEventBus) {
        // Last, so it grades the beef every other listener (breeds, finish) has added.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BeefGrades::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(BeefGrades::onVillagerTrades);
    }

    // ---- graded items

    /** {@code stack}'s grade, or null for ordinary beef (and everything else). */
    @Nullable
    public static BeefGrade get(ItemStack stack) {
        return stack.get(BEEF_GRADE.get());
    }

    /** A copy of {@code stack} graded {@code grade}, with the better food that goes with it. */
    public static ItemStack withGrade(ItemStack stack, BeefGrade grade) {
        ItemStack copy = stack.copy();
        copy.set(BEEF_GRADE.get(), grade);
        FoodProperties food = stack.getItem().components().get(DataComponents.FOOD);
        if (food != null) {
            copy.set(DataComponents.FOOD, betterFood(food, grade));
        }
        return copy;
    }

    public static FoodProperties betterFood(FoodProperties food, BeefGrade grade) {
        int nutrition = Math.max(food.nutrition() + grade.minExtraNutrition(), Mth.ceil(food.nutrition() * grade.foodMultiplier()));
        return new FoodProperties(nutrition, food.saturation() * grade.foodMultiplier(), food.canAlwaysEat(), food.eatSeconds(),
                food.usingConvertsTo(), food.effects());
    }

    /**
     * {@code made}, graded as {@code from} was, if {@code from} is graded beef and {@code made} is plain food made of it: a Prime
     * beef cooks into a Prime steak, and cuts into Prime ribeye. Anything else comes back as it was.
     */
    public static ItemStack carryGrade(ItemStack from, ItemStack made) {
        BeefGrade grade = get(from);
        if (grade == null || made.isEmpty() || get(made) != null || !made.getItem().components().has(DataComponents.FOOD)) {
            return made;
        }
        return withGrade(made, grade);
    }

    /** Matches beef of exactly this grade. The rest of the stack (its bigger food) is not checked. */
    public static DataComponentPredicate gradePredicate(BeefGrade grade) {
        return DataComponentPredicate.builder().expect(BEEF_GRADE.get(), grade).build();
    }

    /** How many times as much as ordinary beef villagers pay for {@code stack} at a Market Stall: 1 for anything ungraded. */
    public static double priceFactor(ItemStack stack) {
        BeefGrade grade = get(stack);
        return grade == null ? 1.0 : grade.priceFactor();
    }

    // ---- grading an animal's beef

    /** How marbled {@code animal}'s beef would be if it went to the butcher now, in points (see the class notes). */
    public static double points(Animal animal) {
        double points = Feedlots.finish(animal) / Feedlots.MAX_FINISH * FINISH_POINTS;
        points += Breeds.marbling(Breeds.breed(animal));
        points += Genetics.genes(animal).yield() * YIELD_POINTS;
        if (AnimalCare.enabled() && AnimalCare.isCaredFor(animal)) {
            points += switch (AnimalCare.produce(animal)) {
                case NONE -> -2.0;
                case GOOD -> 1.0;
                case BEST -> 2.0;
                case NORMAL -> 0.0;
            };
            if (AnimalCare.state(animal).fullness() < AnimalCare.HUNGRY) {
                points -= 1.0;
            }
        }
        return points;
    }

    /** The grade {@code animal}'s beef would be if it went to the butcher now, or null for ordinary beef. */
    @Nullable
    public static BeefGrade gradeOf(Animal animal) {
        if (!Feedlots.isBeefCattle(animal) || animal.isBaby()) {
            return null;
        }
        return grade(points(animal), Breeds.is(animal, AnimalBreed.WAGYU));
    }

    /** The grade {@code points} of marbling make, or null for ordinary beef. Only Wagyu beef grades A5. */
    @Nullable
    public static BeefGrade grade(double points, boolean wagyu) {
        if (points >= A5_POINTS && wagyu) {
            return BeefGrade.A5;
        }
        if (points >= PRIME_POINTS) {
            return BeefGrade.PRIME;
        }
        if (points >= CHOICE_POINTS) {
            return BeefGrade.CHOICE;
        }
        return points >= SELECT_POINTS ? BeefGrade.SELECT : null;
    }

    /**
     * A grown head of beef cattle gives one or two more beef for being well finished (cooked, if it was on fire), and all its beef
     * is graded.
     */
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Animal animal) || !(animal.level() instanceof ServerLevel level) || animal.isBaby()
                || !Feedlots.isBeefCattle(animal) || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            return;
        }
        int extra = Feedlots.extraBeef(animal);
        if (extra > 0) {
            boolean onFire = animal.isOnFire() || event.getDrops().stream().anyMatch(drop -> drop.getItem().is(Items.COOKED_BEEF));
            ItemEntity beef = new ItemEntity(level, animal.getX(), animal.getY(), animal.getZ(),
                    new ItemStack(onFire ? Items.COOKED_BEEF : Items.BEEF, extra));
            beef.setDefaultPickUpDelay();
            event.getDrops().add(beef);
        }
        BeefGrade grade = gradeOf(animal);
        if (grade == null) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.is(GRADED_DROPS) && get(stack) == null) {
                drop.setItem(withGrade(stack, grade));
            }
        }
    }

    // ---- butchers

    /**
     * Butchers buy graded beef: a journeyman Choice beef, an expert Prime beef and a master A5 Wagyu beef, raw or as steaks.
     */
    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != VillagerProfession.BUTCHER) {
            return;
        }
        event.getTrades().get(3).add((trader, random) -> buy(Items.BEEF, BeefGrade.CHOICE, 4, 1, 12, 10));
        event.getTrades().get(4).add((trader, random) -> buy(Items.BEEF, BeefGrade.PRIME, 2, 1, 12, 15));
        event.getTrades().get(4).add((trader, random) -> buy(Items.COOKED_BEEF, BeefGrade.PRIME, 2, 1, 12, 15));
        event.getTrades().get(5).add((trader, random) -> buy(Items.BEEF, BeefGrade.A5, 1, 2, 12, 30));
    }

    private static MerchantOffer buy(Item beef, BeefGrade grade, int count, int emeralds, int maxUses, int xp) {
        return new MerchantOffer(new ItemCost(beef.builtInRegistryHolder(), count, gradePredicate(grade)),
                new ItemStack(Items.EMERALD, emeralds), maxUses, xp, 0.05F);
    }
}
