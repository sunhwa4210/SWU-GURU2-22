package com.example.hobbymate.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.hobbymate.data.local.HobbyMateDatabase
import com.example.hobbymate.data.local.dao.HobbyDao
import com.example.hobbymate.data.local.dao.UserDataDao
import com.example.hobbymate.data.local.entity.CategoryEntity
import com.example.hobbymate.data.local.entity.HobbyEntity
import com.example.hobbymate.data.local.entity.QuestionEntity
import com.example.hobbymate.data.local.entity.QuestionOptionEntity
import com.example.hobbymate.model.Hobby
import com.example.hobbymate.model.PreferenceOption
import com.example.hobbymate.model.PreferenceQuestion
import com.example.hobbymate.model.UserPreference
import com.example.hobbymate.model.fallbackHobby
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: HobbyMateDatabase,
    private val hobbyDao: HobbyDao,
    private val userDataDao: UserDataDao,
) {
    private val seedMutex = Mutex()

    suspend fun questions(): List<PreferenceQuestion> {
        ensureSeeded()
        val options = userDataDao.getQuestionOptions().groupBy { it.questionId }
        return userDataDao.getQuestions().map { question ->
            PreferenceQuestion(
                id = question.id,
                question = question.questionText,
                options = options[question.id].orEmpty().map { option ->
                    PreferenceOption(
                        id = "${question.id}-${option.optionIndex}",
                        text = option.optionText,
                        weights = weightsFor(
                            axis = question.axis,
                            score = option.tagScore,
                            socialAdjustment = option.socialAdjustment,
                        ),
                    )
                },
            )
        }
    }

    suspend fun hobbies(): List<Hobby> {
        ensureSeeded()
        return hobbyDao.getAll().map { it.toModel() }
    }

    suspend fun categories(): List<String> {
        ensureSeeded()
        return hobbyDao.getCategories().map(CategoryEntity::name)
    }

    suspend fun hobby(id: String): Hobby? {
        if (id.isBlank()) return null
        ensureSeeded()
        return hobbyDao.findById(id)?.toModel() ?: fallbackHobby(id)
    }

    suspend fun ensureSeeded() = seedMutex.withLock {
        val storedQuestions = userDataDao.getQuestions()
        if (hobbyDao.count() == EXPECTED_HOBBY_COUNT &&
            storedQuestions.size == EXPECTED_QUESTION_COUNT &&
            storedQuestions.firstOrNull()?.questionText == FIRST_QUESTION_TEXT
        ) {
            return@withLock
        }
        val rows = context.assets.open(HOBBY_ASSET).bufferedReader().use { reader ->
            reader.readLines().drop(1).filter(String::isNotBlank).map(::parseCsvLine)
        }
        val categories = rows.map { it[CATEGORY] }.distinct().mapIndexed { index, name ->
            CategoryEntity(
                id = "category_${index + 1}",
                name = name,
                displayOrder = index,
            )
        }
        val hobbies = rows.map { columns ->
            HobbyEntity(
                id = hobbyId(columns[ID], columns[NAME]),
                name = columns[NAME],
                category = columns[CATEGORY],
                description = columns[DESCRIPTION],
                estimatedCost = formatCost(columns[COST_MIN], columns[COST_MAX]),
                difficulty = columns[DIFFICULTY].toIntOrNull() ?: 1,
                supplies = jsonListToPipe(columns[EQUIPMENT]),
                environmentScore = columns[ENVIRONMENT].toDouble(),
                socialScore = columns[SOCIAL].toDouble(),
                physicalScore = columns[PHYSICAL].toDouble(),
                budgetScore = columns[BUDGET].toDouble(),
                creativityScore = columns[CREATIVITY].toDouble(),
                costMin = columns[COST_MIN].toIntOrNull() ?: 0,
                costMax = columns[COST_MAX].toIntOrNull() ?: 0,
                costTier = columns[COST_TIER],
                locations = jsonListToPipe(columns[LOCATIONS]),
                targetTags = jsonListToPipe(columns[TARGET_TAGS]),
                hasOutput = columns[HAS_OUTPUT].equals("true", ignoreCase = true),
                outputType = columns.getOrElse(OUTPUT_TYPE) { "" },
            )
        }
        database.withTransaction {
            hobbyDao.deleteAll()
            hobbyDao.deleteAllCategories()
            userDataDao.deleteQuestionOptions()
            userDataDao.deleteQuestions()
            hobbyDao.upsertCategories(categories)
            hobbyDao.upsertAll(hobbies)
            userDataDao.upsertQuestions(questionSeeds)
            userDataDao.upsertQuestionOptions(optionSeeds)
        }
    }

    private fun HobbyEntity.toModel(): Hobby = Hobby(
        id = id,
        name = name,
        categoryLabel = category,
        description = description,
        estimatedCost = estimatedCost,
        difficulty = difficulty,
        supplies = supplies.split("|").filter(String::isNotBlank),
        locations = locations.split("|").filter(String::isNotBlank),
        targetTags = targetTags.split("|").filter(String::isNotBlank),
        preferenceVector = UserPreference(
            environment = environmentScore,
            social = socialScore,
            physicalIntensity = physicalScore,
            budget = budgetScore,
            structureCreativity = creativityScore,
        ),
    )

    private fun weightsFor(
        axis: String,
        score: Double,
        socialAdjustment: Double,
    ): UserPreference = when (axis) {
        "환경" -> UserPreference(environment = score)
        "사회성" -> UserPreference(social = score)
        "신체강도" -> UserPreference(physicalIntensity = score)
        "예산" -> UserPreference(budget = score)
        else -> UserPreference(
            social = socialAdjustment,
            structureCreativity = score,
        )
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                    current.append('"')
                    index += 1
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(char)
            }
            index += 1
        }
        result += current.toString()
        return result
    }

    private fun jsonListToPipe(value: String): String = value
        .removePrefix("[")
        .removeSuffix("]")
        .split(",")
        .map { it.trim().trim('"') }
        .filter(String::isNotBlank)
        .joinToString("|")

    private fun formatCost(min: String, max: String): String {
        val minWon = (min.toIntOrNull() ?: 0) / 10_000
        val maxWon = (max.toIntOrNull() ?: 0) / 10_000
        return "${minWon}~${maxWon}만원"
    }

    private fun hobbyId(csvId: String, name: String): String =
        knownIds[name] ?: "hobby_$csvId"

    private companion object {
        const val HOBBY_ASSET = "hobby_dataset.csv"
        const val EXPECTED_HOBBY_COUNT = 39
        const val EXPECTED_QUESTION_COUNT = 5
        const val FIRST_QUESTION_TEXT = "어디서 활동할 때가 좋나요?"
        const val ID = 0
        const val CATEGORY = 1
        const val NAME = 2
        const val DESCRIPTION = 3
        const val ENVIRONMENT = 4
        const val SOCIAL = 5
        const val PHYSICAL = 6
        const val BUDGET = 7
        const val CREATIVITY = 8
        const val COST_MIN = 9
        const val COST_MAX = 10
        const val COST_TIER = 11
        const val DIFFICULTY = 12
        const val EQUIPMENT = 13
        const val LOCATIONS = 14
        const val TARGET_TAGS = 15
        const val HAS_OUTPUT = 16
        const val OUTPUT_TYPE = 17

        val knownIds = mapOf(
            "러닝" to "running", "헬스" to "fitness", "필라테스" to "pilates",
            "요가" to "yoga", "수영" to "swimming", "클라이밍" to "climbing",
            "기타" to "guitar", "드럼" to "drums", "피아노" to "piano",
            "뜨개질" to "knitting", "캘리그래피" to "calligraphy",
            "드로잉" to "drawing", "도자기" to "pottery",
            "식물키우기" to "gardening", "베이킹" to "baking",
        )

        val questionSeeds = listOf(
            QuestionEntity(1, "어디서 활동할 때가 좋나요?", "환경"),
            QuestionEntity(2, "함께 할까요, 혼자 할까요?", "사회성"),
            QuestionEntity(3, "몸은 얼마나 움직이고 싶어요?", "신체강도"),
            QuestionEntity(4, "비용은 어느 정도 괜찮아요?", "예산"),
            QuestionEntity(5, "어떻게 배우는 게 편해요?", "구조창의"),
        )

        val optionLabels = listOf(
            listOf(
                "무조건 실내가 좋아요",
                "실내가 조금 더 편해요",
                "상관없어요",
                "야외가 조금 더 좋아요",
                "무조건 밖에서 하고 싶어요",
            ),
            listOf(
                "완전히 혼자가 좋아요",
                "혼자가 좀 더 편해요",
                "상관없어요",
                "같이 하는 게 좋아요",
                "무조건 사람들이랑 같이요",
            ),
            listOf(
                "거의 안 움직이고 싶어요",
                "가볍게 움직이는 정도요",
                "적당히 움직이고 싶어요",
                "활발하게 움직이고 싶어요",
                "땀 흠뻑 흘리고 싶어요",
            ),
            listOf(
                "최소한만 쓰고 싶어요",
                "저렴하면 좋겠어요",
                "상관없어요",
                "어느 정도는 투자할 수 있어요",
                "비용은 신경 안 써요",
            ),
            listOf(
                "정해진 순서대로 차근차근이요",
                "커리큘럼은 있되 유연하게요",
                "상관없어요",
                "자유롭게 창작 위주로요",
                "완전히 제 마음대로요",
            ),
        )
        val scores = listOf(-1.0, -0.5, 0.0, 0.5, 1.0)
        val optionSeeds = optionLabels.flatMapIndexed { questionIndex, labels ->
            labels.mapIndexed { optionIndex, label ->
                QuestionOptionEntity(
                    questionId = questionIndex + 1,
                    optionIndex = optionIndex,
                    optionText = label,
                    tagScore = scores[optionIndex],
                    socialAdjustment = when {
                        questionIndex == 4 && optionIndex == 0 -> -0.3
                        questionIndex == 4 && optionIndex == 4 -> 0.2
                        else -> 0.0
                    },
                )
            }
        }
    }
}
