![Header Graphic](images/jumio_feature_graphic.jpg)

# Transition Guide for Android SDK

This section covers all technical changes that should be considered when updating from previous versions, including, but not exclusively: API breaking changes or new functionality in the public API, major dependency changes, attribute changes, deprecation notices.

⚠️&nbsp;__Important:__
- When updating your SDK version, **all** changes/updates made in in the meantime have to be taken into account and applied if necessary.
- **Example:** If you're updating from SDK version **3.7.2** to **3.9.2**, the changes outlined in **3.8.0, 3.9.0** and **3.9.1** are **still relevant**.

## 4.20.0

⚠️&nbsp;__Breaking change for the Default UI module:__ SDK 4.20.0 raises the build requirements of applications that use the Default UI module (`jumio-defaultui`) to **Android Gradle plugin 9.1.0**, **Gradle 9.3.1** and **compile SDK 37** or higher. Without them, your application does not build. Please read [Build Requirements](#build-requirements) before you update.

#### Public API Changes

- [`JumioController.isLocationRequired`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.controller/-jumio-controller/is-location-required.html) has been added. It is `true` if the **Geo Location Collection Policy** merchant setting is Soft or Strict.
- [`JumioController.startLocating(prominentDisclosureConsented: Boolean, locationInterface: JumioLocationInterface)`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.controller/-jumio-controller/start-locating.html) has been added to collect the approximate location of the device. Please see [Location Collection](integration_guide.md#location-collection) for the steps your app has to do before calling it.
- [`JumioLocationInterface`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.interfaces/-jumio-location-interface/index.html) and [`JumioLocationState`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-location-state/index.html) (`LOCATING`, `FINISHED`, `ERROR`) have been added. With `ERROR`, [`JumioLocationError`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-location-error/index.html) names the reason.
- `JumioFeaturePermissions` has been added. It lists the permissions of features that are only used if required, and `JumioSDK.hasPermissionsFor(context, feature)` checks them (`JumioFeaturePermissions.requiresAllPermissions` is `false` for `LOCATION`, one of its two permissions is enough). `JumioSDK.isDeviceLocationEnabled(context)` checks the location setting of the device. The location permission is deliberately not part of `JumioSDK.requiredPermissions`, `hasAllRequiredPermissions` and `getMissingPermissions`, because it is only needed if `isLocationRequired` is `true`.
- With the Strict policy, [`JumioController.start(credentialInfo)`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.controller/-jumio-controller/start.html) throws an `IllegalArgumentException` ("Geo Location Required") until `startLocating` has finished with `JumioLocationState.FINISHED`.
- [`JumioCredentialPart.ADDITIONAL_PART`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-credential-part/-a-d-d-i-t-i-o-n-a-l_-p-a-r-t/index.html) has been added.
- [`JumioScanPart.additionalPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/additional-part.html) has been added. It is a [`JumioAdditionalPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-additional-part/index.html) with the `pageNumber` of the document which has to be captured if the current part is `ADDITIONAL_PART`, and `null` for all other parts. The `pageNumber` is `null` if it is not known.
- Some documents require additional pages after the mandatory parts have been captured, e.g. a page of a passport. In this case [`JumioScanStep.NEXT_PART`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/-n-e-x-t_-p-a-r-t/index.html) is sent with `ADDITIONAL_PART` after the last mandatory part. Each additional page is captured manually (`JumioScanMode.MANUAL`), [`JumioScanStep.IMAGE_TAKEN`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/-i-m-a-g-e_-t-a-k-e-n/index.html) reports `ADDITIONAL_PART` as `scanPart`, and [`JumioScanStep.CAN_FINISH`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/-c-a-n_-f-i-n-i-s-h/index.html) is only sent after all of them are captured. `ADDITIONAL_PART` is not part of `JumioCredential.credentialParts`. Make sure your custom UI guides the user to capture the page when `NEXT_PART` is received.
- [`JumioRejectReason.MISSING_BARCODE`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.reject/-jumio-reject-reason/index.html) (`218`) has been added. The server rejects a part of an ID with it if the document has a barcode, but it could not be read from the captured image. Please see [Instant Feedback](integration_guide.md#instant-feedback) for the way the SDK retries such a part.
- If the **Automatic Barcode Extraction** merchant setting is enabled, the barcode is now also read from images that are captured manually (`JumioScanMode.MANUAL`), not only with DocFinder, if `com.jumio.android:barcode-mlkit` is linked.

#### Manifest Changes

- Add the `android.permission.ACCESS_FINE_LOCATION` and `android.permission.ACCESS_COARSE_LOCATION` permissions to your `AndroidManifest.xml` if you use the location collection. They are runtime permissions, your app has to request both together from the user, who may then grant only the approximate one.
- Add the `android.permission.USE_LOCATION_BUTTON` permission to your `AndroidManifest.xml` if you use the Default UI or the Android location button in your own UI. It is not declared by the SDK. Without it, the button might not work on Android 17 and later. See [Android Location Button](integration_guide.md#location-collection).

#### Build Requirements

⚠️&nbsp;__This is a breaking change for applications that use the Default UI module.__

The Default UI module now depends on [`androidx.core.locationbutton:locationbutton`](https://developer.android.com/jetpack/androidx/releases/core-locationbutton) (`1.0.0-alpha01`, experimental) to show the Android location button on Android 17 and later. This library requires a newer toolchain than the previous SDK versions, so the requirements of your application change:

| Build requirement     | Up to 4.19.x     | 4.20.0 with Default UI                                      | 4.20.0 without Default UI (Custom UI) |
|-----------------------|------------------|-------------------------------------------------------------|---------------------------------------|
| Android Gradle plugin | 8.10.1 or higher | **9.1.0 or higher**                                         | 8.10.1 or higher                      |
| Gradle                | 8.11.1 or higher | **9.3.1 or higher** (required by the Android Gradle plugin) | 8.11.1 or higher                      |
| Compile SDK           | 36 or higher     | **37 or higher**                                            | 36 or higher                          |

- If your application does not meet them, the build fails when it resolves the dependencies of the Default UI module, so update the toolchain before you update the SDK version.
- The update to the Android Gradle plugin 9 can require further changes in your project, for example to your Gradle scripts and your Kotlin version. Please follow the [Android Gradle plugin 9.1.0 release notes](https://developer.android.com/build/releases/gradle-plugin) when you migrate.
- If you can not update the toolchain yet, you can stay on SDK 4.19.x or use the Custom UI approach without the Default UI module, which keeps the previous requirements.

#### Customization Changes

- The animation which asks the user to turn to an additional page of a passport (Default UI) uses the existing NFC passport attributes `jumio_nfc_passport_cover`, `jumio_nfc_passport_page_dark`, `jumio_nfc_passport_page_light` and `jumio_nfc_passport_foreground` of the `Jumio.Nfc.Customization` style. No new attributes have been added.
- The loading bar on the liveness scanning screen uses the new attributes `jumio_scanview_loadingbar_foreground` and `jumio_scanview_loadingbar_background`.
- The Default UI is now displayed edge to edge, the screens draw behind the status bar and the navigation bar, and only their content is moved out of the bars.
  - The system bars are always transparent. `android:statusBarColor` and `android:navigationBarColor` of your theme are ignored. The bars show the background of the current screen, so use `jumio_background` to change how they look, and set `use_light_system_bars` to match it (`true` for dark icons on a light background).
  - The `status_bar_scrim`, `nav_bar_scrim`, `system_ui_scrim_light` and `system_ui_scrim_dark` colors have been removed.

#### Localization Keys

The following keys have been added
- `jumio_bsn_scan_capture_page`
- `jumio_bsn_scan_turn_page`
- `jumio_button_allow`
- `jumio_button_not_now`
- `jumio_button_open_settings`
- `jumio_error_instant_feedback_missing_barcode_title`
- `jumio_geolocation_determine_your_current_location`
- `jumio_geolocation_disclosure_statement`
- `jumio_geolocation_error_header`
- `jumio_geolocation_settings`
- `jumio_id_scan_prompt_hold_parallel`
- `jumio_id_scan_tips_hold_parallel`
- `jumio_loaders_geolocation`

The following keys have been removed:
- `jumio_id_scan_prompt_analyzing`

#### Dependency Updates

| Name              | Jumio Module    | Dependency                                       | old version | new version   |
|-------------------|-----------------|--------------------------------------------------|-------------|---------------|
| LibYUV            | core            | `"io.github.crow-misia.libyuv:libyuv-android"`   | 0.43.2      | 0.44.0        |
| Constraint Layout | core, defaultui | `"androidx.constraintlayout:constraintlayout"`   | 2.2.0       | 2.2.1         |
| Tracing           | camerax         | `"androidx.tracing:tracing-ktx"`                 | 1.3.0       | 2.0.2         |
| JMRTD             | nfc             | `"org.jmrtd:jmrtd"`                              | 0.8.6       | 0.8.8         |
| BouncyCastle      | nfc             | `"org.bouncycastle:bcprov-jdk18on"`              | 1.85        | 1.86          |
| Scuba             | nfc             | `"net.sf.scuba:scuba-sc-android"`                | 0.0.26      | 0.0.27        |
| Location Button   | defaultui       | `"androidx.core.locationbutton:locationbutton"`  | ADDED       | 1.0.0-alpha01 |
| CameraX Core      | camerax         | `"androidx.camera:camera-core"`                  | 1.6.2       | 1.5.3         |
| CameraX Lifecycle | camerax         | `"androidx.camera:camera-lifecycle"`             | 1.6.2       | 1.5.3         |
| CameraX View      | camerax         | `"androidx.camera:camera-view"`                  | 1.6.2       | 1.5.3         |
| Tracing           | camerax         | `"androidx.tracing:tracing-ktx"`                 | ADDED       | 1.3.0         |

Added support for **deprecated** CameraX dependencies 1.5.3.
⚠️&nbsp;&nbsp;Please note that this support will be available only on SDK 4.20.0. Next SDK version 4.21.0 will no longer support CameraX 1.5.3.

#### Proguard Changes

Proguard consumer rules have been reworked and too broad keep rules have been broken down. No additional rules need to be specified anymore. 

## 4.19.1

#### Proguard Changes

Old versions of the SDK kept all classes with Companion objects - the consumer proguard rule for this has been narrowed down to com.jumio classes only.

## 4.19.0

#### Public API Changes

- [`JumioScanStep.PROCESSING`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/-p-r-o-c-e-s-s-i-n-g/index.html) might be triggered before [`JumioScanStep.NEXT_PART`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/-n-e-x-t_-p-a-r-t/index.html). Make sure to restore the scan layout when `JumioScanStep.NEXT_PART` is received in case you show a loading indicator or hide the scan view when `JumioScanStep.PROCESSING` is triggered. 
- [`JumioScanUpdate.NFC_EXTRACTION_PROGRESS`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/-n-f-c_-e-x-t-r-a-c-t-i-o-n_-p-r-o-g-r-e-s-s/index.html) is now deprecated and no longer emitted. Use [`NFC_EXTRACTION_STARTED`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/-n-f-c_-e-x-t-r-a-c-t-i-o-n_-s-t-a-r-t-e-d/index.html) and [`NFC_EXTRACTION_FINISHED`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/-n-f-c_-e-x-t-r-a-c-t-i-o-n_-f-i-n-i-s-h-e-d/index.html) to show and hide an indeterminate progress indicator instead.
- [`JumioLegalStatement`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.consent/-jumio-legal-statement/index.html) has moved from the nested class ~~`JumioLookupResult.JumioLegalStatement`~~ to a standalone class in the new `com.jumio.sdk.consent` package, shared by both [`JumioLookupResult`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-lookup-result/index.html) and the newly added [`JumioFasterVerification`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.consent/-jumio-faster-verification/index.html).
- [`JumioLookupResult`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-lookup-result/index.html) has a new `country` property, and its `legalStatement` property is now of type [`JumioLegalStatement`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.consent/-jumio-legal-statement/index.html) instead of ~~`JumioLookupResult.JumioLegalStatement`~~.
- [`JumioFasterVerification`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.consent/-jumio-faster-verification/index.html) class has been added, exposing a `legalStatement` of type [`JumioLegalStatement`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.consent/-jumio-legal-statement/index.html).
- Property `fasterVerification` of type [`JumioFasterVerification`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.consent/-jumio-faster-verification/index.html) has been added to [`JumioIDCredential`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/index.html). When non `null`, consent must be given for its `legalStatement` before [`lookupResult`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/lookup-result.html) becomes available.
- Method [`userConsented(JumioLegalStatement, Boolean)`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/user-consented.html) on [`JumioIDCredential`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/index.html) has changed from ~~`userConsented(JumioLookupResult.JumioLegalStatement, Boolean)`~~ to accept the new standalone [`JumioLegalStatement`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.consent/-jumio-legal-statement/index.html) type, and is now also used to record consent for `fasterVerification`.

⚠️&nbsp;&nbsp;If you reference ~~`JumioLookupResult.JumioLegalStatement`~~ directly, update the import to `com.jumio.sdk.consent.JumioLegalStatement`. Always consent using the `legalStatement` instance returned by `lookupResult` or `fasterVerification`.

#### Customization Changes

- The following customization color attributes have been added to support the new **Faster Verification** screen:

  - `<item name="jumio_faster_verification_back_card_background">`
  - `<item name="jumio_faster_verification_back_card_outline">`
  - `<item name="jumio_faster_verification_back_card_avatar">`
  - `<item name="jumio_faster_verification_back_card_detail_line">`
  - `<item name="jumio_faster_verification_front_card_background">`
  - `<item name="jumio_faster_verification_front_card_outline">`
  - `<item name="jumio_faster_verification_front_card_photo_background">`
  - `<item name="jumio_faster_verification_front_card_photo_avatar">`
  - `<item name="jumio_faster_verification_front_card_detail_line">`
  - `<item name="jumio_faster_verification_verified_accent">`
  - `<item name="jumio_faster_verification_verified_badge_background">`

#### Localization Keys

The following keys have been added
- `jumio_selfiedone_faster_verification_title`
- `jumio_selfiedone_faster_verification_subtitle`
- `jumio_selfiedone_no_scan_id_manually_button`
- `jumio_selfiedone_yes_continue_button`
- `jumio_selfiedone_submit_button`
- `jumio_selfiedone_start_verification_subtitle`

#### Dependency Updates

| Name                | Jumio Module     | Dependency                                           | old version | new version |
|---------------------|------------------|------------------------------------------------------|-------------|-------------|
| Annotation          | core             | `"androidx.annotation:annotation-jvm"`               | 1.9.1       | 1.10.0      |
| Coroutines          | core             | `"org.jetbrains.kotlinx:kotlinx-coroutines-android"` | 1.10.2      | 1.11.0      |
| LibYUV              | core             | `"io.github.crow-misia.libyuv:libyuv-android"`       | 0.43.2      | 0.44.0      |
| Constraint Layout   | core, defaultui  | `"androidx.constraintlayout:constraintlayout"`       | 2.2.0       | 2.2.1       |
| Navigation UI       | defaultui        | `"androidx.navigation:navigation-ui-ktx"`            | 2.9.7       | 2.9.8       |
| Navigation Fragment | defaultui        | `"androidx.navigation:navigation-fragment-ktx"`      | 2.9.7       | 2.9.8       |
| CameraX Core        | camerax          | `"androidx.camera:camera-core"`                      | 1.5.3       | 1.6.2       |
| CameraX Lifecycle   | camerax          | `"androidx.camera:camera-lifecycle"`                 | 1.5.3       | 1.6.2       |
| CameraX View        | camerax          | `"androidx.camera:camera-view"`                      | 1.5.3       | 1.6.2       |
| Tracing             | camerax          | `"androidx.tracing:tracing-ktx"`                     | ADDED       | 1.3.0       |
| JMRTD               | nfc              | `"org.jmrtd:jmrtd"`                                  | 0.8.5       | 0.8.6       |
| BouncyCastle        | nfc              | `"org.bouncycastle:bcprov-jdk18on"`                  | 1.83        | 1.85        |
| Browser             | digital-identity | `"androidx.browser:browser"`                         | 1.9.0       | 1.10.0      |
| Trinsic             | digital-identity | `"id.trinsic:sdk-android-ui"`                        | 2.1.0       | 2.2.0       |

## 4.18.0

#### Minimum Android SDK Version increase

⚠️&nbsp;&nbsp;SDK 4.17.0 was the last SDK version supporting Android 6 (API level 23). Starting with this release the minimum Android SDK version is raised to Android 7.0 "Nougat" (API level 24).

#### Public API Changes

- [`JumioDigitalDocumentType`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-digital-document-type/index.html) enum has been added with the following supported values: `TRUST_CHECK`, `EIDAS`, `MASTERCARD`, `DIGITAL_DRIVING_LICENSE_PDF`
- [`JumioDigitalDocument`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-digital-document/index.html) property `type` has changed from `String` to [`JumioDigitalDocumentType`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-digital-document-type/index.html).
- Digital Identity documents can now be preselected via the account request. See the [Preselection](integration_guide.md#preselection) section in the integration guide for details.
- The data parameter of [`JumioScanStep.IMAGE_TAKEN`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/-i-m-a-g-e_-t-a-k-e-n/index.html) now contains a `Map` with the `scanPart` (a [`JumioCredentialPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-credential-part/index.html) value) and `scanMode` (a [`JumioScanMode`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-mode/index.html) value) of the captured image.

#### Model updates

If you are using the `com.jumio.android:docfinder` module and you bundle the required models in your app then please note that the classifierOnDeviceV2.enc model has been replaced by [mobile-classifier-model-1.0.0.enc](https://cdn.mobile.jumio.ai/android/model/mobile-classifier-model-1.0.0.enc).

#### Localization Keys

The following keys have been added
- `jumio_di_continue_with_provider`
- `jumio_di_doctype_digital_id_subheader`
- `jumio_di_external_instructions_one`
- `jumio_di_external_instructions_two`
- `jumio_di_external_instructions_three`
- `jumio_di_external_sub_header`
- `jumio_physical_id`
- `jumio_di_select_from_list_below`
- `jumio_di_unexpected_error_description`
- `jumio_di_unexpected_error_title`
- `jumio_di_use_another_id`
- `jumio_di_what_happens_next`
- `jumio_accessibility_button_close`

The following keys have been renamed:
- `jumio_idtype_subtitle_id` to `jumio_select_id_type`
- `jumio_di_vendor_selection_title` to `jumio_di_choose_digital_id`
- `jumio_di_back_to_document_selection` to `jumio_di_back_to_previous_step`

The following keys have been removed:
- `jumio_uploading_title`

#### Dependency Updates

| Name                      | Jumio Module        | Dependency                                            | old version | new version |
|---------------------------|---------------------|-------------------------------------------------------|-------------|-------------|
| Android Gradle Plugin     | all                 | `"com.android.library"`                               | 8.9.3       | 8.10.1      |
| CameraX Core              | camerax             | `"androidx.camera:camera-core"`                       | 1.4.2       | 1.5.3       |
| CameraX Lifecycle         | camerax             | `"androidx.camera:camera-lifecycle"`                  | 1.4.2       | 1.5.3       |
| CameraX View              | camerax             | `"androidx.camera:camera-view"`                       | 1.4.2       | 1.5.3       |
| Lifecycle Viewmodel       | defaultui           | `"androidx.lifecycle:lifecycle-viewmodel-ktx"`        | 2.9.3       | 2.10.0      |
| Lifecycle Savedstate      | defaultui           | `"androidx.lifecycle:lifecycle-viewmodel-savedstate"` | 2.9.3       | 2.10.0      |
| Lifecycle Livedata        | defaultui           | `"androidx.lifecycle:lifecycle-livedata-ktx"`         | 2.9.3       | 2.10.0      |
| Lifecycle Runtime Android | defaultui           | `"androidx.lifecycle:lifecycle-runtime-android"`      | 2.9.3       | 2.10.0      |
| Lifecycle Runtime Ktx     | defaultui           | `"androidx.lifecycle:lifecycle-runtime-Ktx"`          | 2.9.3       | 2.10.0      |
| Navigation UI             | defaultui           | `"androidx.navigation:navigation-ui-ktx"`             | 2.9.3       | 2.9.7       |
| Navigation Fragment       | defaultui           | `"androidx.navigation:navigation-fragment-ktx"`       | 2.9.3       | 2.9.7       |
| LiteRT                    | docfinder, liveness | `"com.google.ai.edge.litert:litert"`                  | 1.0.1       | 1.4.2       |
| LiteRT Metadata           | docfinder           | `"com.google.ai.edge.litert:litert-metadata"`         | 1.0.1       | 1.4.2       |
| JMRTD                     | nfc                 | `"org.jmrtd:jmrtd"`                                   | 0.8.2       | 0.8.5       |
| BouncyCastle              | nfc                 | `"org.bouncycastle:bcprov-jdk18on"`                   | 1.81        | 1.83        |
| Trinsic                   | digital-identity    | `"id.trinsic:sdk-android-ui"`                         | ADDED       | 2.1.0       |

#### Jetifier and BouncyCastle 1.83 (NFC module)

⚠️&nbsp;&nbsp;If you still have Jetifier enabled (`android.enableJetifier=true` in your `gradle.properties`) and use the `com.jumio.android:nfc` module, your build will fail. BouncyCastle `bcprov-jdk18on:1.83` is a multi-release jar containing Java 25 (class major version 69) bytecode, which Jetifier cannot scan:

```
Jetifier failed to transform … bcprov-jdk18on-1.83.jar
java.lang.IllegalArgumentException - Unsupported class file major version 69
```

Add BouncyCastle to the Jetifier ignorelist in your `gradle.properties`:

```
android.jetifier.ignorelist=bcprov-jdk18on
```

This excludes the jar from Jetifier's transform step only - it stays on the classpath and ships in the APK unchanged, so NFC keeps working. The transform is a no-op anyway, since BouncyCastle does not reference any `android.support.*` APIs. See the [Jetifier Fails on BouncyCastle 1.83 (NFC module)](known_issues.md#jetifier-fails-on-bouncycastle-183-nfc-module) section in the known issues for details.

## 4.17.0

#### Public API Changes

- [`JumioTermsOfUse`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.termsofuse/-jumio-terms-of-use/index.html), [`JumioLookupResult`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-lookup-result/index.html), [`JumioLegalStatement`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-legal-statement/index.html) classes have been added
- Optional property `order` has been added to [`JumioCredentialInfo`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-credential-info/index.html)
- Property `lookupResult` of type [`JumioLookupResult`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-lookup-result/index.html) has been added to [`JumioIDCredential`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/index.html)
- Method [`userConsented(JumioLookupResult.JumioLegalStatement, Boolean)`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-id-credential/user-consented.html) has been added to [`JumioIDCredential`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/index.html)
- [`onInitialized()`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.interfaces/-jumio-controller-interface/on-initialized.html) callback has been changed from ~~`onInitialized(credentials: List<JumioCredentialInfo>, consentItems: List<JumioConsentItem>?)`~~ to [`onInitialized(credentials: List<JumioCredentialInfo>, consentItems: List<JumioConsentItems>?, termsOfUse: JumioTermsOfUse?)`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.interfaces/-jumio-controller-interface/on-initialized.html)

#### Instant Feedback Reject Reasons

The following reject reasons have been removed:

- BLACK_WHITE_COPY
- COLOR_PHOTOCOPY

#### Localizations Changes

The following keys have been added:
- `jumio_selfiedone_ID_Found`
- `jumio_loaders_almost_there`
- `jumio_selfiedone_continue`
- `jumio_loaders_finishing_up`
- `jumio_selfiedone_scan_ID_manually`
- `jumio_loaders_success`
- `jumio_loaders_this_will_take_a_moment`
- `jumio_selfiedone_we_found_your_ID`
- `jumio_loaders_working_on_it`

The following keys have been removed:
- `jumio_liveness_scanning_completed`
- `jumio_uploading_success`

## 4.16.0

#### Localizations Changes

The following keys have been removed:
- `iproov__accessibility_prompt_align_face`
- `iproov__accessibility_prompt_scanning`
- `iproov__error_camera`
- `iproov__error_camera_permission_denied`
- `iproov__error_capture_already_active`
- `iproov__error_device_not_supported`
- `iproov__error_face_detector`
- `iproov__error_multi_window_mode_unsupported`
- `iproov__error_network`
- `iproov__error_server`
- `iproov__error_unexpected_error`
- `iproov__failure_eyes_closed`
- `iproov__failure_face_too_close`
- `iproov__failure_face_too_far`
- `iproov__failure_misaligned_face`
- `iproov__failure_not_supported`
- `iproov__failure_obscured_face`
- `iproov__failure_sunglasses`
- `iproov__failure_too_bright`
- `iproov__failure_too_dark`
- `iproov__failure_too_much_movement`
- `iproov__failure_unknown`
- `iproov__failure_user_timeout`
- `iproov__progress_assessing_genuine_presence`
- `iproov__progress_assessing_liveness`
- `iproov__progress_confirming_identity`
- `iproov__progress_creating_identity`
- `iproov__progress_finding_face`
- `iproov__progress_identifying_face`
- `iproov__progress_loading`
- `iproov__progress_streaming`
- `iproov__prompt_align_face`
- `iproov__prompt_get_ready`
- `iproov__prompt_liveness_scan_completed`
- `iproov__prompt_too_bright`
- `iproov__prompt_too_close`
- `iproov__prompt_too_far`
  
The following keys have been added:
- `jumio_dv_clear_or_unedited`
- `jumio_dv_jpg_png_or_webp_format`
- `jumio_dv_no_transparency_or_watermarks`
- `jumio_dv_selected_the_right_file`
- `jumio_dv_take_a_photo_or_upload_a_file`
- `jumio_dv_upload_an_image`
- `jumio_dv_upload_from_photo_library`
- `jumio_choose_file_location`
- `jumio_dv_retry_selected_file_cannot_be_processed`
- `jumio_id_scan_guide_initial`

The following keys have been renamed
- `jumio_dv_retry_size_limit` to `jumio_dv_retry_maximum_size_limit_exceeded`
- `jumio_dv_confirm_file_info` to `jumio_dv_selected_the_right_file`

#### Customization Changes

The following customization color attributes have been removed:
- `<item name="iproov_filterForegroundColor">`
- `<item name="iproov_filterBackgroundColor">`
- `<item name="iproov_titleTextColor">`
- `<item name="iproov_promptTextColor">`
- `<item name="iproov_promptBackgroundColor">`
- `<item name="iproov_promptRoundedCorners">`
- `<item name="iproov_surroundColor">`
- `<item name="iproov_closeButton_colorTint">`
- `<item name="iproov_livenessAssurance_ovalStrokeColor">`
- `<item name="iproov_livenessAssurance_completedOvalStrokeColor">`
- `<item name="iproov_genuinePresenceAssurance_notReadyOvalStrokeColor">`
- `<item name="iproov_genuinePresenceAssurance_readyOvalStrokeColor">`

The following customization color attributes have been added:
  - `<item name="jumio_id_aligned_stroke">`
  - `<item name="jumio_id_unaligned_stroke">`

The following customization color attributes have been renamed:
  - `<item name="jumio_scanview_bubble_background">` to `<item name="jumio_scanview_background">`

#### Dependency Updates

| Name                    | Jumio Module    | Dependency                   | old version | new version |
| ----------------------- | --------------- | ---------------------------- | ----------- | ----------- |
| IProov                  | iproov          | `"com.iproov.sdk:iproov"`    | 9.1.2       | REMOVED     |
| IProov                  | iproov          | `"com.jumio.android:iproov"` | 4.15.0      | REMOVED     |

## 4.15.0

#### Deprecation Notice

⚠️&nbsp;&nbsp;The iProov dependency `com.jumio.android:iproov` is deprecated and will be removed in SDK v4.16.0.

#### Minimum SDK Version Changes

- minSdkVersion has been increased to 23. The SDK can still be integrated in Apps that support lower minSdkVersions - check if the [platform is supported](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk/-jumio-s-d-k/-companion/is-supported-platform.html) before initializing the JumioSDK, otherwise it will throw a [PlatformNotSupportedException](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.exceptions/-platform-not-supported-exception/index.html). The minSdkVersion change also internally changes how the apk is compressed which results in bigger apk files. Please see the [FAQ](integration_faq.md#minsdkversion-23-increases-apk-size) for that.

#### New SDK Localizations Added

The following keys have been added:

- `jumio_nfc_error_description_id`
- `jumio_nfc_error_description_other`
- `jumio_nfc_error_description_us`

#### Customization Changes

- The following customization color attributes have been added:
  - `<item name="jumio_nfc_phone_screen">`
  - `<item name="jumio_nfc_phone_notch">`
  - `<item name="jumio_nfc_chip_primary">`
  - `<item name="jumio_nfc_chip_secondary">`
  - `<item name="jumio_nfc_chip_glow">`
  - `<item name="jumio_nfc_pulse">`
- `jumio_nfc_id_foreground` customization color attribute has been removed.

#### Dependency Updates

⚠️&nbsp;&nbsp; Please note that the Android Gradle Plugin update is [officially recommended to fully support Android 16](https://developer.android.com/build/releases/gradle-plugin#api-level-support).

| Name                      | Jumio Module     | Dependency                                            | old version | new version |
| ------------------------- | ---------------- | ----------------------------------------------------- | ----------- | ----------- |
| Gradle Wrapper            | all              |                                                       | 8.9         | 8.11.1      |
| Android Gradle Plugin     | all              | `"com.android.library"`                               | 8.7.3       | 8.9.3       |
| Appcompat                 | all              | `"androidx.appcompat:appcompat"`                      | 1.7.0       | 1.7.1       |
| Coroutines                | core             | `"org.jetbrains.kotlinx:kotlinx-coroutines-android"`  | 1.8.1       | 1.10.2      |
| Concurrent                | core             | `"androidx.concurrent:concurrent-futures"`            | 1.2.0       | 1.3.0       |
| Material                  | core             | `"com.google.android.material:material"`              | 1.12.0      | 1.13.0      |
| LibYUV                    | core             | `"io.github.crow-misia.libyuv:libyuv-android"`        | 0.36.0      | 0.43.2      |
| Constraint Layout         | core, defaultui  | `"androidx.constraintlayout:constraintlayout"`        | 2.2.0       | 2.2.1       |
| Lifecycle Viewmodel       | defaultui        | `"androidx.lifecycle:lifecycle-viewmodel-ktx"`        | 2.8.7       | 2.9.3       |
| Lifecycle Savedstate      | defaultui        | `"androidx.lifecycle:lifecycle-viewmodel-savedstate"` | 2.8.7       | 2.9.3       |
| Lifecycle Livedata        | defaultui        | `"androidx.lifecycle:lifecycle-livedata-ktx"`         | 2.8.7       | 2.9.3       |
| Lifecycle Runtime Android | defaultui        | `"androidx.lifecycle:lifecycle-runtime-android"`      | ADDED       | 2.9.3       |
| Lifecycle Runtime Ktx     | defaultui        | `"androidx.lifecycle:lifecycle-runtime-Ktx"`          | ADDED       | 2.9.3       |
| Navigation UI             | defaultui        | `"androidx.navigation:navigation-ui-ktx"`             | 2.8.5       | 2.9.3       |
| Navigation Fragment       | defaultui        | `"androidx.navigation:navigation-fragment-ktx"`       | 2.8.5       | 2.9.3       |
| Browser                   | digital-identity | `"androidx.browser:browser"`                          | 1.8.0       | 1.9.0       |
| AndroidX Core KTX         | docfinder        | `"androidx.core:core-ktx"`                            | 1.15.0      | 1.17.0      |
| JMRTD                     | nfc              | `"org.jmrtd:jmrtd"`                                   | 0.7.42      | 0.8.2       |
| BouncyCastle              | nfc              | `"org.bouncycastle:bcprov-jdk18on"`                   | 1.78.1      | 1.81        |

## 4.14.0

#### Deprecation Notice

⚠️&nbsp;&nbsp;SDK 4.14.0 will be the last SDK version supporting Android 5 (API level 21). All subsequent SDK versions will require at least Android 6.0 "Marshmallow" (API level 23).

#### General

- Added support for Android 16.

#### LiteRT Notice

JumioSDK bundles LiteRT Version 1.0.1 which supports 16kb page size for ARM64-v8 but not x86_64. This is fine for the JumioSDK as only ARM cpus are supported. An update to 1.4.0 is currently not possible because the min API level of LiteRT 1.4.0 (25) exceeds the min API level of the Jumio SDK (21).
If you don't use LiteRT elsewhere in the code you can remove the x86 and x86_64 libraries by excluding them in the packagingOptions:

```gradle
android {
	...
	packagingOptions {
		...
		it.excludes.add("lib/x86_64/libtensorflowlite_jni.so")
		it.excludes.add("lib/x86/libtensorflowlite_jni.so")
	}
}
```

If your apps min API level is at least 25 then the LiteRT dependency can be overridden:

```gradle
implementation ("com.jumio.android:docfinder:4.14.0") {
	exclude group: 'com.google.ai.edge.litert', module: 'litert'
	exclude group: 'com.google.ai.edge.litert', module: 'litert-metadata'
}
implementation ("com.jumio.android:liveness:4.14.0") {
	exclude group: 'com.google.ai.edge.litert', module: 'litert'
}
implementation 'com.google.ai.edge.litert:litert:1.4.0'
implementation 'com.google.ai.edge.litert:litert-support:1.4.0'
```

#### Public API Changes

- Unused [`JumioFallbackReason.NO_DETECTION`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-fallback-reason/index.html) has been removed.
- `IMAGE_ANALYSIS` has been added to [`JumioScanUpdate`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/index.html)
- Property `SCANNING_ERROR` has been added to [`JumioFallbackReason`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-fallback-reason/index.html).
- The data parameter of [`JumioScanStep.ADDON_SCAN_PART`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/-a-d-d-o-n_-s-c-a-n_-p-a-r-t/index.html) now contains [`JumioDocumentInfo`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-document-info/index.html).
- [`JumioDocumentInfo`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-document-info/index.html) contains the issuing country and the [`JumioDocumentType`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-document-type/index.html) of the initially scanned document .
- Function `getHelpAnimation()` has been deprecated in [`JumioScanPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/index.html).

#### Android Manifest Changes

The following optional permission can be declared in the `AndroidManifest.xml` file, in order to improve fraud prevention:
`<uses-permission android:name="android.permission.HIGH_SAMPLING_RATE_SENSORS" />`

#### New SDK Localizations Added

The following keys have been added:

- `jumio_id_scan_hint_error_fallback`
- `jumio_eidas_description`
- `jumio_eidas_login_header`
- `jumio_button_continue`
- `jumio_switched_to_back_camera`
- `jumio_switched_to_front_camera`
- `jumio_search_completed_for_country`
- `jumio_search_bar`
- `jumio_no_results_found`
- `jumio_clear_search`
- `jumio_current_issuing_country`
- `jumio_button`
- `jumio_accessibility_camera_switch_to_back`
- `jumio_accessibility_camera_switch_to_front`
- `jumio_select`
- `jumio_change_issuing_country`
- `jumio_current_issuing_country`
- `jumio_accessibility_scan_back`

The following keys have been removed:

- `jumio_nfc_retry_error_general`
- `iproov__prompt_pitch_too_high`
- `iproov__prompt_pitch_too_low`
- `iproov__prompt_roll_too_high`
- `iproov__prompt_roll_too_low`
- `iproov__prompt_yaw_too_high`
- `iproov__prompt_yaw_too_low`

#### Dependency Updates

| Name              | Jumio Module | Dependency                                 | old version | new version |
| ----------------- | ------------ | ------------------------------------------ | ----------- | ----------- |
| Concurrent        | core         | `"androidx.concurrent:concurrent-futures"` | ADDED       | 1.2.0       |
| CameraX Core      | camerax      | `"androidx.camera:camera-core"`            | 1.4.1       | 1.4.2       |
| CameraX Lifecycle | camerax      | `"androidx.camera:camera-lifecycle"`       | 1.4.1       | 1.4.2       |
| CameraX View      | camerax      | `"androidx.camera:camera-view"`            | 1.4.1       | 1.4.2       |

## 4.13.0

#### Public API Changes

- The data parameter of [`JumioScanStep.ADDON_SCAN_PART`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/-a-d-d-o-n_-s-c-a-n_-p-a-r-t/index.html) now contains [`JumioDocumentInfo`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-document-info/index.html)
- [`JumioDocumentInfo`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-document-info/index.html) contains the issuing country and the [`JumioDocumentType`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-document-type/index.html) of the initially scanned document
- Function `getHelpAnimation()` has been deprecated in [`JumioScanPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/index.html)

#### New SDK Localizations Added

The following keys have been added:

- `jumio_nfc_id_retry_tag_lost`
- `jumio_nfc_id_description`
- `jumio_nfc_id_header_start`

#### Dependency Updates

| Name                  | Jumio Module    | Dependency                                            | old version | new version |
| --------------------- | --------------- | ----------------------------------------------------- | ----------- | ----------- |
| Gradle Wrapper        | all             |                                                       | 8.7         | 8.9         |
| Android Gradle Plugin | all             | `"com.android.library"`                               | 8.6.1       | 8.7.3       |
| Kotlin Plugin         | all             | `"org.jetbrains.kotlin.android"`                      | 2.0.0       | 2.1.0       |
| Kotlin Stdlib         | all             | `"org.jetbrains.kotlin:kotlin-stdlib-jdk8"`           | 2.0.0       | 2.1.0       |
| Annotation            | core            | `"androidx.annotation:annotation-jvm"`                | 1.8.2       | 1.9.1       |
| Navigation UI         | core            | `"androidx.navigation:navigation-ui-ktx"`             | 2.8.1       | 2.8.5       |
| Navigation Fragment   | core            | `"androidx.navigation:navigation-fragment-ktx"`       | 2.8.1       | 2.8.5       |
| Constraint Layout     | core, defaultui | `"androidx.constraintlayout:constraintlayout"`        | 2.1.4       | 2.2.0       |
| CameraX Core          | camerax         | `"androidx.camera:camera-core"`                       | 1.3.4       | 1.4.1       |
| CameraX Lifecycle     | camerax         | `"androidx.camera:camera-lifecycle"`                  | 1.3.4       | 1.4.1       |
| CameraX View          | camerax         | `"androidx.camera:camera-view"`                       | 1.3.4       | 1.4.1       |
| AndroidX Core KTX     | docfinder       | `"androidx.core:core-ktx"`                            | 1.13.1      | 1.15.0      |
| CameraX Camera2       | camerax         | `"androidx.camera:camera-camera2"`                    | 1.3.4       | 1.4.1       |
| Lifecycle Viewmodel   | defaultui       | `"androidx.lifecycle:lifecycle-viewmodel-ktx"`        | 2.8.6       | 2.8.7       |
| Lifecycle Savedstate  | defaultui       | `"androidx.lifecycle:lifecycle-viewmodel-savedstate"` | 2.8.6       | 2.8.7       |
| Lifecycle Livedata    | defaultui       | `"androidx.lifecycle:lifecycle-livedata-ktx"`         | 2.8.6       | 2.8.7       |
| Datadog               | datadog         | `"com.jumio.android:datadog"`                         | 4.12.1      | REMOVED     |

#### Dependency Management

- Bill of Material (BOM) support for simplified dependency management and versioning has been added.

```groovy
dependencies {
		implementation platform("com.jumio.android:bom:4.13.0")
		implementation "com.jumio.android:core"
		implementation "com.jumio.android:barcode-mlkit"
		implementation "com.jumio.android:camerax"
		implementation "com.jumio.android:defaultui"
		implementation "com.jumio.android:digital-identity"
		implementation "com.jumio.android:docfinder"
		implementation "com.jumio.android:iproov"
		implementation "com.jumio.android:liveness"
		implementation "com.jumio.android:nfc"
}
```

#### Customization Changes

- Custom NFC parent theme has been renamed from ~~`Nfc.Customization`~~ to `Jumio.Nfc.Customization`
- The following customization color attributes have been renamed:
  - ~~`<item name="nfc_passport_cover">`~~ to `<item name="jumio_nfc_passport_cover">`
  - ~~`<item name="nfc_passport_page_dark">`~~ to `<item name="jumio_nfc_passport_page_dark">`
  - ~~`<item name="nfc_passport_page_light">`~~ to `<item name="jumio_nfc_passport_page_light">`
  - ~~`<item name="nfc_passport_foreground">`~~ to `<item name="jumio_nfc_passport_foreground">`
  - ~~`<item name="nfc_phone_background">`~~ to `<item name="jumio_nfc_phone_background">`

## 4.12.1

No backward incompatible changes

## 4.12.0

This version adds support for Android 15 and 16KB page size for native libraries.

#### Public API Changes

- Property `LINEFINDER` was unused and has been removed from [`JumioScanMode`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-mode/index.html)
- Property `JUMIO_PREMIUM` has been added to [`JumioScanMode`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-mode/index.html)
- Optional parameter `url` has been added to [`JumioDigitalDocument`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-digital-document/index.html)
- `INVALID_CERTIFICATE` has been added to [`JumioRejectReason`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.reject/-jumio-reject-reason/index.html)
- Function `detach()` has been added to [`JumioScanView`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.views/-jumio-scan-view/index.html)

#### Dependency Updates

- Tensorflow Lite dependencies have been updated to LiteRT - see https://developers.googleblog.com/en/tensorflow-lite-is-now-litert/ for more infos.

| Name                     | Jumio Module        | Dependency                                                      | old version | new version |
| ------------------------ | ------------------- | --------------------------------------------------------------- | ----------- | ----------- |
| Android Gradle Plugin    | all                 | `"com.android.library"`                                         | 8.2.2       | 8.6.1       |
| Kotlin Plugin            | all                 | `"org.jetbrains.kotlin.android"`                                | 1.9.24      | 2.0.0       |
| Kotlin Stdlib            | all                 | `"org.jetbrains.kotlin:kotlin-stdlib-jdk8"`                     | 1.9.24      | 2.0.0       |
| Annotation               | core                | `"androidx.annotation:annotation-jvm"`                          | 1.8.0       | 1.8.2       |
| Navigation UI            | core                | `"androidx.navigation:navigation-ui-ktx"`                       | 2.7.7       | 2.8.1       |
| Navigation Fragment      | core                | `"androidx.navigation:navigation-fragment-ktx"`                 | 2.7.7       | 2.8.1       |
| LibYUV                   | core                | `"io.github.crow-misia.libyuv:libyuv-android"`                  | 0.34.0      | 0.36.0      |
| CameraX Core             | camerax             | `"androidx.camera:camera-core"`                                 | 1.3.3       | 1.3.4       |
| CameraX Lifecycle        | camerax             | `"androidx.camera:camera-lifecycle"`                            | 1.3.3       | 1.3.4       |
| CameraX View             | camerax             | `"androidx.camera:camera-view"`                                 | 1.3.3       | 1.3.4       |
| CameraX Camera2          | camerax             | `"androidx.camera:camera-camera2"`                              | 1.3.3       | 1.3.4       |
| Lifecycle Viewmodel      | defaultui           | `"androidx.lifecycle:lifecycle-viewmodel-ktx"`                  | 2.8.1       | 2.8.6       |
| Lifecycle Savedstate     | defaultui           | `"androidx.lifecycle:lifecycle-viewmodel-savedstate"`           | 2.8.1       | 2.8.6       |
| Lifecycle Livedata       | defaultui           | `"androidx.lifecycle:lifecycle-livedata-ktx"`                   | 2.8.1       | 2.8.6       |
| Tensorflow Lite          | docfinder, liveness | `"org.tensorflow:tensorflow-lite"`                              | 2.16.1      | REMOVED     |
| LiteRT                   | docfinder, liveness | `"com.google.ai.edge.litert:litert"`                            | ADDED       | 1.0.1       |
| Tensorflow Lite Metadata | docfinder           | `"org.tensorflow:tensorflow-lite-metadata"`                     | 0.4.4       | REMOVED     |
| LiteRT Metadata          | docfinder           | `"com.google.ai.edge.litert:litert-metadata"`                   | ADDED       | 1.0.1       |
| IProov                   | iproov              | `"com.iproov.sdk:iproov"`                                       | 9.1.1       | 9.1.2       |
| JMRTD                    | nfc                 | `"org.jmrtd:jmrtd"`                                             | 0.7.41      | 0.7.42      |
| Scube                    | nfc                 | `"net.sf.scuba:scuba-sc-android"`                               | 0.0.25      | 0.0.26      |
| BouncyCastle             | nfc                 | `"org.bouncycastle:bcprov-jdk18on"`                             | 1.77        | 1.78.1      |
| MLKit Barcode            | barcode-mlkit       | `"com.google.android.gms:play-services-mlkit-barcode-scanning"` | 18.3.0      | 18.3.1      |

#### Packaging Options

Multiple third party android libraries include the same meta files which will result in duplicates files during the build.
Please see the [FAQ](integration_faq.md#packaging-options) section for that.

#### SDK Localizations Changes

##### New strings

| new                                   |
| ------------------------------------- |
| `jumio_liveness_prompt_keep_centered` |
| `jumio_liveness_prompt_keep_still`    |
| `jumio_liveness_prompt_keep_upright`  |
| `jumio_liveness_prompt_tilt_down`     |
| `jumio_liveness_prompt_tilt_left`     |
| `jumio_liveness_prompt_tilt_right`    |
| `jumio_liveness_prompt_tilt_up`       |
| `jumio_liveness_scanning_completed`   |

##### Renamed strings

| old                                          | new                                          |
| -------------------------------------------- | -------------------------------------------- |
| `jumio_liveness_prompt_success_another_shot` | `jumio_liveness_prompt_success_another_scan` |
| `jumio_liveness_prompt_too_close`            | `jumio_liveness_prompt_move_away`            |
| `jumio_error_case_ocr_failed`                | `jumio_error_case_scanning_not_possible`     |

## 4.11.0

#### Public API Changes

- `TILT` has been added to [`JumioScanUpdate`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/index.html) alongside with [`JumioTiltState`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.core/-jumio-tilt-state/index.html)
- `NEXT_POSITION` has been added to [`JumioScanUpdate`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/index.html)
- `IMAGE_TAKEN` [`JumioScanStep`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/index.html) is again sent only when the side/part is completed. If you have logic based on `NEXT_PART` or `PROCESSING`, it is not affected by this change.
- 'UNSUPPORTED_DOCUMENT' has been added to [`JumioRejectReason`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.reject/-jumio-reject-reason/index.html)

#### Dependency Updates

| Name                 | Jumio Module | Dependency                                            | old version | new version |
| -------------------- | ------------ | ----------------------------------------------------- | ----------- | ----------- |
| Annotation           | core         | `"androidx.annotation:annotation-jvm"`                | 1.7.1       | 1.8.0       |
| Appcompat            | core         | `"androidx.appcompat:appcompat"`                      | 1.6.1       | 1.7.0       |
| Material             | core         | `"com.google.android.material:material"`              | 1.11.0      | 1.12.0      |
| Coroutines           | core         | `"org.jetbrains.kotlinx:kotlinx-coroutines-android"`  | 1.8.0       | 1.8.1       |
| LibYUV               | core         | `"io.github.crow-misia.libyuv:libyuv-android"`        | 0.33.0      | 0.34.0      |
| CameraX Core         | camerax      | `"androidx.camera:camera-core"`                       | 1.3.1       | 1.3.3       |
| CameraX Lifecycle    | camerax      | `"androidx.camera:camera-lifecycle"`                  | 1.3.1       | 1.3.3       |
| CameraX View         | camerax      | `"androidx.camera:camera-view"`                       | 1.3.1       | 1.3.3       |
| CameraX Camera2      | camerax      | `"androidx.camera:camera-camera2"`                    | 1.3.1       | 1.3.3       |
| Lifecycle Viewmodel  | defaultui    | `"androidx.lifecycle:lifecycle-viewmodel-ktx"`        | 2.7.0       | 2.8.1       |
| Lifecycle Savedstate | defaultui    | `"androidx.lifecycle:lifecycle-viewmodel-savedstate"` | 2.7.0       | 2.8.1       |
| Lifecycle Livedata   | defaultui    | `"androidx.lifecycle:lifecycle-livedata-ktx"`         | 2.7.0       | 2.8.1       |
| IProov               | iproov       | `"com.iproov.sdk:iproov"`                             | 9.0.4       | 9.1.1       |

#### Customization Changes

- `jumio_divider_color` has been added to customize the color of list dividers
- See also: [Jumio sample `styles.xml`](../sample/JumioMobileSample/src/main/res/values/styles.xml)

#### New SDK Localizations Added

The following keys have been added:

- `jumio_id_scan_guide_photo_side_tilt`
- `jumio_id_scan_prompt_tilt_less`
- `jumio_id_scan_prompt_tilt_more`

## 4.10.0

#### Public API Changes

- `IMAGE_TAKEN` [`JumioScanStep`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/index.html) is now sent for each image required for a specified side. This is different to previous behavior where `IMAGE_TAKEN` was sent only when the side/part was completed. Please make sure to align any logic based on `IMAGE_TAKEN` to the new behavior. `NEXT_PART` or `PROCESSING` might be used to identify when a side/part has been finished.
- `FLASH` has been added to [`JumioScanUpdate`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/index.html)

#### New SDK Localizations Added

SDK Translations for the languages Serbian (Cyrillic) and Serbian (Latin) have been added.

#### Dependency Updates

- Tensorflow lite update: ~~`"org.tensorflow:tensorflow-lite:2.10.0"`~~ is replaced by `"org.tensorflow:tensorflow-lite:2.16.1"`.
- `"com.jumio.android:camerax"` is added as a transitive dependency to `"com.jumio.android:liveness"`

## 4.9.1

No backward incompatible changes

## 4.9.0

#### Compile SDK Version Changes

- **⚠️&nbsp;&nbsp;The minimum required compile SDK version for SDK `4.9.0` is `34`.**
- With these changes also Gradle 8 is **required** to build your application successfully. The [Android Gradle plugin Upgrade Assistant](https://developer.android.com/build/agp-upgrade-assistant) can be helpful conducting the upgrade.
- Troubleshooting:
  - In case you are experiencing some errors when trying to build your release application, make sure to replace all occurrences of `tasks.whenTaskAdded` with `tasks.configureEach`

#### Public API Changes

- Function `getHelpAnimation()` has been deprecated for all face help animation instances in [`JumioScanPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/index.html)
- Property `parts` has been added to [`JumioPhysicalDocument`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-physical-document/index.html)
- Property `idSubType` has been added to [`JumioIDResult`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.result/-jumio-i-d-result/index.html)
- Removed retry code `USER_BACK` from `JumioRetryReasonGeneric`.
- Added `JumioRetryReasonFace` to represent new retry codes for face scanning:
  - GENERIC = 3001
  - TOO_MUCH_MOVEMENT = 3002
  - LIGHTING_TOO_BRIGHT = 3003
  - LIGHTING_TOO_DARK = 3004
  - EYES_CLOSED = 3005
  - OBSCURED_FACE = 3006
  - MULTIPLE_FACES = 3007
  - SUNGLASSES = 3008
- Class `JumioDataCredential` has been removed
- Property `DEVICE_RISK` has been removed from [`JumioScanMode`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-mode/index.html)
- Property `DEVICE_RISK` has been removed from [`JumioCredentialPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-credential-part/index.html)

#### Dependency Updates

- Removed Devicerisk dependency: ~~`implementation "com.jumio.android:devicerisk:4.8.1"`~~
- IProov update: ~~`"com.iproov.sdk:iproov:8.3.1"`~~ is replaced by `"com.iproov.sdk:iproov:9.0.3"`. Please note that this update also includes a major UI/UX upgrade.

#### Customization Changes

- The following customization color attributes have been added:

  - `<item name="jumio_face_primary">`
  - `<item name="jumio_face_secondary">`
  - `<item name="jumio_face_outline">`
  - `<item name="jumio_face_success">`
  - `<item name="jumio_image_border">`
  - `<item name="jumio_bubble_outline_selected">`

- Customization attribute ~~`<item name="jumio_face_animation_customization">`~~ has been removed

## 4.8.2

#### Dependency Updates

- IProov update: ~~`"com.iproov.sdk:iproov:8.3.1"`~~ is replaced by `"com.iproov.sdk:iproov:8.5.2"`

## 4.8.1

No backward incompatible changes

## 4.8.0

No backward incompatible changes

## 4.7.2

#### Dependency Updates

- IProov update: ~~`"com.iproov.sdk:iproov:8.3.1"`~~ is replaced by `"com.iproov.sdk:iproov:8.5.2"`

## 4.7.1

No backward incompatible changes

## 4.7.0

#### Public API Changes

- `rawBarcodeData` has been removed from [`JumioIDResult`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.result/-jumio-i-d-result/index.html)
- `LEGAL_HINT` has been removed from [`JumioScanUpdate`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/index.html)
- `giveDataDogConsent` has been removed from [`JumioSDK`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk/-jumio-s-d-k/-companion/index.html)

#### Dependency Updates

- Removed MRZ dependency: ~~`implementation "com.jumio.android:mrz:4.6.0"`~~
- Removed Linefinder dependency: ~~`implementation "com.jumio.android:linefinder:4.6.0"`~~
- Removed Barcode dependency: ~~`implementation "com.jumio.android:barcode:4.6.0"`~~
- Datadog update: ~~`"com.datadoghq:dd-sdk-android:1.19.3"`~~ is replaced by `"com.datadoghq:dd-sdk-android-rum:2.0.0"` - If Datadog is used in a dynamic feature module please have a look at [this known issue](known_issues.md#datadog-in-dynamic-feature-modules).

#### Custom UI Changes

- The platform check has been moved from the [`JumioSDK`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk/-jumio-s-d-k/-companion/index.html) constructor to the [`JumioController`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.controller/-jumio-controller/index.html) constructor. In case the platform is not supported there will be a non-retryable F000001 [`JumioError`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.error/-jumio-error/index.html) delivered in [`JumioControllerInterface$onError`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.interfaces/-jumio-controller-interface/on-error.html) instead of a [`PlatformNotSupportedException`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.exceptions/-platform-not-supported-exception/index.html) being thrown. Please also make sure to check [`isSupportedPlatform`](https://github.com/Jumio/mobile-sdk-android/blob/master/docs/integration_guide.md#device-supported-check) before using the SDK.

#### Localization Changes

- SDK string translations for Brazilian Portuguese (pt-rBR) have been added

#### Customization Changes

- Customization attribute ~~`<item name="jumio_face_animation_background">`~~ has been removed

#### Documentation Changes

- Functions `persist` and `stop` in [`JumioController`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.controller/-jumio-controller/index.html) need to be called independently from `isComplete` as long as the workflow is not yet finished or canceled.

## 4.6.2

#### Dependency Updates

- IProov update: ~~`"com.iproov.sdk:iproov:8.3.1"`~~ is replaced by `"com.iproov.sdk:iproov:8.5.2"`

## 4.6.1

No backward incompatible changes

## 4.6.0

#### Public API Changes

- `JUMIO_LIVENESS` has been added to [`JumioScanMode`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-mode/index.html)
- `MOVE_FACE_CLOSER` has been added to [`JumioScanUpdate`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/index.html)
- `FACE_TOO_CLOSE` has been added to [`JumioScanUpdate`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-update/index.html)

#### Customization Changes

- A new customization theme `<item name="jumio_face_animation_customization">@style/CustomFaceHelp</item>` has been added to help customize the newly added Jumio Liveness solution. This style includes the following attributes:

  - `<item name="jumio_face_animation_foreground">`
  - `<item name="jumio_face_animation_background">`

- The following customization attributes have been added to `@style/CustomOverlay` theme:

  - `<item name="jumio_scanOverlay">`
  - `<item name="jumio_scanOverlay_livenessStrokeAnimation">`
  - `<item name="jumio_scanOverlay_livenessStrokeAnimationCompleted>`

- The following customization attributes have been removed from `@style/CustomIproov` theme:

  - ~~`<item name="iproov_animation_foreground">`~~
  - ~~`<item name="iproov_animation_background">`~~

- See also: [Jumio sample `styles.xml`](../sample/JumioMobileSample/src/main/res/values/styles.xml)

#### Dependency Updates

- NEW Liveness dependency: `implementation "com.jumio.android:liveness:4.6.0"`

## 4.5.2

#### Dependency Updates

- IProov update: ~~`"com.iproov.sdk:iproov:8.3.1"`~~ is replaced by `"com.iproov.sdk:iproov:8.5.2"`

## 4.5.1

No backward incompatible changes

## 4.5.0

#### Public API Changes

- ~~`onPause`~~ has been removed from [JumioScanPart](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/index.html)

- [`JumioError.code`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.error/-jumio-error/index.html) format updated from `[A][x][yyyy]` to `[A][xx][yyyy]`

- Property [`countries`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/countries.html) of `JumioIDCredential` has been deprecated. Instead the following new property and functions have been added:

  - [`JumioIDCredential.supportedCountries`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/supported-countries.html)
  - [`JumioIDCredential.getPhysicalDocumentsForCountry(countryCode:)`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/get-physical-documents-for-country.html)
  - [`JumioIDCredential.getDigitalDocumentsForCountry(countryCode:)`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-i-d-credential/get-digital-documents-for-country.html)

- [`JumioDeepLinkHandler`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.util/-jumio-deep-link-handler/index.html) has been added

- [`JumioPhysicalDocument`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-physical-document/index.html) and [`JumioDigitalDocument`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-digital-document/index.html) have been added

- [`JumioDocument`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.document/-jumio-document/index.html) type has changed to interface. (Original `JumioDocument` class has been replaced by `JumioPhysicalDocument`)

- `DIGITAL` has been added in [`JumioCredentialPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-credential-part/index.html)

- `DIGITAL_IDENTITY_VIEW` and `THIRD_PARTY_VERIFICATION` have been added in [`JumioScanStep`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/index.html)

- [`JumioRetryReasonDigitalIdentity`](https://jumio.github.io/mobile-sdk-android/jumio-digital-identity/com.jumio.sdk.retry/-jumio-retry-reason-digital-identity/index.html) has been added

- [`JumioConsentItem`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.consent/-jumio-consent-item/index.html) class and [`JumioConsentType`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-consent-type/index.html) enum have been added

- [`onInitialized()`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.interfaces/-jumio-controller-interface/on-initialized.html) callback has been changed from ~~`onInitialized(credentials: List<JumioCredentialInfo>, policyUrl: String?)`~~ to [`onInitialized(credentials: List<JumioCredentialInfo>, consentItems: List<JumioConsentItems>?)`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.interfaces/-jumio-controller-interface/on-initialized.html)
  - Please refer to the [Consent Handling section](https://github.com/Jumio/mobile-sdk-android/blob/master/docs/integration_guide.md#consent-handling) in our integration guide for more details.

#### Localization Keys

The following keys have been added to `strings.xml`:

- jumio_idtype_di
- jumio_di_vendor_selection_title
- jumio_di_retry_unknown
- jumio_di_retry_third_party_verification_error
- jumio_di_retry_service_error
- jumio_di_retry_expired
- jumio_di_back_to_document_selection

#### Dependency Updates

- IProov update: ~~`"com.iproov.sdk:iproov:8.0.3"`~~ is replaced by `"com.iproov.sdk:iproov:8.3.1"`

## 4.4.2

No backward incompatible changes

## 4.4.1

No backward incompatible changes

## 4.4.0

#### Public API Changes

- `credentialParts` property of [`JumioCredential` class](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.credentials/-jumio-credential/credential-parts.html) has been changed from `ArrayList<JumioCredentialPart>` to `List<JumioCredentialPart>`
- [`JumioConfirmationHandler`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.handler/-jumio-confirmation-handler/index.html) has been added. Attach a [JumioScanPart](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/index.html) to this class to retrieve all accepted images and render them to [`JumioConfirmationView`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.views/-jumio-confirmation-view/index.html) objects for confirmation.
- [`JumioRejectHandler`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.handler/-jumio-reject-handler/index.html) has been added. Attach a [JumioScanPart](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/index.html) to this class to retrieve all rejected images and render them to [`JumioRejectView`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.views/-jumio-reject-view/index.html) objects for retaking.
- Functions in [`JumioConfirmationView`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.views/-jumio-confirmation-view/index.html) have been moved to [`JumioConfirmationHandler`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.handler/-jumio-confirmation-handler/index.html).
- Functions in [`JumioRejectView`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.views/-jumio-reject-view/index.html) have been moved to [`JumioRejectHandler`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.handler/-jumio-reject-handler/index.html)
- `MULTIPART` has been added in [`JumioCredentialPart`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-credential-part/index.html) as a new Autocapture scan part: Instead of having a single scan part for all parts of a document (front, back), there is now a single `MULTIPART` scan part that combines the two. Within this scan part all needed parts of a document are captured at once.
- `NEXT_PART` has been added in [`JumioScanStep`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-scan-step/index.html): This scan step shows that the previous part has been captured and the next one can be started (e.g. frontside has been captured, now switch to the backside of the document)

#### Customization Updates

- Attributes changed and added to [`Iproov.Customization` theme](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/styles.xml#L95)

#### Dependency Updates

- IProov update: ~~`"com.iproov.sdk:iproov:7.5.0"`~~ is replaced by `"com.iproov.sdk:iproov:8.0.3"`

## 4.3.1

No backward incompatible changes

## 4.3.0

#### Minimum SDK Version Changes

- minSdkVersion has been increased to 21. The SDK can still be integrated in Apps that support lower minSdkVersions - check if the [platform is supported](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk/-jumio-s-d-k/-companion/is-supported-platform.html) before initializing the JumioSDK, otherwise it will throw a [PlatformNotSupportedException](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.exceptions/-platform-not-supported-exception/index.html).

#### Dependency Updates

- IProov update: ~~`"com.iproov.sdk:iproov:7.2.0"`~~ is replaced by `"com.iproov.sdk:iproov:7.5.0"`

#### Public API Changes

- Document Verification is now supported. Please check the [Integration Guide](https://github.com/Jumio/mobile-sdk-android/blob/master/docs/integration_guide.md#jumio-document-credential) for more information.
- ~~`JumioCameraPosition`~~ from package `com.jumio.sdk.enums` in `com.jumio.sdk:core` is replaced by `JumioCameraFacing`
- `JumioAcquireMode` has been added to package `com.jumio.sdk.enums` in `com.jumio.sdk:core`, containing fields `FILE` and `CAMERA`
- [`JumioDataCredential` class](integration_guide.md/#jumio-data-credential) has been added for handling of Device Fingerprinting
- [`JumioDocumentCredential` class](integration_guide.md/#jumio-document-credential) has been added for Document Verification handling

## 4.2.1

No backward incompatible changes

## 4.2.0

#### Public API Changes

- In [JumioControllerInterface](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.interfaces/-jumio-controller-interface/index.html) the signature of function `onInitialized` has been changed. Parameter `credentials` has been changed from `ArrayList<JumioCredentialInfo>` to `List<JumioCredentialInfo>`
- In [JumioResult](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.result/-jumio-result/index.html) field `credentialInfos` has been changed from `ArrayList<JumioCredentialInfo>?` to `List<JumioCredentialInfo>?`
- `JumioScanSide` from package `com.jumio.sdk.enums` in `com.jumio.sdk:core` has been renamed to [JumioCredentialPart](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.enums/-jumio-credential-part/index.html)

#### Dependency Updates

- NEW Autocapture dependency (Beta): `implementation "com.jumio.android:docfinder:4.2.0"`

#### Customization Updates

- Boolean `iproov_floating_prompt_enabled` has been added to [`Iproov.Customization` theme](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/styles.xml#L84)
- Color attribute ~`iproov_footerTextColor` has been replaced with `iproov_promptTextColor` in [`Iproov.Customization` theme](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/styles.xml#L84)

#### Deprecation Notice

⚠️&nbsp;&nbsp;SDK 4.2.0 will be the last SDK version supporting Android 4.4 (API level 19). All subsequent SDK versions will require at least Android 5.0 "Lollipop" (API level 21).

## 4.1.1

No backward incompatible changes

## 4.1.0

#### Dependency Updates

- NEW Datadog dependency (optional): `implementation "com.jumio.android:datadog:4.1.0"`

- IProov update: ~~`"com.iproov.sdk:iproov:7.0.3"`~~ is replace by `"com.iproov.sdk:iproov:7.2.0"`

#### Customization Updates

- Dark mode is now available. DefaultUI will switch automatically if system settings of the user device change.
- Dark mode can also be customized by creating a custom theme, utilizing `values-night` in the resources directory.

#### Instant Feedback Reject Reasons

Added Instant Feedback functionality to give more granular user feedback with new reject reasons:

- BLACK_WHITE_COPY
- COLOR_PHOTOCOPY
- DIGITAL_COPY
- NOT_READABLE
- NO_DOC
- MISSING_BACK
- MISSING_FRONT
- BLURRY
- MISSING_PART_DOC
- DAMAGED_DOCUMENT
- HIDDEN_PART_DOC
- GLARE

## 4.0.0

#### Authentication

ℹ️&nbsp;&nbsp;**As of version 4.0.0 and onward, the SDK can only be used in combination with Jumio KYX or Jumio API v3. API v2 as well as using API token and secret to authenticate against the SDK will no longer be compatible.**

#### Dependency Updates

- The repository declaration for ~~`jcenter()`~~ is replaced with `mavenCentral()` as [JFrog will be shutting down JCenter](https://blog.gradle.org/jcenter-shutdown)

- Additionally to that, the repository declaration `gradlePluginPortal()` was added to mitigate the gradle build plugin dependency not being migrated to `mavenCentral()` yet.

- All AndroidX dependencies are now declared in the `.pom` files and resolved transitively by Gradle. The following AndroidX dependencies are used in the SDK, but **do not** have to be declared manually in the `build.gradle` anymore:

  - `"androidx.appcompat:appcompat:1.3.0"`
  - `"com.google.android.material:material:1.4.0"`
  - `"androidx.constraintlayout:constraintlayout:2.1.1"`
  - `"androidx.lifecycle:lifecycle-livedata-ktx:2.3.1"`
  - `"androidx.lifecycle:lifecycle-viewmodel-ktx:2.3.1"`
  - `"androidx.lifecycle:lifecycle-viewmodel-savedstate:2.3.1"`
  - `"androidx.lifecycle:lifecycle-extensions:2.2.0"`
  - `"androidx.recyclerview:recyclerview:1.2.1"`
  - `"androidx.fragment:fragment-ktx:1.3.6"`
  - `"androidx.navigation:navigation-ui-ktx:2.3.5"`

- The Jumio liveness dependency `"com.iproov.sdk:iproov:7.0.3"` is referenced as a transitive dependency within the iProov module and does not have to be added manually to the `build.gradle` anymore.

- `kotlin-parcelize` and `kotlinx-serialization` plugins, as well as the following dependencies have been removed:
  - `org.jetbrains.kotlinx:kotlinx-serialization-core:1.0.0`
  - `org.jetbrains.kotlinx:kotlinx-serialization-json:1.0.0`

#### Initialization Updates

- ~~`apiToken`~~ and ~~`apiSecret`~~ are replaced by one-time `sdk.token`

#### Default UI Updates

As of SDK version 4.0.0, a lot of SDK parameters that previously could be set in the actual code are now contained within and provided by the `sdk.token`. These parameters have to be configured beforehand, during the API call that requests the token.

Please refer to the [Configuration section](integration_guide.md#configuration) of our integration guides for a detailed description of all Default UI changes and updates.

Information about which user journey (ID Verification, Selfie Verification, Authentication, ...) the SDK is going to provide now also has to be specified during the API call that request the `sdk.token`.

For more details on individual Jumio workflows, please refer to [Workflow Descriptions](https://github.com/Jumio/implementation-guides/blob/master/api-guide/workflow_descriptions.md) in our guides.

#### Custom UI Updates

As of SDK version 4.0.0, Custom UI workflow has been completely restructured.

Please refer to the [Custom UI section](integration_guide.md#custom-ui) of our integration guides for a detailed description of all Custom UI changes and updates.

## 3.9.5

No backward incompatible changes

## 3.9.4

- IProov update: ~~`"com.iproov.sdk:iproov:6.4.1"`~~ is replaced by `"com.iproov.sdk:iproov:6.4.3"`.

## 3.9.3

No backward incompatible changes

## 3.9.2

#### Dependency Changes

- IProov update: ~~`"com.iproov.sdk:iproov:6.3.1"`~~ is replaced by `"com.iproov.sdk:iproov:6.4.1"`. This version improves conversion and offers additional customization options.

#### Customization Updates

- Added additional customization attributes to the IProov theme `Iproov.Customization`:
  - `iproov_headerTextColor`
  - `iproov_headerBackgroundColor`
  - `iproov_footerTextColor`
  - `iproov_footerBackgroundColor`
  - `iproov_livenessScanningTintColor`
  - `iproov_progressBarColor`

## 3.9.1

#### Dependency Changes

- IProov update: ~~`"com.iproov.sdk:iproov:6.3.0"`~~ is replaced by `"com.iproov.sdk:iproov:6.3.1"`. This version fixes cross-dependency problems with okhttp 4.x

#### Customization Updates

- Added attribute `iproov_backgroundColor` to the IProov theme `Iproov.Customization` to allow customization of the IProov background color during scanning.

## 3.9.0

#### Dependency Changes

- IProov update: ~~`"com.iproov.sdk:iproov:6.1.0"`~~ is replaced by "com.iproov.sdk:iproov:6.3.0"

- Room update: ~~`"androidx.room:room-runtime:2.2.5"`~~ is replaced by "androidx.room:room-runtime:2.2.6"

- AndroidX Kotlin Extension update: ~~`"androidx.core:core-ktx:1.3.1"`~~ is replaced by `"androidx.core:core-ktx:1.3.2"`

- JMRTD update: ~~`"org.jmrtd:jmrtd:0.7.19"`~~ is replaced by `"org.jmrtd:jmrtd:0.7.24"`

- Bouncycastle update: ~~`"org.bouncycastle:bcprov-jdk15on:1.65"`~~ is replaced by `"org.bouncycastle:bcprov-jdk15on:1.67"`

- REMOVE LocalBroadcastManager ~~`"androidx.localbroadcastmanager:localbroadcastmanager:1.0.0"`~~

- REPLACE ~~`apply plugin: 'kotlin-android-extensions`~~ with `apply plugin: kotlin-parcelize`. The extensions plugin has been [deprecated by Google](https://goo.gle/kotlin-android-extensions-deprecation). The parcelize functionality has been extracted to a separate plugin.

#### Public API Changes

- `setEnableEMRTD(boolean enable)` has been removed from [NetverifySDK](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html)

- `recreate(Activity rootActivity)` has been added to [NetverifySDK](https://jumio.github.io/mobile-sdk-android/com/jumio/MobileSDK.html#recreate-android.app.Activity-) - this needs to be called in case the hosting activity that was passed in [`create`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html#create-android.app.Activity-java.lang.String-java.lang.String-com.jumio.core.enums.JumioDataCenter-) is recreated.

#### Custom UI Changes

- [`NetverifyCustomSDKInterface$onNetverifyFinished`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKInterface.html#onNetverifyFinished-android.os.Bundle-) all parameters were replaced with a Bundle. The keys are defined as constants in the [`NetverifySDK.EXTRA_SCAN_REFERENCE`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html):
- [`EXTRA_SCAN_REFERENCE`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html#EXTRA_SCAN_REFERENCE)
- [`EXTRA_ACCOUNT_ID`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html#EXTRA_ACCOUNT_ID)
- [`EXTRA_SCAN_DATA`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html#EXTRA_SCAN_DATA)

- [`NetverifyCustomSDKInterface$onNetverifyError`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKInterface.html#onNetverifyError-java.lang.String-java.lang.String-boolean-java.lang.String-java.lang.String-) added an optional parameter `accountId`

- New methods for handling host activity lifecycle changes have been added:

  - `recreate(Activity activity, NetverifyCustomSDKInterface netverifyCustomSDKInterface)` has been added to [NetverifyCustomSDKController](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKController.html#recreate-android.app.Activity-com.jumio.nv.custom.NetverifyCustomSDKInterface-) - this needs to be called in case the hosting activity is recreated.

  - `recreate(NetverifyCustomScanView scanView, NetverifyCustomConfirmationView confirmationView, NetverifyCustomScanInterface netverifyCustomScanInterface)` has been added to [NetverifyCustomScanPresenter](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomScanPresenter.html#recreate-com.jumio.nv.custom.NetverifyCustomScanView-com.jumio.nv.custom.NetverifyCustomConfirmationView-com.jumio.nv.custom.NetverifyCustomScanInterface-) - this needs to be called in case the hosting activity is recreated.

- The initialization and start of scan presenters has been split. This allows displaying a help view with the help animation prior to starting the scan presenter:

  - `startScanForPart(ScanSide scanSide, NetverifyCustomScanView scanView, NetverifyCustomConfirmationView confirmationView, NetverifyCustomScanInterface scanViewInterface` has been replaced with `initScanForPart(ScanSide scanSide, NetverifyCustomScanView scanView, NetverifyCustomConfirmationView confirmationView, NetverifyCustomScanInterface scanViewInterface)`

  - The following method was added to `NetverifyCustomScanPresenter` to trigger scanning start after the initialization. This method needs to be called on the `NetverifyCustomScanPresenter` after it was initialized with `initScanForPart(..)`.

```
/**
	 * Starts a scan after a scan presenter has been initialized
	 */
	void startScan();
```

- Make sure to display the `NetverifyCustomScanView` only AFTER calling `startScan()` as done in our [Sample](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/java/com/jumio/sample/kotlin/netverify/customui/NetverifyCustomScanFragment.kt), to ensure that the scan presenter is fully initialized and the camera callback `onNetverifyCameraAvailable()` will be fired.

- ~~[`NetverifyScanMode.FACE`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyScanMode.html#FACE)~~ is replaced with

  - [`NetverifyScanMode.FACE_MANUAL`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyScanMode.html#FACE_MANUAL) for manual face scanning

  - [`NetverifyScanMode.FACE_IPROOV`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyScanMode.html#FACE_IPROOV) for face scanning with IProov

  - [`NetverifyScanMode.FACE_ZOOM`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyScanMode.html#FACE_ZOOM) for face scanning with Facetec ZoOm

#### Jetifier adaptions

Due to a bug in the Jetifier, the Bouncycastle library needs to be added to the Jetifiers ignorelist in the [`gradle.properties`](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/gradle.properties)

```
android.jetifier.blacklist=bcprov-jdk15on
```

Please note that the naming of this will change with the Android Gradle Plugin 4 release and will become `android.jetifier.ignorelist`

## 3.8.0

#### Dependency Changes

- NEW AndroidX Kotlin Extension: `"androidx.core:core-ktx:1.3.1"`

- NEW Kotlin dependency: `"org.jetbrains.kotlinx:kotlinx-serialization-core:1.0.0"`

- NEW Kotlin dependency: `"org.jetbrains.kotlinx:kotlinx-serialization-json:1.0.0"`

- NEW Kotlin plugin: `"apply plugin: 'kotlinx-serialization"`

- NEW classpath definition: `"classpath "org.jetbrains.kotlin:kotlin-serialization:$kotlin_version"`

- REPLACE Jumio Face: ~~`"com.jumio.android:face"`~~ with either:

  - `"com.jumio.android:iproov:3.8.0@aar"` and `implementation ("com.iproov.sdk:iproov:6.1.0"){ exclude group: 'org.json', module:'json' }`
    **or**
  - `"com.jumio.android:zoom:3.8.0@aar"` and `"com.facetec:zoom-authentication:8.12.1@aar"`

- AndroidX ConstraintLayout update: ~~`"androidx.constraintlayout:constraintlayout:2.0.1"`~~ is replaced by `"androidx.constraintlayout:constraintlayout:2.0.4"`

- AndroidX Appcompat update: ~~`"androidx.appcompat:appcompat:1.1.0"`~~ is replaced by `"androidx.appcompat:appcompat:1.2.0"`

- Google Play Services update: ~~`"com.google.android.gms:play-services-vision:19.0.0"`~~ is replaced by `"com.google.android.gms:play-services-vision:20.1.2"`

- Google Material Library update: ~~`"com.google.android.material:material:1.1.0"`~~ is replaced by `"com.google.android.material:material:1.2.1"`

#### Custom UI Changes

- [`NetverifyCustomSDKController$setDocumentConfiguration`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKController.html#setDocumentConfiguration-com.jumio.nv.custom.NetverifyCountry-com.jumio.nv.data.document.NVDocumentType-com.jumio.nv.data.document.NVDocumentVariant-) does not return a List with all required ScanSides anymore - they are now available as a parameter of [`NetverifyCustomSDKInterface$onNetverifyResourcesLoaded`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKInterface.html#onNetverifyResourcesLoaded-java.util.List-)

- Method `onNetverifyPrepareScanning()` added to `NetverifyCustomScanInterface` - indicates that the SDK is now loading information

#### Proguard Changes

Added the line ` -keep public class com.iproov.sdk.IProov {public *; }` to consumer Proguard rules.

#### Strings and Style Changes

Several additions and changes, mostly in regards to the new liveness flow.

- Button style: ~~`<item name="netverify_confirmationPositiveStyle"> @style/Custom.Netverify.Confirmation.MaterialButton </item>`~~ is replaced by `<item name="materialButtonStyle">@style/Custom.Netverify.Confirmation.MaterialButton</item>`

- Button style: ~~`<item name="netverify_confirmationNegativeStyle"> @style/Custom.Netverify.Confirmation.MaterialButton.Outlined</item>`~~ is replaced by `<item name="materialButtonOutlinedStyle">@style/Custom.Netverify.Confirmation.MaterialButton.Outlined</item>`

- NEW IProov attribute: `<item name="iproov_customization">@style/CustomIproov</item>`

- NEW IProov theme: `<style name="CustomIproov" parent="Iproov.Customization">`

- For changes in `String.xml` file changes please refer to the sample project.

## 3.7.3

#### Custom UI changes

- The countryList parameter in [NetverifyCustomSDKInterface$onNetverifyCountriesReceived](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKInterface.html#onNetverifyCountriesReceived-java.util.Map-java.lang.String-) has been changed from `HashMap` to `Map`

#### ZoOm Customization Changes

- All the attributes starting with `face_` have been removed
- For a full guide please head over to the [FAQ](integration_faq.md#zoom-customization)

#### Error Code Change

Error code N (Access token for different product / Parts of access token are missing) has been added.
Read more detailed information on this in chapter [Error codes](/docs/integration_guide.md#error-codes)

## 3.7.2

No backward incompatible changes

## 3.7.1

No backward incompatible changes

## 3.7.0

#### Dependency Changes

- Zoom update: ~~"com.facetec:zoom-authentication:8.0.11@aar"~~ is replaced by "com.facetec:zoom-authentication:8.12.1@aar"
- Room updated: ~~"androidx.room:room-runtime:2.2.3"~~ is replaced by "androidx.room:room-runtime:2.2.5"
- JMRTD updated: ~~"org.jmrtd:jmrtd:0.7.18"~~ is replaced by "org.jmrtd:jmrtd:0.7.19"
- Bouncycastle updated: ~~"org.bouncycastle:bcprov-jdk15on:1.64"~~ is replaced by "org.bouncycastle:bcprov-jdk15on:1.65"

#### API Changes

- `getEMRTDStatus()` has been removed from [NetverifyDocumentData](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifyDocumentData.html)
- New attributes for customization of the NFC help animation have been added to our `styles.xml`:

  - `netverify_nfc_passport_cover` - Outside passport cover color
  - `netverify_nfc_passport_page_dark` - Color of the last page inside the passport after opening
  - `netverify_nfc_passport_page_light` - Color of the flipped pages during opening
  - `netverify_nfc_passport_foreground` - Foreground color for the passport text and the phone screen
  - `netverify_nfc_phone_background` - Frame color for the phone that is positioned on the passport

- Attribute `netverify_nfc_dialog_theme` has been removed and is not required any more
- The position of the Jumio branding logo and privacy link changed to from bottom-right to center-top for all portrait scan views. In Custom UI, the top margin for this element can be adjusted using the following method [`setBrandingLogoTopMargin(int topMargin)`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomScanView.html#setBrandingLogoTopMargin-int-)

#### Customization Updates

- Android Zoom screens update.

#### Localizable Strings

Several additions and changes in regards to the Android Zoom screens update.

**Added strings:**

- [`netverify_nfc_description_xxx`](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/strings-jumio-sdk.xml#L58-L65) strings
- [`zoom_action_xxx`](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/strings-jumio-sdk.xml#L107-L108) strings
- [`zoom_instructions_xxx`](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/strings-jumio-sdk.xml#L127-L128) strings
- [`zoom_result_xxx`](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/strings-jumio-sdk.xml#L129-L130) strings
- [`zoom_retry_xxx`](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/strings-jumio-sdk.xml#L131-L136) strings

**Removed strings:**

- `netverify_nfc_bac_dialog_xxx` strings
- `netverify_nfc_description_xxx` strings

## 3.6.2

The Proguard keep rule `-keep class com.jumio.** { *; }` has to be added to your Proguard rules, if it wasn't added yet.
Details can be found in chapter [Proguard](../README.md#proguard)

## 3.6.1

No backward incompatible changes

## 3.6.0

#### Dependency Changes

AndroidX Material design library has been _updated to version 1.1.0_

- ~~"com.google.android.material:material:1.0.0"~~ is replaced by "com.google.android.material:material:1.1.0"

Local broadcast manager dependency has been added mandatory due to the design library update where it was separated by Google

- implementation "androidx.localbroadcastmanager:localbroadcastmanager:1.0.0"

JMRTD is now added as a gradle dependency - if you use NFC scanning please make sure to add the new dependencies:

- implementation "org.jmrtd:jmrtd:0.7.18"
- implementation "org.ejbca.cvc:cert-cvc:1.4.6"

## 3.5.0

#### Error Code Change

- Error code D (Wrong API credentials used, retry impossible) has been removed.

#### Proguard Change

- Consumer proguard rules have been added. All Jumio SDK proguard rules will now be applied automatically to the application when the Jumio Core library is included.

## 3.4.1

#### API Changes in NetverifyCustomScanInterface

- A new callback [onNetverifyUserConsentRequired](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKInterface.html#onNetverifyUserConsentRequired-java.lang.String-) was added to [NetverifyCustomScanInterface](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomScanInterface.html)

#### API Changes in NetverifyCustomSDKController

- A new method [onUserConsented](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKController.html#onUserConsented--) was added to [NetverifyCustomSDKController](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomSDKController.html)

## 3.4.0

#### Customization Updates

- The SDK now uses Material buttons instead of the old snackbar button styles on the confirmation view.
- Please check out the confirmation screens and the XML output in the [Surface Tool](https://jumio.github.io/surface-android/) for all adapted content.
  Changes:
- New style attribute **confirmationIcon** for customizing the info and warning icon on the confirmation screen.
- New confirmation button style **Netverify.Confirmation.MaterialButton** for the positive button.
- New confirmation button style **Netverify.Confirmation.MaterialButton.Outlined** for the negative button.

#### Dependency Changes

- Constraint layout dependency **androidx.constraintlayout:constraintlayout:1.1.3** or higher is now mandatory
- The following plugins are now required in the build.gradle of your application:

```
apply plugin: 'kotlin-android'
apply plugin: 'kotlin-android-extensions'
apply plugin: 'kotlin-kapt'
```

- Dependency name and version change - com.facetec:zoom-authentication-hybrid:7.0.14 is replaced by **com.facetec:zoom-authentication:8.0.11@aar**
- ~~androidx.appcompat:appcompat:1.0.2~~ is replaced by androidx.appcompat:appcompat:1.1.0
- ~~androidx.room:room-runtime:2.0.0~~ is replaced by androidx.room:room-runtime:2.2.1

#### Custom UI Callbacks

- ~~onNetverifyDisplayFlipDocumentHint~~ has been removed
- A new parameter [NetverifyConfirmationType](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyConfirmationType.html) was added to [NetverifyCustomScanInterface$onNetverifyPresentConfirmationView](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomScanInterface.html#onNetverifyPresentConfirmationView-NetverifyConfirmationType-)

#### Proguard Changes

`-dontwarn com.facetec.zoom.sdk.**` needs to be added

## 3.3.2

No backward incompatible changes

## 3.3.1

No backward incompatible changes

## 3.3.0

#### Deallocation Callback

Added a new method [checkDeallocation](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html#checkDeallocation-com.jumio.nv.NetverifyDeallocationCallback-) in the [NetverifySDK](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html) to check if the SDK resources have already been deallocated. The method requires a [NetverifyDeallocationCallback](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifyDeallocationCallback.html) instance as a parameter and calls `onNetverifyDeallocated` once the SDK is deallocated. The checkDeallocation method should only be called once the SDK has returned a result and another SDK instance is required.

#### Dependency Change

- ~~com.facetec:zoom-authentication-hybrid:7.0.12~~ is replaced by com.facetec:zoom-authentication-hybrid:7.0.14

#### Date Changes

All dates are now UTC based. This affects the dates in [NetverifyDocumentData](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifyDocumentData.html) and [NetverifyCustomNfcAccess](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/nfc/custom/NetverifyCustomNfcAccess.html)

#### New SDK Localizations Added

SDK Translations for the languages Italian and Portuguese have been added.

## 3.2.1

#### Fixed a Face Scanning Problem in Which a Black Screen Was Shown to the User

## 3.2.0

#### Dependency Change

- ~~androidx.appcompat:appcompat:1.0.0~~ is replaced by androidx.appcompat:appcompat:1.0.2
- ~~com.facetec:zoom-authentication-hybrid:7.0.9~~ is replaced by com.facetec:zoom-authentication-hybrid:7.0.12

#### API Changes in NetverifyCustomScanInterface

A new parameter [NetverifyCancelReason](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCancelReason.html) was added to [NetverifyCustomScanInterface$onNetverifyScanForPartCanceled](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomScanInterface.html#onNetverifyScanForPartCanceled-com.jumio.core.data.document.ScanSide-NetverifyCancelReason-)

#### Watchlist Screening

Two new methods for handling watchlist screening have been added. Please refer to the [Netverify guide](/docs/integration_bam-checkout.md#watchlist-screening)

```
netverifySDK.setWatchlistScreening(NVWatchlistScreening.ENABLED);
netverifySDK.setWatchlistSearchProfile("YOURPROFILENAME");
```

#### Additional Functions in NetverifyCustomScanInterface

For the new NFC scanning functionality in custom ui, there has been some additions in [NetverifyCustomScanInterface](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomScanInterface.html):
`getNetverifyCustomNfcInterface()` should return an instance of [NetverifyCustomNfcInterface](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/nfc/custom/NetverifyCustomNfcInterface.html) or Null
`onNetverifyStartNfcExtraction(NetverifyCustomNfcPresenter)` is called when the NFC scanning can be started. The NFC scanning is controlled with the provided instance of [NetverifyCustomNfcPresenter](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/nfc/custom/NetverifyCustomNfcPresenter.html)

#### Customization

The following customization attribute have been added: `netverify_scanOverlayFill`

#### New Fastfill Offline Token Required

Due to a license model update in our Barcode implementation, it's necessary to regenerate the offline token when updating to version 3.2.0

#### Close Button cCustomization in Custom UI

The position and image of the close button for face scanning can now be customized. Please have a look at the [NetverifyCustomScanView](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomScanView.html)

#### Custom UI Help Animation Support

[NetverifyCustomScanPresenter$getHelpAnimation](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomScanPresenter.html#getHelpAnimation-com.jumio.nv.custom.NetverifyCustomAnimationView-) has been added to get the specific help animation in case the scan part is canceled. An instance of [NetverifyCustomAnimationView](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/custom/NetverifyCustomAnimationView.html) needs to be passed where the animation is rendered in.

## 3.1.0

#### Dependency Changes

- ~~com.madgag.spongycastle:prov:1.58.0.0~~ is replaced by org.bouncycastle:bcprov-jdk15on:1.61
- Proguard rules containing _org.spongycastle_ have been replaced with _org.bouncycastle_
- ~~com.facetec:zoom-authentication-hybrid:7.0.5~~ is replaced by com.facetec:zoom-authentication-hybrid:7.0.9

## 3.0.0

#### Renamed Dependency NV-Face to Face

The dependency `com.jumio.android:nv-face` was renamed to `com.jumio.android:face`, reflecting the internal restructuring of the dependencies that was necessary for adding the new product Authentication

#### Renamed Public API Methods and Parameters

The following methods and the related parameters have been renamed to ensure consistency across all platforms

- `setRequireFaceMatch(..)` -> `setEnableIdentityVerification(..)`
- `setRequireVerification(..)` -> `setEnableVerification(..)`
- `setMerchantReportingCriteria(..)` -> `setReportingCriteria(..)`
- `setMerchantIdScanReference(..)` -> `setCustomerInternalReference(..)`
- `setCustomerId(..)` -> `setUserReference(..)`

#### Additional Property in NetverifyCustomScanView

`setMode(..)` must be called before the view is used. Possible values: NetverifyCustomScanView.MODE_ID or NetverifyCustomScanView.MODE_FACE

## 2.15.0

#### Added Room

Dependencies that have been added to the SDK:

- androidx.room:room-runtime:2.0.0

#### Added 3D Liveness

###### Dependency Changes

- com.jumio.android:nv-face:2.15.0@aar
- com.facetec:zoom-authentication-hybrid:7.0.2@aar
- ~~com.jumio.android:nv-liveness:2.14.0@aar~~ The old liveness module is not supported anymore

The Facetec Maven repository also needs to be added: maven `{ url 'http://maven.facetec.com' }`

###### Localization

Please have a look at the [strings-jumio-sdk.xml](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/strings-jumio-sdk.xml) for all the new added strings prefixed with `zoom_`.
The following strings have been removed: `netverify_scanview_liveness_follow_hint`, `netverify_scanview_liveness_move_closer`, `netverify_scanview_liveness_move_back`, `netverify_scanview_liveness_description`, `netverify_helpview_full_description_liveness_glasses`, `netverify_helpview_full_description_liveness_cap` and `netverify_helpview_full_description_liveness_light`.

###### Customization

The following customization attributes have been added: `netverify_scanOverlayFaceBackground`, `netverify_scanOverlayFaceFeedbackText`, `netverify_scanOverlayFaceFeedbackBackground`, `netverify_scanOverlayFaceProgress`, `netverify_scanOverlayFaceOval`
The following customization attributes have been removed: `netverify_scanOverlayLivenessValid`, `netverify_scanOverlayLivenessInvalid`, `netverify_scanOverlayLivenessBackground`, `netverify_scanOverlayLivenessText`

###### Proguard

The following lines need to be added in your `proguard-rules.pro` file for 3D Liveness:

```
-keep class com.facetec.zoom.** { *; }
-dontwarn javax.annotation.Nullable
```

## 2.14.0

#### Migrate to AndroidX

The support library was migrated to [`AndroidX`](https://developer.android.com/jetpack/androidx/). As the developer page outlines, this is a mandatory step since all new Support Library development and maintenance will occur in the AndroidX library. This [`migration guide`](https://developer.android.com/jetpack/androidx/migrate) shows you how to migrate your application to AndroidX.

Check out the changed dependencies in the [`dependencies section`](https://github.com/Jumio/mobile-sdk-android/blob/master/docs/integration_guide.md#dependencies) or in the [`build.gradle`](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/build.gradle) of the sample application.
The mapping for all support libraries is listed in section "Artifact mappings" [here](https://developer.android.com/jetpack/androidx/migrate)

Dependencies that changed in the SDK:

- com.android.support:appcompat-v7:27.1.1 -> androidx.appcompat:appcompat:1.0.0
- com.android.support:cardview-v7:27.1.1 -> androidx.cardview:cardview:1.0.0
- com.android.support:design:27.1.1 -> com.google.android.material:material:1.0.0

* com.android.support:support-v4:27.1.1 -> androidx.legacy:legacy-support-v4:1.0.0 (was merged by AndroidX and can be therefore be fully removed)

#### Default Settings

The default values for [`requireVerification`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html#setRequireVerification-boolean-) and [`requireFaceMatch`](https://jumio.github.io/mobile-sdk-android/com/jumio/nv/NetverifySDK.html#setRequireFaceMatch-boolean-) were changed to `true`. Please make sure that they are explicitly set to false in case a scan in Fastfill mode should be performed.

## 2.13.0

#### API Change in NetverifyDocumentData

The function `getMiddleName()` has been removed. If a middle name is available, it will be contained with the first name.

#### Removed Deprecated ABIs mips, mips64 and armeabi

These ABIs were deprecated in recent NDK toolsets as mentioned here - https://developer.android.com/ndk/guides/abis and are not used any more.

## 2.12.1

#### Fixed a Problem in Which the User Could Get Stuck in the Selfie Capturing Process

## 2.12.0

#### Fallback for Google Vision Not Operational Added

A fallback to manual image picker will now be used if Google Vision is not operational due to problems on the device. This guarantees the face workflow to be finished despite problems with the availablility of the Google Play services.
The method `netverifySDK.isMobileVisionOperational` remains in the SDK but doesn't need to be checked now necessarily.

#### New SDK Localizations Added

In addition to English, the translations for the languages Chinese (Simplified), Dutch, French, German and Spanish have been added.

#### Remove Unused Strings for Localization

Along with the additional languages, we removed some Strings that were unused in the SDK. The following keys have been removed: `netverify_confirmation_snackbar_help_default`, `netverify_accessibility_select_your_country`, `netverify_accessibility_action_double_click`, `netverify_accessibility_select_your_country`, `netverify_scan_options_country_title`, `netverify_overlay_liveness_advice` and `netverify_scan_options_preselected_hint`.

#### Additional Information Method Removed

SDK method `netverifySDK.setAdditionalInformation` has been removed.

#### New Callback in NetverifyCustomScanInterface

`onNetverifyDisplayBlurHint()` was added for custom scan view.

## 2.11.0

#### New Error Scheme

The schema for `errorCode` changed and it's type is now String instead of Integer.
Read more detailed information on this in chapter [Error codes](/docs/integration_guide.md#error-codes)

## 2.10.1

No backward incompatible changes.

## 2.10.0

- SDK updated to Android plugin for gradle 3.0 - https://developer.android.com/studio/build/gradle-plugin-3-0-0-migration.html
- Minimum API level was raised from Android 4.1 (API level 16) to Android 4.4 (API level 19)

## 2.9.0

#### Changes in SDK Code

- New cardview dependency was added `com.android.support:cardview-v7:26.1.0` for the screen redesign. This dependency is mandatory for Netverify
- Multidex is now mandatory, follow the steps Android Developers guide https://developer.android.com/studio/build/multidex.html#mdex-gradle to enable it if necessary in your app.
- Additional Proguard rules for the updated Barcode Scanner have to be added:

```
-keep class com.microblink.** { *; }
-keep class com.microblink.**$* { *; }
-dontwarn com.microblink.**
```

- SDK method for checking the Google Mobile Vision API operationality was added (see method documentation in [NetverifyFragment](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/java/com/jumio/sample/NetverifyFragment.java) in the Sample app))

```
GoogleVisionStatus NetverifySDK.isMobileVisionOperational(Activity activity, int requestCode);
```

#### Changes in Localizable Strings

Multiple additions and changes in regards to the new selection screen.

#### Changes in Customization

Additions and changes in regards to the new selection screen (see XML output in [Surface Tool](https://jumio.github.io/surface-android/)).
Attributes added for replacing the previous selection screen: `netverify_scanOptionsItemHeaderBackground`, `netverify_scanOptionsItemForeground` and `netverify_scanOptionsItemBackground`.

## 2.8.0

- Dependency `com.jumio.android:nv-liveness:2.8.0@aar` is mandatory now.

## 2.7.0

- New Dependency `com.jumio.android:nv-liveness:2.7.0@aar` was added for face-liveness functionality.
- Dependency `com.google.android.gms:play-services-vision` is now mandatory required because of added functionality.
- Change SDK method `setEnableEpassport(boolean)` to `setEnableEMRTD(boolean)` because of to the support for NFC ID documents.
- If the dependencies `com.jumio.android:nv-liveness` and `com.jumio.android:nv-barcode-vision` are both used in the application, the following lines have to be added to the application tag in the AndroidManifest.xml to avoid merge issues.

```
<meta-data
			android:name="com.google.android.gms.vision.DEPENDENCIES"
			android:value="barcode, face"
			tools:replace="android:value"/>
```

- Additional Proguard rules for the Samsung Camera SDK have to be added:

```
-keep class com.samsung.** { *; }
-keep class com.samsung.**$* { *; }
-dontwarn com.samsung.**
```

## 2.6.1

No backward incompatible changes.

## 2.6.0

#### Changes in SDK API

- Removed SDK method `setShowHelpBeforeScan(boolean)` because the collapsed help view is now constantly visible during scanning.
- Add NetverifySDK method `isRooted(Context)` for device root-check before starting the SDK

#### Changes in Localizable Strings

Multiple additions and changes in regards to the new guidance / help screen.

#### Changes in Customization

Additions and changes in regards to the new guidance / help screen.

## 2.5.0

No backward incompatible changes.

## 2.4.0

#### Remove okHttp

The build.gradle was adapted to support standard UrlConnection for replacing okHttp

#### Changes in Customization

Override the theme that is used for Netverify in the manifest by calling `netverifySDK.setCustomTheme(CUSTOMTHEMEID)`. Use the resource id of a customized theme that uses `Theme.Netverify` as parent.
Additions and changes for customization options for the launch of the surface tool.

#### Provide Possibility to Avoid Loading Spinner After SDK Start

Use the following method to initialize the SDK before displaying it

```
netverifySDK.initiate(new NetverifyInitiateCallback() {
 @Override
 public void onNetverifyInitiateSuccess() {
 }
 @Override
 public void onNetverifyInitiateError(int errorCode, int errorDetail, String errorMessage, boolean retryPossible) {
 }
});
```

#### Removed Name Match Feature

Name matching by comparing a provided name with the extracted name from a document was removed. The method `setName("FIRSTNAME LASTNAME")` in the NetverifySDK was removed.

## 2.3.0

#### Changes in Customization

Additions for the customization options to support the configuration of all scan overlays.

## Copyright

&copy; Jumio Corp. 395 Page Mill Road, Palo Alto, CA 94306
