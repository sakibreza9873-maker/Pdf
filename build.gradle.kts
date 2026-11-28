// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

val buildDebugApk by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the debug APK and copies it to the root build directory for manual testing."
  dependsOn(":app:assembleDebug")
  from(layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk"))
  into(layout.buildDirectory)
  rename { "EveryTool-debug.apk" }
}

val buildDebugAab by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the debug AAB and copies it to the root build directory for testing."
  dependsOn(":app:bundleDebug")
  from(layout.projectDirectory.file("app/build/outputs/bundle/debug/app-debug.aab"))
  into(layout.buildDirectory)
  rename { "EveryTool-debug.aab" }
}

tasks.register("buildDebugDistributions") {
  group = "distribution"
  description = "Generates both debug APK and debug AAB in the root build directory for manual testing."
  dependsOn(buildDebugApk, buildDebugAab)
}

val buildReleaseApk by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the signed release APK and copies it to the root build directory."
  dependsOn(":app:assembleRelease")
  from(layout.projectDirectory.file("app/build/outputs/apk/release/app-release.apk"))
  into(layout.buildDirectory)
  rename { "EveryTool-release.apk" }
}

val buildReleaseAab by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the signed release AAB and copies it to the root build directory for Google Play Console distribution."
  dependsOn(":app:bundleRelease")
  from(layout.projectDirectory.file("app/build/outputs/bundle/release/app-release.aab"))
  into(layout.buildDirectory)
  rename { "EveryTool-release.aab" }
}

tasks.register("buildReleaseDistributions") {
  group = "distribution"
  description = "Generates both signed release APK and release AAB in the root build directory for Play Store distribution."
  dependsOn(buildReleaseApk, buildReleaseAab)
}

val exportApkToAppSrc by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the debug APK and exports it to Fasynq.apk in the root folder for direct mobile testing."
  dependsOn(":app:assembleDebug")
  from(layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk"))
  into(layout.projectDirectory)
  rename { "Fasynq.apk" }
}

val exportAabToAppSrc by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the debug AAB and exports it to Fasynq.aab in the root folder."
  dependsOn(":app:bundleDebug")
  from(layout.projectDirectory.file("app/build/outputs/bundle/debug/app-debug.aab"))
  into(layout.projectDirectory)
  rename { "Fasynq.aab" }
}

tasks.register("exportDistributionsToAppSrc") {
  group = "distribution"
  description = "Generates signed debug Fasynq.apk and Fasynq.aab directly in the root project folder."
  dependsOn(exportApkToAppSrc, exportAabToAppSrc)
}


