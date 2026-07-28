package com.example.hobbymate.data.remote.openai.dto

data class GuideGenerationResponseDto(
    val id: String = "",
    val output: List<ResponseOutputItemDto> = emptyList(),
) {
    fun outputText(): String = output
        .flatMap { it.content }
        .firstOrNull { it.type == "output_text" }
        ?.text
        .orEmpty()
}

data class ResponseOutputItemDto(
    val content: List<ResponseContentDto> = emptyList(),
)

data class ResponseContentDto(
    val type: String = "",
    val text: String = "",
)
