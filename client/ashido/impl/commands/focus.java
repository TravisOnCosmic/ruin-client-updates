package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;
import client.ashido.base.target.Focus;
import client.ashido.base.utilities.StringUtils;

public class focus extends BaseCommand {

    public focus() {
        setNames(new String[] {"focus", "foc"});
    }

    @Override
    public void execute(String[] text) {
        if (text.length > 1) {
            switch (text[1].toLowerCase()) {

                case "clear":
                    if (Focus.hasFocus()) {
                        StringUtils.sendClientMessage(
                                "Removed " + Focus.getFocus() + " from focus."
                        );
                        Focus.clearFocus();
                    } else {
                        StringUtils.sendClientMessage("You don't have a focused player.");
                    }
                    break;

                case "list":
                    if (Focus.hasFocus()) {
                        StringUtils.sendClientMessage(
                                "Focused player: " + Focus.getFocus()
                        );
                    } else {
                        StringUtils.sendClientMessage("You don't have a focused player.");
                    }
                    break;

                default:
                    if (Focus.isFocused(text[1])) {
                        Focus.clearFocus();
                        StringUtils.sendClientMessage(
                                "Removed " + text[1] + " from focus."
                        );
                    } else {
                        Focus.setFocus(text[1]);
                        StringUtils.sendClientMessage(
                                "Focused " + text[1] + "."
                        );
                    }
                    break;
            }
        }
    }

    @Override
    public String[] commandArgs() {
        return new String[] {"ign/list/clear"};
    }

    @Override
    public String desc() {
        return "Allows you to select a player for KillAura focus.";
    }
}