package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;
import client.ashido.base.utilities.StringUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.player.EntityPlayer;

public class Invsee extends BaseCommand {

    private final Minecraft mc = Minecraft.getMinecraft();

    public Invsee() {
        setNames(new String[]{"invsee", "inventorysee"});
    }

    @Override
    public void execute(String[] text) {

        if (text.length < 2) {
            StringUtils.sendClientMessage(".invsee <player>");
            return;
        }

        String targetName = text[1];
        StringUtils.sendClientMessage("Searching for " + targetName);

        for (Object obj : mc.theWorld.playerEntities) {
            EntityPlayer player = (EntityPlayer) obj;

            StringUtils.sendClientMessage("Found: " + player.getName());

            if (player.getName().equalsIgnoreCase(targetName)) {
                StringUtils.sendClientMessage("Opening GUI...");
                Minecraft.getMinecraft().addScheduledTask(() -> {
                    Minecraft.getMinecraft().displayGuiScreen(
                        new GuiInventory(player)
                    );
                });
                return;
            }
        }

        StringUtils.sendClientMessage(
                "Could not find player: " + targetName
        );
    }

    @Override
    public String[] commandArgs() {
        return new String[]{"player"};
    }

    @Override
    public String desc() {
        return "Views a player's inventory GUI.";
    }
}