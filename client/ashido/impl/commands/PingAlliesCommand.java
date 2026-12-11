package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.verify.packet.impl.ServerPingAlliesPacket;
import client.ashido.impl.waypoint.CosmicPingActions;
import client.ashido.impl.waypoint.CosmicPingServerTest;
import client.ashido.impl.waypoint.CosmicPingSimulatedLoadTest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;

/** Optional manual/diagnostic commands; default gameplay is the PingAllies module hotkey. */
public final class PingAlliesCommand extends BaseCommand {
    public PingAlliesCommand() {
        setName("pingallies");
        setNames(new String[] { "pingallies", "cping", "pa" });
    }

    @Override public void execute(String[] args) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        NetHandlerPlayClient connection = mc.getNetHandler();
        if (args.length > 1 && "armtest".equalsIgnoreCase(args[1])) {
            CosmicPingServerTest.arm();
            return;
        }
        if (args.length > 1 && "canceltest".equalsIgnoreCase(args[1])) {
            CosmicPingServerTest.disarm("cancelled by user");
            CosmicPingActions.feedback("Test server disarmed. Re-arm before next network test.");
            return;
        }
        if (args.length > 1 && "cancelsim".equalsIgnoreCase(args[1])) {
            CosmicPingSimulatedLoadTest.cancel("cancelled by user");
            return;
        }
        if (args.length > 1 && "status".equalsIgnoreCase(args[1])) {
            BaseModule module = ModuleManager.getMod("PingAllies");
            CosmicPingActions.feedback("Module: " + (module.isEnabled() ? "on" : "off")
                    + ", key: " + module.getBind() + ", Cosmic session: "
                    + (connection != null && connection.isCosmicPingAvailable() ? "ready" : "not ready")
                    + ", markers: " + (connection == null ? 0 : connection.getCosmicPingStore().size())
                    + ", " + CosmicPingServerTest.status()
                    + ", " + CosmicPingSimulatedLoadTest.status());
            return;
        }
        if (args.length > 1 && "clear".equalsIgnoreCase(args[1])) {
            if (connection != null) connection.getCosmicPingStore().clear();
            CosmicPingActions.feedback("Temporary ping markers cleared.");
            return;
        }
        if (args.length > 1 && "preview".equalsIgnoreCase(args[1])) {
            if (connection != null) {
                connection.getCosmicPingStore().accept(new ServerPingAlliesPacket("RuinPreview",
                        mc.thePlayer.posX + 5, mc.thePlayer.posY, mc.thePlayer.posZ + 5,
                        mc.thePlayer.dimension, true), System.currentTimeMillis());
                CosmicPingActions.feedback("Local preview marker added for 30 seconds.");
            }
            return;
        }
        int i = 1;
        boolean allies = true;
        if (args.length > 1 && ("faction".equalsIgnoreCase(args[1]) || "allies".equalsIgnoreCase(args[1]))) {
            allies = !"faction".equalsIgnoreCase(args[1]);
            i++;
        }
        if (args.length == i + 3) {
            try {
                CosmicPingActions.send(Double.parseDouble(args[i]), Double.parseDouble(args[i+1]),
                        Double.parseDouble(args[i+2]), allies);
            } catch (NumberFormatException invalid) { help(); }
            return;
        }
        if (args.length > i && "here".equalsIgnoreCase(args[i])) {
            CosmicPingActions.send(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, allies);
        } else if (args.length == i || (args.length == i+1 && "look".equalsIgnoreCase(args[i]))) {
            CosmicPingActions.sendAtCrosshair(allies);
        } else { help(); }
    }
    private static void help() {
        CosmicPingActions.feedback(".pingallies [allies|faction] [look|here|x y z], status, preview, clear");
        CosmicPingActions.feedback("For an owned test server: .pingallies armtest | canceltest");
        CosmicPingActions.feedback("Offline simulation (0-5000 events/sec): use Simulated 5000/s Test in ClickGUI.");
        CosmicPingActions.feedback("Default hotkey: P. Rebind with .bind PingAllies G");
    }
    @Override public String[] commandArgs() {
        return new String[] { ".pingallies", ".pingallies status", ".pingallies preview",
                ".pingallies armtest", ".pingallies canceltest", ".pingallies cancelsim" };
    }
    @Override public String desc() { return "Cosmic Ping Allies hotkey diagnostics and manual send"; }
}
