package fi.dy.masa.eagler;

public class MouseButtons {
    public static int getButtonCount() {
        return 8;
    }

    public static String getButtonName(int button) {
        return button < 0 ? null : "BUTTON" + button;
    }

    public static int getButtonIndex(String name) {
        try {
            return name.startsWith("BUTTON") ? Integer.parseInt(name.substring(6)) : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
