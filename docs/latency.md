# How GlideKey reduced input lag

A swipe could delay the next keystroke because the same Android thread handled touch events and waited for Bluetooth. [The fix](https://github.com/rushikeshg25/glidekey/commit/71a96a390d032b82834171b2f01ce2dd09a6be0e) moved Bluetooth sends to one worker per computer and combined compatible movements waiting in the queue.

## Why it felt slow

GlideKey sends small messages called HID reports. A mouse report describes relative movement, wheel movement and button state. A keystroke needs a press report and a release report.

At 120 touch updates per second, a new movement can arrive every 8.3 ms. If each send takes 12 ms, the app falls behind by about 3.7 ms per movement. After 30 movements, the next key can wait over 100 ms before its press even reaches the Bluetooth service.

## What changed in v0.1.1

1. [Session](../app/src/main/java/dev/glidekey/Session.java) creates one [ReportSender](../app/src/main/java/dev/glidekey/ReportSender.java) per connection. The UI enqueues input and returns. The worker calls Android without holding the queue lock.
2. Adjacent movements can share a report if the button state and report format match and each combined axis fits in −127 through 127. For example, moving right by 5 and then 7 can become one move of 12. A click between them keeps the moves separate.
3. When only one movement is pending, the worker can wait for the remainder of an 8 ms interval. A key or button wakes it immediately. Earlier moves still go first, so a click lands at the intended position.
4. The queue holds at most 64 pending reports. If a send fails or the queue fills, GlideKey ends the session instead of silently losing a release. Disconnecting clears the backlog. A new computer gets a fresh sender.
5. The trackpad requests unbuffered touch events and retains small movements until they cross the gesture threshold. The text composer checks whether the previous key is still in flight before sending another one.

## What the measurements mean

A local JVM simulation scheduled 30 moves at 120 Hz and then a key. Each simulated send occupied the caller for a fixed time. The figures below are the median of five runs, measured from the scheduled key time until the transport received the press.

| Time per simulated send | Synchronous sender | v0.1.1 sender |
| --- | ---: | ---: |
| 0 ms | 0.12 ms | 0.31 ms |
| 5 ms | 0.08 ms | 0.22 ms |
| 12 ms | 118.76 ms | 9.53 ms |

The worker adds a small scheduling cost when sends are already fast. Its main benefit appears when input arrives faster than the transport can handle it. In a separate burst test with 48 moves and 5 ms sends, the next key reached the transport in about 16 ms, down from 246 ms.

These measurements exclude radio transmission, the computer's Bluetooth stack and screen refresh. They cannot predict the delay on a particular phone or computer.

## Finishing a swipe in v0.1.2

The 8 ms interval helps combine samples while a finger is moving. Once the finger lifts, there are no more samples from that swipe. Previously the final movement could still wait for the rest of that interval.

[Trackpad](../app/src/main/java/dev/glidekey/Trackpad.java) now calls `finishMotion()` when a gesture ends or Android cancels it. The sender wakes up, skips the remaining wait for the last queued movement and keeps the next swipe separate. Clicks and keys stay in order.

In a local test, a simulated transport received one movement. About 2 ms later the test queued a second movement and ended the swipe. Across 51 runs per version, the median time from queuing that last movement to the transport receiving it fell from **6.31 ms to 0.18 ms**. This isolates the wait inside GlideKey. A busy Bluetooth link can still delay delivery.

## Check for regressions

Run `scripts/test.sh` from the repository root. [ReportSenderTest](../tests/ReportSenderTest.java) deliberately blocks a send while the caller queues a swipe, a drag and a keyboard shortcut. It checks the movement totals, press and release order, failure handling and cleanup. It avoids timing thresholds that would vary with machine load.

For a physical test, follow the [input latency checks](testing.md#input-latency-checks). A delay only on the first swipe after idle needs separate investigation from a delay that grows during continuous movement.
