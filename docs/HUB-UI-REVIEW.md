# Hub workspace review

This review covers the web UI delivered by the Windows host to Android and browsers. The inventory included 503 tracked files before adding this report. Automated checks covered JavaScript, JSON, resource references and native project XML. Manual review focused on the changed screens, bundle delivery and all three GitHub workflows.

## Findings and changes

1. The previous release shipped new Home and Tools views alongside the old Explorer, Remote and Settings layouts. The prototype Settings HTML was outside the production bundle. The updated host now styles the actual authenticated controls.
2. The original clipboard placed link sharing before text. Text, Image and Link now have distinct views. Link polling pauses on Text. Text and Image share Send to PC, Get from PC, Paste and Copy. Image selection and saving remain available when system clipboard access fails.
3. The Files device switch lived in the desktop status footer. It now remains accessible above the list. More exposes the original folder tabs and commands. Documents still use the existing preview engine. Original-layout Office rendering remains outstanding.
4. The phone workspace can move the dock into a separate container. The toolbar now belongs to the dock and follows it. Pointer gestures, resize controls, monitor selection and app switching use the existing handlers.
5. Settings sections mount asynchronously. The directory and quick settings now initialize with those sections. Search filters live controls. The standalone design inventory still contains future features.
6. The browser bundle is rebuilt when allowlisted source files change. The service worker does not cache authenticated documents. An open WebView needs a new page load to obtain changed code.

## Delivery and tests

- Android APK workflow runs for Android source or build changes. This update changes host assets and tests only. The existing APK loads the new UI from the host.
- Windows installer workflow copies public assets, verifies the packaged host and builds the installer. The local installation receives a backed-up web asset update without replacing the running server or changing login state.
- Host checks run portable tests and Windows tests. The added interface test signs in to the served bundle and checks navigation, clipboard modes, draft preservation and Settings search. A separate touch-browser smoke test checks real rendered layout.
- Remaining risks include device-specific clipboard access, small landscape screens, inactive old shortcuts and old branding in a few Windows helper labels. Legacy download directory and discovery compatibility names should remain intact.
