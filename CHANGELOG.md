# Changelog

The release workflow publishes the section of the tagged version as the release notes.

## 2.0.0

The first version of this fork, based on HyperChanger 1.2.5 by btm_m. Version numbers start at 2.0.0. For the changes up to 1.2.5, see the [releases of the original](https://github.com/ColdP/HyperChanger/releases).

- The scope now contains only system components and Xiaomi's own apps. Google Play services and all third-party apps have been removed from it, and hooks are no longer installed in any other package.
- Removed the features for AirDrop and Quick Share: the forced AirDrop entry in Mi Share, showing Quick Share transfers in the Dynamic Island, and lifting the limits of Google Play services on devices sold in mainland China. The companion KernelSU module for AirDrop is gone as well. Use separate modules for these features.
- Removed the custom bottom bars of other apps, including Xiaomi Store, Xiaomi Wallet and Mi Fitness, and the avatar corner setting for WeChat. The card faces of Xiaomi Wallet and the setting that removes the watch face trial limit are still available.
- Removed the NetEase Cloud Music mini player on the rear screen.
- Presets exported by older versions can still be imported. The settings of removed features are ignored.
- The search on the home page now finds the settings on many more pages and opens the page that contains them.
