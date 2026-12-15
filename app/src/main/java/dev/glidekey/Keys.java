package dev.glidekey;

/** Physical positions from the USB HID keyboard usage page (US layout). */
final class Keys {
    static final int CTRL = 1, SHIFT = 2, ALT = 4, META = 8;
    private static final String PLAIN = "1234567890-=[]\\;'`,./";
    private static final String UPPER = "!@#$%^&*()_+{}|:\"~<>?";
    private static final int[] CODES = {
        30,31,32,33,34,35,36,37,38,39,45,46,47,48,49,51,52,53,54,55,56
    };

    static byte[] press(int mods, int code) {
        return Hid.bytes(mods, 0, code, 0, 0, 0, 0, 0);
    }

    static byte[] character(char c, boolean capsLock) {
        if (c >= 'a' && c <= 'z') return press(capsLock ? SHIFT : 0, c - 'a' + 4);
        if (c >= 'A' && c <= 'Z') return press(capsLock ? 0 : SHIFT, c - 'A' + 4);
        if (c == ' ') return press(0, 44);
        if (c == '\n') return press(0, 40);
        if (c == '\t') return press(0, 43);
        int index = PLAIN.indexOf(c);
        if (index >= 0) return press(0, CODES[index]);
        index = UPPER.indexOf(c);
        return index >= 0 ? press(SHIFT, CODES[index]) : null;
    }
}
