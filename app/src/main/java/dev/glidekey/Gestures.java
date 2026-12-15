package dev.glidekey;

/** Recognize one action per touch sequence. Positions are in dp and times in ms. */
final class Gestures {
    static final class Options {
        int desktop, speed = 1, scroll = 1;
        boolean accelerate = true, natural, momentum = true, shortcuts = true, tapDrag = true;
        boolean haptics = true, awake, mini = true;
    }

    private enum Mode { WAIT, POINT, SCROLL, ZOOM, DONE }
    private enum Action { BACK, FORWARD, PREVIOUS, NEXT, OVERVIEW, DESKTOP, IN, OUT }
    private final Input input;
    private final Options options;
    private final Runnable feedback;
    private Mode mode = Mode.DONE;
    private int count;
    private boolean locked, secondTap, dragging, lifting, moved;
    private float x, y, span, tapX, tapY, velocity;
    private long start, last, tap = -1000, coast;
    private int generation;

    Gestures(Input input, Options options, Runnable feedback) {
        this.input = input;
        this.options = options;
        this.feedback = feedback;
    }

    void lock(boolean enabled) {
        cancel();
        locked = enabled;
        input.button(enabled ? 1 : 0);
    }

    void down(int fingers, float cx, float cy, float distance, long time) {
        boolean stopping = coasting();
        velocity = 0;
        if (fingers == 1) {
            start = time;
            lifting = false;
            moved = stopping;
            mode = Mode.WAIT;
            secondTap = options.tapDrag && !locked && generation == input.generation && time - tap <= 300
                && Math.hypot(cx - tapX, cy - tapY) < 32;
            tap = -1000;
            generation = input.generation;
        } else {
            if (lifting || mode != Mode.WAIT || locked || fingers > 4) mode = Mode.DONE;
            secondTap = false;
        }
        count = fingers;
        x = cx;
        y = cy;
        span = distance;
        last = time;
    }

    void move(float cx, float cy, float distance, long time) {
        if (lifting || mode == Mode.DONE) return;
        float dx = cx - x, dy = cy - y, delta = distance - span;
        float ax = Math.abs(dx), ay = Math.abs(dy);
        if (Math.max(ax, ay) >= 6 || Math.abs(delta) >= 8) moved = true;
        long elapsed = Math.max(1, time - last);
        if (mode == Mode.WAIT) {
            if (count == 1) {
                if (Math.max(ax, ay) < 4) return;
                mode = Mode.POINT;
                if (secondTap) {
                    dragging = true;
                    input.button(1);
                    feedback.run();
                }
            } else if (count == 2) {
                if (options.shortcuts && Math.abs(delta) >= 12 && Math.abs(delta) > Math.max(ax, ay))
                    mode = Mode.ZOOM;
                else if (ay >= 6 && ay >= ax) mode = Mode.SCROLL;
                else if (options.shortcuts && ax >= 44 && ax > ay * 1.5f)
                    shortcut(dx < 0 ? Action.BACK : Action.FORWARD);
                else return;
            } else {
                if (count == 3 && options.shortcuts) {
                    if (ax >= 48 && ax > ay * 1.5f) shortcut(dx < 0 ? Action.PREVIOUS : Action.NEXT);
                    else if (dy <= -48 && ay > ax * 1.5f) shortcut(Action.OVERVIEW);
                }
                return;
            }
        }
        if (mode == Mode.POINT) {
            float gain = options.speed == 0 ? 0.75f : options.speed == 1 ? 1.5f : 3f;
            if (options.accelerate) {
                float rate = (float)Math.hypot(dx, dy) / elapsed;
                gain *= 0.7f + Math.min(1.1f, rate * 0.65f);
            }
            input.move(dx * gain, dy * gain, 0);
        } else if (mode == Mode.SCROLL) {
            float steps = (options.natural ? dy : -dy) / (options.scroll == 0 ? 24 : options.scroll == 1 ? 14 : 9);
            input.move(0, 0, steps);
            velocity = 0.5f * velocity + 0.5f * steps / elapsed;
        } else if (mode == Mode.ZOOM && Math.abs(delta) >= 24) {
            shortcut(delta > 0 ? Action.IN : Action.OUT);
            mode = Mode.ZOOM;
            span = distance;
        }
        x = cx;
        y = cy;
        last = time;
    }

    void lift(long time) {
        if (lifting) return;
        lifting = true;
        if (mode != Mode.SCROLL || !options.momentum || time - last > 70 || Math.abs(velocity) < 0.035f)
            velocity = 0;
    }

    void up(long time) {
        lift(time);
        if (mode == Mode.WAIT && !moved && !locked && time - start < 350) {
            if (count == 1) {
                input.click(1);
                generation = input.generation;
                tap = time;
                tapX = x;
                tapY = y;
            } else if (count == 2) input.click(2);
            else if (count == 3) input.click(4);
            else if (count == 4 && options.shortcuts) shortcut(Action.DESKTOP);
            if (count <= 3) feedback.run();
        }
        if (dragging) input.button(0);
        dragging = false;
        mode = Mode.DONE;
        input.finishMotion();
        coast = time;
        if (time - last > 110) velocity = 0;
        velocity = Math.max(-0.085f, Math.min(0.085f, velocity));
    }

    boolean coasting() {
        return velocity != 0 && generation == input.generation;
    }

    boolean frame(long time) {
        if (!coasting()) return false;
        long elapsed = Math.max(0, time - coast);
        if (elapsed > 80) velocity = 0;
        input.move(0, 0, velocity * elapsed);
        velocity *= (float)Math.exp(-elapsed / 105.0);
        coast = time;
        if (Math.abs(velocity) < 0.005f) {
            velocity = 0;
            input.finishMotion();
        }
        return coasting();
    }

    void cancel() {
        velocity = 0;
        tap = -1000;
        if (dragging) input.button(0);
        dragging = false;
        mode = Mode.DONE;
        input.finishMotion();
    }

    private void shortcut(Action action) {
        boolean mac = options.desktop == 2, windows = options.desktop == 1;
        byte[] key;
        switch (action) {
            case BACK: case FORWARD:
                boolean back = action == Action.BACK;
                key = mac ? Keys.press(Keys.META, back ? 47 : 48) : Keys.press(Keys.ALT, back ? 80 : 79);
                break;
            case PREVIOUS: case NEXT:
                boolean prev = action == Action.PREVIOUS;
                key = windows || mac ? Keys.press(Keys.CTRL | (windows ? Keys.META : 0), prev ? 80 : 79)
                    : Keys.press(Keys.META, prev ? 75 : 78);
                break;
            case OVERVIEW:
                key = mac ? Keys.press(Keys.CTRL, 82) : Keys.press(Keys.META, windows ? 43 : 0);
                break;
            case DESKTOP:
                key = mac ? Keys.press(0, 68) : Keys.press(Keys.META, 7);
                break;
            default:
                key = Keys.press(mac ? Keys.META : Keys.CTRL, action == Action.IN ? 46 : 45);
        }
        input.type(key);
        feedback.run();
        mode = Mode.DONE;
    }
}
