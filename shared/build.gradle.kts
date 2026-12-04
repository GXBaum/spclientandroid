import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)

    alias(libs.plugins.koin.compiler)

    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)

    alias(libs.plugins.kotlin.serialization)

    alias(libs.plugins.skie)

    alias(libs.plugins.moko.resources)
}

skie {
    features {
        enableSwiftUIObservingPreview = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

multiplatformResources {
    resourcesPackage.set("de.rafaelbeckmann.hvkclient.shared.resources")
    iosBaseLocalizationRegion.set("de")
}

kotlin {

    // Target declarations - add or remove as needed below. These define
    // which platforms this KMP module supports.
    // See: https://kotlinlang.org/docs/multiplatform-discover-project.html#targets
    android {
        namespace = "de.rafaelbeckmann.hvkclient.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }

        withHostTestBuilder {
        }

        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    // For iOS targets, this is also where you should
    // configure native binary output. For more information, see:
    // https://kotlinlang.org/docs/multiplatform-build-native-binaries.html#build-xcframeworks

    // A step-by-step guide on how to include this library in an XCode
    // project can be found here:
    // https://developer.android.com/kotlin/multiplatform/migrate
    val xcfName = "sharedKit"

    iosArm64 {
        binaries.framework {
            baseName = xcfName
            export(libs.androidx.lifecycle.viewmodel)
            export(libs.moko.resources)
        }
    }

    iosSimulatorArm64 {
        binaries.framework {
            baseName = xcfName
            export(libs.androidx.lifecycle.viewmodel)
            export(libs.moko.resources)
        }
    }

    // Source set declarations.
    // Declaring a target automatically creates a source set with the same name. By default, the
    // Kotlin Gradle Plugin creates additional source sets that depend on each other, since it is
    // common to share sources between related targets.
    // See: https://kotlinlang.org/docs/multiplatform-hierarchy.html
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.bundles.ktor)

                implementation(libs.kotlinx.serialization.json)

                implementation(libs.kotlinx.datetime)

                implementation(libs.koin.core)
                implementation(libs.koin.annotations)  // For annotation support
                implementation(libs.koin.core.viewmodel)

                // Room
                implementation(libs.androidx.room)

                // lifecycle / ViewModel
                api(libs.androidx.lifecycle.viewmodel)

                // data store
                implementation(libs.androidx.datastore.preferences)

                implementation(libs.androidx.sqlite.bundled)

                api(libs.moko.resources)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }

        androidMain {
            dependencies {
                // Add Android-specific dependencies here. Note that this source set depends on
                // commonMain by default and will correctly pull the Android artifacts of any KMP
                // dependencies declared in commonMain.
                implementation(libs.ktor.client.okhttp)

                implementation(libs.okhttp)
                implementation(libs.okhttp.urlconnection)
                implementation(libs.logging.interceptor)

                //Firebase
                implementation(project.dependencies.platform(libs.firebase.bom))
                implementation(libs.firebase.analytics)
                implementation(libs.firebase.messaging)

                implementation(libs.androidx.core.ktx)
            }
        }

        getByName("androidDeviceTest") {
            dependencies {
                implementation(libs.androidx.core)
                implementation(libs.androidx.junit)
                implementation(libs.androidx.runner)
            }
        }

        iosMain {
            dependencies {
                // Add iOS-specific dependencies here. This a source set created by Kotlin Gradle
                // Plugin (KGP) that each specific iOS target (e.g., iosX64) depends on as
                // part of KMP’s default source set hierarchy. Note that this source set depends
                // on common by default and will correctly pull the iOS artifacts of any
                // KMP dependencies declared in commonMain.
                implementation(libs.ktor.client.darwin)
            }
        }
    }

}

dependencies {
    add("kspAndroid", libs.androidx.room.ksp)
    add("kspIosSimulatorArm64", libs.androidx.room.ksp)
    add("kspIosArm64", libs.androidx.room.ksp)
    // Add any other platform target you use in your project, for example kspDesktop
}
