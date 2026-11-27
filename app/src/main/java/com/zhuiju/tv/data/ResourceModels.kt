package com.zhuiju.tv.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
data class ResourcesResponse(
    val version: Int = 1,
    @SerialName("updated_at") val updatedAt: String = "",
    val resources: List<ResourceItem> = emptyList()
)

@Serializable
data class ResourceItem(
    val id: String,
    val name: String,
    val url: String,
    @SerialName("link_url") val linkUrl: String? = null,
    val category: String,
    val summary: String = "",
    @SerialName("summary_short") val summaryShort: String? = null,
    val tags: List<String> = emptyList(),
    val scores: ResourceScores = ResourceScores(),
    val featured: Boolean = false
)

@Serializable
data class ResourceScores(
    val more: Double = 3.0,
    val speed: Double = 3.0,
    val clean: Double = 3.0,
    val stable: Double = 3.0,
    val ease: Double = 3.0
) {
    val stars: Int
        get() = ((more + speed + clean + stable) / 4.0).roundToInt().coerceIn(1, 5)
}

@Serializable
data class AvailabilityResponse(
    val version: Int = 1,
    @SerialName("generated_at") val generatedAt: String = "",
    val results: List<AvailabilityResult> = emptyList()
)

@Serializable
data class AvailabilityResult(
    @SerialName("resource_id") val resourceId: String,
    val url: String = "",
    val status: String = "unknown",
    @SerialName("http_status") val httpStatus: Int? = null,
    @SerialName("final_url") val finalUrl: String? = null,
    @SerialName("response_ms") val responseMs: Long? = null,
    @SerialName("checked_at") val checkedAt: String? = null
)

data class OnlineVideoSite(
    val id: String,
    val name: String,
    val url: String,
    val summary: String,
    val tags: List<String>,
    val stars: Int,
    val cleanScore: Double,
    val status: String,
    val responseMs: Long?,
    val featured: Boolean
) {
    val isReachable: Boolean get() = status == "reachable"
    val isRestricted: Boolean get() = status == "restricted"
    val isUnreachable: Boolean get() = status == "unreachable"
    val needsProxy: Boolean
        get() = summary.contains("需梯子") || tags.any { it.contains("梯子") || it.contains("代理") }
}
