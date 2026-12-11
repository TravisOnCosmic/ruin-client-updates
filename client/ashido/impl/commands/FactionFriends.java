package client.ashido.impl.commands;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import client.ashido.base.command.BaseCommand;
import client.ashido.base.event.EventImpl;
import client.ashido.base.event.EventProcessor;
import client.ashido.base.target.Targets;
import client.ashido.base.utilities.StringUtils;
import client.ashido.impl.events.GameTickEvent;

/** Imports the member list returned by the server's /f f command. */
public final class FactionFriends extends BaseCommand {
    private static final Pattern HEADER = Pattern.compile("\\[\\s*(.*?)\\s*\\(#\\d+\\)\\s*\\]");
    private static final long TIMEOUT_MS = 10000L;
    private static FactionFriends instance;

    private final Set<String> members = new LinkedHashSet<String>();
    private long requestedAt;
    private String faction;
    private boolean onlineSeen, offlineSeen;

    public FactionFriends() {
        setNames(new String[] { "friendfaction", "factionfriends", "ffriends" });
        instance = this;
        EventProcessor.register(this);
    }

    @Override public void execute(String[] args) {
        if (mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (requestedAt != 0 && System.currentTimeMillis() - requestedAt < TIMEOUT_MS) {
            StringUtils.sendClientMessage("Already waiting for /f f.");
            return;
        }
        reset();
        requestedAt = System.currentTimeMillis();
        mc.thePlayer.sendChatMessage("/f f");
        StringUtils.sendClientMessage("Reading faction members from /f f...");
    }

    /** Called only for server chat after NetHandlerPlayClient switches to the client thread. */
    public static void onServerChat(String message) {
        if (instance != null) instance.accept(message);
    }

    private void accept(String message) {
        if (requestedAt == 0 || message == null) return;
        if (System.currentTimeMillis() - requestedAt >= TIMEOUT_MS) {
            timeout();
            return;
        }
        for (String line : message.split("\\r?\\n")) {
            String plain = line.replaceAll("(?i)\\u00a7[0-9a-fk-or]", "")
                    .replace('\u00a0', ' ').trim();
            Matcher header = HEADER.matcher(plain);
            if (header.find()) {
                faction = header.group(1).trim();
                members.clear();
                onlineSeen = offlineSeen = false;
                continue;
            }
            if (faction == null) continue;
            FactionRosterParser.Row row = FactionRosterParser.parse(plain);
            if (row == null) continue;
            members.addAll(row.names);
            if (row.online) onlineSeen = true;
            else offlineSeen = true;
        }
        if (onlineSeen && offlineSeen) finish();
    }

    private void finish() {
        int added = 0;
        String self = mc.thePlayer.getName();
        for (String name : members) {
            if (name.equalsIgnoreCase(self) || Targets.isFriend(name)) continue;
            Targets.addFriend(name, name);
            added++;
        }
        if (added > 0) Targets.save();
        StringUtils.sendClientMessage("Friended " + added + " members of " + faction
                + " (" + members.size() + " listed).");
        reset();
    }

    @EventImpl public void onTick(GameTickEvent event) {
        if (requestedAt == 0) return;
        if (mc.thePlayer == null || mc.theWorld == null) {
            reset();
        } else if (System.currentTimeMillis() - requestedAt >= TIMEOUT_MS) {
            timeout();
        }
    }

    private void timeout() {
        StringUtils.sendClientMessage("Could not read both /f f member lines; no friends were added.");
        reset();
    }

    private void reset() {
        requestedAt = 0;
        faction = null;
        onlineSeen = offlineSeen = false;
        members.clear();
    }

    @Override public String[] commandArgs() { return new String[] { ".friendfaction" }; }
    @Override public String desc() { return "Friend everyone listed in your faction's /f f output"; }
}
