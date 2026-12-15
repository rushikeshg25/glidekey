package dev.glidekey;

import java.util.ArrayDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** One ordered transport per host. Never hold the queue lock during Bluetooth IPC. */
final class ReportSender implements Input.Sink {
    private final ExecutorService worker = Executors.newSingleThreadExecutor(
        task -> new Thread(task, "GlideKey HID"));
    private final ArrayDeque<Report> pending = new ArrayDeque<>();
    private final Input.Sink transport;
    private final Runnable onFailure;
    private boolean running, failed, stopped;
    private long nextMove;

    ReportSender(Input.Sink transport, Runnable onFailure) {
        this.transport = transport;
        this.onFailure = onFailure;
    }

    @Override public synchronized boolean send(int id, byte[] data) {
        if (stopped || failed) return false;
        Report report = new Report(id, data);
        if (!pending.isEmpty() && pending.getLast().merge(report)) return true;
        // Never silently discard a key-up or button change on a stalled link.
        if (pending.size() >= 64) {
            fail();
            return false;
        }
        pending.add(report);
        if (!running) {
            running = true;
            worker.execute(this::drain);
        } else if (!report.motion) {
            notifyAll();
        }
        return true;
    }

    @Override public synchronized void finishMotion() {
        // A lifted finger cannot contribute another sample to this gesture.
        if (!pending.isEmpty()) pending.getLast().flush = true;
        notifyAll();
    }

    synchronized boolean failed() { return failed; }

    @Override public synchronized boolean busy() { return running && !failed && !stopped; }

    private void drain() {
        while (true) {
            Report report;
            synchronized (this) {
                report = pending.peek();
                if (report == null) {
                    running = false;
                    return;
                }
                // Limit motion-only traffic to 125 Hz. A click or key wakes us immediately.
                long remaining = nextMove - System.nanoTime();
                if (report.motion && !report.flush && pending.size() == 1 && remaining > 0) {
                    try {
                        TimeUnit.NANOSECONDS.timedWait(this, remaining);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        fail();
                        return;
                    }
                    continue;
                }
                pending.remove();
                nextMove = report.motion ? System.nanoTime() + 8_000_000L : 0;
            }
            try {
                if (transport.send(report.id, report.data)) continue;
            } catch (SecurityException revoked) {
                // Permission was lost while connected.
            }
            fail();
            return;
        }
    }

    private synchronized void fail() {
        if (stopped || failed) return;
        failed = true;
        pending.clear();
        onFailure.run();
    }

    synchronized void stop(Runnable cleanup) {
        if (stopped) return;
        stopped = true;
        pending.clear();
        notifyAll();
        worker.execute(cleanup);
        worker.shutdown();
    }

    private static final class Report {
        final int id;
        final byte[] data;
        final boolean motion;
        boolean flush;

        Report(int id, byte[] data) {
            this.id = id;
            this.data = data;
            motion = id == Hid.MOUSE && (data[1] != 0 || data[2] != 0 ||
                (data.length == 4 && data[3] != 0));
        }

        boolean merge(Report next) {
            if (flush || !motion || !next.motion || data[0] != next.data[0] ||
                    data.length != next.data.length) return false;
            for (int i = 1; i < data.length; i++)
                if (Math.abs(data[i] + next.data[i]) > 127) return false;
            for (int i = 1; i < data.length; i++) data[i] += next.data[i];
            return true;
        }
    }
}
