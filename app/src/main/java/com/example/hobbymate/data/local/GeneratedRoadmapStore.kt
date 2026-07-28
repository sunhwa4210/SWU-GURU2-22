package com.example.hobbymate.data.local

import android.content.Context
import com.example.hobbymate.model.GuidePlan
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeneratedRoadmapStore @Inject constructor(
    @ApplicationContext context: Context,
    private val gson: Gson,
) {
    private val preferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun save(plan: GuidePlan) {
        preferences.edit().putString(KEY_PLAN, gson.toJson(plan)).apply()
    }

    fun get(hobbyId: String): GuidePlan? {
        val json = preferences.getString(KEY_PLAN, null) ?: return null
        return runCatching { gson.fromJson(json, GuidePlan::class.java) }
            .getOrNull()
            ?.takeIf { it.hobbyId == hobbyId }
    }

    private companion object {
        const val PREFERENCES_NAME = "generated_roadmap"
        const val KEY_PLAN = "guide_plan"
    }
}
