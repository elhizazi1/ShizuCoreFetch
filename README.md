<div align="center">
  <a href="https://shizucorefetch.siwane.xyz"><img src="readme-banner.svg" width="100%" alt="Shizu CoreFetch, an open-source Android project"></a>
  <h1>Shizu CoreFetch</h1>
  <p><strong>Discover Shizuku apps. Keep your APKs organized.</strong></p>
  <p>Browse the CoreFetch catalog on the web, or use the Android app to check updates and manage compatible packages with Shizuku.</p>
  <a href="https://github.com/elhizazi1/ShizuCoreFetch/releases"><img src="https://img.shields.io/github/v/release/elhizazi1/ShizuCoreFetch?display_name=tag&amp;style=flat-square&amp;label=published%20release&amp;color=14856F" alt="Latest published release"></a>
  <a href="https://github.com/elhizazi1/ShizuCoreFetch/releases"><img src="https://img.shields.io/github/downloads/elhizazi1/ShizuCoreFetch/total?style=flat-square&amp;label=GitHub%20downloads&amp;color=14856F" alt="Total GitHub release downloads"></a>
  <a href="https://github.com/elhizazi1/ShizuCoreFetch/stargazers"><img src="https://img.shields.io/github/stars/elhizazi1/ShizuCoreFetch?style=flat-square&amp;label=stars&amp;color=2D6B73" alt="GitHub stars"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-58666A?style=flat-square" alt="GNU GPL v3 license"></a>
  <p><strong><a href="https://corefetch.siwane.xyz">Browse the catalog</a> · <a href="https://github.com/elhizazi1/ShizuCoreFetch/releases">Android releases</a></strong><br>
  <a href="https://shizucorefetch.siwane.xyz/doc/">Developer docs</a> · <a href="https://elhizazi1.github.io/CoreFetch-Scanner/">Scanner</a> · <a href="https://github.com/elhizazi1/CoreFetch-Community">Suggest an app</a> · <a href="https://t.me/shizucorefetch">Telegram</a> · <a href="README.ar.md" lang="ar">العربية</a></p>
</div>

## About Shizu CoreFetch

**Source version: 2.5.5 (version code 16) · Android 7.0 (API 24) or later**

