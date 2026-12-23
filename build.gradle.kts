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
        val keepNames = setOf("Fasynq.apk", "Fasynq.aab")
        val isDuplicateApkOrAab = (file.name.endsWith(".apk", ignoreCase = true) || file.name.endsWith(".aab", ignoreCase = true)) &&
          file.name !in keepNames
        if (isDuplicateApkOrAab) {
          file.delete()
        }
      }
    }
  }
}

val syncReleaseApkToReleaseDir by tasks.registering {
  group = "distribution"
  description = "Copies app-release.apk to fasynq_release/Fasynq.apk and .build-outputs/ after assembleRelease completes."
  outputs.upToDateWhen { false }
  mustRunAfter(":app:assembleRelease", cleanReleaseBinariesBeforeExport)
  val srcApk = layout.projectDirectory.file("app/build/outputs/apk/release/app-release.apk")
  val destFile = fasynqReleaseDir.file("Fasynq.apk")
  val buildOutputsDir = layout.projectDirectory.dir(".build-outputs")
  doLast {
    val src = srcApk.asFile
    if (src.exists() && src.length() > 0L) {
      val dest = destFile.asFile
      dest.parentFile?.mkdirs()
      src.copyTo(dest, overwrite = true)
      runCatching {
        val outDir = buildOutputsDir.asFile
        outDir.mkdirs()
        src.copyTo(File(outDir, "app-release.apk"), overwrite = true)
        src.copyTo(File(outDir, "Fasynq.apk"), overwrite = true)
      }
    }
  }
}

val syncReleaseAabToReleaseDir by tasks.registering {
  group = "distribution"
  description = "Copies app-release.aab to fasynq_release/Fasynq.aab and .build-outputs/ after bundleRelease completes."
  outputs.upToDateWhen { false }
  mustRunAfter(":app:bundleRelease", cleanReleaseBinariesBeforeExport)
  val srcAab = layout.projectDirectory.file("app/build/outputs/bundle/release/app-release.aab")
  val destFile = fasynqReleaseDir.file("Fasynq.aab")
  val buildOutputsDir = layout.projectDirectory.dir(".build-outputs")
  doLast {
    val src = srcAab.asFile
    if (src.exists() && src.length() > 0L) {
      val dest = destFile.asFile
      dest.parentFile?.mkdirs()
      src.copyTo(dest, overwrite = true)
      runCatching {
        val outDir = buildOutputsDir.asFile
        outDir.mkdirs()
        src.copyTo(File(outDir, "app-release.aab"), overwrite = true)
        src.copyTo(File(outDir, "Fasynq.aab"), overwrite = true)
      }
    }
  }
}

val exportReleaseApkToReleaseDir by tasks.registering {
  group = "distribution"
  description = "Builds the signed release APK and writes a fresh fasynq_release/Fasynq.apk."
  dependsOn(":app:assembleRelease", cleanReleaseBinariesBeforeExport, syncReleaseApkToReleaseDir)
}

val exportReleaseAabToReleaseDir by tasks.registering {
  group = "distribution"
  description = "Builds the signed release AAB and writes a fresh fasynq_release/Fasynq.aab for Google Play Console."
  dependsOn(":app:bundleRelease", cleanReleaseBinariesBeforeExport, syncReleaseAabToReleaseDir)
}

val syncDebugApkToReleaseDir by tasks.registering {
  group = "distribution"
  description = "Copies app-debug.apk to fasynq_release/Fasynq.apk and .build-outputs/ after assembleDebug completes."
  outputs.upToDateWhen { false }
  mustRunAfter(":app:assembleDebug", cleanReleaseBinariesBeforeExport)
  val srcApk = layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk")
  val destFile = fasynqReleaseDir.file("Fasynq.apk")
  val buildOutputsDir = layout.projectDirectory.dir(".build-outputs")
  doLast {
    val src = srcApk.asFile
    if (src.exists() && src.length() > 0L) {
      val dest = destFile.asFile
      dest.parentFile?.mkdirs()
      src.copyTo(dest, overwrite = true)
      runCatching {
        val outDir = buildOutputsDir.asFile
        outDir.mkdirs()
        src.copyTo(File(outDir, "app-debug.apk"), overwrite = true)
        src.copyTo(File(outDir, "Fasynq.apk"), overwrite = true)
      }
    }
  }
}

val syncDebugAabToReleaseDir by tasks.registering {
  group = "distribution"
  description = "Copies app-debug.aab to fasynq_release/Fasynq.aab and .build-outputs/ after bundleDebug completes."
  outputs.upToDateWhen { false }
  mustRunAfter(":app:bundleDebug", cleanReleaseBinariesBeforeExport)
  val srcAab = layout.projectDirectory.file("app/build/outputs/bundle/debug/app-debug.aab")
  val destFile = fasynqReleaseDir.file("Fasynq.aab")
  val buildOutputsDir = layout.projectDirectory.dir(".build-outputs")
  doLast {
    val src = srcAab.asFile
    if (src.exists() && src.length() > 0L) {
      val dest = destFile.asFile
      dest.parentFile?.mkdirs()
      src.copyTo(dest, overwrite = true)
      runCatching {
        val outDir = buildOutputsDir.asFile
        outDir.mkdirs()
        src.copyTo(File(outDir, "app-debug.aab"), overwrite = true)
        src.copyTo(File(outDir, "Fasynq.aab"), overwrite = true)
      }
    }
  }
}

val exportDebugApkToReleaseDir by tasks.registering {
  group = "distribution"
  description = "Builds the debug APK and upgrades fasynq_release/Fasynq.apk in place."
  dependsOn(":app:assembleDebug", cleanReleaseBinariesBeforeExport, syncDebugApkToReleaseDir)
}

val exportDebugAabToReleaseDir by tasks.registering {
  group = "distribution"
  description = "Builds the debug AAB and upgrades fasynq_release/Fasynq.aab in place."
  dependsOn(":app:bundleDebug", cleanReleaseBinariesBeforeExport, syncDebugAabToReleaseDir)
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

tasks.register("exportFasynqRelease") {
  group = "distribution"
  description = "Generates fresh signed release Fasynq.apk, Fasynq.aab, and verifies fasynq_release/index.html."
  dependsOn(exportReleaseApkToReleaseDir, exportReleaseAabToReleaseDir, verifyAdminPanelInReleaseDir)
  finalizedBy(reportFasynqArtifacts)
}

tasks.register("exportFasynqDebug") {
  group = "distribution"
  description = "Upgrades debug-signed Fasynq.apk and Fasynq.aab inside fasynq_release/ alongside index.html."
  dependsOn(exportDebugApkToReleaseDir, exportDebugAabToReleaseDir, verifyAdminPanelInReleaseDir)
  finalizedBy(reportFasynqArtifacts)
}

subprojects {
  tasks.matching { it.name == "assembleDebug" }.configureEach {
    finalizedBy(rootProject.tasks.named("syncDebugApkToReleaseDir"))
  }
  tasks.matching { it.name == "bundleDebug" }.configureEach {
    finalizedBy(rootProject.tasks.named("syncDebugAabToReleaseDir"))
  }
  tasks.matching { it.name == "assembleRelease" }.configureEach {
    finalizedBy(rootProject.tasks.named("syncReleaseApkToReleaseDir"))
  }
  tasks.matching { it.name == "bundleRelease" }.configureEach {
    finalizedBy(rootProject.tasks.named("syncReleaseAabToReleaseDir"))
  }
}



