package client.ashido.impl.commands;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses the member rows printed by /f f, including nickname + account pairs. */
public final class FactionRosterParser {
    private static final Pattern ROW = Pattern.compile(
            "(?i)^\\s*(Online|Offline)\\s*\\((\\d+)\\s*/\\s*\\d+\\)\\s*:\\s*(.*?)\\s*$");
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

    private FactionRosterParser() { }

    public static Row parse(String raw) {
        if (raw == null) return null;
        String plain = raw.replaceAll("(?i)\\u00a7[0-9a-fk-or]", "")
                .replace('\u00a0', ' ').replace('\u202f', ' ');
        Matcher row = ROW.matcher(plain);
        if (!row.matches()) return null;
        int expected;
        try { expected = Integer.parseInt(row.group(2)); }
        catch (NumberFormatException invalid) { return null; }
        if (expected > 1000) return null;
        List<String> names = new ArrayList<String>();
        String contents = row.group(3);
        if (!contents.isEmpty()) {
            for (String entry : contents.split(",")) {
                String trimmed = entry.trim();
                if (trimmed.isEmpty()) continue;
                String[] words = trimmed.split("\\s+");
                String account = words[words.length - 1].replaceFirst("^\\*+", "");
                if (!USERNAME.matcher(account).matches()) return null;
                names.add(account);
            }
        }
        if (names.size() != expected) return null;
        return new Row("Online".equalsIgnoreCase(row.group(1)), names);
    }

    public static final class Row {
        public final boolean online;
        public final List<String> names;

        private Row(boolean online, List<String> names) {
            this.online = online;
            this.names = Collections.unmodifiableList(names);
        }
    }
}
