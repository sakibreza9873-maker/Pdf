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

val cleanReleaseBinariesBeforeExport by tasks.registering {
  group = "distribution"
  description = "Removes old or duplicate APK/AAB binaries inside fasynq_release/ before writing fresh upgraded artifacts."
  val releaseFolder = fasynqReleaseDir
  doLast {
    val dir = releaseFolder.asFile
    if (dir.exists()) {
      dir.listFiles()?.forEach { file ->
        val isApkOrAab = file.name.endsWith(".apk", ignoreCase = true) || file.name.endsWith(".aab", ignoreCase = true)
        if (isApkOrAab) {
          file.delete()
        }
      }
    }
  }
}

val exportReleaseApkToReleaseDir by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the signed release APK and writes a fresh fasynq_release/Fasynq.apk."
  dependsOn(":app:assembleRelease", cleanReleaseBinariesBeforeExport)
  from(layout.projectDirectory.file("app/build/outputs/apk/release/app-release.apk"))
  into(fasynqReleaseDir)
  rename { "Fasynq.apk" }
}

val exportReleaseAabToReleaseDir by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the signed release AAB and writes a fresh fasynq_release/Fasynq.aab for Google Play Console."
  dependsOn(":app:bundleRelease", cleanReleaseBinariesBeforeExport)
  from(layout.projectDirectory.file("app/build/outputs/bundle/release/app-release.aab"))
  into(fasynqReleaseDir)
  rename { "Fasynq.aab" }
}

tasks.register("exportFasynqRelease") {
  group = "distribution"
  description = "Generates fresh signed release Fasynq.apk, Fasynq.aab, and verifies fasynq_release/index.html."
  dependsOn(exportReleaseApkToReleaseDir, exportReleaseAabToReleaseDir, verifyAdminPanelInReleaseDir)
  finalizedBy(reportFasynqArtifacts)
}

val exportDebugApkToReleaseDir by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the debug APK and upgrades fasynq_release/Fasynq.apk in place for direct mobile testing."
  dependsOn(":app:assembleDebug", cleanReleaseBinariesBeforeExport)
  from(layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk"))
  into(fasynqReleaseDir)
  rename { "Fasynq.apk" }
}

val exportDebugAabToReleaseDir by tasks.registering(Copy::class) {
  group = "distribution"
  description = "Builds the debug AAB and upgrades fasynq_release/Fasynq.aab in place."
  dependsOn(":app:bundleDebug", cleanReleaseBinariesBeforeExport)
  from(layout.projectDirectory.file("app/build/outputs/bundle/debug/app-debug.aab"))
  into(fasynqReleaseDir)
  rename { "Fasynq.aab" }
}

val reportFasynqArtifacts by tasks.registering {
  group = "distribution"
  description = "Prints verified paths and sizes for fasynq_release/Fasynq.apk, Fasynq.aab, and index.html."
  val releaseFolder = fasynqReleaseDir
  doLast {
    val dir = releaseFolder.asFile
    listOf("Fasynq.apk", "Fasynq.aab", "index.html").forEach { name ->
      val f = File(dir, name)
      if (f.exists()) {
        val mb = String.format(java.util.Locale.US, "%.2f", f.length() / (1024.0 * 1024.0))
        println("VERIFIED: fasynq_release/$name -> ${f.length()} bytes ($mb MB) | modified=${java.time.Instant.ofEpochMilli(f.lastModified())}")
      } else {
        println("MISSING: fasynq_release/$name")
      }
    }
  }
}

tasks.register("exportFasynqDebug") {
  group = "distribution"
  description = "Upgrades debug-signed Fasynq.apk and Fasynq.aab inside fasynq_release/ alongside index.html."
  dependsOn(exportDebugApkToReleaseDir, exportDebugAabToReleaseDir, verifyAdminPanelInReleaseDir)
  finalizedBy(reportFasynqArtifacts)
}

