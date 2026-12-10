package io.github.reiko45.reikosfarming.vault;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the Seed Vault: its block, item, block entity, screen and the data on its item. */
public final class SeedVaults {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, ReikosFarming.MOD_ID);

    public static final DeferredBlock<SeedVaultBlock> BLOCK = ModRegistries.BLOCKS.register("seed_vault",
            () -> new SeedVaultBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.CHISELED_BOOKSHELF)
                    .ignitedByLava()));

    public static final DeferredItem<BlockItem> ITEM = ModRegistries.ITEMS.register("seed_vault",
            () -> new BlockItem(BLOCK.get(), new Item.Properties().stacksTo(1)));

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SeedVaultBlockEntity>> BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("seed_vault",
                    () -> BlockEntityType.Builder.of(SeedVaultBlockEntity::new, BLOCK.get()).build(null));

    /** The seeds in a vault that was broken, kept on its item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SeedVaultContents>> CONTENTS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("seed_vault_contents",
                    builder -> builder.persistent(SeedVaultContents.CODEC).networkSynchronized(SeedVaultContents.STREAM_CODEC));

    public static final DeferredHolder<MenuType<?>, MenuType<SeedVaultMenu>> MENU =
            MENU_TYPES.register("seed_vault", () -> IMenuTypeExtension.create(SeedVaultMenu::new));

    private SeedVaults() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        MENU_TYPES.register(modEventBus);
        modEventBus.addListener(SeedVaultPayloads::register);
        modEventBus.addListener(SeedVaults::registerCapabilities);
    }

    /** Lets hoppers, pipes and other mods' machines put seeds in and take them out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BLOCK_ENTITY.get(), (vault, side) -> vault.getItemHandler());
    }
}
