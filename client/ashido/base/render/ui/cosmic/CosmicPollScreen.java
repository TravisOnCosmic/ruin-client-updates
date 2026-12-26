package client.ashido.base.render.ui.cosmic;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import client.ashido.base.utilities.cosmic.Cosmic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/** Small in-client response screen for Cosmic's server poll packet. */
public final class CosmicPollScreen extends GuiScreen {
    private static Poll pending;
    private final Poll poll;
    private final GuiScreen parent;

    private CosmicPollScreen(Poll poll, GuiScreen parent) {
        this.poll = poll;
        this.parent = parent;
    }

    public static void receive(String json) {
        if (!CosmicExtras.enabled("COSMIC POLLS")) return;
        try {
            JsonObject data = new JsonParser().parse(json).getAsJsonObject();
            int id = data.get("pollId").getAsInt();
            String question = data.get("question").getAsString();
            JsonArray array = data.getAsJsonArray("responses");
            if (array == null || array.size() == 0) return;
            List<String> choices = new ArrayList<String>();
            for (JsonElement answer : array) {
                if (choices.size() >= 8) break;
                choices.add(answer.getAsString());
            }
            Poll next = new Poll(id, question, choices);
            Minecraft mc = Minecraft.getMinecraft();
            mc.addScheduledTask(() -> {
                pending = next;
                maybeOpen();
            });
        } catch (RuntimeException ignored) { }
    }

    public static void maybeOpen() {
        Minecraft mc = Minecraft.getMinecraft();
        if (pending != null && mc.theWorld != null && mc.currentScreen == null
                && CosmicExtras.enabled("COSMIC POLLS")) {
            Poll next = pending;
            pending = null;
            mc.displayGuiScreen(new CosmicPollScreen(next, null));
        }
        if (mc.theWorld == null) pending = null;
    }

    @Override public void initGui() {
        buttonList.clear();
        int x = width / 2 - 125;
        int top = Math.max(34, height / 2 - (poll.choices.size() * 24 + 62) / 2);
        for (int i = 0; i < poll.choices.size(); i++)
            buttonList.add(new GuiButton(i, x, top + 42 + i * 24, 250, 20, poll.choices.get(i)));
        buttonList.add(new GuiButton(100, x, top + 44 + poll.choices.size() * 24, 250, 20, "Later"));
    }

    @Override public void drawScreen(int mx, int my, float partialTicks) {
        drawDefaultBackground();
        int top = Math.max(34, height / 2 - (poll.choices.size() * 24 + 62) / 2);
        Gui.drawRect(width / 2 - 133, top - 14, width / 2 + 133,
                top + 72 + poll.choices.size() * 24, 0xE70B0B0F);
        Gui.drawRect(width / 2 - 133, top - 14, width / 2 + 133, top - 11, 0xFF955DB8);
        drawCenteredString(fontRendererObj, "COSMIC POLLS", width / 2, top - 4, 0xFFB486D6);
        drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(poll.question, 240),
                width / 2, top + 18, 0xFFFFFFFF);
        super.drawScreen(mx, my, partialTicks);
    }

    @Override protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id >= 0 && button.id < poll.choices.size())
            Cosmic.sendCosmicPacket((short)67, false,
                    Cosmic.CPollResponsePacket(poll.id, button.id));
        mc.displayGuiScreen(parent);
    }

    private static final class Poll {
        final int id;
        final String question;
        final List<String> choices;
        Poll(int id, String question, List<String> choices) {
            this.id = id; this.question = question; this.choices = choices;
        }
    }
}
