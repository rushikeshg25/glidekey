package dev.glidekey;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class GesturesTest {
    private final List<byte[]> reports = new ArrayList<>();
    private final Gestures.Options options = new Gestures.Options();
    private final Input input = new Input((id, bytes) -> reports.add(bytes));
    private final Gestures pad = new Gestures(input, options, () -> {});
    private long time;

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }

    private void start(int count) {
        reports.clear();
        time += 500;
        for (int i = 1; i <= count; i++)
            pad.down(i, 0, 0, i == 2 ? 100 : 0, time++);
    }

    private void swipe(int count, int x, int y) {
        start(count);
        pad.move(x, y, count == 2 ? 100 : 0, time += 15);
        pad.lift(time++);
        pad.move(180, 0, 0, time++);
        pad.up(time++);
    }

    private void expect(byte[]... expected) {
        check(reports.size() == expected.length);
        for (int i = 0; i < expected.length; i++)
            if (!Arrays.equals(reports.get(i), expected[i]))
                throw new AssertionError(Arrays.toString(reports.get(i)) + " expected " + Arrays.toString(expected[i]));
    }

    private void shortcut(int mods, int key) {
        expect(Keys.press(mods, key), new byte[8]);
    }

    private void test() {
        for (int fingers = 1; fingers <= 3; fingers++) {
            start(fingers);
            pad.up(time++);
            expect(Hid.bytes(1 << (fingers - 1), 0, 0, 0), new byte[4]);
        }
        swipe(2, -50, 0); shortcut(Keys.ALT, 80);
        swipe(2, 55, 0); shortcut(Keys.ALT, 79);
        swipe(3, 0, -55); shortcut(Keys.META, 0);
        swipe(3, -55, 0); shortcut(Keys.META, 75);
        swipe(3, 55, 0); shortcut(Keys.META, 78);
        swipe(3, 20, 0); expect();
        swipe(4, 20, 0); expect();
        start(4); pad.up(time++); shortcut(Keys.META, 7);
        start(5); pad.up(time++); expect();
        options.desktop = 1;
        swipe(3, 0, -60); shortcut(Keys.META, 43);
        swipe(3, 60, 0); shortcut(Keys.CTRL | Keys.META, 79);
        options.desktop = 2;
        swipe(2, -60, 0); shortcut(Keys.META, 47);
        swipe(3, -60, 0); shortcut(Keys.CTRL, 80);
        swipe(3, 0, -60); shortcut(Keys.CTRL, 82);
        start(4); pad.up(time++); shortcut(0, 68);
        start(2);
        pad.move(0, 0, 128, time++);
        pad.move(0, 0, 100, time++);
        pad.up(time++);
        expect(Keys.press(Keys.META, 46), new byte[8], Keys.press(Keys.META, 45), new byte[8]);
        options.shortcuts = false;
        swipe(2, -60, 0); expect();
        swipe(3, 0, -60); expect();
        start(4); pad.up(time++); expect();

        options.accelerate = false;
        start(1);
        pad.up(time++);
        pad.down(1, 0, 0, 0, time += 100);
        pad.move(10, 0, 0, time++);
        pad.cancel();
        expect(Hid.bytes(1,0,0,0), new byte[4], Hid.bytes(1,0,0,0), Hid.bytes(1,15,0,0), new byte[4]);
        pad.lock(true);
        swipe(1, 10, 0);
        expect(Hid.bytes(1,15,0,0));
        pad.lock(false);
        check(reports.get(1)[0] == 0);
        options.accelerate = true;
        start(1); pad.move(10, 0, 0, time += 60); pad.up(time++);
        int slow = reports.get(0)[1];
        swipe(1, 10, 0);
        check(reports.get(0)[1] > slow);
        swipe(2, 0, -28);
        expect(Hid.bytes(0,0,0,2));
        check(pad.coasting());
        check(pad.frame(time += 16));
        input.type(Keys.press(0, 4));
        check(!pad.frame(time += 16));
        options.natural = true;
        options.momentum = false;
        swipe(2, 0, -28);
        expect(Hid.bytes(0,0,0,-2));
        check(!pad.coasting());
        options.momentum = true;
        swipe(2, 0, 42);
        int frames = 0;
        while (pad.frame(time += 16)) check(++frames < 30);
        check(frames > 0);
        swipe(2, 0, 42);
        reports.clear();
        pad.down(1, 0, 0, 0, time += 35);
        check(!pad.coasting());
        pad.up(time++);
        expect(); // Tapping to stop momentum must not click the item underneath.

        start(1); pad.up(time++);
        reports.clear();
        input.type(Keys.press(0, 4));
        pad.down(1, 0, 0, 0, time += 80);
        pad.move(12, 0, 0, time += 10);
        pad.up(time++);
        check(reports.size() == 3 && reports.get(2)[0] == 0);

        start(2); pad.move(0, 36, 100, time += 10);
        pad.lift(time++);
        input.click(1);
        pad.up(time++);
        check(!pad.coasting());
    }

    public static void main(String[] args) {
        new GesturesTest().test();
        System.out.println("PASS: taps, drag cancellation, acceleration, momentum and desktop gestures");
    }
}
