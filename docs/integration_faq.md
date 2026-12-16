![Header Graphic](images/jumio_feature_graphic.jpg)

# FAQ

## Table of Contents
- [User Consent](#user-consent)
- [Improve User Experience and Reduce Drop-off Rate](#improve-user-experience-and-reduce-drop-off-rate)
- [Managing Errors](#managing-errors)
    - [Ad Blockers or Firewall](#ad-blockers-or-firewall)
- [Reducing the Size of Your App](#reducing-the-size-of-your-app)
    - [Strip Unused Modules](#strip-unused-modules)
    - [App Bundles](#app-bundles)
    - [Architectures, ABI Filters & Splitting](#architectures-abi-filters--splitting)
    - [Code Shrinking, Obfuscation and Optimization](#code-shrinking-obfuscation-and-optimization)
- [Jumio Authentication Workflow Integration](#jumio-authentication-workflow-integration)
- [Fallback and Manual Capturing](#fallback-and-manual-capturing)
- [Custom Theme](#custom-theme)
  - [Custom Theme Is Not Working](#custom-theme-is-not-working)
  - [Scan Overlay Is Not Displayed](#scan-overlay-is-not-displayed)
- [Language Localization](#language-localization)
    - [String Updates](#string-updates)
- [Java 8 Compatibility](#Java-8-compatibility)
- [Overview of Scanning Methods](#overview-of-scanning-methods)
- [Glossary of Commonly Used Abbreviations](#glossary)
- [Google Play Store Prominent Disclosure](#google-play-store-prominent-disclosure)
- [Packaging Options](#packaging-options)
- [minSdkVersion 23 increases APK Size](#minsdkversion-23-increases-apk-size)
- [Jumio Support](#jumio-support)

## User Consent

User consent is now acquired for all users to ensure the accordance with biometric data protection laws. Depending on the legal requirements, consent can be acquired in one of two ways: **Active** or **passive**.

For **active** consent instances, the user needs to accept the consent items explicitly, e.g. by enabling a UI switch or checking a checkbox for each consent item. For **passive** consent instances, it is enough to present the consent text and URL to the user. The user implicitly accepts the passive consent items by continuing with the journey.

<div style={{ display: 'flex', gap: '10px' }}>
  <img src="images/consent/consent_passive.jpg" alt="Acquiring passive user consent" style={{ border: '1px solid black', padding: '5px' }} />
  <img src="images/consent/consent_active_unchecked.jpg" alt="Acquiring active user consent" style={{ border: '1px solid black', padding: '5px' }} />
  <img src="images/consent/consent_active_checked.jpg" alt="Acquired active user consent" style={{ border: '1px solid black', padding: '5px' }} />
</div>

## Improve User Experience and Reduce Drop-off Rate

When evaluating user flows, one of the most commonly used metrics is the rate of drop-offs. At Jumio, we see considerable variance in drop-off rates across industries and customer implementations. For some implementations and industries, we see a higher rate of drop-offs on the first screens when compared with the average.
Scanning an ID with sensitive personal data printed on it naturally creates a high barrier for participation on the part of the end user. Therefore, conversion rates can be significantly influenced when the application establishes a sense of trust and ensures that users feel secure sharing their information.

One pattern that is recognizable throughout all of our customers’ SDK implementations: the more seamless the SDK integration, and the better job is done of setting user expectations prior to the SDK journey, the lower the drop-off rate becomes.

Our SDK provides a variety of [customization options](integration_guide.md#customization) to help customers achieve a seamless integration. For customers using the standard SDK workflow, our [Surface tool](https://jumio.github.io/surface-android/) provides an easy-to-use WYSIWYG interface to see simple customization options that can be incorporated with minimal effort and generate the code necessary to implement them. For customers who want to have more granular control over look and feel, our SDK offers the [CustomUI](integration_guide.md#custom-ui) option, which allows you to customize the entire user interface.

### Example of a Non-Ideal SDK integration:

![Onboarding bad case](images/onboardingBadCase.jpg)

- Default SDK UI is used and is presented on one of the first screens during onboarding. The user is unprepared for the next steps and might not understand the intention behind the request to show their ID.

### Suggested Improvements with Additional Customization:

![Onboarding good case](images/onboardingGoodCase.jpg)

- Host application has an explanatory help screen that explains what will happen next and why this information is needed.
- SDK is either customized to have a more embedded appearance or [CustomUI](integration_guide.md#custom-ui) is used to create a completely seamless integration in the UX of our customers.
- Also after the Jumio workflow that shows the displayed results and/or a message that the ID is currently verified, which might take some minutes.

## Managing Errors

Not every error that is returned from the SDK should be treated the same. The error codes listed for [ID Verification](integration_guide.md#error-codes) should be handled specifically.

The following table highlights the most common error codes which are returned from the SDK and explains how to handle them appropriately in your application.

|    Code     | Cause                                                                                              | Recommended Handling                                                                                                                                              |
| :---------: | :------------------------------------------------------------------------------------------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| A[xx][yyyy] | Caused by temporary network issues like a slow connection.                                         | Advise to check the signal and retry the SDK journey.                                                                                                             |
| E[xx][yyyy] | Flight mode is activated or no connection available.                                               | The user should be asked to disable flight mode or to verify if the phone has proper signal. Advise to connect to WIFI and retry the SDK journey afterwards.      |
| G[xx][0000] | The user pressed back or X to exit the SDK while no error view was presented.                      | Reasons for this could be manifold. Often it might be due to the fact that the user didn't have his identity document at hand. Give the user the option to retry. |
| J[xx][yyyy] | The SDK journey was not completed within the session's max. lifetime. (The default is 15 minutes.) | The user should be informed about the timeout and be directed to start a new Jumio SDK session.                                                                   |

### Ad Blockers or Firewall

End users might face the situation where they are connected to a network that can't reach our Jumio endpoints.

Possible reasons for this might be ad blockers on the device, network wide ad blockers or network specific firewall settings.  
In these cases the SDK will return a specific error code: **A10900** If this error is received, we suggest to add a screen where the user is advised to switch network and/or turn off possible ad blockers.

## Reducing the Size of Your App

The Jumio SDK contains a wide range of different scanning methods. The SDK is able to capture identity documents and extract information on the device using enhanced machine learning and computer vision technologies.
The current download size of the [sample application](../sample/JumioMobileSample/) containing all products is around **13.63 MB** as mentioned in the [ID Verification guide](integration_guide.md).
If you want to reduce the size of the SDK within your application, there are several ways to achieve this:

### Strip Unused Modules

Depending on your specific needs, you may want to strip out unused functionality. As most of our modules can be linked optionally, you can reduce file size by adapting your [Jumio dependencies](integration_guide.md#dependencies) in your build.gradle.

The following table shows a range of different product configurations with the size and modules that are linked for it. These measurements reflect the extra size that Jumio components add to your app download size and are based on our [sample application](../sample/JumioMobileSample/).

| Product Configuration                        |  Size   |                                       Modules                                        |
|:---------------------------------------------|:-------:|:------------------------------------------------------------------------------------:|
| Base                                         | 1.45 MB |                                         core                                         |
| Base + Autocapture                           | 3.45 MB |                                   core, docfinder                                    |
| Base + Liveness                              | 5.29 MB |                                    core, liveness                                    |
| Base + Autocapture, Barcode-Vision           | 4.00 MB |                            core, docfinder, barcode-mlkit                            |
| Base + Autocapture, Barcode-Vision, Liveness | 6.08 MB |                          core, docfinder, barcode, liveness                          |
| Base + Autocapture, Barcode-Vision, NFC      | 6.55 MB |                            core, docfinder, barcode, nfc                             |
| All (Custom UI only)                         | 8.96 MB |       core, docfinder, barcode-mlkit, nfc, digital-identity, camerax, liveness       |
| Base + Autocapture, Default UI               | 4.55 MB |                              core, docfinder, defaultui                              |
| Base + Liveness, Default UI                  | 6.39 MB |                              core, liveness, defaultui                               |
| All (with Default UI)                        | 9.95 MB | core, docfinder, barcode-mlkit, nfc, digital-identtity, camerax, defaultui, liveness |

⚠️&nbsp;__Note:__ The size values in the table above depict the decompressed install size required on a device and are comparable to the estimated Play Store files size. The size value might vary by a few percent, depending on the actual device used. All sizes are calculated based on a build of our sample application using arm64 architecture, english translations and xxhdpi screen resolution.

### App Bundles

Android offers a way to reduce the size of a customer's built application using [App bundles](https://developer.android.com/guide/app-bundle/)
Google Play’s new app serving model uses the _App bundle_ to generate and serve optimized APKs for each user’s device configuration, so they download only the code and resources they need to run your app.

### Architectures, ABI Filters & Splitting

The SDK supports _armeabi-v7a_ and _arm64-v8a_ architecture. You can filter which architecture to use by specifying the abiFilters. That way, you could manually filter for _armeabi-v7a_ as _arm64-v8a_.

**Be aware:** As of August 2019, Google Play Console will require that new apps and app updates with native libraries provide 64-bit versions in addition to their 32-bit versions, as mentioned in the [Android developers blog.](https://android-developers.googleblog.com/2017/12/improving-app-security-and-performance.html).

⚠️&nbsp;__Note:__ The abiFilters command in the ndk closure affects the Google Play Store filtering.

```
defaultConfig {
	ndk {
		abiFilters armeabi-v7a","arm64-v8a","x86","x86_64"
	}
}
```

It's also possible to manually provide a split apk on Google Play. The apk can be split based on the architecture if multiple apks should be uploaded to the Google Play Store. Google Play Store manages to deliver the appropriate apk for the device.

```
splits {
	abi {
		enable true
		reset()
		include armeabi-v7a","arm64-v8a","x86","x86_64"
		universalApk false
	}
}
```

### Code Shrinking, Obfuscation and Optimization

The Jumio Android SDK is optimized using Google's R8 code shrinking tool. When utilizing the SDK and its dependencies it is important to apply several keep-rules in your project's proguard file to ensure that dependencies are available and the SDK can function correctly. A list of all required rules can be found [here](../README.md#proguard) or [within our Sample application](../sample/JumioMobileSample/proguard-rules.pro).

#### R8 Full Mode

If using Gradle 8, `fullMode` is _enabled per default_. You may disable it and use compatibility mode instead by putting the following in your `gradle.properties` file:

```text
android.enableR8.fullMode=false
```

If you decide to use `fullMode` instead, the following rule needs to be applied to your application's `proguard-rules.pro` file, due to an issue with subclasses of `ConstraintLayout`'s `Key` class:

```text
# Enabling this rule is only needed if using fullMode for R8
# https://github.com/androidx/constraintlayout/issues/428
-keepclassmembers class * extends androidx.constraintlayout.motion.widget.Key {
  public <init>();
}
```

Enabling `fullMode` might help you further reduce your app's apk size.

## Jumio Authentication Workflow Integration

Jumio Authentication can be used for any use case in which you want your end-users to confirm their identities. As a result of the Authentication journey you get a success or failed result back from the SDK or from our server (callback or retrieval).

In case of a **successful result** you can grant the user access to your service or let him proceed with the user flow. In case of a **failed result**, a proper retry handling within your workflow is necessary. A failure could occur because of the following reasons:

- The user presenting their face is a different one than the user who owns the account
- An imposter is trying to spoof the liveness check
- User does not want to show their face at all, but is still trying to complete the onboarding
- User does not look straight into the camera
- User does not finish the first or second step of face scan
- User has bad lighting conditions (too dark, too bright, reflections on face, not enough contrast, …)
- User is covering (parts) of their face with a scarf, hat or something similar
- A different person is scanning their face in the second step than in the first one
- User is not able to align his face with the oval presented during scanning

In case an Authentication fail is returned, we recommend to allow the user between 3-5 Authentication attempts to prove their identity, before you lock the user from performing the action. This approach makes the most sense, as you don't want to lock out possible valid users who might not have completed the face capture task successfully for a legitimate reason. Don't worry about offering a potential fraudster more attempts to gain access to your system - our bullet proof liveness check does not allow them to get a successful result.

## Fallback and Manual Capturing

The property [`hasFallback`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/has-fallback.html) determines if a fallback for the current scan mode is available. If the property is true, the available fallback scan mode can be started with the method [`fallback()`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.scanpart/-jumio-scan-part/fallback.html).

The property [`isShutterEnabled`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.views/-jumio-scan-view/is-shutter-enabled.html) determines if a shutter button needs to be shown if the image has to be taken manually. If the property is true, you will have to display your own shutter button and call the method [`takePicture()`](https://jumio.github.io/mobile-sdk-android/jumio-core/com.jumio.sdk.views/-jumio-scan-view/take-picture.html) to take a picture.

⚠️&nbsp;__Note:__ Please note that the method `showShutterButton()` does neither create nor display the actual shutter button!

"Manual capturing" simply refers to the user being able to manually take a picture. "Fallback" refers to an alternative scan mode the SDK can resort to if possible, in case there is an issue during the original scanning process. The fallback scan mode might be manual capturing in some cases, but not all.

## Custom Theme

### Custom Theme Is Not Working

Any customized theme needs to be defined in a `styles.xml` file and has to inherit from the parent theme `Theme.Jumio`.

```
<style name="AppTheme.JumioCustom" parent="Theme.Jumio">
  <item name="colorPrimary">@color/colorPrimary</item>
  ...
</style>

```

The actual name of the customized theme is arbitrary and can be chosen at will.

Any customized theme needs to be added to the `AndroidManifest.xml` file by replacing the initial `Theme.Jumio`.

```
<activity
  android:name="com.jumio.defaultui.JumioActivity"
  android:theme="@style/AppTheme.JumioCustom"
  ...
<activity/>
```

### Scan Overlay Is Not Displayed

Make sure all necessary style attributes have been added to your custom theme specified in the `style.xml` file. In case of issues with scan overlay, all relevant attributes start with `jumio_scanOverlay` and `face_scanOverlay`.

An overview of all style attributes [can be found here](https://github.com/Jumio/mobile-sdk-android/blob/master/sample/JumioMobileSample/src/main/res/values/styles.xml)

## Language Localization

[`Jumio Android Localization`](../README.md#language-localization) supports the [default Android localization features](https://developer.android.com/training/basics/supporting-devices/languages.html) for a number of different languages and cultures. Any language changes within the SDK or separate language support during runtime (meaning the SDK language differs from the overall device languages) are not possible.

All label texts and button titles in the SDK can be changed and localized by adding the required Strings you want to change in a `strings.xml` file in a `values` directory for the language and culture preference that you want to support. All modifiable strings can be modified can be found [within our Sample application](../sample/JumioMobileSample/src/main/res/values/strings-jumio-sdk.xml).

Currently, the following languages are automatically supported for your convenience: [Supported languages](../README.md#language-localization)

Runtime language changes _within_ the SDK or separate language support (meaning the SDK language differs from the overall device languages) is not possible. All of the used string values can be found in the [sample project resource folder](../sample/JumioMobileSample/src/main/res). If you want to [manage certain strings individually](https://developer.android.com/guide/topics/resources/localization#managing-strings), please access them in the **values-xx** folder that corresponds to the language.

ℹ️&nbsp;__Info:__ The last two letters of the values folder (marked "xx" above) refer to the [ISO alpha-2 country code](https://en.wikipedia.org/wiki/ISO_3166-1_alpha-2), which has to be used for the localization to work automatically. Please refer to the country list if you have trouble determining which string file contains to which language.

### Accessibility

Our SDK supports accessibility features. Visually impaired users can now enable **TalkBack** or increase the **text size** on their device. The accessibility-strings that are used by TalkBack contain _accessibility_ in their key and can be also modified in the `strings.xml`.

### String Updates

For an overview of all updates and changes of SDK string keys please refer to [the revision history](https://github.com/Jumio/mobile-sdk-android/blame/master/sample/JumioMobileSample/src/main/res/values/strings.xml) on Github.

## Java 8 Compatibility

Jumio SDK uses [Java 8 language.](https://developer.android.com/studio/write/java8-support.html) It is necessary to enable Java 8 source and target compatibility for in the `build.gradle` file using `compileOptions`:

```
android {
...
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_1_8
        targetCompatibility JavaVersion.VERSION_1_8
    }
}
```

## Overview of Scanning Methods

#### Autocapture

Combines all previously existing scanning methods into one automatic, seamless experience.

<div style={{display: 'flex', gap: '10px'}}>
  <img src="images/capturing_methods/autocapture_01.jpg" alt="Autocapture Start" style={{width: '22%', height: 'auto'}} />
  <img src="images/capturing_methods/autocapture_02.jpg" alt="Autocapture Center Document" style={{width: '22%', height: 'auto'}} />
  <img src="images/capturing_methods/autocapture_03.jpg" alt="Autocapture Hold Still" style={{width: '22%', height: 'auto'}} />
  <img src="images/capturing_methods/autocapture_04.jpg" alt="Autocapture Checking Image" style={{width: '22%', height: 'auto'}} />
</div>

#### Manual Capture

Manual scanning (taking a picture) using the shutterbutton, fallback option in case user is having trouble.

<div style={{display: 'flex', gap: '10px', flexWrap: 'wrap'}}>
  <img src={require('./images/capturing_methods/manual_capturing_01.jpg').default} alt="Manual Capture Empty" style={{width: '38%', height: 'auto'}} />
  <img src={require('./images/capturing_methods/manual_capturing_02.jpg').default} alt="Manual Capture Document" style={{width: '38%', height: 'auto'}} />
</div>

#### Enhanced Injection Detection

You may see additional detection screens during the ID Scan process. This is expected behavior and is part of Jumio’s enhanced fraud protection measures.

<div style={{display: 'flex', gap: '10px', flexWrap: 'wrap'}}>
  <img
    src={require('./images/enhanced_injection_detection/enhanced_injection_detection_white_balance.jpg').default}
    alt="enhanced_injection_detection_white_balance"
    style={{width: '38%', height: 'auto'}}
  />
  <img
    src={require('./images/enhanced_injection_detection/enhanced_injection_detection_focus.jpg').default}
    alt="enhanced_injection_detection_focus"
    style={{width: '38%', height: 'auto'}}
  />
</div>

#### NFC

Data extraction from eMRTD documents, for example passports.

<div style={{display: 'flex', gap: '10px', flexWrap: 'wrap'}}>
  <img src={require('./images/capturing_methods/nfc_scanning_01.jpg').default} alt="NFC Help" style={{width: '38%', height: 'auto'}} />
  <img src={require('./images/capturing_methods/nfc_scanning_02.jpg').default} alt="NFC Scanning" style={{width: '38%', height: 'auto'}} />
</div>

#### Linefinder (deprecated)

**_As of SDK version 4.7.0 this module has been deprecated. Please use [Autocapture](https://github.com/Jumio/mobile-sdk-android/blob/master/docs/integration_faq.md#autocapture)
instead._**
Scanning using edge detection.

<div style={{display: 'flex', gap: '10px', flexWrap: 'wrap'}}>
  <img src={require('./images/capturing_methods/linefinder_scanning_01.jpg').default} alt="Linefinder Empty" style={{width: '32%', height: 'auto'}} />
  <img src={require('./images/capturing_methods/linefinder_scanning_02.jpg').default} alt="Linefinder Document" style={{width: '32%', height: 'auto'}} />
  <img src={require('./images/capturing_methods/linefinder_scanning_03.jpg').default} alt="Linefinder Processing" style={{width: '32%', height: 'auto'}} />
</div>
#### MRZ (deprecated)

**_As of SDK version 4.7.0 this module has been deprecated. Please use [Autocapture](https://github.com/Jumio/mobile-sdk-android/blob/master/docs/integration_faq.md#autocapture)
instead._**
Data extraction from passports, some identity cards and some visas.

<div style={{display: 'flex', gap: '10px', flexWrap: 'wrap'}}>
  <img src={require('./images/capturing_methods/mrz_scanning_01.jpg').default} alt="MRZ Empty" style={{width: '48%', height: 'auto'}} />
  <img src={require('./images/capturing_methods/mrz_scanning_02.jpg').default} alt="MRZ Document" style={{width: '48%', height: 'auto'}} />
</div>

#### Barcode (deprecated)

**_As of SDK version 4.7.0 this module has been deprecated. Please use [Autocapture](https://github.com/Jumio/mobile-sdk-android/blob/master/docs/integration_faq.md#autocapture)
instead._**
PDF417 barcode data extraction, for example from US and Canadian driver licenses.

<div style={{display: 'flex', gap: '10px', flexWrap: 'wrap'}}>
  <img src={require('./images/capturing_methods/barcode_scanning_01.jpg').default} alt="Barcode Empty" style={{width: '48%', height: 'auto'}} />
  <img src={require('./images/capturing_methods/barcode_scanning_02.jpg').default} alt="Barcode Document" style={{width: '48%', height: 'auto'}} />
</div>

## Glossary

A [quick guide to commonly used abbreviations](integration_glossary.md) throughout the documentation which may not be all that familiar.

## Google Play Store Prominent Disclosure

Some parts of the SDK might require prominent disclosure - please see the [Privacy Notice](integration_guide.md#privacy-notice) section in the Integration Guide for further details. This also applies to the collection of the approximate location, see [Location Collection](integration_guide.md#location-collection).

## Packaging Options

Multiple third party android libraries include the same meta files which will result in duplicates files during the build.
To get rid of them the following packagingOptions can be added to the build.gradle file:

```
android {
...
    packagingOptions {
    	...
		resources.pickFirsts.add("META-INF/versions/9/OSGI-INF/MANIFEST.MF")
		resources.pickFirsts.add("META-INF/kotlin-project-structure-metadata.json")
		resources.pickFirsts.add("META-INF/kotlinx_coroutines_core.version")
		resources.excludes.add("META-INF/androidx/**/LICENSE.txt")
		resources.excludes.add("META-INF/LICENSE.md")
		resources.excludes.add("META-INF/LICENSE-notice.md")
		resources.excludes.add("commonMain/**/*")
		resources.excludes.add("linuxMain/**/*")
		resources.excludes.add("nativeMain/**/*")
		resources.excludes.add("nonJvmMain/**/*")
		resources.excludes.add("concurrentMain/**/*")
		resources.excludes.add("webMain/**/*")
    	...
    }
}
```

## minSdkVersion 23 increases APK Size

Starting with API level 23, the Android platform can read native libraries directly from the APK without extracting them to save storage space.
Therefore native libraries are uncompressed when the minSdkVersion is 23 or up resulting in a much bigger apk size.
To get the same behaviour as with minSdkVersion 21 builds you can add the following packagingOptions

```
android {
...
    packagingOptions {
    	...
		jniLibs.useLegacyPackaging true
    	...
    }
}
```

## Jumio Support

The Jumio development team is constantly striving to optimize the size of our frameworks while increasing functionality, to improve your KYC and to fight fraud. If you have any further questions, please reach out to our [support team](mailto:support@jumio.com).
