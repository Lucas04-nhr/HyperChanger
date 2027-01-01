# AGENTS.md

Notes for coding agents working in this repository. The user-facing documentation is
[README.md](README.md) (Chinese).

## Project

HyperChanger: an LSPosed module that customizes the system UI and the system apps of HyperOS 4. It is a
separately maintained fork of [ColdP/HyperChanger](https://github.com/ColdP/HyperChanger), based on its
version 1.2.5. The fork is being cut down in stages; see "Unfinished work" before relying on a rule that the
existing code does not follow yet.

- `app/`: the app, most hooks and the Gallery and clock font libraries (`src/main/cpp`).
- `ui/`: shared Miuix library imported from `Lucas04-nhr/HyperBackport` at `76694cf`. Keep the
  `io.github.local.esimh4ui` namespace and original license headers. Sync general changes with
  HyperBackport and document any HyperChanger-specific changes here. The generic `MiuixPageShell`
  extraction in `MiuixKit.kt` still needs to be synced back to HyperBackport. Local changes use
  compact detail bars, a yellow warning state and optional outer padding for status cards.
- `app/src/main/resources/META-INF/xposed/`: entry classes (`java_init.list`), native libraries
  (`native_init.list`), API versions (`module.prop`) and scope (`scope.list`).
- `tools/`: maintenance scripts. `update_settings_search_catalog.py` generates
  `app/src/main/assets/settings-search.json`. Run it after changing a settings page. A page function shared by
  several `PageId`s is split by its `if (section == PageId.X)` blocks; settings in a sheet or in another file
  need an entry in `EXTRA_OWNERS`. A page appears in search results only if `categorySearchItems` or
  `categoryDeepSearchItems` in `MainActivity.kt` has an item for it.

Hooks in `app/src/main/java/top/lucas04/hyperchanger/`:

- `HyperSystemUiModule.kt`: lifecycle entry points, dispatch by package and process and shared initialization.
- `ControlCenterHooks.kt`, `NotificationHooks.kt`, `LockscreenHooks.kt`, `StatusBarHooks.kt`: one area of
  SystemUI each. `SystemUiHooks.kt`: the rest of SystemUI, including the dynamic island.
- `OthersHooks.kt`: other target apps, with a separate installer for each app or feature.
- The other entry classes in `java_init.list` install their own hooks.

Choose the owner of a hook by what it targets and who uses it, not by its name or package path.

## Scope

- Only Android system components and Xiaomi's own apps may be hooked. Never add a third-party app or
  Google Play services (`com.google.android.gms`) to the scope, and never add hooks for them. Injecting them
  breaks Play Integrity and makes apps treat the device as modified.
- Adding any package to `scope.list` needs the user's approval first.
- `scope.list` is the only list of allowed packages. The build copies it into `BuildConfig.HOOK_SCOPE`, and
  `HookModuleSafety.enter` returns before doing anything in every other package. Call it first in every callback
  of an entry class that receives a package. The libraries in `native_init.list` do not go through it.
- Keep `staticScope=true` in `module.prop`. Users can turn each app in `scope.list` on or off, but cannot add
  others.
- Request scope only after the user has asked for it in the app, and only for packages in `scope.list`.
- On service bind, `HookApplication` checks the actual scope in the background once per app process.
  Remove only entries outside `BuildConfig.HOOK_SCOPE`. Never request missing entries or retry on failure.
  Log failures and continue syncing preferences. A soft reboot is needed for removal to take full effect.

## Overlap with other modules

- Do not add a feature that [HyperCeiler](https://github.com/ReChronoRain/HyperCeiler) already provides on
  HyperOS 4. Compare what the user sees and check that its rule is registered on HyperOS 4 / Android 17.
- Leave the system stacked signal style, multi-app volume and its original entry, the screen recorder island
  and phone toolbox glass to HyperBackport. Only the system signal implementation was removed. Keep the custom
  stacked signal renderer, corner radius, tuning, network type and stock icon visibility together. Do not run
  stacked signals from two modules at once. Keep tablet sidebar glass and shared card material controls.
- Leave the former framework settings, refresh rate list, recorder options, status clock format and seconds,
  battery percentage, Wi-Fi generation and activity indicators, gesture line hiding, folder grid and recents
  clear button to HyperCeiler. Its ranges differ; the old sticky window switch had no implementation.
  Keep classic control center unlocking and gesture line styling. Neither the recorder nor
  Xiaomi Settings needs scope. The Xiaomi Settings widget is identified by its provider in the host process.
- Leave hiding the status bar in screenshots to HyperCeiler. Hiding the Dynamic Island in screenshots is
  no longer provided. Keep the launcher, `system` and the screenshot app out of scope. Do not add
  predictive back-to-home hooks. In-app back animations are independent.
- Do not integrate features of other modules. Only two integrations stay: the title bar blur of HyperBackground,
  and the widget catalog of HyperModifier (`LocalWidgetCatalog*` in Personal Assistant). Judge where code
  comes from by its file header, comments and `NOTICE`, not by its directory.
- AirDrop and Quick Share are left to separate modules. Do not add features or hooks for them, and do not add
  `com.miui.mishare.connectivity`, `com.android.intentresolver` or Google Play services to the scope.

## Package name

- Keep `top.lucas04.hyperchanger` as the application ID and namespace. Changing it breaks updates.
- Class names also appear where the compiler does not check them: `java_init.list`, `proguard-rules.pro`, JNI
  function names and reflection.

## Hooks

- Install every hook on its own, so that one that fails does not stop the others.
- Do not install a hook while its feature is turned off. Exceptions need the user's approval and must be
  recorded here. Approved so far:
  - clock customization, clock glass and clock position in the AOD and Theme Manager processes, which host the
    lockscreen editor. In SystemUI these follow the saved settings;
  - the card query of the smart card app (`installCardQueryHook`) and the glow bridge of the island simulation
    (`installIslandSimulationGlowBridge`), which the module's own pages use;
  - the two native Gallery hooks that identify the process (`__system_property_get` and `setprogname`).
- SystemUI hooks use `HookFeatureGate`, which installs a hook once its feature is turned on, and
  `SystemUiHookConditions` for the conditions. A new consumer of class discovery
  (`installDynamicIslandClassDiscovery`) must be added to `SystemUiHookConditions.classDiscovery`.
- Read the current source and check the target app before changing a hook. Do not guess class or method names.
- Do not add hooks that watch every `View` or every method of a name when a narrower target exists.
- `CameraModule` supports only the main-screen Leica UI gate on Camera 6.7.000710.0 (670007100).
  Check both APK version fields in both package callbacks. Require one structural match, use the camera
  application loader if needed, and never change device identity or configuration, watch global class
  loading or poll on this path. Do not overwrite preferences on unsupported versions.
- `camera_67_leica_ui` defaults to off. When it is absent, migrate `master_enabled` AND `leica_ui`
  before filtering retired keys, including in old presets. Missing values count as false.
- `GalleryModule` handles Gallery, its plugin and Media Editor independently of Camera. Keep the
  existing Gallery watermark keys, including those with `camera_` prefixes. Apply custom identity only
  to watermark templates, never to Build fields or system properties. Do not rewrite the Gallery
  capability cache. The native Gallery hooks have their own settings and entry point.
- Only `widgets_v1_unlock_hyperos` controls the Personal Assistant local widget catalog. Merge the old
  stacking switch with OR once, including on preset import. Glass backgrounds are independent.
- The five rear-screen AI installers run only when `unlock_xiaomi_18_rear_screen_ai` is enabled. Merge
  the retired custom restriction switch with OR before filtering old settings and presets. Keep Personal
  Assistant widgets and wallpaper hooks independent of this option.
- A structural change must not alter behavior: keep targets, arguments, return values, the number of calls to the
  original method, the installation order and the setting keys.
- Mark code whose use is unclear as such and ask. Do not delete it on a guess.

## Settings and localization

- Do not add fields or serialization code to `HookSettings.kt`: a larger class has crashed the app. Put new
  settings in a separate Kotlin file, with their keys, loading, saving and remote preference sync.
- Add the keys of a removed setting to `RetiredSettings.kt`, so that old presets do not bring them back.
- When a setting is added, changed or removed, update the export and import of module presets
  (`ModulePreset.kt`) as well. Importing an old preset must ignore unknown keys.
- In module presets before v3, keep `stacked_mobile_signal_enabled` only if `os4100_stacked_signal_impl_v1`
  is 1. Never export the retired selector or the local migration marker. New presets store the switch directly.
- Use `tr(...)` for JSON-backed pages and Android resources on ported screens. Keep Simplified Chinese, Traditional Chinese, English and Japanese in step: update
  `app/src/main/assets/languages/en.json`, `app/src/main/assets/languages/ja.json`,
  `app/src/main/assets/languages/zh-Hant.json` and `languages/example.json` together. Check all four JSON files.
- Use `LanguageSetting` and Android application locales. Migrate only once if no app locale is set;
  never delete old packs or include languages in presets. Resolve `tr` from the app configuration.
  `AppRestart.EntryPoint` is a local addition to `ui/` for restarting when the launcher alias is hidden.

## UI and first run

- `ThemeConfig` owns night mode, dynamic color, bar style and back animation. Migrate only missing local values before service
  registration. Use `ThemePage` with language selection and Hyper icons on the configuration tab. Keep the
  theme preset whitelist separate from hook settings and exclude language and background images.
  The styles for Xiaomi Settings and System Updater are independent.
- Use `SettingsNavigation` for the whole page stack and keep `searchParent` in sync with nested pages.
  Keep the root tabs in order: home (framework status, safety mode notices and device info), configuration
  (feature categories) and settings (app preferences). Keep the only module master switch at the top of Settings. Keep short switches with their parent.
  Use the standard Miuix `SearchBar` and `InputField` as the first scrolling configuration list item.
  Expand search on the configuration tab without pushing a route. Preserve that list on cancel. Center the 13sp hint below the empty field.
  Return search results to their owning tab. Give one haptic per user navigation, not on restoration.
  Swipe between root tabs only outside search. Use large titles only on root tabs, with haptics
  on collapse and at vertical scroll boundaries. Keep About last in Settings. General groups Module shortcuts and Update checks.
  About links to the license list, which owns the project license text.
  Display the app name as Hyper Changer. Keep the adaptive sliders-only launcher icon separate
  from `ic_hyperchanger_settings_entry`.
  Record only page content for `MiuixBottomBar`, never the bar itself. The shared element animation is retired.
- `MainActivity` handles `uiMode` in Compose. Keep glass sampling inside the page content, never
  around the scaffold or the top bar itself.
- Use Miuix for new Compose UI. Mochi still supplies sheet and wallpaper controls. Backdrop and
  Shapes are used by glass effects, previews and widget outlines. Keep `liquidglass/ScopedSettings`
  for hooks.
- Module Safety is a single page with system status and logs. Keep troubleshooting on the home
  status card and onboarding replay in About. Put Select All in the top-right corner of the partial
  safety and process reload sheets, and beside the Recommend star icon in the restart page top bar.
- `OnboardingActivity` and `OnboardingScreen` use the same `Onboarding.legal` sections as About.
  Keep all four `values*/onboarding.xml` files in sync. Raise `STATEMENT_VERSION` for material changes.
  Do not reuse the previous OOBE marker or include consent in presets. Guard each network request with
  `Onboarding.requireNetworkConsent()`, including service starts, retries and optional runtimes.
- On withdrawal preserve the master switch, not a snapshot of every feature. Reuse the safety store and
  Gallery transport. A soft reboot is necessary; native bootstrap callbacks precede the safety check.

- Troubleshooting and system status share `ModuleStatus` and the existing safety and log controls.
  Show unselected installed apps as optional, not failures. Warn about out-of-scope packages even
  after cleanup in this process. Never export raw log messages, arbitrary tags or preferences.
  Seven taps on the home status card open troubleshooting. A single tap does not launch a manager.
  `ModuleStatus` compares stale targets against `HookVersions` recorded by `HookApplication`.
  Only suppress stale warnings for an unambiguous fingerprint match. Keep app-only UI out of
  `hookFingerprint()` in `app/build.gradle.kts`, and include hook inputs, native sources and entry files.
  Keep failed loads distinct from old hooks. Check the package UID and PID without root before recommending
  running targets. Refresh bulk selections without losing manual choices. Only restart on confirmation;
  recheck process identity, skip exited targets and keep failed selections available for retry.
  The About icon/name opens log export on seven taps; the version is plain text without a build date.

## App updates

- `UpdateChecker` checks `Lucas04-nhr/HyperChanger` after onboarding. Stable uses GitHub Releases;
  Nightly compares build numbers of workflow artifacts and downloads via nightly.link. `Versions` and
  `UpdateArchive` depend on the names and checksums in `nightly.yml`. `BUILD_COMMIT` identifies the
  installed changelog for nightly comparisons.
- Stable uses Download Manager unless auto install is on. For auto install and all nightly archives,
  `UpdateDownloadService` verifies the download and opens the system installer. Never install with root.

## Local builds

- Do not build or test locally unless the user explicitly asks for it. This covers every Gradle task,
  including unit tests. Permission for one build does not cover later ones. Otherwise, say clearly that
  the change has not been built or tested.
- Do not download or install a toolchain (JDK, Gradle, Android SDK packages, NDK) without asking first.
- The build number follows the same rule as CI: the highest `refs/build-number/<number>` on `origin`
  plus one, the number that CI would take for the next commit. Without any such ref, CI starts at 1001. Read it,
  but never create the ref locally:

  ```sh
  git ls-remote origin 'refs/build-number/*' | sed 's|.*/||' | sort -n | tail -n 1
  ```

  Pass the next number to Gradle in `BUILD_VERSION_CODE`.
- The version name of a local build always ends in `-debug`, never in `-nightly` or `-stable`.
  `app/build.gradle.kts` adds the suffix to every build outside GitHub Actions. Name a copy of the APK
  `HyperChanger-v<version>-debug.<number>.apk`, such as `HyperChanger-v2.0.0-debug.1003.apk`.
- Sign local builds, debug builds included, with the release key, so that they can replace an installed CI
  build. Gradle reads it from `signing.*` in `local.properties`, which Git ignores. Without these entries debug
  builds use the debug key and release builds are unsigned: stop and tell the user instead. Never commit or print
  signing material.

## Building and verification

- `./gradlew :app:assembleRelease` with JDK 21, Android SDK 37.2, and the NDK and CMake versions in
  `app/build.gradle.kts`. See "Local builds" before running it.
- Keep Gradle 9.9.4, AGP 9.5.3, Kotlin and its Compose compiler plugin 2.5.0, JVM target 21 and
  Miuix 0.9.5-rc06 aligned with HyperBackport. Review them together on upgrades, including the
  explicit Compose versions in `gradle/libs.versions.toml` and the official wrapper JAR checksum.
  AGP provides built-in Kotlin. Declare the Kotlin Android plugin at the root only, with `apply false`.
- CI runs `:app:testReleaseUnitTest` before `:app:assembleRelease` in the same Gradle invocation.
  Debug builds skip these tests. The local build and test restrictions apply to both tasks.
- `.github/workflows/nightly.yml` is the only workflow. It builds nightlies for pushes and once a day, and a
  stable GitHub Release for a version tag. Nightlies are workflow artifacts, not Releases. It has its own copy of
  the NDK, CMake and platform versions; change them together with the Gradle files.
- A push starts a build and creates a `refs/build-number/<number>` ref on `origin`.
- `versionName` in `app/build.gradle.kts` is the next stable version and always has three numbers. Raise it
  after each release. It starts at 2.0.0 because the tags of the original (up to `v1.2.5`) are also in this
  repository. Do not delete those tags.
- CI uploads the APK and its SHA-256 in a zip of the same name, because nightly.link only serves zip artifacts, and
  the R8 mapping file separately. Do not change these names: the workflow reads them.
- CI signs with the `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD` secrets. `SERVERCHAN_SENDKEY` is optional.
- `.github/scripts/about_info.sh` generates repository, commit and contributor assets before the APK
  build. About uses the device's current year only, never a build year or a year range. Keep the
  maintainer as the only contributor on About, without an upstream repository link, contact
  channels or device details. About owns manual update checks. Show localized release notes only in the update prompt.
- Leave `isShrinkResources` off: resources are also read by name, through reflection and from native code.
- A successful build does not show that the hooks work. That needs a HyperOS device; say clearly when
  a change has not been tested on one.

## Changelog

- Add user-visible changes to `CHANGELOG.md` and its three translations (`zh-CN`, `zh-TW`, `ja`) together.
  Leave out refactoring.
- Version headings are exactly `## x.y.z`: the release workflow looks for them.

## Device safety

- Do not run adb commands that install packages, reboot or soft-reboot the device, or stop or restart SystemUI
  or other processes, unless the user explicitly asks for that action. List the steps for the user instead.

## Licensing

- The project as a whole is distributed under AGPL-3.0, because parts of it allow only that version. See
  `NOTICE`, which also exists as `app/src/main/assets/NOTICE`; change both together.
- Keep the copyright and license headers of existing files. Files copied from other repositories of the user
  keep theirs too.
- New source files start with `SPDX-License-Identifier: AGPL-3.0-or-later` and
  `Copyright (C) 2026 Lucas04-nhr`.
- Remove the notice of a third-party component only when all of its code is gone.
- `app/src/main/assets/clock/dynamicicons` must not be committed: its redistribution is not licensed.

## Git

- Never commit, amend, rebase or push without the user's explicit approval for that action. Propose
  the commit message first.
- Do not add `Co-authored-by` or AI attribution trailers.
- Commit messages: Conventional Commits in English (`feat:`, `fix:`, `ci:`, `docs:`).
- Remotes: `origin` is this fork, `upstream` is the original repository. Never push to `upstream`. Fetch from it
  with `git fetch upstream --no-tags`.
- `docs/` stays local and is ignored by Git. Never add its files.

## Writing style

- Reply to the user in Chinese.
- Code comments, commit messages and this file are in English. The README is in Chinese.
- No emoji in code, comments, docs or commit messages.

## Unfinished work

Update this list, and the sections above, when a stage is finished.

- Verify legacy Gallery Editor watermark templates without the `lhasa` device identity and legacy
  Gallery AI actions without the `madrid` identity on a HyperOS device. Do not restore device identity
  overrides for either feature.
- Many hooks are still installed while their feature is turned off.
- Do not suppress `INVISIBLE_REFERENCE` or `INVISIBLE_MEMBER` to access library internals. Use the
  `TextFieldState` overload of `TextField` on retained pages.
