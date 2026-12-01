# Persistent signing

Configure repository Actions secrets RAHA_KEYSTORE_B64, RAHA_STORE_PASSWORD, RAHA_KEY_ALIAS, RAHA_KEY_PASSWORD with a privately retained keystore. Never commit keys. Without these secrets CI uses an ephemeral debug key. SIGNING.txt reports the APK certificate. Existing installations can only update if signed with the same certificate; older debug installations may require export, uninstall, reinstall and restore. This is still a debug prerelease, not production signing validation.
