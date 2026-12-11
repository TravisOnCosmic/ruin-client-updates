package client.ashido.impl.commands;

import java.util.LinkedHashSet;
import java.util.Set;
import client.ashido.base.Client;
import client.ashido.base.command.BaseCommand;
import client.ashido.impl.events.renderer.CosmicItemSkinResolver;
import client.ashido.impl.events.renderer.CosmicSkinRegistry;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** On-demand, read-only cosmetic diagnostic; does not send protocol packets. */
public final class CosmicSkinsDebugCommand extends BaseCommand {
    public CosmicSkinsDebugCommand() {
        setName("cosmicskins");
        setNames(new String[]{"cosmicskins", "cskins"});
    }

    @Override public void execute(String[] args) {
        if (mc.theWorld == null || mc.thePlayer == null) {
            Client.print("Connect to a world first.");
            return;
        }
        int players=0, known=0, unknown=0;
        for (EntityPlayer remote : mc.theWorld.playerEntities) {
            if (!(remote instanceof AbstractClientPlayer)) continue;
            Set<String> recognized = new LinkedHashSet<String>();
            Set<String> unmapped = new LinkedHashSet<String>();
            for (int armor=0;armor<4;armor++) {
                ItemStack item=remote.getCurrentArmor(armor);
                for (String id : CosmicItemSkinResolver.getSkinIds(item)) {
                    if (CosmicSkinRegistry.get(id)!=null) recognized.add(id);
                    else unmapped.add(id);
                }
            }
            if (recognized.isEmpty() && unmapped.isEmpty()) continue;
            players++;
            known+=recognized.size();
            unknown+=unmapped.size();
            if (players <= 8) {
                Client.print("[Cosmic skins] " + remote.getName()
                    + " mapped=" + recognized + " unknown=" + unmapped);
            }
        }
        Client.print("[Cosmic skins] Players with item-skin NBT=" + players
            + ", mapped skins=" + known + ", unmapped IDs=" + unknown
            + ", bundled wearable models=" + CosmicSkinRegistry.all().size());
        Client.print("An absent skin ID means the server did not expose it through vanilla armor-item NBT.");
        Client.print("A mapped ID without a model may log '[Ruin Cosmic] Cannot render skin' in latest.log.");
    }

    @Override public String[] commandArgs() { return new String[]{".cosmicskins"}; }
    @Override public String desc() { return "Diagnose missing Cosmic equipment item skins"; }
}
