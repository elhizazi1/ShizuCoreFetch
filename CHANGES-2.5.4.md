# Shizu CoreFetch 2.5.4 (version code 15)

Changes in this source version. See [GitHub Releases](https://github.com/elhizazi1/ShizuCoreFetch/releases) for published APKs and final release notes.

## Important: APK signing certificate change

Starting with version 2.5.4, Shizu CoreFetch uses a dedicated release signing certificate. Android does not allow this APK to replace an older installation signed with the previous certificate.

Before uninstalling the previous version, back up important local data and files as appropriate. Uninstalling an application can remove its app-specific settings and data. Then install the official v2.5.4 APK from GitHub Releases. Future official updates will use the new certificate.

New release certificate SHA-256 fingerprint:

`E2:C3:21:8F:11:A9:95:20:DA:34:9E:B1:B5:61:BE:FB:A7:48:5F:90:33:D4:15:79:76:CE:88:E8:62:4E:A7:67`

## Improvements

- **Store reliability:** extended the request timeout for the Unconfirmed and Beta sections to reduce loading failures on slow connections.
- **App tags:** the details page can retrieve repository topics from GitHub when catalog topics are unavailable.
- **Reproducible build information:** app details can show available reproducibility declarations with their source and proof link. A developer declaration is not verification by CoreFetch.
- **Project website:** the app information, developer documentation, JSON Builder and links to the catalog, scanner and community suggestions are maintained in one repository.
- **Metadata guide:** the JSON Builder supports reproducible-build declarations and validates the generated JSON against the published schema.
- **Update preferences ([#45](https://github.com/elhizazi1/ShizuCoreFetch/issues/45)):** ignore a specific version or all updates for an app. Ignored updates are excluded from update prompts, the Library badge and automatic updates. Manage or resume them from the Library.
