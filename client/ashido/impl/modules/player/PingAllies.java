package client.ashido.impl.modules.player;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.RenderEvent;
import client.ashido.impl.events.renderer.CosmicPingOverlay;
import client.ashido.impl.waypoint.CosmicPingActions;
import client.ashido.impl.waypoint.CosmicPingLocalStressTest;
import client.ashido.impl.waypoint.CosmicPingServerTest;
import client.ashido.impl.waypoint.CosmicPingSimulatedLoadTest;

/** Bound key runs a single ping, local preview, or paced network test. */
public final class PingAllies extends BaseModule {
    private final ModeValue recipient = new ModeValue("Send To",
            new String[] { "Allies", "Faction" }, "Allies");
    private final ModeValue action = new ModeValue("Action",
            new String[] { "Ping", "Local 1500 Test", "Server 1500 Test", "Simulated 5000/s Test" }, "Ping");
    private final SliderValue testCount = new SliderValue("Test Packet Count", 1500f, 50f, 1500f, 50f);
    private final SliderValue testRate = new SliderValue("Test Packets/Sec", 20f, 1f, 20f, 1f);

    private final SliderValue simulatedRate = new SliderValue("Simulated Events/Sec", 500f, 0f, 5000f, 50f);
    private final SliderValue simulatedDuration = new SliderValue("Sim Duration (Sec)", 5f, 1f, 10f, 1f);

    public PingAllies() {
        setName("PingAllies");
        setType(Type.COSMIC);
        setBind("P");
        addValue(recipient);
        addValue(action);
        addValue(testCount);
        addValue(testRate);
        addValue(simulatedRate);
        addValue(simulatedDuration);
        setEnabled(true);
    }

    /** One action per key-down. A running network test cannot start a second burst. */
    public void onPingKey() {
        if (!isEnabled() || mc.currentScreen != null || mc.thePlayer == null || mc.theWorld == null) return;
        if ("Simulated 5000/s Test".equals(action.getMode())) {
            CosmicPingSimulatedLoadTest.toggle((int)simulatedRate.getValue(),
                    (int)simulatedDuration.getValue());
        } else if ("Local 1500 Test".equals(action.getMode())) {
            CosmicPingLocalStressTest.run();
        } else if ("Server 1500 Test".equals(action.getMode())) {
            CosmicPingServerTest.start((int)testCount.getValue(), (int)testRate.getValue(),
                    "Allies".equals(recipient.getMode()));
        } else {
            CosmicPingActions.sendAtCrosshair("Allies".equals(recipient.getMode()));
        }
    }

    @EventImpl(0)
    public void onGameTick(GameTickEvent event) {
        if ("Server 1500 Test".equals(action.getMode())) {
            CosmicPingServerTest.tick();
        } else {
            CosmicPingServerTest.cancelIfRunning("Test action changed");
        }
        if ("Simulated 5000/s Test".equals(action.getMode())) {
            CosmicPingSimulatedLoadTest.tick();
        } else {
            CosmicPingSimulatedLoadTest.cancelIfRunning("Test action changed");
        }
    }

    @Override
    public void onDisable() {
        CosmicPingServerTest.disarm("PingAllies module disabled");
        CosmicPingSimulatedLoadTest.cancel("PingAllies module disabled");
        super.onDisable();
    }

    @EventImpl(0)
    public void onWorldRender(RenderEvent.RenderWorldEvent event) {
        CosmicPingOverlay.render();
    }
}
