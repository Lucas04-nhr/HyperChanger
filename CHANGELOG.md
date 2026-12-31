# Changelog

The release workflow publishes the section of the tagged version as the release notes.

## 2.0.0

The first version of this fork, based on HyperChanger 1.2.5 by btm_m. Version numbers start at 2.0.0. For the changes up to 1.2.5, see the [releases of the original](https://github.com/ColdP/HyperChanger/releases).

- The app now uses `top.lucas04.hyperchanger` and installs separately from the original.
- In-app updates now come from Lucas04-nhr/HyperChanger. Choose Stable or Nightly, turn off startup checks, or have the app verify downloads and open the system installer. Root installation is no longer used.
- The scope now contains only system components and Xiaomi's own apps. Google Play services and all third-party apps have been removed from it, and hooks are no longer installed in any other package.
- Removed the features for AirDrop and Quick Share: the forced AirDrop entry in Mi Share, showing Quick Share transfers in the Dynamic Island, and lifting the limits of Google Play services on devices sold in mainland China. The companion KernelSU module for AirDrop is gone as well. Use separate modules for these features.
- Removed the custom bottom bars of other apps, including Xiaomi Store, Xiaomi Wallet and Mi Fitness, and the avatar corner setting for WeChat. The card faces of Xiaomi Wallet and the setting that removes the watch face trial limit are still available.
- Removed the NetEase Cloud Music mini player on the rear screen.
- Removed the features that came from other modules or that HyperCeiler already provides:
  - the music lock screen, lyrics (rear screen included), the lock screen capsule and mini player, and the navigation island. Use HyperMusicCover-Enhanced for the music features;
  - the iOS-style notification center;
  - the custom Dock of the launcher. The vertical offset of the Dock icons is still available, now on the "Icons & Material" page;
  - the collapsed island smoothing, the spacing between the large and small islands, and the face unlock island;
  - the battery and power saving features, the option that keeps the video toolbox running at high temperatures, GPU tuning and the cloud control switches of Joyose and the HTML viewer;
  - the environment detection page and the related diagnostics.
- The switch that unlocks all focus notifications and islands has moved to the page for removing notification limits.
- The lock screen unlock transition no longer offers the Liquid Glass material. If it was selected, Soft Glass is used instead.
- If you have solidified the launcher with an older version, restore the launcher with that version first, then solidify it again with this one. A solidified launcher keeps the old native patches.
- Presets exported by older versions can still be imported. The settings of removed features are ignored.
- The search on the home page now finds the settings on many more pages and opens the page that contains them.
