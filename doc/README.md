# shizu_store.json — Developer Reference

Optional, structured metadata for applications listed in the **CoreFetch** catalog.

[Documentation portal](https://shizucorefetch.siwane.xyz/doc/) · [JSON Builder](https://shizucorefetch.siwane.xyz/doc/builder.html) · [JSON Schema](schema.json) · [Complete example](shizu_store.json)

## Overview

CoreFetch discovers Shizuku-compatible Android applications from supported public sources, including GitHub, GitLab, F-Droid, IzzyOnDroid, and Google Play. Shizu CoreFetch is the Android client for the catalog and supports compatible package-management operations through Shizuku, subject to the permissions and confirmation required by Android.

The optional `shizu_store.json` manifest allows app developers to supply listing information, localized descriptions, artwork, and developer links. It improves how a listing is presented but does not guarantee that the application will be included in the catalog. Eligibility and APK compatibility checks are separate from metadata.

## Get started

1. Create a file named exactly `shizu_store.json` at the root of the app's public GitHub repository.
2. Add the four required fields in the example below.
3. Add optional metadata and translations as appropriate.
4. Validate the file against [schema.json](schema.json), or use the [JSON Builder](https://shizucorefetch.siwane.xyz/doc/builder.html), which validates its output before downloading.

```json
{
  "schema_version": 1,
  "app_name": "Example App",
  "package_name": "com.example.app",
  "short_description": "An example Android application.",
  "icon_url": "https://example.org/icon.png"
}
```

The example uses illustrative values. Replace them with the app's real package name, description and public icon URL. The manifest must be at the repository root, not inside a source or documentation directory.

## Required fields

| Field | Type | Requirement |
| --- | --- | --- |
| `app_name` | string | App display name, 1–100 characters. |
| `package_name` | string | Android package name matching the actual APK, for example `com.example.app`. |
| `short_description` | string | Brief listing description, 1–200 characters. |
| `icon_url` | string | Absolute HTTP(S) icon URL; HTTPS is recommended. |

The optional `schema_version` field must equal `1` when present.

## Optional metadata

### App information

| Field | Type | Description |
| --- | --- | --- |
| `category` | string | App category. |
| `detailed_description` | string | Detailed description; supports line breaks and Markdown-style emphasis. |
| `developer_message` | string | Public message from the app developer. |
| `license` | string | Software license identifier, such as `GPL-3.0` or `MIT`. |
| `open_source` | boolean | Whether the app's source code is publicly available. |
| `tags` | array of strings | Up to 15 unique tags, each 1–30 characters. |
| `changelog` | string | Release notes for the corresponding version. |
| `app_website` | URL | Official app website. |
| `repo_url` | URL | Official source repository. |
| `download_url` | URL | Direct APK link ending in `.apk`. Use the publisher's official, stable release. |
| `donate_url` | URL | Official donation page. |

### Version and compatibility

| Field | Type | Description |
| --- | --- | --- |
| `version_name` | string | Human-readable app version. |
| `version_code` | integer | Android version code, minimum 1. |
| `min_sdk` | integer | Minimum Android SDK, at least 21 in the schema. |
| `target_sdk` | integer | Target Android SDK, at least 21 in the schema. |
| `min_shizuku_version` | integer | Minimum Shizuku version code, minimum 1. |
| `requires_shizuku` | boolean | Whether Shizuku is required for the app to function. The schema defaults to true; set it accurately. |

Values in the manifest should match the actual published application. A declaration does not override compatibility or package identity checks.

### Reproducible builds

The optional `reproducible` field can declare that an APK can be reproduced from its public source:

```json
{ "reproducible": true }
```

With a public HTTPS proof or rebuild-log URL:

```json
{
  "reproducible": {
    "url": "https://example.org/reproducible-build"
  }
}
```

CoreFetch displays reproducibility information with its source. A declaration made by the developer is not independent verification by CoreFetch. Omit the field if no declaration is available.

### Media and community

| Field | Type | Description |
| --- | --- | --- |
| `banner_url` | URL | Public banner graphic URL. |
| `screenshots` | array of URLs | Between 1 and 20 public screenshot URLs. |
| `store_issue_number` | integer | Legacy issue-number field retained in the schema for compatibility. CoreFetch centralizes its current reviews separately. |

### Advertising

| Field | Type | Description |
| --- | --- | --- |
| `has_ads` | boolean | Whether custom ad banners are enabled. |
| `ads` | array of objects | Each item contains `position` (top or bottom), `image_url`, and `target_url`. |

The old `ad` property is not supported by the current schema. Advertising must comply with the project's content policies; advertisements promoting gambling, alcohol, drugs, pornography, hate, or religious controversy are not permitted.

### Developer information

The `developer` object contains optional public profile information:

| Field | Type | Description |
| --- | --- | --- |
| `name` | string | Developer or organization name. |
| `username` | string | Public developer handle. |
| `banner_url` | URL | Profile cover image. |
| `account_url` | URL | Public account or profile. |
| `email` | email | Public contact address, if desired. |
| `website` | URL | Developer website. |
| `portfolio` | URL | Portfolio or other apps. |
| `donate_url` | URL | Official donation page. |
| `socials` | object | Optional `github`, `x`, `telegram`, `youtube`, `facebook` and `instagram` URLs. |

Only include information intended to be public.

### Localized information

For localized release notes, keep the root `version_name` and `version_code` synchronized with the published APK. Each `locales.<language>.changelog` is associated with that release; a stale version declaration will not be displayed. If no matching translation exists, the original release notes are used.

The `locales` object uses language-code keys. Each locale may contain `app_name`, `category`, `short_description`, `detailed_description`, `developer_message`, `developer_name`, `banner_url`, and `changelog`.

```json
{
  "locales": {
    "ar": {
      "app_name": "تطبيق تجريبي",
      "short_description": "تطبيق أندرويد تجريبي."
    },
    "fr": {
      "short_description": "Une application Android de démonstration."
    }
  }
}
```

Supported app languages include Arabic (`ar`), English (`en`), French (`fr`), Spanish (`es`), Portuguese (`pt`), Russian (`ru`), Hindi (`hi`), Chinese (`zh`), Japanese (`ja`), Turkish (`tr`), Czech (`cs`), German (`de`), and Italian (`it`). The schema also permits other locale keys, though display support depends on the client.

## Validation checklist

- [ ] The filename is exactly `shizu_store.json` and the file is at the repository root.
- [ ] All required fields are present and match the application.
- [ ] The JSON is valid, with no duplicate keys or trailing commas.
- [ ] URLs are absolute, public and preferably HTTPS.
- [ ] The download URL, if provided, points to the publisher's official APK.
- [ ] No credentials, private data or unpublished keys appear in the file.
- [ ] The manifest passes the current [JSON Schema](schema.json).

The [complete example](shizu_store.json) is synchronized with the public Shizu CoreFetch metadata. It is provided as a reference, not a template for another application's identity, version or links.

## Catalog and security

CoreFetch links to original application sources; it does not host third-party APKs. Users decide whether to install an application. Available [CoreFetch Scanner](https://elhizazi1.github.io/CoreFetch-Scanner/) results provide guidance, not a guarantee of safety.

To suggest a missing application, use [CoreFetch Community](https://github.com/elhizazi1/CoreFetch-Community). For Android client issues, use the [Shizu CoreFetch issue tracker](https://github.com/elhizazi1/ShizuCoreFetch/issues). For security vulnerabilities affecting CoreFetch, use the [security policy](../SECURITY.md).

[Shizu CoreFetch project](../README.md) · [CoreFetch catalog](https://corefetch.siwane.xyz) · [License](../LICENSE)