Shizu CoreFetch uses the shared **CoreFetch catalog** to help users discover Shizuku-compatible apps and manage APKs on Android. The release badge above shows the latest published APK; the source version may be newer. See [Releases](https://github.com/elhizazi1/ShizuCoreFetch/releases) for the latest available downloads and release notes.

| Area | What you can do |
| :--- | :--- |
| **Store** | Explore recent releases, search and filter by category or source, and switch between horizontal shelves, a grid, and a list. Sort by GitHub stars or downloads where those counts are available. |
| **App details** | Share a listing by link. Check available APK variants, release history, Android compatibility, and declared permissions when the catalog has that information. Read public reviews without signing in. |
| **Shizuku** | Install or update compatible packages after starting Shizuku and granting permission. Some operations may still require Android confirmation. |
| **Library** | Compare catalog versions with installed packages, manage available or ignored updates, and open, share, or delete saved APKs. |

## Screenshots

<div align="center">
  <img src="assets/screen/screen3.png" width="28%" alt="App details and available actions">
  <img src="assets/screen/screen7.png" width="28%" alt="Library view with app updates">
  <img src="assets/screen/screen8.png" width="28%" alt="Downloaded APK files in the Library">
  <p><sub>App details · Available updates · Saved APKs</sub></p>
</div>

## Choose how to use CoreFetch

| Start here | Best for |
| :--- | :--- |
| [**CoreFetch on the web**](https://corefetch.siwane.xyz) | Browse public listings and share app details without installing the Android app. |
| [**Android app**](https://github.com/elhizazi1/ShizuCoreFetch/releases) | Check your installed versions, manage saved APKs, and use supported Shizuku actions. |
| [**CoreFetch Scanner**](https://elhizazi1.github.io/CoreFetch-Scanner/) | Review available VirusTotal results for indexed APKs. Results are guidance, not a safety guarantee. |
| [**CoreFetch Community**](https://github.com/elhizazi1/CoreFetch-Community) | Suggest a missing Shizuku-compatible app for catalog review. |
| [**Public catalog JSON**](https://corefetch.siwane.xyz/catalog.json) | Read the catalog data in structured form. |

### Android editions

Both editions share the same catalog, package management, installation and update controls, design and translations.

| Edition | Community and advertising | Application ID |
| :--- | :--- | :--- |
| Standard | Sign-in, ratings, comments and approved sponsored placements | `xyz.siwane.shizucorefetch` |
| FOSS | No sign-in, ratings, comments, sponsored placements, AI explanations or Firebase/Google Services libraries | `xyz.siwane.shizucorefetch.fdroid` |

The FOSS build is intended for F-Droid review; its availability should be confirmed on the distribution platform before downloading. The separate package allows both editions to coexist without replacing or deleting an existing installation. External APK downloads in FOSS require explicit opt-in; its own app updates remain managed by its distribution source.

The standard and FOSS builds are selected with `-PcorefetchEdition=standard` and `-PcorefetchEdition=foss`. To build unsigned FOSS from source with JDK 17 and Android SDK 37:

```sh
./gradlew -PcorefetchEdition=foss testFossDebugUnitTest assembleFossRelease
```

FOSS does not require a Firebase configuration, a signing secret or a bundled API key. See the [FOSS build and distribution guide](doc/fdroid-build.md). AI explanations are available only in the standard edition.

### Install or update on Android

> **Important for v2.5.4:** the official APK uses a new signing certificate. Updating an installation signed with the previous certificate requires a one-time uninstall and reinstall. Back up important local data and files before uninstalling. See the [signing notice and certificate fingerprint](CHANGES-2.5.4.md#important-apk-signing-certificate-change).

1. Open [GitHub Releases](https://github.com/elhizazi1/ShizuCoreFetch/releases) and choose the APK attached to the published version you want. The release badge at the top tracks what GitHub has actually published.
2. Install the APK. If you’re upgrading and the signatures match, install over the current version; there’s no need to uninstall first. If Android rejects the update, check the APK source and signing compatibility before removing the installed app.
3. To manage compatible packages, install [Shizuku](https://shizuku.rikka.app/), [start its service](https://shizuku.rikka.app/guide/setup/), and grant Shizu CoreFetch permission when prompted.

After updating, open the Store and pull down once if the catalog hasn’t refreshed. You can change the interface language in Settings.

<details>
<summary><strong>Standard edition (optional): explain descriptions or changelogs with Gemini</strong></summary>

Add your own **Gemini API key** in the app’s Settings to use the explanation button for supported descriptions and changelogs. Requests go directly to Google and depend on the Gemini service and your key’s quota. The original text is still available without Gemini.

</details>

## Developer integration

The Android client is built with **Kotlin**, **Jetpack Compose**, and **Material 3**. It uses the CoreFetch catalog for discovery and Shizuku for supported package-management actions.

If you maintain an app, add a valid `shizu_store.json` at the root of its GitHub repository to provide descriptions, translations, artwork, and developer information. The catalog may also use localized descriptions from Fastlane when available. Metadata improves a listing but does not by itself guarantee inclusion.

**[Read the metadata guide](https://shizucorefetch.siwane.xyz/doc/)** · [Browse the public catalog](https://corefetch.siwane.xyz)

## Community & credits

<div align="center">
  <a href="https://youtu.be/mDQ8o4JlXjM"><img src="https://img.youtube.com/vi/mDQ8o4JlXjM/hqdefault.jpg" width="400" alt="HowToMen: Top 15 Best Shizuku Apps to Use in 2026"></a>
  <p><strong>HowToMen</strong> · Top 15 Best Shizuku Apps to Use in 2026</p>
</div>

<details>
<summary><strong>More community videos</strong></summary>

- [El Androide Feliz](https://youtu.be/NjFIz_oBKEs) · 10 NUEVAS APKs para SHIZUKU que ponen tu Android al 100%
- [TechyNoob](https://youtu.be/PMiUF1b26yY) · Top 3 Shizuku Apps to Unlock Android’s True Power!
- [Mounir Tech](https://youtu.be/yiRi87Yieo8) · أفضل 7 تطبيقات الجيل الجديد 2026 | تطبيقات شيزوكو
- [Karan Arora](https://youtu.be/5eg2Y5cZ7bM) · Shizuku supported Apps? Grab here

</details>

Thanks to everyone who tests releases, reports bugs, and translates the app. Special thanks to [AhmetCanArslan](https://github.com/AhmetCanArslan) for Turkish and [Jakub K. (@kouzelnik3)](https://github.com/kouzelnik3) for Czech.

[Report a bug or suggest a feature](https://github.com/elhizazi1/ShizuCoreFetch/issues) · [Report a security issue privately](SECURITY.md) · [Join the Telegram community](https://t.me/shizucorefetch)

---

Maintained by **[Jamal El Hizazi](https://github.com/elhizazi1)** · [Website](https://siwane.xyz) · [Contact](mailto:jamal@elhizazi.me) · [GPLv3](LICENSE)
