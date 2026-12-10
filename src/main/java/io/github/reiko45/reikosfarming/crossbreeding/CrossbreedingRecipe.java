package io.github.reiko45.reikosfarming.crossbreeding;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One cross: two parent crops that, ripe on either side of Crop Sticks, can sprout a hybrid.
 * Crosses are data, in {@code data/<namespace>/recipe/}, so modpacks can add their own:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:crossbreeding",
 *   "parents": ["minecraft:wheat", "minecraft:carrots"],
 *   "result": "reikosfarming:sunroot_crop"
 * }
 * }</pre>
 *
 * <p>Each parent is a crop block ID or a block tag ({@code "#namespace:tag"}). The order of the
 * parents doesn't matter. A cross that names another mod's crops should carry a
 * {@code neoforge:mod_loaded} condition, so it is skipped when that mod is missing.
 */
public record CrossbreedingRecipe(Parent first, Parent second, Block result) implements Recipe<CrossbreedingRecipe.Input> {
    public static final MapCodec<CrossbreedingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Parent.CODEC.listOf()
                    .validate(list -> list.size() == 2 ? DataResult.success(list) : DataResult.error(() -> "A cross needs exactly 2 parents"))
                    .fieldOf("parents").forGetter(recipe -> List.of(recipe.first(), recipe.second())),
            BuiltInRegistries.BLOCK.byNameCodec()
                    .validate(block -> block instanceof CropBlock ? DataResult.success(block)
                            : DataResult.error(() -> "The result of a cross must be a crop: " + BuiltInRegistries.BLOCK.getKey(block)))
                    .fieldOf("result").forGetter(CrossbreedingRecipe::result)
    ).apply(instance, (parents, result) -> new CrossbreedingRecipe(parents.get(0), parents.get(1), result)));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrossbreedingRecipe> STREAM_CODEC = StreamCodec.composite(
            Parent.STREAM_CODEC, CrossbreedingRecipe::first,
            Parent.STREAM_CODEC, CrossbreedingRecipe::second,
            ByteBufCodecs.registry(Registries.BLOCK), CrossbreedingRecipe::result,
            CrossbreedingRecipe::new);

    /** Whether two different crops are this cross's parents, in either order. */
    public boolean matches(BlockState a, BlockState b) {
        if (a.getBlock() == b.getBlock()) {
            return false;
        }
        return (first.test(a) && second.test(b)) || (first.test(b) && second.test(a));
    }

    @Override
    public boolean matches(Input input, Level level) {
        return matches(input.first(), input.second());
    }

    /** The hybrid's seeds, for showing the cross. */
    public ItemStack resultSeeds() {
        return new ItemStack(result.asItem());
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return resultSeeds();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return resultSeeds();
    }

    /** Not a crafting recipe: kept out of the recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRegistries.CROSSBREEDING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRegistries.CROSSBREEDING_TYPE.get();
    }

    /** The two crops next to the Crop Sticks. Crosses use blocks, not items, so it holds no items. */
    public record Input(BlockState first, BlockState second) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public int size() {
            return 0;
        }
    }

    /** A parent: one crop block, or any crop in a block tag. Written as an ID, with # in front for a tag. */
    public record Parent(Optional<Block> block, Optional<TagKey<Block>> tag) {
        public static final Codec<Parent> CODEC = Codec.STRING.comapFlatMap(Parent::parse, Parent::toString);
        public static final StreamCodec<RegistryFriendlyByteBuf, Parent> STREAM_CODEC =
                ByteBufCodecs.STRING_UTF8.map(text -> parse(text).getOrThrow(), Parent::toString).cast();

        public static Parent of(Block block) {
            return new Parent(Optional.of(block), Optional.empty());
        }

        public static Parent of(TagKey<Block> tag) {
            return new Parent(Optional.empty(), Optional.of(tag));
        }

        private static DataResult<Parent> parse(String text) {
            boolean isTag = text.startsWith("#");
            return ResourceLocation.read(isTag ? text.substring(1) : text).flatMap(id -> {
                if (isTag) {
                    return DataResult.success(of(TagKey.create(Registries.BLOCK, id)));
                }
                return BuiltInRegistries.BLOCK.getOptional(id)
                        .map(block -> DataResult.success(of(block)))
                        .orElseGet(() -> DataResult.error(() -> "Unknown crop block: " + id));
            });
        }

        public boolean test(BlockState state) {
            return block.map(state::is).orElse(false) || tag.map(state::is).orElse(false);
        }

        /** A block that stands for this parent: the block itself, or the first block in the tag. */
        public Optional<Block> example() {
            return block.or(() -> tag.flatMap(BuiltInRegistries.BLOCK::getTag)
                    .flatMap(set -> set.stream().findFirst())
                    .map(holder -> holder.value()));
        }

        @Override
        public String toString() {
            return block.map(b -> BuiltInRegistries.BLOCK.getKey(b).toString())
                    .orElseGet(() -> "#" + tag.orElseThrow().location());
        }
    }

    public static final class Serializer implements RecipeSerializer<CrossbreedingRecipe> {
        @Override
        public MapCodec<CrossbreedingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CrossbreedingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
