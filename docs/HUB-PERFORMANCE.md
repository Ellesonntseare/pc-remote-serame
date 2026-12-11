# Elleson Hub performance plan

The 52 selected items below define the design scope. The tests describe release checks. They are not measured results. Android hardware decoding appears twice in the original list and shares one implementation.

## Delivery order

1. Record a baseline on the same PC, phone and network. Compare cold and warm starts, median and 95th-percentile input delay, actual displayed frames, memory, battery use and verified transfer throughput.
2. Implement local routing and transfer recovery together. Test a network change during an active session, including Wi-Fi-only transfers.
3. Improve screen responsiveness under load. Test control input while simultaneously copying a large file.
4. Verify document fidelity and folder performance. Finish with Android resource and navigation tests across the five existing tabs.

## Remote desktop

| ID | Design | Verification |
|---|---|---|
| 1 | Select a supported PC hardware encoder automatically. | Confirm the active encoder and test software fallback. |
| 2 | Use the Android hardware decoder shared with item 48. | Verify decoded output, dropped frames and fallback on an unsupported phone. |
| 3 | Adapt bitrate to sustained congestion and recovery. | Reduce available bandwidth, then restore it and check stability. |
| 4 | Reduce resolution under load and restore it when stable. | Verify text clarity and cursor alignment across size changes. |
| 5 | Attempt direct WebRTC when permitted. | Test both a direct session and a failed direct connection. |
| 6 | Send changed screen regions on compatible capture paths. | Compare a scrolling window against the full frame. |
| 7 | Skip unchanged frames while maintaining connection health. | Measure idle bandwidth and first movement after idle. |
| 8 | Discard obsolete frames and keep required reference frames. | Slow decoding and verify recovery without a growing queue. |
| 9 | Offer 60, 90 and 120 FPS only when supported end to end. | Compare actual rendered frames with the requested cap and monitor refresh. |
| 10 | Queue input independently from video. | Verify key releases and mouse clicks under video congestion. |
| 11 | Draw one local cursor with host position correction. | Check for duplicate cursors on multiple monitors. |
| 12 | Adapt a bounded playback buffer to network jitter. | Measure stalls and input delay as jitter rises and falls. |

## File transfers

| ID | Design | Verification |
|---|---|---|
| 13 | Transfer directly over a verified LAN connection. | Check the actual route and local throughput in both directions. |
| 14 | Transfer independent files concurrently with a bounded worker pool. | Compare small-file batches and check for filename conflicts. |
| 15 | Adapt chunk size within negotiated host limits. | Check memory use, retry cost and compatibility with older hosts. |
| 16 | Resume interrupted transfers from confirmed offsets. | Interrupt midway and verify the final file after reconnecting. |
| 17 | Continue authorized transfers in the background. | Lock the phone, switch apps and confirm progress after returning. |
| 18 | Compress only when the saved bytes justify CPU cost. | Compare text, archives, photos and video. |
| 19 | Sync changed files only. | Edit one file in a large folder and verify unchanged files stay untouched. |
| 20 | Stream reads and writes with backpressure. | Transfer a file larger than available memory. |
| 21 | Detect duplicate content and preserve the user's conflict choice. | Test identical names with different contents and vice versa. |
| 22 | Give the queue pause, resume, cancel and priority actions. | Move a small urgent file ahead of pending large jobs. |
| 23 | Allow direct transfer between authorized paired devices. | Verify destination identity and explicit acceptance before sending. |
| 24 | Verify the complete file digest before marking it complete. | Reject a corrupted copy and leave any existing destination intact. |

## PC files and document fidelity

| ID | Design | Verification |
|---|---|---|
| 25 | Load folder contents in pages as the user scrolls. | Open a 10,000-item folder, scroll and return without losing position. |
| 27 | Use Windows indexing for authorized paths with a normal search fallback. | Compare results with indexing off and exclude inaccessible locations. |
| 28 | Show the first rendered page while later pages are prepared. | Time first readable page and verify zoom and page order. |
| 29 | Render using the PC's supported document engine. Keep Open on PC available. | Compare fonts, charts, merged cells, headers, margins and page breaks with the original. If faithful preview is unavailable, label it and offer the original application. |

## Connection

| ID | Design | Verification |
|---|---|---|
| 33 | Discover the paired PC automatically on the LAN. | Check multiple hosts with matching display names. |
| 34 | Prefer the verified local route over the tunnel. | Confirm that a mismatched host is never selected. |
| 35 | Fall back to the configured Cloudflare hostname when permitted. | Confirm the host accepts the hostname before enabling fallback. |
| 36 | Recover sessions on Wi-Fi and mobile network changes. | Preserve the queue and pause Wi-Fi-only transfers on cellular. |
| 42 | Coalesce equivalent requests and suspend inactive polling. | Compare request counts while idle, active and backgrounded. |

## Android

| ID | Design | Verification |
|---|---|---|
| 45 | Use native components for measured bottlenecks. | Compare frame times and bridge traffic before and after. |
| 46 | Bound WebView caches and release unused media. | Repeat connect and disconnect cycles and check retained memory. |
| 47 | Consolidate background tasks. | Check idle wakeups and active transfer continuity. |
| 48 | Share the native hardware video decoder with item 2. | Test rotation, suspend and resume without duplicate decoder sessions. |
| 49 | Adapt performance to battery conditions. | Test charging, unplugged and low-battery states. |
| 50 | Release unused resources on memory pressure. | Preserve drafts and active transfers under memory pressure. |
| 51 | Shorten the startup path. | Measure cold launch to first usable screen. |
| 52 | Initialize optional features on first use. | Check startup work and time to first use of each tool. |
| 53 | Reduce decorative motion on constrained devices. | Verify touch feedback remains visible with motion disabled. |
| 54 | Use the Android system file picker and document providers. | Test local and provider-backed files and revoked access. |

## Interface

| ID | Design | Verification |
|---|---|---|
| 67 | Reuse initialized tab views. | Compare first and subsequent navigation times. |
| 68 | Preserve scroll position, selected folder and drafts per account. | Switch tabs and confirm state is cleared on sign-out. |
| 69 | Show lightweight loading placeholders. | Simulate slow loading, empty results and errors. |
| 70 | Refresh only changed components. | Ensure progress updates do not redraw the whole file list. |
| 71 | Virtualize long lists. | Check scrolling, keyboard focus and selection in large folders. |
| 72 | Cache device details and icons per account. | Verify rename, removal and sign-out invalidate cached data. |
| 73 | Provide a lightweight animation mode shared with Android. | Verify reduced-motion preferences and manual override. |
| 74 | Give immediate feedback for reversible actions. | Roll back on failure and require confirmation of actual transfer completion. |
| 75 | Reuse listeners and in-flight requests. | Repeat tab switches and confirm one event produces one action. |

## Existing components to extend

- The screen renderer retains the latest keyframe and cumulative patch. Smart quality already adjusts scale. The native quality preset currently targets 24 FPS, so higher rates need host and device validation.
- The upload flow already tracks resumable offsets and reads the chunk size from the host. Preserve that contract during parallelization.
- Android has local connection discovery, route verification, a transfer service and a folder sync worker. Reuse those paths and keep the five-tab navigation.
- The Cloudflare service URL was entered by the user. Public routing to https://hub.teamtrader.co.za and host acceptance still require separate verification.
