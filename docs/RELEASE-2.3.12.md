# Elleson Hub 2.3.12 personal preview

- Android, web and Windows use the Elleson Hub display name and EH artwork. Android keeps its previous application ID and signing certificate.
- New installations use https://hub.teamtrader.co.za. Existing hosts need the matching tunnelHostname in their private config.json. Restart the host after changing it.
- Home and Tools use five shared tabs, tool search and upload progress. The original feature handlers still apply access permissions.
- Browser uploads adjust chunk size within the host limit and check saved offsets after an interrupted request. Automatic recovery stops after three failed attempts or when paused, cancelled or signed out.
- The performance plan in HUB-PERFORMANCE.md lists future work and test criteria. Higher frame rates, device-to-device transfers and PC-rendered Office previews are not part of this build.
