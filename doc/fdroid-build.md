# Building the FOSS edition

ShizuCoreFetch FOSS is the edition intended for distribution through F-Droid. It shares the public CoreFetch catalog, Shizuku-compatible package management, release information, local APK library and translations with the standard edition. It does not include sign-in, ratings, comments, sponsored placements, AI explanations or Firebase/Google Services libraries.

The FOSS application ID is `xyz.siwane.shizucorefetch.fdroid`. The standard application ID remains `xyz.siwane.shizucorefetch`. Installations can coexist; their private data and signing identities remain separate.

## Build from source

Use JDK 17, Gradle 9.3.1, Android SDK platform 37.0 and Build Tools 37.0.0. The included Gradle wrapper pins the Gradle version.

```sh
./gradlew -PcorefetchEdition=foss testFossDebugUnitTest assembleFossRelease
```

The unsigned APK is generated in `app/build/outputs/apk/foss/release/`. This build does not need `google-services.json`, repository secrets or signing credentials. The standard build alone applies its Firebase plugin and source set. The FOSS build excludes Play-only encrypted dependency metadata from its APK signing block.

## Distribution-specific metadata

FOSS listing translations are stored in `src/foss/fastlane/metadata/android/`. Use FOSS screenshots rather than screenshots of the standard edition. The standard Fastlane metadata remains separate.

The F-Droid build metadata should select `foss` and pass `corefetchEdition=foss`. A source-build recipe may remove the unused standard-only files and conditional Google Services plugin classpath declaration before scanning:

```yaml
subdir: app
gradle:
  - foss
gradleprops:
  - corefetchEdition=foss
rm:
  - app/src/standard
  - app/src/testStandard
  - app/google-services.json.example
  - gradle/standard-firebase.gradle
  - fastlane
prebuild:
  - sed -i '/com.google.gms:google-services:4.4.1/d' ../build.gradle.kts
  - sdkmanager 'platforms;android-37.0' 'build-tools;37.0.0'
srclibs:
  - reproducible-apk-tools@v0.3.0
postbuild:
  - mv $$OUT$$ unaligned.apk
  - $$reproducible-apk-tools$$/zipalign.py --page-size 16 --pad-like-apksigner
    --replace unaligned.apk $$OUT$$
```

This removes only the standard-only code and listing metadata excluded from the FOSS build. The alignment step normalizes APK ZIP padding so F-Droid can verify the original upstream signature without changing the packaged code. The published 2.5.5 FOSS preview passed this reproducible-build check; see the [F-Droid review](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/65077). Release metadata must identify a real, published stable source tag and version; the repository should not claim F-Droid inclusion before review and acceptance.

The catalog links to its original APK sources, including services such as GitHub and GitLab, and may present links to Google Play. Gemini explanations and their network transport are standard-only; FOSS does not contact the Gemini API. The catalog and other network services should be disclosed to distribution maintainers. No Google Services SDK is present in the FOSS build. External APK downloads require explicit opt-in, and the FOSS app's own update is handled by its distribution channel.

The published catalog contains a versioned moderation projection. FOSS verifies that it exists and filters blocked listings without making additional moderation requests. See the public catalog for the available metadata and review information.

## Edition-specific announcements

The standard edition continues to use `announcement.json`. The FOSS edition uses `announcement-foss.json` instead. Both files use the same announcement structure and translations. This keeps signing and migration notices for the standard APK away from FOSS users, including users of older standard versions that do not know about edition filters.

## Development and release channels

- `main`: stable source and the standard production build.
- `beta`: shared development source and public standard beta builds.
- `foss`: a fast-forwarded snapshot of the same tested source; the manual Android build workflow selects FOSS automatically. Keep this branch synchronized rather than maintaining a separate codebase.

Publish standard beta builds under distinct prerelease tags such as `v2.5.5-beta.5`; never mark these as Latest. Keep the production GitHub release and its existing package and signing certificate unchanged until validation. FOSS uses a separate Android package and APK filename. Its distribution tags must identify the exact tested FOSS source, not replace the standard release. For a GitHub FOSS testing release, use a distinct tag such as `foss-v2.5.5-preview.1`, mark it as a prerelease, and publish the signed FOSS APK under the name `app-foss.apk`. The catalog’s explicit auxiliary-release channel registry must recognize the `foss-v` tag prefix for this repository before publication. That leaves the standard beta visible and does not replace the stable listing. Once FOSS is accepted into a distribution channel, publish its production build under the appropriate verified source tag and review the catalog’s edition handling before publishing any additional stable GitHub APK. Do not bundle both packages into a release until that handling is verified.

The FOSS share action points to the FOSS source branch, not the standard APK download. Voluntary support links open the user’s browser without any payment SDK or in-app advertising. Donation details may also be listed through F-Droid’s verified donation metadata.
