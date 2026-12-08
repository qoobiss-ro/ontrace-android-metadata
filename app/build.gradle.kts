import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

val localProperties = Properties().apply {
	val propsFile = rootProject.file("local.properties")
	if (propsFile.exists()) {
		propsFile.inputStream().use { load(it) }
	}
}

fun readConfig(key: String): String? =
	System.getenv(key)?.trim()?.takeIf { it.isNotEmpty() }
		?: (project.findProperty(key) as? String)?.trim()?.takeIf { it.isNotEmpty() }
		?: localProperties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }

fun demoSecret(name: String): String =
	readConfig("ONTRACE_DEMO_${name}_PROD")
		?: readConfig("ONTRACE_DEMO_$name")
		?: ""

fun javaStringLiteral(value: String): String = buildString {
	append('"')
	value.forEach { ch ->
		when (ch) {
			'\\' -> append("\\\\")
			'"' -> append("\\\"")
			'\n' -> append("\\n")
			'\r' -> append("\\r")
			else -> append(ch)
		}
	}
	append('"')
}

val apiBaseUrl = "https://eu-api.ontrace.online/api/v2/"

plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.kotlin.android)
	alias(libs.plugins.kotlin.compose)
	alias(libs.plugins.kotlin.serialization)
}

android {
	namespace = "com.qoobiss.ontraceexampleapp"
	compileSdk = 36

	defaultConfig {
		applicationId = "com.qoobiss.ontraceexampleapp"
		minSdk = 29
		targetSdk = 34
		versionCode = 1
		versionName = "1.0"

		testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

		// Production only. local.properties is not committed.
		// ONTRACE_DEMO_CLIENT_ID_PROD (or ONTRACE_DEMO_CLIENT_ID)
		// ONTRACE_DEMO_CLIENT_SECRET_PROD (or ONTRACE_DEMO_CLIENT_SECRET)
		// ONTRACE_DEMO_RESULT_DECRYPTION_KEY_PROD (or ONTRACE_DEMO_RESULT_DECRYPTION_KEY)
		buildConfigField("String", "ONTRACE_CLIENT_ID", javaStringLiteral(demoSecret("CLIENT_ID")))
		buildConfigField("String", "ONTRACE_CLIENT_SECRET", javaStringLiteral(demoSecret("CLIENT_SECRET")))
		buildConfigField(
			"String",
			"ONTRACE_RESULT_DECRYPTION_KEY",
			javaStringLiteral(demoSecret("RESULT_DECRYPTION_KEY")),
		)
		buildConfigField("String", "ONTRACE_API_BASE_URL", javaStringLiteral(apiBaseUrl))
	}

	buildTypes {
		release {
			isMinifyEnabled = false
			proguardFiles(
				getDefaultProguardFile("proguard-android-optimize.txt"),
				"proguard-rules.pro"
			)
		}
	}
	compileOptions {
		isCoreLibraryDesugaringEnabled = true
		sourceCompatibility = JavaVersion.VERSION_11
		targetCompatibility = JavaVersion.VERSION_11
	}
	buildFeatures {
		compose = true
		buildConfig = true
	}

	packaging {
		resources {
			excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
		}
	}
}

kotlin {
	compilerOptions {
		jvmTarget.set(JvmTarget.JVM_11)
	}
}

dependencies {
	coreLibraryDesugaring(libs.desugar.jdk.libs)
	implementation("io.github.vlad-buhaescu-qoob:ontrace-sdk:0.0.47")
	implementation(libs.okhttp)
	implementation(libs.kotlinx.serialization.json)
	implementation(libs.androidx.core.ktx)
	implementation(libs.androidx.lifecycle.runtime.ktx)
	implementation(libs.androidx.activity.compose)
	implementation(platform(libs.androidx.compose.bom))
	implementation(libs.androidx.ui)
	implementation(libs.androidx.ui.graphics)
	implementation(libs.androidx.ui.tooling.preview)
	implementation(libs.androidx.material3)
	testImplementation(libs.junit)
	androidTestImplementation(libs.androidx.junit)
	androidTestImplementation(libs.androidx.espresso.core)
	androidTestImplementation(platform(libs.androidx.compose.bom))
	androidTestImplementation(libs.androidx.ui.test.junit4)
	debugImplementation(libs.androidx.ui.tooling)
	debugImplementation(libs.androidx.ui.test.manifest)
}