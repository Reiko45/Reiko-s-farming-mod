package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Damage type tags that belong to this mod. */
public final class ModDamageTypeTagsProvider extends TagsProvider<DamageType> {
    public ModDamageTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
        super(output, Registries.DAMAGE_TYPE, lookup, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // What Farm Overalls keep off: a sweet berry bush's prickles and a thorny hedge's.
        tag(Sewing.THORNY).add(DamageTypes.SWEET_BERRY_BUSH, Hedgerows.HEDGE_THORNS);
        // What a Leather Apron takes the worst of: flames, a campfire, burning and a magma floor.
        tag(io.github.reiko45.reikosfarming.leather.Leatherwork.APRON_GUARDS).add(DamageTypes.IN_FIRE, DamageTypes.ON_FIRE,
                DamageTypes.CAMPFIRE, DamageTypes.HOT_FLOOR);
        VetData.damageTypes(this::tag);
        // An ant's bite smarts, but it doesn't send you flying.
        tag(net.minecraft.tags.DamageTypeTags.NO_KNOCKBACK).add(io.github.reiko45.reikosfarming.crawly.Crawlies.ANT_BITE);
        // An electric eel's shock doesn't shove anyone about: it stuns.
        tag(net.minecraft.tags.DamageTypeTags.NO_KNOCKBACK).add(io.github.reiko45.reikosfarming.river.RiverLife.SHOCK);
    }
}
