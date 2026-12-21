package io.github.reiko45.reikosfarming.breed;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.yak.Yaks;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * The breeds of cows, chickens, sheep, pigs, goats, horses, ducks, water buffalo, yaks, alpacas, camels, turkeys, geese, guinea
 * fowl, quail, peafowl and ostriches, and what each is good at. {@link #COMMON} is an animal
 * of no particular breed, which looks and works as in vanilla.
 *
 * <p>Dairy cows give more milk (Holstein) or richer milk (Jersey); beef cows give more beef and either grow up fast
 * (Angus) or graze well (Hereford). The Wagyu's beef is the most finely marbled of all, the shaggy, long-horned Highland is hardy
 * and finishes on grass, the big white Charolais gives the most beef, and the lean, golden Limousin finishes fast on rations
 * (see {@link io.github.reiko45.reikosfarming.beef.Feedlots}). The humped zebu and the great-horned Ankole-Watusi are cattle of hot
 * lands, which never feel the heat that wears other cows down ({@link io.github.reiko45.reikosfarming.zebu.HeatStress}): the big
 * grey Brahman gives more beef, the red Gir is a dairy zebu with rich milk, the white Nelore is a hardy grazier that finishes on
 * grass, and the Watusi gets by on little. Hens lay more often (Leghorn) or lay coloured eggs (Araucana's blue, Marans' dark
 * brown); the Orpington is a big, calm table bird. Merino sheep grow more, finer wool, Suffolks are meat sheep, and a Jacob's
 * spotted fleece shears into brown wool as well as white. East Friesian, Lacaune and Awassi are dairy sheep, the only sheep that
 * give milk ({@link io.github.reiko45.reikosfarming.dairysheep.SheepMilking}).
 *
 * <p>Berkshire pigs give more pork, Tamworths are hardy foragers, Large Whites have big litters and Old Spots are calm,
 * motherly pigs whose piglets grow up fast. Saanen goats give milk more often, Nubians richer milk, Angoras grow Mohair to
 * shear and Boers are meat goats that often have twins. Clydesdales are draft horses that work hard without tiring,
 * Arabians are fast, Appaloosas jump high and Fjords are thrifty, hardy ponies. Khaki Campbell ducks lay the most eggs,
 * Pekins are big, calm table ducks, Indian Runners hunt bugs far and fast, and Muscovies don't need a swim. Call ducks are tiny,
 * loud bantams that sound the alarm at foxes and call wild ducks in ({@link io.github.reiko45.reikosfarming.swan.CallDucks}).
 *
 * <p>Murrah buffalo are India's great milkers, Mediterranean buffalo give the rich milk of buffalo mozzarella, the Carabao
 * is the swamp buffalo that ploughs the paddies, and the Jafarabadi is the heaviest buffalo of all. The Tianzhu White is a
 * pure white yak prized for its fiber, the Jiulong a big, tall yak, the Maiwa a dairy yak, and the Datong a hornless yak bred
 * to grow fast.
 *
 * <p>A Huacaya alpaca grows a dense, crimpy fleece that shears into more fiber, and a Suri long, silky locks that grow back fast;
 * the Paco-Vicuña, a cross with the wild vicuña, is always vicuña fawn and hardy. The two-humped Bactrian camel grows the most
 * hair and doesn't mind the cold, the black Majaheem is a dairy camel, the pale Mahari a fast riding camel and the Bikaneri a
 * big, hardy draft camel. A Broad Breasted White turkey is a heavy table bird that grows up fast, a Narragansett lays more
 * often, a Royal Palm sheds more feathers and is calm, and a Black Spanish is a hardy forager.
 *
 * <p>The dewlapped grey Toulouse is a big, calm table goose, the tall white Embden grows fast and sheds the most down, the knobbed
 * Chinese goose lays the most eggs and keeps the sharpest watch, and the saddleback Pomeranian is a hardy grazer. A French guinea
 * fowl is a big table bird, the cobalt-breasted Vulturine a sentry that sees trouble coming furthest off, and the Crested a forager
 * that hunts ticks and bugs further afield. A Jumbo quail is a big table bird, the dark Tibetan lays the most, the Bobwhite is a
 * hardy forager and the tiny King quail is calm and never shy. A Spalding peafowl is big and hardy, a Black-Shouldered drops its
 * feathers twice as often, and a soft brown Cameo is calm and its chicks grow up fast. An African Black is the calm farm ostrich
 * whose plumes come twice as often, a Red-Necked the biggest ostrich, with the hardest kick, and a Blue-Necked hen lays more often.
 *
 * <p>Every pony is of one of the pony breeds: the tiny, shaggy Shetland is too small to ride but the strongest in a Pony Cart's
 * shafts, the Welsh a lively riding pony that jumps high, the Connemara the biggest pony, sturdy and calm, and the Exmoor a
 * thrifty, hardy moorland pony with a mealy muzzle.
 */
public enum AnimalBreed implements StringRepresentable {
    COMMON(null),

    HOLSTEIN(Kind.COW),
    JERSEY(Kind.COW),
    ANGUS(Kind.COW),
    HEREFORD(Kind.COW),
    WAGYU(Kind.COW),
    HIGHLAND(Kind.COW),
    CHAROLAIS(Kind.COW),
    LIMOUSIN(Kind.COW),
    BRAHMAN(Kind.COW),
    GIR(Kind.COW),
    NELORE(Kind.COW),
    ANKOLE_WATUSI(Kind.COW),

    LEGHORN(Kind.CHICKEN),
    ARAUCANA(Kind.CHICKEN),
    MARANS(Kind.CHICKEN),
    ORPINGTON(Kind.CHICKEN),

    MERINO(Kind.SHEEP),
    SUFFOLK(Kind.SHEEP),
    JACOB(Kind.SHEEP),
    EAST_FRIESIAN(Kind.SHEEP),
    LACAUNE(Kind.SHEEP),
    AWASSI(Kind.SHEEP),

    BERKSHIRE(Kind.PIG),
    TAMWORTH(Kind.PIG),
    LARGE_WHITE(Kind.PIG),
    OLD_SPOT(Kind.PIG),

    SAANEN(Kind.GOAT),
    NUBIAN(Kind.GOAT),
    ANGORA(Kind.GOAT),
    BOER(Kind.GOAT),

    CLYDESDALE(Kind.HORSE),
    ARABIAN(Kind.HORSE),
    APPALOOSA(Kind.HORSE),
    FJORD(Kind.HORSE),

    KHAKI_CAMPBELL(Kind.DUCK),
    PEKIN(Kind.DUCK),
    INDIAN_RUNNER(Kind.DUCK),
    MUSCOVY(Kind.DUCK),
    CALL(Kind.DUCK),

    MURRAH(Kind.BUFFALO),
    MEDITERRANEAN(Kind.BUFFALO),
    CARABAO(Kind.BUFFALO),
    JAFARABADI(Kind.BUFFALO),

    TIANZHU_WHITE(Kind.YAK),
    JIULONG(Kind.YAK),
    MAIWA(Kind.YAK),
    DATONG(Kind.YAK),

    HUACAYA(Kind.ALPACA),
    SURI(Kind.ALPACA),
    PACO_VICUNA(Kind.ALPACA),

    BACTRIAN(Kind.CAMEL),
    MAJAHEEM(Kind.CAMEL),
    MAHARI(Kind.CAMEL),
    BIKANERI(Kind.CAMEL),

    BROAD_BREASTED_WHITE(Kind.TURKEY),
    NARRAGANSETT(Kind.TURKEY),
    ROYAL_PALM(Kind.TURKEY),
    BLACK_SPANISH(Kind.TURKEY),

    TOULOUSE(Kind.GOOSE),
    EMBDEN(Kind.GOOSE),
    CHINESE(Kind.GOOSE),
    POMERANIAN(Kind.GOOSE),

    FRENCH(Kind.GUINEA_FOWL),
    VULTURINE(Kind.GUINEA_FOWL),
    CRESTED(Kind.GUINEA_FOWL),

    JUMBO(Kind.QUAIL),
    TIBETAN(Kind.QUAIL),
    BOBWHITE(Kind.QUAIL),
    KING(Kind.QUAIL),

    SPALDING(Kind.PEAFOWL),
    BLACK_SHOULDERED(Kind.PEAFOWL),
    CAMEO(Kind.PEAFOWL),

    AFRICAN_BLACK(Kind.OSTRICH),
    RED_NECKED(Kind.OSTRICH),
    BLUE_NECKED(Kind.OSTRICH),

    SHETLAND(Kind.PONY),
    WELSH(Kind.PONY),
    CONNEMARA(Kind.PONY),
    EXMOOR(Kind.PONY);

    /** Saved by name, so the order above can change; a name the mod no longer knows loads as {@link #COMMON}. */
    public static final Codec<AnimalBreed> CODEC = Codec.STRING.xmap(AnimalBreed::byName, AnimalBreed::getSerializedName);
    public static final StreamCodec<ByteBuf, AnimalBreed> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(id -> values()[Math.floorMod(id, values().length)], Enum::ordinal);

    @Nullable
    private final Kind kind;
    private final String name;

    AnimalBreed(@Nullable Kind kind) {
        this.kind = kind;
        this.name = name().toLowerCase(Locale.ROOT);
    }

    /** The animal this is a breed of, or null for {@link #COMMON}. */
    @Nullable
    public Kind kind() {
        return kind;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** "Holstein Cow", from {@code breed.reikosfarming.holstein}. */
    public String translationKey() {
        return "breed.reikosfarming." + name;
    }

    /** What it's good at, for an animal's status: {@code breed.reikosfarming.holstein.strength}. */
    public String strengthKey() {
        return translationKey() + ".strength";
    }

    public static AnimalBreed byName(String name) {
        for (AnimalBreed breed : values()) {
            if (breed.name.equals(name)) {
                return breed;
            }
        }
        return COMMON;
    }

    /** The animals that come in breeds. A pony is always of one of its breeds ({@link #alwaysOfABreed}). */
    public enum Kind {
        COW,
        CHICKEN,
        SHEEP,
        PIG,
        GOAT,
        HORSE,
        DUCK,
        BUFFALO,
        YAK,
        ALPACA,
        CAMEL,
        TURKEY,
        GOOSE,
        GUINEA_FOWL,
        QUAIL,
        PEAFOWL,
        OSTRICH,
        PONY;

        /** Whether every one of this kind is of one of its breeds, never of none: ponies. */
        public boolean alwaysOfABreed() {
            return this == PONY;
        }

        /** This kind's breeds, not counting {@link #COMMON}. */
        public List<AnimalBreed> breeds() {
            return Arrays.stream(AnimalBreed.values()).filter(breed -> breed.kind == this).toList();
        }

        /**
         * The kind {@code entity} is, or null if it doesn't come in breeds. Only those exact animals come in breeds: a
         * mooshroom is no cow here, nor a donkey or a mule a horse.
         */
        @Nullable
        public static Kind of(Entity entity) {
            EntityType<?> type = entity.getType();
            if (type == EntityType.COW) {
                return COW;
            }
            if (type == EntityType.CHICKEN) {
                return CHICKEN;
            }
            if (type == EntityType.SHEEP) {
                return SHEEP;
            }
            if (type == EntityType.PIG) {
                return PIG;
            }
            if (type == EntityType.GOAT) {
                return GOAT;
            }
            if (type == EntityType.HORSE) {
                return HORSE;
            }
            if (type == Ducks.ENTITY.get()) {
                return DUCK;
            }
            if (type == WaterBuffaloes.ENTITY.get()) {
                return BUFFALO;
            }
            if (type == Yaks.ENTITY.get()) {
                return YAK;
            }
            if (type == Alpacas.ENTITY.get()) {
                return ALPACA;
            }
            if (type == EntityType.CAMEL) {
                return CAMEL;
            }
            if (type == Turkeys.ENTITY.get()) {
                return TURKEY;
            }
            if (type == Geese.ENTITY.get()) {
                return GOOSE;
            }
            if (type == GuineaFowl.ENTITY.get()) {
                return GUINEA_FOWL;
            }
            if (type == Quails.ENTITY.get()) {
                return QUAIL;
            }
            if (type == Peafowl.ENTITY.get()) {
                return PEAFOWL;
            }
            if (type == Ratites.OSTRICH.get()) {
                return OSTRICH;
            }
            if (type == io.github.reiko45.reikosfarming.pony.Ponies.PONY.get()) {
                return PONY;
            }
            return null;
        }
    }
}
