# Changelog

The release workflow publishes the section of the tagged version as the release notes.

## 2.0.0

The first version of this fork, based on HyperChanger 1.2.5 by btm_m. Version numbers start at 2.0.0. For the changes up to 1.2.5, see the [releases of the original](https://github.com/ColdP/HyperChanger/releases).

- Search is now at the top of Configure. Home shows framework status, device details and software versions. The master switch is now only at the top of Settings. Configure groups detailed options with fewer subpages. Settings groups General and module presets separately. Switching pages and tabs now gives haptic feedback.
- Swipe between Home, Configure and Settings. Detail pages use compact titles. Scrolling to either end of a list or collapsing a large title gives haptic feedback.
- Pull down on Home to recheck hook status. Tap the home status card seven times to open troubleshooting. A single tap no longer opens the framework manager.
- A yellow card warns about potentially old or failed hooks. Matching hook fingerprints prevent restart warnings after UI-only updates. The star icon next to Select All in the top-right corner of the restart page selects apps that may still be running older hooks.
- Restart suggestions now check running processes, including background processes. Restart skips apps that have already closed. Scanning again refreshes recommendations without clearing manual selections.
- General replaces App shortcuts in Settings and groups Module shortcuts and Update checks separately. Manual checks are in About. Removed the separate changelog links. Restart buttons and card corners follow Miuix. About groups project and third-party licenses together.
- Reduced the version number size in About and its Settings entry.
- About no longer shows the build date or plays a confetti animation when you tap the version number five times.
- Replaced the four timed prompts for preinstalled app privacy controls with an inline warning.
- The app is now called Hyper Changer. The adaptive icon keeps only the original sliders, without the circular backdrop, and follows system colors. The shortcut in system settings keeps its own icon. About credits the maintainer and ColdP without showing device details, upstream contact channels or donation links.
- The splash screen now shows the slider icon on a light or dark background. The icon scales up as the screen fades out.
- Module Safety now shows options, system status and logs on one page, without the information tab or preview shortcuts. Select All appears in the top-right corner of the partial safe mode and process reload sheets.
- System status shows scope warnings. Exported logs include diagnostics and event summaries instead of raw messages.
- About now shows build information and contributors, links to licenses, and lets you check for updates, review onboarding or withdraw consent.
- Removed the COUI component library bundled with the old interface.
- The Miuix theme page now includes language settings. Presets include theme settings but not the language or background image. Category icons use the Hyper style. Custom colors, palettes, color specifications, interface styles and glass material and version selectors have been removed.
- Search mode shows a smaller, centered hint below the empty search field.
- All users must accept the combined legal and privacy statement once in the new welcome flow. Network requests are blocked before agreement. Withdrawal switches the module off without clearing feature settings. Soft reboot to stop injected hooks.
- App language now follows Android’s per-app language setting and supports Traditional Chinese. Custom language pack tools have been removed; existing packs remain on the device.
- The app now uses Miuix navigation. The Miuix search bar scrolls with the home list and expands in place without opening a new page, and Back follows the parent pages of a search result. Standard, floating and liquid glass bars replace the old styles. The label mode, maximum back progress and one-take animation switches have been removed.
- Settings pages now use Miuix title bars, and dialogs and sheets follow the app theme.
- The app now uses `top.lucas04.hyperchanger` and installs separately from the original.
- In-app updates now come from Lucas04-nhr/HyperChanger. Choose Stable or Nightly, turn off startup checks, or have the app verify downloads and open the system installer. Root installation is no longer used.
- The scope now contains only system components and Xiaomi's own apps. Google Play services and all third-party apps have been removed from it, and hooks are no longer installed in any other package.
- When the app connects to LSPosed, it tries to remove obsolete scope entries such as `system` without enabling any apps. A soft reboot is required for the change to take full effect.
- Removed the features for AirDrop and Quick Share: the forced AirDrop entry in Mi Share, showing Quick Share transfers in the Dynamic Island, and lifting the limits of Google Play services on devices sold in mainland China. The companion KernelSU module for AirDrop is gone as well. Use separate modules for these features.
- Removed the custom bottom bars of other apps, including Xiaomi Store, Xiaomi Wallet and Mi Fitness, and the avatar corner setting for WeChat. The card faces of Xiaomi Wallet and the setting that removes the watch face trial limit are still available.
- Removed the NetEase Cloud Music mini player on the rear screen.
- Removed the features that came from other modules or that HyperCeiler already provides:
  - the music lock screen, lyrics (rear screen included), the lock screen capsule and mini player, and the navigation island. Use HyperMusicCover-Enhanced for the music features;
  - the iOS-style notification center;
  - the collapsed island smoothing, the spacing between the large and small islands, and the face unlock island;
  - the battery and power saving features, the option that keeps the video toolbox running at high temperatures, GPU tuning and the cloud control switches of Joyose and the HTML viewer;
  - the environment detection page and the related diagnostics.
- Removed only the system implementation of stacked signals and the style selector. The switch now enables the custom renderer, with tuning, rounded bars, network type styling and stock icon visibility intact. Older presets keep the switch state only if they explicitly selected the custom renderer. Do not enable stacked signals in HyperBackport or HyperCeiler at the same time.
- Use HyperBackport for system-style stacked signals, per-app volume and hiding the original entry, screen recording on the island, and phone toolbox glass. Sidebar layout, matching card materials and tablet support remain available.
- Removed the freeform window, volume key, high volume warning, forced dark mode, recents visibility, stock installer, 72-hour password check, device name check, instant and restricted screenshot, refresh rate list and recording options. HyperCeiler offers related controls with different ranges, including recording frame and bit rates and saving to Movies rather than an arbitrary folder. The switch to remember window state and position never worked and was removed. Screen Recorder and Xiaomi Settings are no longer in scope.
- Use HyperCeiler for status bar clock formatting and seconds, battery percentage placement and visibility, hiding the Wi-Fi generation, network activity icons and gesture bar, folder columns and row spacing, and the recents clear button. Classic control center unlocking and gesture bar styling remain available.
- The switch that unlocks all focus notifications and islands has moved to the page for removing notification limits.
- The lock screen unlock transition no longer offers the Liquid Glass material. If it was selected, Soft Glass is used instead.
- Removed all launcher features and predictive back to home. Restore a patched launcher with the old module before upgrading. The local widget catalog remains available in Personal Assistant.
- The widget allowlist and stacking switches are now one “Show local Android widgets” switch in App Vault. Either old switch enables it. Glass backgrounds are independent.
- Camera now supports only the main-screen Leica UI on 6.7.000710.0. It defaults to off. Upgrades and old presets enable it only if both the camera master switch and Leica UI were on. Removed Camera 6.8 features, including custom focal lengths, camera watermark packs and shutter sounds.
- Gallery, its plugin and Media Editor no longer depend on Camera settings or override device identity. Custom watermark models and suffixes moved to Gallery Editor. Removed Leica Moment reprocessing. Gallery watermarks, the color palette, filters and editor appearance settings remain available.
- Merged AI rear screen and custom app unlocking into one opt-in switch. Either old switch enables it. Import, preview and deletion remain available. Removed unrestricted rear screen launches, left swipe, the music allowlist, wallpaper limits, the theme fix, screenshot frames and sending simulated islands to the rear screen.
- Removed the framework and Screenshot scopes. Use HyperCeiler to hide the status bar in screenshots. Hiding the Dynamic Island in screenshots is no longer available.
- Presets exported by older versions can still be imported. The settings of removed features are ignored.
- The search on the home page now finds the settings on many more pages and opens the page that contains them.
