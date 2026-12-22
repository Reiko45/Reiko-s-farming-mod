package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import io.github.reiko45.reikosfarming.smallpet.BirdcageItem;
import io.github.reiko45.reikosfarming.smallpet.BudgieEntity;
import io.github.reiko45.reikosfarming.smallpet.CanaryEntity;
import io.github.reiko45.reikosfarming.smallpet.HamsterEntity;
import io.github.reiko45.reikosfarming.smallpet.PocketHamsterItem;
import io.github.reiko45.reikosfarming.smallpet.SmallPets;
import io.github.reiko45.reikosfarming.woodland.DormouseEntity;
import io.github.reiko45.reikosfarming.woodland.PineMartenEntity;
import io.github.reiko45.reikosfarming.woodland.RoeDeerEntity;
import io.github.reiko45.reikosfarming.woodland.Woodlands;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The woodland animals and the small pets on the client. */
public final class WoodPetClient {
    /** How big each is drawn: they're built finer than their size in the world. */
    private static final float ROE_DEER_SCALE = 0.64F;
    private static final float DORMOUSE_SCALE = 0.55F;
    private static final float PINE_MARTEN_SCALE = 0.62F;
    private static final float CUCKOO_SCALE = 0.6F;
    private static final float NIGHTINGALE_SCALE = 0.42F;
    private static final float BUDGIE_SCALE = 0.42F;
    private static final float CANARY_SCALE = 0.4F;
    private static final float HAMSTER_SCALE = 0.6F;
    /** How big their young are beside them. */
    private static final float YOUNG = 0.6F;

    /** Item property: which hamster it is, or who's in the cage. */
    public static final ResourceLocation KIND = ReikosFarming.id("pet_kind");
    /** The birds there are pictures of in a cage, in the order of {@link #KIND}; an empty one comes before them. */
    public static final List<String> CAGED = List.of("canary_yellow", "canary_orange", "canary_white", "canary_wild", "budgie_green", "budgie_yellow", "budgie_blue", "budgie_white",
            "budgie_violet");

    private WoodPetClient() {
    }

    /** What {@link #KIND} is for the {@code index}th picture. */
    public static float kindProperty(int index) {
        return index / 16.0F;
    }

