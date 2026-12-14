package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.proofing.Proof;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Under the name of dough risen in a Proofing Basket: "Proofed", "Proofed in warmth" or "Over-proofed". */
public final class ProofingClient {
    private ProofingClient() {
    }

    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();
        Proof proof = stack.get(Proofing.PROOF.get());
        if (proof != null && !tooltip.isEmpty()) {
            tooltip.add(1, Component.translatable(proof.translationKey()).withColor(proof.rgb()));
        }
    }
}
