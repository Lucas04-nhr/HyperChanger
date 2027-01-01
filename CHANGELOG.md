# Changelog

The release workflow publishes the section of the tagged version as the release notes.

## 2.0.0

The first version of this fork, based on HyperChanger 1.2.5 by btm_m. Version numbers start at 2.0.0. For the changes up to 1.2.5, see the [releases of the original](https://github.com/ColdP/HyperChanger/releases).

- The app follows Android’s per-app language setting and now supports Traditional Chinese.
- The package name is now `top.lucas04.hyperchanger`, so this fork can be installed alongside the original.
- The module now hooks only system components and Xiaomi apps. Google Play services and all third-party apps have been removed from its scope. No hooks are installed outside that scope.
- When the app connects to LSPosed, it tries to remove scope entries left over from earlier versions, such as `system`. It does not select any apps automatically.
- Most hooks are installed only when the corresponding feature is enabled, reducing their impact on the system and apps.
- Removed redundant features and code, and simplified the settings hierarchy.
- Other minor improvements.
