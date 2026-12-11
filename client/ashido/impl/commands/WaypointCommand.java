package client.ashido.impl.commands;

import client.ashido.base.Client;
import client.ashido.base.command.BaseCommand;
import client.ashido.impl.waypoint.WaypointManager;
import net.minecraft.client.Minecraft;

public class WaypointCommand extends BaseCommand {

    private final Minecraft mc = Minecraft.getMinecraft();

    public WaypointCommand() {
        setName("waypoint");
        setNames(new String[]{"waypoint", "wp"});
    }

    @Override
    public void execute(String[] args) {

        if (args.length < 2)
            return;

        if (args[1].equalsIgnoreCase("add")) {

            if (args.length < 6)
                return;

            String name = args[2];

            int x = Integer.parseInt(args[3]);
            int y = Integer.parseInt(args[4]);
            int z = Integer.parseInt(args[5]);

            WaypointManager.add(name, x, y, z);

            Client.print("Added waypoint " + name);
        }

        if (args[1].equalsIgnoreCase("here")) {

            if (args.length < 3)
                return;

            WaypointManager.add(
                    args[2],
                    (int) mc.thePlayer.posX,
                    (int) mc.thePlayer.posY,
                    (int) mc.thePlayer.posZ
            );

            Client.print("Added waypoint " + args[2]);
        }

        if (args[1].equalsIgnoreCase("remove")) {

            if (args.length < 3)
                return;

            WaypointManager.remove(args[2]);

            Client.print("Removed waypoint " + args[2]);
        }
    }

    @Override
    public String[] commandArgs() {
        return new String[]{
                ".wp add <name> <x> <y> <z>",
                ".wp here <name>",
                ".wp remove <name>"
        };
    }

    @Override
    public String desc() {
        return "Manage waypoints";
    }
}