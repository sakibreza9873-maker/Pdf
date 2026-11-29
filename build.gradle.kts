// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

val fasynqReleaseDir = layout.projectDirectory.dir("fasynq_release")

val verifyAdminPanelInReleaseDir by tasks.registering {
  group = "distribution"
  description = "Verifies that the single-file Admin Panel index.html exists in fasynq_release/."
  val adminHtml = fasynqReleaseDir.file("index.html")
  doLast {
    check(adminHtml.asFile.exists()) {
      "Expected single-file Admin Panel at ${adminHtml.asFile.absolutePath}"
    }
  }
}

val exportReleaseApkToReleaseDir by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the signed release APK and exports it to fasynq_release/Fasynq.apk."
  dependsOn(":app:assembleRelease")
  from(layout.projectDirectory.file("app/build/outputs/apk/release/app-release.apk"))
  into(fasynqReleaseDir)
  rename { "Fasynq.apk" }
}

val exportReleaseAabToReleaseDir by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the signed release AAB and exports it to fasynq_release/Fasynq.aab for Google Play Console."
  dependsOn(":app:bundleRelease")
  from(layout.projectDirectory.file("app/build/outputs/bundle/release/app-release.aab"))
  into(fasynqReleaseDir)
  rename { "Fasynq.aab" }
}

tasks.register("exportFasynqRelease") {
  group = "distribution"
  description = "Builds signed release Fasynq.apk, signed release Fasynq.aab, and verifies fasynq_release/index.html."
  dependsOn(exportReleaseApkToReleaseDir, exportReleaseAabToReleaseDir, verifyAdminPanelInReleaseDir)
}

val exportDebugApkToReleaseDir by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the debug APK and exports it to fasynq_release/Fasynq.apk for direct mobile testing."
  dependsOn(":app:assembleDebug")
  from(layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk"))
  into(fasynqReleaseDir)
  rename { "Fasynq.apk" }
}

val exportDebugAabToReleaseDir by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the debug AAB and exports it to fasynq_release/Fasynq.aab."
  dependsOn(":app:bundleDebug")
  from(layout.projectDirectory.file("app/build/outputs/bundle/debug/app-debug.aab"))
  into(fasynqReleaseDir)
  rename { "Fasynq.aab" }
}

tasks.register("exportFasynqDebug") {
  group = "distribution"
  description = "Generates debug-signed Fasynq.apk and Fasynq.aab inside fasynq_release/ alongside index.html."
  dependsOn(exportDebugApkToReleaseDir, exportDebugAabToReleaseDir, verifyAdminPanelInReleaseDir)
}
