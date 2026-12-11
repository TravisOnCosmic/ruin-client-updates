package client.ashido.base.target;

public class Focus {

    private static String focusName = "";

    public static void setFocus(String name) {
        focusName = name;
    }

    public static void clearFocus() {
        focusName = "";
    }

    public static String getFocus() {
        return focusName;
    }

    public static boolean hasFocus() {
        return focusName != null && !focusName.isEmpty();
    }

    public static boolean isFocused(String name) {
        return hasFocus() && focusName.equalsIgnoreCase(name);
    }
}