import java.net.URI
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp") version "2.3.6" // أضفنا محرك KSP (تأكد من توافق الإصدار مع نسخة Kotlin لديك)
   
}

val edition = providers.gradleProperty("corefetchEdition").orElse("standard").get()
require(edition in setOf("standard", "foss")) { "Unknown CoreFetch edition" }
val fossBuild = edition == "foss"
if (!fossBuild) apply(plugin = "com.google.gms.google-services")

android {
    namespace = "xyz.siwane.shizucorefetch"
    compileSdk = 37
    buildToolsVersion = "37.0.0"
    // F-Droid verifies all APK signing blocks; omit Play-only encrypted dependency metadata.
    if (fossBuild) {
        dependenciesInfo {
            includeInApk = false
            includeInBundle = false
        }
    }

    flavorDimensions += "edition"
    productFlavors {
        create("standard") {
            dimension = "edition"
            buildConfigField("boolean", "COMMUNITY_ENABLED", "true")
            buildConfigField("boolean", "FOSS_EDITION", "false")
        }
        create("foss") {
            versionCode = 17
            versionName = "2.5.6-foss"
            dimension = "edition"
            applicationId = "xyz.siwane.shizucorefetch.fdroid"
            buildConfigField("boolean", "COMMUNITY_ENABLED", "false")
            buildConfigField("boolean", "FOSS_EDITION", "true")
        }
    }

    defaultConfig {
        applicationId = "xyz.siwane.shizucorefetch"
        minSdk = 24
        targetSdk = 37
        versionCode = 16
        versionName = "2.5.5"
        val staging = providers.gradleProperty("corefetchStaging").orElse("false").get().toBooleanStrict()
        if (staging) {
            listOf("corefetchWorkerUrl", "corefetchOAuthClientId", "corefetchReviewsRepo").forEach {
                require(providers.gradleProperty(it).isPresent) { "Missing staging property: $it" }
            }
            if (!fossBuild) {
                val firebaseFile = project.file("google-services.json")
                require(firebaseFile.isFile && !firebaseFile.readText().contains("\"shizucorefetch\"")) { "Independent Firebase configuration required" }
            }
        }
        buildConfigField("boolean", "STAGING", staging.toString())
        // Worker origin. Production = https://corefetch.siwane.xyz. For testing the new store, gradle.properties sets
        // corefetchOrigin (remove that line to go back to the production domain). See WORKER-URL.md.
        val productionOrigin = providers.gradleProperty("corefetchOrigin").orElse("https://corefetch.siwane.xyz").get()
        val catalogEndpoint = providers.gradleProperty("corefetchWorkerUrl")
            .orElse(productionOrigin).get().trimEnd('/')
        val authEndpoint = providers.gradleProperty("corefetchAuthWorkerUrl")
            .orElse(catalogEndpoint).get().trimEnd('/')
        val productionHosts = setOf(URI(productionOrigin).host, "corefetch.siwane.xyz", "corefetch.siwane.workers.dev")
        listOf(catalogEndpoint, authEndpoint).forEach { endpoint ->
            val url = URI(endpoint)
            require(url.scheme == "https" && url.host != null && url.userInfo == null &&
                url.query == null && url.fragment == null && url.path.isEmpty() &&
                (url.port == -1 || url.port == 443)) {
                "CoreFetch endpoint must be an HTTPS origin on the standard port"
            }
            require(!staging || productionHosts.none { it.equals(url.host, ignoreCase = true) }) {
                "Production CoreFetch endpoints are forbidden in staging"
            }
            require(staging || url.host.equals(URI(productionOrigin).host, ignoreCase = true)) {
                "Production builds must use the public CoreFetch domain"
            }
        }
        buildConfigField("String", "COREFETCH_ORIGIN", "\"$catalogEndpoint\"")
        buildConfigField("String", "AUTH_WORKER_URL", "\"$authEndpoint\"")
        val oauthClient = providers.gradleProperty("corefetchOAuthClientId").orElse("Ov23liLCIpJ2DnLo2wCc").get()
        require(oauthClient.matches(Regex("[A-Za-z0-9_]+")))
        buildConfigField("String", "OAUTH_CLIENT_ID", "\"$oauthClient\"")
        val reviewRepo = providers.gradleProperty("corefetchReviewsRepo").orElse("CoreFetch-Reviews").get()
        require(reviewRepo.matches(Regex("[A-Za-z0-9_.-]+")))
        require(!staging || (reviewRepo != "CoreFetch-Reviews" && oauthClient != "Ov23liLCIpJ2DnLo2wCc")) { "Production configuration forbidden in staging" }
        buildConfigField("String", "REVIEWS_REPO", "\"$reviewRepo\"")
        
        // ها فين كنزيدوها، مباشرة تحت versionName
        ndk {
            abiFilters.addAll(listOf("armeabi-v7a", "arm64-v8a"))
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
        
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

if (!fossBuild) apply(from = rootProject.file("gradle/standard-firebase.gradle"))

androidComponents {
    beforeVariants(selector().all()) { variant ->
        variant.enable = variant.productFlavors.any { it.first == "edition" && it.second == edition }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi"
        )
    }
}

dependencies {
    // This stable BOM aligns Compose 1.13 with Material 3 1.5.0 (Expressive loaders).
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    
    implementation("androidx.navigation:navigation-compose:2.7.7")
    
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-moshi:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")
    ksp("com.squareup.moshi:moshi-kotlin-codegen:1.15.1") // تمت إضافة مولد الكود لـ Moshi
    
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("io.coil-kt:coil-svg:2.6.0")

    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    // Tink uses these Apache-2.0 annotations; they are not Google Play Services.
    if (fossBuild) add("fossImplementation", "com.google.errorprone:error_prone_annotations:2.28.0")

    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    // يتجاوز قيود hidden API اللازمة لجلسة التثبيت عبر Shizuku
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:4.3")

    implementation("androidx.webkit:webkit:1.11.0")



    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    
}
