package com.example.hobbymate.data.remote.openai.dto

data class GuideGenerationRequestDto(
    val model: String = "gpt-5.6-luna",
    val input: String,
    val text: ResponseTextConfigDto = ResponseTextConfigDto(),
)

data class ResponseTextConfigDto(
    val format: ResponseFormatDto = ResponseFormatDto(),
)

data class ResponseFormatDto(
    val type: String = "json_schema",
    val name: String = "weekly_roadmap",
    val strict: Boolean = true,
    val schema: Map<String, Any> = weeklyRoadmapSchema(),
)

private fun weeklyRoadmapSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "title" to mapOf("type" to "string"),
        "weeklyRoadmap" to mapOf(
            "type" to "array",
            "items" to mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "week" to mapOf("type" to "integer"),
                    "theme" to mapOf("type" to "string"),
                    "sessionsPerWeek" to mapOf("type" to "integer"),
                    "minutesPerSession" to mapOf("type" to "integer"),
                ),
                "required" to listOf(
                    "week",
                    "theme",
                    "sessionsPerWeek",
                    "minutesPerSession",
                ),
                "additionalProperties" to false,
            ),
        ),
    ),
    "required" to listOf("title", "weeklyRoadmap"),
    "additionalProperties" to false,
)