    /** Which picture of a cage goes with {@code bird}: 0 is an empty one. */
    public static int cagedIndex(@Nullable CompoundTag bird) {
        if (bird == null) {
            return 0;
        }
        String kind = bird.getString("Kind");
        if (KeptAnimal.typeOf(bird) == SmallPets.CANARY.get()) {
            return 1 + CAGED.indexOf("canary_" + (bird.contains("OrangeUntil") ? CanaryEntity.ORANGE : kind.equals(CanaryEntity.WHITE) || kind.equals(CanaryEntity.WILD) ? kind : CanaryEntity.YELLOW));
        }
        return 1 + CAGED.indexOf("budgie_" + (BudgieEntity.KINDS.contains(kind) ? kind : BudgieEntity.GREEN));
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(WoodPetLayers.ROE_DEER, WoodPetLayers::roeDeer);
            event.registerLayerDefinition(WoodPetLayers.DORMOUSE, WoodPetLayers::dormouse);
            event.registerLayerDefinition(WoodPetLayers.PINE_MARTEN, WoodPetLayers::pineMarten);
            event.registerLayerDefinition(WoodPetLayers.CUCKOO, WoodPetLayers::cuckoo);
            event.registerLayerDefinition(WoodPetLayers.NIGHTINGALE, WoodPetLayers::nightingale);
            event.registerLayerDefinition(WoodPetLayers.BUDGIE, WoodPetLayers::budgie);
            event.registerLayerDefinition(WoodPetLayers.CANARY, WoodPetLayers::canary);
            event.registerLayerDefinition(WoodPetLayers.HAMSTER, WoodPetLayers::hamster);
            event.registerLayerDefinition(WoodPetLayers.HAMSTER_WHEEL, WoodPetLayers::hamsterWheel);
            event.registerLayerDefinition(WoodPetLayers.CUCKOO_CLOCK, WoodPetLayers::cuckooClock);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Woodlands.ROE_DEER.get(), context -> new CoatRenderer<RoeDeerEntity, RoeDeerModel>(context,
                    new RoeDeerModel(context.bakeLayer(WoodPetLayers.ROE_DEER)), 0.4F, deer -> "roe_deer/" + deer.look(), deer -> deer.isBaby() ? ROE_DEER_SCALE * YOUNG : ROE_DEER_SCALE));
            event.registerEntityRenderer(Woodlands.DORMOUSE.get(), context -> new CoatRenderer<DormouseEntity, DormouseModel>(context,
                    new DormouseModel(context.bakeLayer(WoodPetLayers.DORMOUSE)), 0.15F, mouse -> "dormouse/" + mouse.getCoat(), mouse -> mouse.isBaby() ? DORMOUSE_SCALE * YOUNG : DORMOUSE_SCALE));
            event.registerEntityRenderer(Woodlands.PINE_MARTEN.get(), context -> new CoatRenderer<PineMartenEntity, PineMartenModel>(context,
                    new PineMartenModel(context.bakeLayer(WoodPetLayers.PINE_MARTEN)), 0.25F, marten -> "pine_marten/" + marten.getCoat(),
                    marten -> marten.isBaby() ? PINE_MARTEN_SCALE * YOUNG : PINE_MARTEN_SCALE));
            event.registerEntityRenderer(Woodlands.CUCKOO.get(), context -> bird(context, new CuckooModel(context.bakeLayer(WoodPetLayers.CUCKOO)), "cuckoo", 0.18F, CUCKOO_SCALE));
            event.registerEntityRenderer(Woodlands.NIGHTINGALE.get(), context -> bird(context, new NightingaleModel(context.bakeLayer(WoodPetLayers.NIGHTINGALE)), "nightingale", 0.13F,
                    NIGHTINGALE_SCALE));
            event.registerEntityRenderer(SmallPets.BUDGIE.get(), context -> bird(context, new BudgieModel(context.bakeLayer(WoodPetLayers.BUDGIE)), "budgie", 0.13F, BUDGIE_SCALE));
            event.registerEntityRenderer(SmallPets.CANARY.get(), context -> bird(context, new CanaryModel(context.bakeLayer(WoodPetLayers.CANARY)), "canary", 0.13F, CANARY_SCALE));
            event.registerEntityRenderer(SmallPets.HAMSTER.get(), context -> new CoatRenderer<HamsterEntity, HamsterModel>(context,
                    new HamsterModel(context.bakeLayer(WoodPetLayers.HAMSTER)), 0.16F, hamster -> "hamster/" + hamster.variantName(),
                    hamster -> hamster.isBaby() ? HAMSTER_SCALE * YOUNG : HAMSTER_SCALE));
            event.registerBlockEntityRenderer(Woodlands.CUCKOO_CLOCK_BLOCK_ENTITY.get(), CuckooClockRenderer::new);
            event.registerBlockEntityRenderer(SmallPets.HAMSTER_CAGE_BLOCK_ENTITY.get(), HamsterCageRenderer::new);
            event.registerBlockEntityRenderer(SmallPets.BIRDCAGE_BLOCK_ENTITY.get(), BirdcageRenderer::new);
        });
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            ItemProperties.register(SmallPets.POCKET_HAMSTER.get(), KIND, (stack, level, entity, seed) -> kindProperty(PocketHamsterItem.coat(stack)));
            ItemProperties.register(SmallPets.BIRDCAGE_ITEM.get(), KIND, (stack, level, entity, seed) -> kindProperty(cagedIndex(BirdcageItem.birdIn(stack))));
        }));
    }

    private static <T extends LandBird, M extends LandBirdModel<T>> CoatRenderer<T, M> bird(EntityRendererProvider.Context context, M model, String name, float shadow, float size) {
        CoatRenderer<T, M> renderer = new CoatRenderer<>(context, model, shadow, bird -> name + "/" + bird.coat(), bird -> bird.isBaby() ? size * YOUNG : size);
        renderer.addLayer(new MouthItemLayer<T, M>(renderer, context.getItemInHandRenderer(), ShoreBird::getCarried, 0.8F) {
            /** Crosswise in its bill, turned half to the side so you can see from any way off what it has got. */
            @Override
            protected void hold(PoseStack pose) {
                pose.translate(0.0F, 0.1F, 0.0F);
                pose.mulPose(Axis.YP.rotationDegrees(55.0F));
                pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            }
        });
        return renderer;
    }
}
