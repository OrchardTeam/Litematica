package fi.dy.masa.eagler;

import java.util.HashMap;
import java.util.Map;
import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;

public class Keyboard extends KeyboardConstants {
    private static final int COUNT = 256;
    private static Map<String, Integer> names;

    public static void enableRepeatEvents(boolean on) {
        net.lax1dude.eaglercraft.v1_8.Keyboard.enableRepeatEvents(on);
    }

    public static int getEventKey() {
        return net.lax1dude.eaglercraft.v1_8.Keyboard.getEventKey();
    }

    public static boolean getEventKeyState() {
        return net.lax1dude.eaglercraft.v1_8.Keyboard.getEventKeyState();
    }

    public static boolean isKeyDown(int key) {
        return net.lax1dude.eaglercraft.v1_8.Keyboard.isKeyDown(key);
    }

    public static int getKeyCount() {
        return COUNT;
    }

    public static String getKeyName(int key) {
        for (Map.Entry<String, Integer> entry : names().entrySet()) {
            if (entry.getValue() == key) {
                return entry.getKey();
            }
        }
        return null;
    }

    public static int getKeyIndex(String name) {
        Integer key = names().get(name);
        return key == null ? KEY_NONE : key;
    }

    private static Map<String, Integer> names() {
        if (names == null) {
            names = new HashMap<>();
            names.put("NONE", KEY_NONE);
            names.put("ESCAPE", KEY_ESCAPE);
            names.put("1", KEY_1);
            names.put("2", KEY_2);
            names.put("3", KEY_3);
            names.put("4", KEY_4);
            names.put("5", KEY_5);
            names.put("6", KEY_6);
            names.put("7", KEY_7);
            names.put("8", KEY_8);
            names.put("9", KEY_9);
            names.put("0", KEY_0);
            names.put("MINUS", KEY_MINUS);
            names.put("EQUALS", KEY_EQUALS);
            names.put("BACK", KEY_BACK);
            names.put("TAB", KEY_TAB);
            names.put("Q", KEY_Q);
            names.put("W", KEY_W);
            names.put("E", KEY_E);
            names.put("R", KEY_R);
            names.put("T", KEY_T);
            names.put("Y", KEY_Y);
            names.put("U", KEY_U);
            names.put("I", KEY_I);
            names.put("O", KEY_O);
            names.put("P", KEY_P);
            names.put("LBRACKET", KEY_LBRACKET);
            names.put("RBRACKET", KEY_RBRACKET);
            names.put("RETURN", KEY_RETURN);
            names.put("LCONTROL", KEY_LCONTROL);
            names.put("A", KEY_A);
            names.put("S", KEY_S);
            names.put("D", KEY_D);
            names.put("F", KEY_F);
            names.put("G", KEY_G);
            names.put("H", KEY_H);
            names.put("J", KEY_J);
            names.put("K", KEY_K);
            names.put("L", KEY_L);
            names.put("SEMICOLON", KEY_SEMICOLON);
            names.put("APOSTROPHE", KEY_APOSTROPHE);
            names.put("GRAVE", KEY_GRAVE);
            names.put("LSHIFT", KEY_LSHIFT);
            names.put("BACKSLASH", KEY_BACKSLASH);
            names.put("Z", KEY_Z);
            names.put("X", KEY_X);
            names.put("C", KEY_C);
            names.put("V", KEY_V);
            names.put("B", KEY_B);
            names.put("N", KEY_N);
            names.put("M", KEY_M);
            names.put("COMMA", KEY_COMMA);
            names.put("PERIOD", KEY_PERIOD);
            names.put("SLASH", KEY_SLASH);
            names.put("RSHIFT", KEY_RSHIFT);
            names.put("MULTIPLY", KEY_MULTIPLY);
            names.put("LMENU", KEY_LMENU);
            names.put("SPACE", KEY_SPACE);
            names.put("CAPITAL", KEY_CAPITAL);
            names.put("F1", KEY_F1);
            names.put("F2", KEY_F2);
            names.put("F3", KEY_F3);
            names.put("F4", KEY_F4);
            names.put("F5", KEY_F5);
            names.put("F6", KEY_F6);
            names.put("F7", KEY_F7);
            names.put("F8", KEY_F8);
            names.put("F9", KEY_F9);
            names.put("F10", KEY_F10);
            names.put("NUMLOCK", KEY_NUMLOCK);
            names.put("SCROLL", KEY_SCROLL);
            names.put("NUMPAD7", KEY_NUMPAD7);
            names.put("NUMPAD8", KEY_NUMPAD8);
            names.put("NUMPAD9", KEY_NUMPAD9);
            names.put("SUBTRACT", KEY_SUBTRACT);
            names.put("NUMPAD4", KEY_NUMPAD4);
            names.put("NUMPAD5", KEY_NUMPAD5);
            names.put("NUMPAD6", KEY_NUMPAD6);
            names.put("ADD", KEY_ADD);
            names.put("NUMPAD1", KEY_NUMPAD1);
            names.put("NUMPAD2", KEY_NUMPAD2);
            names.put("NUMPAD3", KEY_NUMPAD3);
            names.put("NUMPAD0", KEY_NUMPAD0);
            names.put("DECIMAL", KEY_DECIMAL);
            names.put("F11", KEY_F11);
            names.put("F12", KEY_F12);
            names.put("F13", KEY_F13);
            names.put("F14", KEY_F14);
            names.put("F15", KEY_F15);
            names.put("F16", KEY_F16);
            names.put("F17", KEY_F17);
            names.put("F18", KEY_F18);
            names.put("KANA", KEY_KANA);
            names.put("F19", KEY_F19);
            names.put("CONVERT", KEY_CONVERT);
            names.put("NOCONVERT", KEY_NOCONVERT);
            names.put("YEN", KEY_YEN);
            names.put("NUMPADEQUALS", KEY_NUMPADEQUALS);
            names.put("CIRCUMFLEX", KEY_CIRCUMFLEX);
            names.put("AT", KEY_AT);
            names.put("COLON", KEY_COLON);
            names.put("UNDERLINE", KEY_UNDERLINE);
            names.put("KANJI", KEY_KANJI);
            names.put("STOP", KEY_STOP);
            names.put("AX", KEY_AX);
            names.put("UNLABELED", KEY_UNLABELED);
            names.put("NUMPADENTER", KEY_NUMPADENTER);
            names.put("RCONTROL", KEY_RCONTROL);
            names.put("SECTION", KEY_SECTION);
            names.put("NUMPADCOMMA", KEY_NUMPADCOMMA);
            names.put("DIVIDE", KEY_DIVIDE);
            names.put("SYSRQ", KEY_SYSRQ);
            names.put("RMENU", KEY_RMENU);
            names.put("FUNCTION", KEY_FUNCTION);
            names.put("PAUSE", KEY_PAUSE);
            names.put("HOME", KEY_HOME);
            names.put("UP", KEY_UP);
            names.put("PRIOR", KEY_PRIOR);
            names.put("LEFT", KEY_LEFT);
            names.put("RIGHT", KEY_RIGHT);
            names.put("END", KEY_END);
            names.put("DOWN", KEY_DOWN);
            names.put("NEXT", KEY_NEXT);
            names.put("INSERT", KEY_INSERT);
            names.put("DELETE", KEY_DELETE);
            names.put("CLEAR", KEY_CLEAR);
            names.put("LMETA", KEY_LMETA);
            names.put("RMETA", KEY_RMETA);
            names.put("APPS", KEY_APPS);
            names.put("POWER", KEY_POWER);
            names.put("SLEEP", KEY_SLEEP);
        }
        return names;
    }
}
