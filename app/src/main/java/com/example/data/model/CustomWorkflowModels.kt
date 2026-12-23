package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

enum class WorkflowStepKind(
    val id: String,
    val label: String,
    val shortLabel: String,
    val inputType: String, // "IMAGE" or "PDF"
) {
    BG_CLEAN_WHITE("bg_clean_white", "BG Remove + Studio White Fill", "BG White", "IMAGE"),
    EXAM_PHOTO_RESIZE("exam_photo_resize", "Exam Photo Resize (35×45mm)", "Exam Resize", "IMAGE"),
    IMAGE_COMPRESS_50KB("image_compress_50kb", "Compress Image ≤ 50 KB", "50 KB Shrink", "IMAGE"),
    IMAGE_WATERMARK("image_watermark", "Add Brand Watermark", "Watermark", "IMAGE"),
    STRIP_EXIF("strip_exif", "Strip EXIF Metadata", "Clean EXIF", "IMAGE"),
    IMAGES_TO_PDF("images_to_pdf", "Convert Images → PDF", "To PDF", "IMAGE"),
    PDF_COMPRESS("pdf_compress", "Optimize & Compress PDF", "PDF Compress", "PDF"),
    PDF_WATERMARK("pdf_watermark", "Stamp PDF Watermark", "PDF Stamp", "PDF");

    companion object {
        fun fromId(id: String): WorkflowStepKind? = entries.firstOrNull { it.id == id }
    }
}

data class CustomWorkflow(
    val id: String,
    val name: String,
    val description: String,
    val steps: List<WorkflowStepKind>,
    val isPinnedToHome: Boolean = true,
    val isBuiltIn: Boolean = false,
)

object WorkflowCatalogDefaults {
    val defaultWorkflows: List<CustomWorkflow> = listOf(
        CustomWorkflow(
            id = "wf_exam_studio",
            name = "Exam & Form Photo Kit",
            description = "BG White Fill → Exam Resize → Compress ≤ 50 KB",
            steps = listOf(
                WorkflowStepKind.BG_CLEAN_WHITE,
                WorkflowStepKind.EXAM_PHOTO_RESIZE,
                WorkflowStepKind.IMAGE_COMPRESS_50KB,
            ),
            isPinnedToHome = true,
            isBuiltIn = true,
        ),
        CustomWorkflow(
            id = "wf_doc_pack",
            name = "Clean Document PDF Pack",
            description = "Strip EXIF → Convert to PDF → Compress → Watermark",
            steps = listOf(
                WorkflowStepKind.STRIP_EXIF,
                WorkflowStepKind.IMAGES_TO_PDF,
                WorkflowStepKind.PDF_COMPRESS,
                WorkflowStepKind.PDF_WATERMARK,
            ),
            isPinnedToHome = true,
            isBuiltIn = true,
        ),
        CustomWorkflow(
            id = "wf_social_safe",
            name = "Privacy-Safe Watermark",
            description = "Strip EXIF Metadata → Add Watermark → Compress",
            steps = listOf(
                WorkflowStepKind.STRIP_EXIF,
                WorkflowStepKind.IMAGE_WATERMARK,
                WorkflowStepKind.IMAGE_COMPRESS_50KB,
            ),
            isPinnedToHome = false,
            isBuiltIn = true,
        ),
    )

    fun encodeWorkflows(workflows: List<CustomWorkflow>): String {
        val arr = JSONArray()
        workflows.forEach { wf ->
            val obj = JSONObject().apply {
                put("id", wf.id)
                put("name", wf.name)
                put("description", wf.description)
                put("pinned", wf.isPinnedToHome)
                put("builtIn", wf.isBuiltIn)
                val stepArr = JSONArray()
                wf.steps.forEach { stepArr.put(it.id) }
                put("steps", stepArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeWorkflows(raw: String?): List<CustomWorkflow> {
        if (raw.isNullOrBlank()) return defaultWorkflows
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<CustomWorkflow>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                val stepArr = obj.optJSONArray("steps") ?: continue
                val steps = mutableListOf<WorkflowStepKind>()
                for (j in 0 until stepArr.length()) {
                    WorkflowStepKind.fromId(stepArr.optString(j))?.let { steps.add(it) }
                }
                if (steps.isEmpty()) continue
                list.add(
                    CustomWorkflow(
                        id = id,
                        name = name,
                        description = obj.optString("description").ifBlank {
                            steps.joinToString(" → ") { it.shortLabel }
                        },
                        steps = steps,
                        isPinnedToHome = obj.optBoolean("pinned", true),
                        isBuiltIn = obj.optBoolean("builtIn", false),
                    ),
                )
            }
            list.ifEmpty { defaultWorkflows }
        }.getOrDefault(defaultWorkflows)
    }
}
