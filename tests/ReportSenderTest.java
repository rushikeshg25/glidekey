package dev.glidekey;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class ReportSenderTest {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }

    static void await(CountDownLatch latch) {
        try { check(latch.await(3, TimeUnit.SECONDS)); }
        catch (InterruptedException e) { throw new AssertionError(e); }
    }

    public static void main(String[] args) {
        Thread caller = Thread.currentThread();
        CountDownLatch blocked = new CountDownLatch(1), resume = new CountDownLatch(1);
        CountDownLatch finished = new CountDownLatch(1);
        List<byte[]> reports = new ArrayList<>();
        Input.Sink transport = (id, bytes) -> {
            check(Thread.currentThread() != caller);
            if (reports.isEmpty()) {
                blocked.countDown();
                await(resume);
            }
            reports.add(bytes);
            if (id == Hid.KEYBOARD && bytes[2] == 0) finished.countDown();
            return true;
        };
        ReportSender sender = new ReportSender(transport, () -> { throw new AssertionError(); });
        Input input = new Input(sender);
        try {
            input.move(5, 1, 0);
            await(blocked);
            for (int i = 1; i < 48; i++) input.move(5, 1, 0);
            input.finishMotion();
            input.move(1, 0, 0);
            input.button(1);
            input.move(12, -4, -1);
            input.move(12, -4, -1);
            input.button(0);
            check(input.type(Keys.press(Keys.CTRL, 4)));
            resume.countDown();
            await(finished);
            check(reports.size() == 9);
            int dx = 0, dy = 0;
            for (int i = 0; i < 3; i++) {
                dx += reports.get(i)[1];
                dy += reports.get(i)[2];
            }
            check(dx == 240 && dy == 48);
            check(Arrays.equals(reports.get(3), Hid.bytes(0, 1, 0, 0)));
            check(Arrays.equals(reports.get(4), Hid.bytes(1, 0, 0, 0)));
            check(Arrays.equals(reports.get(5), Hid.bytes(1, 24, -8, -2)));
            check(Arrays.equals(reports.get(6), new byte[4]));
            check(Arrays.equals(reports.get(7), Keys.press(Keys.CTRL, 4)));
            check(Arrays.equals(reports.get(8), new byte[8]));
        } finally {
            resume.countDown();
            sender.stop(() -> {});
        }
        check(!input.type(Keys.press(0, 5)));

        CountDownLatch failed = new CountDownLatch(1);
        ReportSender broken = new ReportSender((id, data) -> false, failed::countDown);
        broken.send(Hid.MOUSE, new byte[4]);
        await(failed);
        check(!broken.send(Hid.KEYBOARD, new byte[8]));
        broken.stop(() -> {});

        CountDownLatch entered = new CountDownLatch(1), unblock = new CountDownLatch(1);
        CountDownLatch cleaned = new CountDownLatch(1);
        List<Integer> ids = new ArrayList<>();
        ReportSender ending = new ReportSender((id, data) -> {
            ids.add(id);
            entered.countDown();
            await(unblock);
            return true;
        }, () -> { throw new AssertionError(); });
        ending.send(Hid.MOUSE, new byte[4]);
        await(entered);
        ending.send(Hid.KEYBOARD, Keys.press(0, 4));
        ending.stop(cleaned::countDown);
        unblock.countDown();
        await(cleaned);
        check(ids.equals(Arrays.asList(Hid.MOUSE)));
        System.out.println("PASS: slow transport, motion merging, ordering, failure and teardown");
    }
}
