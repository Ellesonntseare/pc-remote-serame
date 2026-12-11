# Elleson Hub design branch

This is a UI source draft based on the upstream personal preview. Home and Tools use the new layout. The separate Settings HTML is a clickable design inventory with browser-local preferences. Its device actions are placeholders. The app uses EH launcher artwork.

## Host migration

New clients use https://hub.teamtrader.co.za. Existing host configurations must use the same hostname. Register the Google callback https://hub.teamtrader.co.za/api/auth/google/callback. Test sign-in, local fallback, WebSocket reconnect and large transfers before retiring the previous hostname. Browser data is origin-specific, so sign-in may be needed again.

## Files acceptance criteria

Browse authorized PC directories with original names, extensions and paths. For exact layout, display pages rendered by the originating PC application, or let the user explicitly open the document in that app through Remote. Do not silently substitute extracted text. Check page count, fonts, images, tables, formulas and page breaks against desktop originals.

Prefer a verified direct LAN connection when available. Keep uploads and downloads running across navigation. Show progress, remaining time, pause, resume and retry. Test both directions with batches and large files, disconnect and resume without duplicates, compare file hashes and record throughput against the current version. Document rendering and throughput changes are pending.

## Settings

Gamepad stays hidden until explicitly enabled under Remote controls. Native integrations, control profiles, and device settings shown in the design preview require implementation and device testing.
