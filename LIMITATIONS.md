# Limitations

No root, ADB or privileged APIs. The local VPN drops routed traffic only; system exceptions and tethering compatibility must be tested on hardware. Hotspot callbacks require API 36; automatic start requires a visible activity and prior VPN consent. VPN failure is fail-open. Concurrent VPNs are unsupported. Mobile counters are not per-client. Debug signing is not persistent across CI runners; updates require matching signing certificates. No stable release until hardware and signing gates pass.
