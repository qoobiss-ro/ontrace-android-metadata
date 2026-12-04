# Ontrace SDK (Public Metadata Repo)

This repository contains **metadata and documentation** for the `ontrace-sdk` Android library, which is published on Maven Central.  
You **do not** need to add this repository as a module in your project – you just depend on the Maven artifact.

For the latest published version and metadata, see  
[Maven Central – `io.github.vlad-buhaescu-qoob:ontrace-sdk`](https://central.sonatype.com/artifact/io.github.vlad-buhaescu-qoob/ontrace-sdk)

The full implementation of this library is stored in a private repository.

# Introduction

Ontrace SDK provides a set of screens and functionalities that enable applications to implement user identity verification flows for **Romanian identity documents**.

The SDK guides the user through a predefined set of steps (camera-based capture and, where applicable, NFC reading) to validate Romanian identity documents.
Please make sure you always use the latest version on Maven Central.

## Installation

Our sales team provides a **client id** and **client secret**. Pass both into `OntraceSDK.EntryPoint`. Do not commit them to source control.

### Maven Central (Gradle dependency)

To integrate `OntraceSDK` into your project, add the following to your **app module** `build.gradle` (Kotlin DSL) in the `dependencies` section:

```gradle
dependencies {
    implementation("io.github.vlad-buhaescu-qoob:ontrace-sdk:0.0.47")
    // your own dependencies
}
```

## Requirements

- minSdk = 29
- Kotlin 2.3.20
- Android Studio Ladybug

## Project setup

`OntraceSDK.EntryPoint` sets the activity content itself. Call it from `onCreate`:

```kotlin
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.qoobiss.ontracesdk.OntraceSDK
import com.qoobiss.ontracesdk.environment.OntraceCompletionResult

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val clientId = "<YOUR_CLIENT_ID>"
        val clientSecret = "<YOUR_CLIENT_SECRET>"

        OntraceSDK.EntryPoint(
            clientId = clientId,
            clientSecret = clientSecret,
            onMessage = { message ->
                // Optional: show intermediate flow messages (e.g. Toast, Snackbar, Log)
            },
            onComplete = { result: OntraceCompletionResult ->
                // Handle completion (success, cancel, error) and use result.requestId
            },
            activity = this,
        )
    }
}
```

### 📸 Required permissions in the client app

To ensure your application can use the camera (the SDK will drive the capture flow), add the following to your **AndroidManifest.xml** file.

### 🏗 1. Declare camera feature
Add the following `<uses-feature>` tag to indicate that your app can use the camera:

```xml
<uses-feature
    android:name="android.hardware.camera"
    android:required="false" />
```

### 2. Request camera permission

```xml
<uses-permission android:name="android.permission.CAMERA" />
```

### 🪪 NFC setup for clients

The SDK already declares the required NFC permission and feature flags in its own manifest:

```xml
<!-- Inside the SDK's manifest (already provided by the dependency) -->
<uses-permission android:name="android.permission.NFC" />
<uses-feature
    android:name="android.hardware.nfc"
    android:required="false" />
```

**As a client you do not need to add extra NFC permissions or `<uses-feature>` entries** to use the NFC flow.  
You only need to ensure that:

- The device has NFC hardware and NFC is enabled in system settings when the NFC step is used.
- Your UX explains to the user what to do if NFC is unavailable or turned off (optional but recommended).

### Running on devices and simulators

The sdk is made to build together with the client app for both physical devices and simulators but there the user is able to complete the flow only on a real device due to hardware limitations for front camera usage.

### Results

The `onMessage` callback is called on each flow state transition.

`onComplete` is called when the flow ends, with an `OntraceCompletionResult`:

- `requestId` is the order id for this session.
- `identificationResult` is success, failure, or cancel.

The user can cancel on the landing page or on Terms and Conditions, or they can finish the full flow.

`onComplete` does not include the verification verdict. Load it from your backend with the same client id and client secret, using `requestId` as `orderId`. The production base URL is `https://eu-api.ontrace.online/api/v2/`.

**1. Mint a client token**

`POST {baseUrl}token/client`

```json
{
  "clientId": "<YOUR_CLIENT_ID>",
  "clientSecret": "<YOUR_CLIENT_SECRET>",
  "orderId": "<requestId>"
}
```

The response contains `access_token`. An API key is not accepted on this call.

**2. Fetch the result**

`GET {baseUrl}validation/identity/result?orderId={requestId}`

```http
Authorization: Bearer <access_token>
```

Poll about every 2 seconds while `order.status` is `Running` or `NotStarted`. Stop when it is `Processed` or `Incomplete`.

The body is report v2.1. It is either JSON (the payload starts with `{`) or Base64 of an AES-CBC ciphertext. Decrypt with the result key from Qoobiss: AES-CBC, PKCS7 padding, a 16-byte zero IV, and the UTF-8 bytes of that key. The JSON object starts at the first `{` in the decrypted text. Keys may be camelCase or PascalCase.

Use these fields:

- `order.status` — processing state
- `outcome.overall` and `outcome.document` — the verdict
- `checks`, `subject`, `document`, `risk`, and `artifacts` — details and capture snapshots (`idFront`, `idBack`, `selfie`, `documentPortrait`)

The example app in `app/` does this after `onComplete` and shows order status, outcome, failed checks, and the subject. Put the credentials in `local.properties` (this file is not committed) and rebuild:

```
ONTRACE_DEMO_CLIENT_ID_PROD=<client id>
ONTRACE_DEMO_CLIENT_SECRET_PROD=<client secret>
ONTRACE_DEMO_RESULT_DECRYPTION_KEY_PROD=<result decryption key>
```

The example always calls production. Unscoped `ONTRACE_DEMO_CLIENT_ID`, `ONTRACE_DEMO_CLIENT_SECRET`, and `ONTRACE_DEMO_RESULT_DECRYPTION_KEY` are used when the `_PROD` keys are absent.

