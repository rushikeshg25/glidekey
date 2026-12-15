package dev.glidekey;

/** Sends complete input transitions. Stop on failure so a new host never inherits a gesture. */
final class Input {
    interface Sink {
        boolean send(int id, byte[] report);
        default void finishMotion() {}
        default boolean busy() { return false; }
    }

    void finishMotion() { sink.finishMotion(); }
    boolean busy() { return sink.busy(); }
    private final Sink sink;
    private int buttons;
    private float x, y, wheel;
    boolean capsLock;
    boolean boot;
    int generation; // A key or button interrupts any inertial scroll.

    Input(Sink sink) { this.sink = sink; }

    boolean type(byte[] key) {
        generation++;
        return sink.send(Hid.KEYBOARD, key) && sink.send(Hid.KEYBOARD, new byte[8]);
    }

    boolean button(int mask) {
        generation++;
        buttons = mask;
        return sink.send(Hid.MOUSE, mouse(0, 0, 0));
    }

    void click(int mask) {
        if (button(mask)) button(0);
    }

    void move(float dx, float dy, float scroll) {
        x += dx;
        y += dy;
        // An unfinished wheel step from a flick must not swallow the first reverse step.
        if (wheel * scroll < 0) wheel = 0;
        wheel += boot ? 0 : scroll;
        while (Math.abs(x) >= 1 || Math.abs(y) >= 1 || Math.abs(wheel) >= 1) {
            int a = step(x), b = step(y), c = step(wheel);
            x -= a;
            y -= b;
            wheel -= c;
            if (!sink.send(Hid.MOUSE, mouse(a, b, c))) break;
        }
    }

    private static int step(float value) { return Math.max(-127, Math.min(127, (int) value)); }

    byte[] mouse(int dx, int dy, int scroll) {
        return boot ? Hid.bytes(buttons, dx, dy) : Hid.bytes(buttons, dx, dy, scroll);
    }

    void release() {
        x = y = wheel = 0;
        button(0);
        sink.send(Hid.KEYBOARD, new byte[8]);
    }

    void reset() {
        buttons = 0;
        x = y = wheel = 0;
        boot = capsLock = false;
    }
}
