package dev.glidekey;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

public final class InputTest {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }

    public static void main(String[] args) {
        // Parse the short items independently to catch drift in the wire sizes.
        int id = 0, size = 0, count = 0, depth = 0;
        int[] in = new int[3], out = new int[3];
        byte[] desc = Hid.descriptor();
        for (int i = 0; i < desc.length;) {
            int tag = desc[i++] & 255;
            check((tag & 3) <= 1);
            int v = (tag & 1) == 0 ? 0 : desc[i++] & 255;
            switch (tag) {
                case 0x85: id = v; break;
                case 0x75: size = v; break;
                case 0x95: count = v; break;
                case 0x81: in[id] += size * count; break;
                case 0x91: out[id] += size * count; break;
                case 0xa1: depth++; break;
                case 0xc0: check(--depth >= 0); break;
            }
        }
        check(depth == 0 && in[1] == 64 && in[2] == 32 && out[1] == 8);
        HashSet<String> unique = new HashSet<>();
        for (char c = 32; c <= 126; c++) {
            byte[] key = Keys.character(c, false);
            check(key != null && unique.add(Arrays.toString(key)));
        }
        check(Keys.character('é', false) == null);
        check(Keys.character('a', true)[0] == Keys.SHIFT);
        check(Keys.character('Z', true)[0] == 0);
        check(Keys.character('@', false)[2] == 31);
        check(Keys.character('\n', false)[2] == 40);
        check(Keys.character('\t', false)[2] == 43);

        List<byte[]> sent = new ArrayList<>();
        Input input = new Input((report, bytes) -> {
            check(bytes.length == in[report] / 8);
            return sent.add(bytes);
        });
        input.type(Keys.press(Keys.META, 6));
        check(sent.get(0)[0] == 8 && Arrays.equals(sent.get(1), new byte[8]));
        input.button(1);
        input.move(0.5f, 0, 0);
        check(sent.size() == 3);
        input.move(254.5f, -128, -2);
        check(Arrays.equals(sent.get(3), Hid.bytes(1, 127, -127, -2)));
        check(Arrays.equals(sent.get(4), Hid.bytes(1, 127, -1, 0)));
        check(Arrays.equals(sent.get(5), Hid.bytes(1, 1, 0, 0)));
        input.release();
        check(Arrays.equals(sent.get(6), new byte[4]));
        check(Arrays.equals(sent.get(7), new byte[8]));
        sent.clear();
        input.click(2);
        check(Arrays.equals(sent.get(0), Hid.bytes(2, 0, 0, 0)));
        check(Arrays.equals(sent.get(1), new byte[4]));
        sent.clear();
        input.move(0, 0, 0.75f);
        check(sent.isEmpty());
        input.move(0, 0, 0.25f);
        check(Arrays.equals(sent.get(0), Hid.bytes(0, 0, 0, 1)));
        input.button(1);
        input.capsLock = true;
        input.boot = true;
        check(input.mouse(1, 2, 3).length == 3);
        input.reset();
        check(!input.boot && !input.capsLock && Arrays.equals(input.mouse(0, 0, 0), new byte[4]));
        int[] attempts = {0};
        Input failed = new Input((report, bytes) -> { attempts[0]++; return false; });
        failed.move(-600, 500, 0);
        check(attempts[0] == 1);
        check(!new Input((report, bytes) -> false).type(new byte[8]));
        System.out.println("PASS: report sizes, 95 ASCII keys, modifiers, motion and releases");
    }
}
