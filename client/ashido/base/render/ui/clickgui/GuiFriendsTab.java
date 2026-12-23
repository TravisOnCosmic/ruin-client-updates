package client.ashido.base.render.ui.clickgui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Mouse;

import client.ashido.base.target.Friend;
import client.ashido.base.target.Targets;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

public final class GuiFriendsTab extends GuiScreen {
    private final GuiScreen parent;
    private GuiTextField username, alias;
    private int selected = -1, scroll;
    private String status = "Select a friend to remove, or enter a name to add.";

    public GuiFriendsTab(GuiScreen parent) { this.parent = parent; }

    private int left() { return width / 2 - 205; }
    private int top() { return 57; }
    private int rows() { return Math.max(1, (height - 135) / 22); }

    @Override public void initGui() {
        buttonList.clear();
        username = new GuiTextField(0, fontRendererObj, left(), 33, 158, 18);
        username.setMaxStringLength(16);
        alias = new GuiTextField(1, fontRendererObj, left() + 166, 33, 158, 18);
        alias.setMaxStringLength(32);
        int y = height - 68;
        buttonList.add(new GuiButton(0, left(), y, 102, 20, "Add Friend"));
        buttonList.add(new GuiButton(1, left() + 108, y, 102, 20, "Remove"));
        buttonList.add(new GuiButton(2, left() + 216, y, 108, 20, "Back"));
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Gui.drawRect(0, 0, width, height, 0xFF101010);
        Gui.drawRect(0, 0, width, 25, 0xFF050505);
        Gui.drawRect(left() - 8, top() - 4, left() + 335, height - 78, 0xFF171717);
        Gui.drawRect(left() - 8, top() - 4, left() + 335, top() - 3, VisualColors.main());
        drawCenteredString(fontRendererObj, "Friends", width / 2, 9, 0xFFFFFFFF);
        fontRendererObj.drawStringWithShadow("Name", left(), 28, 0xFFAAAAAA);
        fontRendererObj.drawStringWithShadow("Alias (optional)", left() + 166, 28, 0xFFAAAAAA);
        username.drawTextBox(); alias.drawTextBox();
        List<Friend> friends = new ArrayList<Friend>(Targets.getFriends());
        scroll = Math.min(scroll, Math.max(0, friends.size() - rows()));
        buttonList.get(1).enabled = selected >= 0 && selected < friends.size();
        for (int row = 0; row < rows() && row + scroll < friends.size(); row++) {
            int index = row + scroll, y = top() + row * 22;
            Gui.drawRect(left(), y, left() + 324, y + 20,
                    index == selected ? 0xFF353535 : mouseX >= left() && mouseX < left() + 324
                    && mouseY >= y && mouseY < y + 20 ? 0xFF262626 : 0xFF202020);
            Friend friend = friends.get(index);
            fontRendererObj.drawStringWithShadow(friend.getName(), left() + 7, y + 6, 0xFFE8E8E8);
            if (!friend.getAlias().equals(friend.getName()))
                fontRendererObj.drawStringWithShadow(friend.getAlias(), left() + 168, y + 6, 0xFFAAAAAA);
        }
        fontRendererObj.drawStringWithShadow(status, left(), height - 91, 0xFFAAAAAA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        username.mouseClicked(mouseX, mouseY, button);
        alias.mouseClicked(mouseX, mouseY, button);
        if (button == 0 && mouseX >= left() && mouseX < left() + 324
                && mouseY >= top() && mouseY < height - 78) {
            int index = scroll + (mouseY - top()) / 22;
            List<Friend> friends = Targets.getFriends();
            if (index < friends.size()) {
                selected = index;
                username.setText(friends.get(index).getName());
                alias.setText(friends.get(index).getAlias());
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll = Math.max(0, Math.min(
                Math.max(0, Targets.getFriends().size() - rows()), scroll + (wheel < 0 ? 1 : -1)));
    }

    @Override protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 2) { mc.displayGuiScreen(parent); return; }
        if (button.id == 0) {
            String name = username.getText().trim();
            if (!name.matches("[A-Za-z0-9_]{3,16}")) {
                status = "Use a Minecraft name with 3-16 letters, numbers or underscores.";
                return;
            }
            String nickname = alias.getText().trim();
            if (Targets.isFriend(name)) Targets.removeFriend(name);
            Targets.addFriend(name, nickname.isEmpty() ? name : nickname);
            Targets.save();
            selected = -1;
            status = "Added " + name + ".";
        } else if (button.id == 1) {
            List<Friend> friends = Targets.getFriends();
            if (selected < 0 || selected >= friends.size()) return;
            String removed = friends.get(selected).getName();
            Targets.removeFriend(removed);
            Targets.save();
            selected = -1;
            status = "Removed " + removed + ".";
        }
    }

    @Override protected void keyTyped(char character, int key) throws IOException {
        if (key == 1) { mc.displayGuiScreen(parent); return; }
        username.textboxKeyTyped(character, key);
        alias.textboxKeyTyped(character, key);
    }

    @Override public void updateScreen() {
        username.updateCursorCounter(); alias.updateCursorCounter();
    }
}
