package com.example.hobbymate.ui.guide

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.hobbymate.R
import com.example.hobbymate.data.local.ActiveGuideStore
import com.example.hobbymate.data.local.SelectedHobbyStore
import com.example.hobbymate.data.repository.UserDataRepository
import com.example.hobbymate.databinding.FragmentRoadmapBinding
import com.example.hobbymate.databinding.ItemRoadmapWeekBinding
import com.example.hobbymate.logic.GuideProgressCalculator
import com.example.hobbymate.logic.RoadmapCurriculum
import com.example.hobbymate.model.ActiveGuideConfig
import com.example.hobbymate.model.DailyReview
import com.example.hobbymate.model.DailySession
import com.example.hobbymate.model.GuidePlan
import com.example.hobbymate.model.Hobby
import com.example.hobbymate.model.fallbackHobby
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RoadmapFragment : Fragment() {

    private var _binding: FragmentRoadmapBinding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel by viewModels<RoadmapViewModel>()

    @Inject
    lateinit var activeGuideStore: ActiveGuideStore

    @Inject
    lateinit var selectedHobbyStore: SelectedHobbyStore

    @Inject
    lateinit var userDataRepository: UserDataRepository

    private lateinit var guide: ActiveGuideConfig
    private var hobby: Hobby = fallbackHobby(DEFAULT_HOBBY_ID)
    private var currentWeek = 1
    private var generatedPlan: GuidePlan? = null
    private var reviews: List<DailyReview> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentRoadmapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.buttonBack.text = ""
        binding.buttonHome.text = ""
        guide = guideFromArguments()
        binding.textRoadmapGoal.text = guide.goal
        binding.textRoadmapTags.text = getString(
            R.string.roadmap_tags_format,
            guide.levelLabel,
            guide.durationWeeks,
            guide.minutesPerSession,
            guide.sessionsPerWeek,
        )
        binding.buttonBack.setOnClickListener { findNavController().navigateUp() }
        binding.buttonHome.setOnClickListener { navigateHome() }
        binding.buttonOpenWeek.setOnClickListener { openCurrentWeek() }
        binding.buttonDeleteHobby.setOnClickListener { confirmDeleteHobby() }
        observeProgress()
        viewModel.observe(guide.hobbyId)
    }

    private fun observeProgress() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    generatedPlan = state.guidePlan
                    reviews = state.reviews
                    hobby = state.hobby ?: fallbackHobby(guide.hobbyId)
                    val progress = GuideProgressCalculator.calculate(
                        reviews = reviews,
                        durationWeeks = guide.durationWeeks,
                        sessionsPerWeek = guide.sessionsPerWeek,
                    )
                    currentWeek = progress.currentWeek
                    binding.textRoadmapProgress.text = getString(
                        R.string.roadmap_progress_format,
                        progress.completedWeeks,
                        guide.durationWeeks,
                    )
                    binding.roadmapProgress.setProgressCompat(
                        progress.overallPercent,
                        true,
                    )
                    binding.buttonOpenWeek.text =
                        "${currentWeek}주차 활동 시작하기"
                    renderWeeks()
                }
            }
        }
    }

    private fun renderWeeks() {
        val completedByWeek = reviews
            .filter(::isCompleted)
            .groupingBy(DailyReview::weekNumber)
            .eachCount()
        binding.weekContainer.removeAllViews()

        (1..guide.durationWeeks).forEach { weekNumber ->
            val completedSessions = completedByWeek[weekNumber] ?: 0
            val isWeekCompleted = completedSessions >= guide.sessionsPerWeek
            val isCurrent = weekNumber == currentWeek
            val storedWeek = generatedPlan?.weeks
                ?.firstOrNull { it.weekNumber == weekNumber }
            val theme = storedWeek?.theme?.takeIf(String::isNotBlank)
                ?: RoadmapCurriculum.theme(
                    hobbyName = hobby.name,
                    goal = guide.goal,
                    weekNumber = weekNumber,
                    totalWeeks = guide.durationWeeks,
                )
            val sessions = storedWeek?.sessions.orEmpty()
                .ifEmpty { fallbackSessions(theme) }
            val canOpen = weekNumber <= currentWeek
            val item = ItemRoadmapWeekBinding.inflate(
                layoutInflater,
                binding.weekContainer,
                false,
            )

            item.textWeekBadge.text =
                if (isWeekCompleted) "✓" else weekNumber.toString()
            item.textWeekTitle.text = getString(
                R.string.roadmap_week_title_format,
                weekNumber,
                theme,
            )
            item.textWeekStatus.text = getString(
                when {
                    isWeekCompleted -> R.string.completed
                    isCurrent -> R.string.in_progress
                    else -> R.string.scheduled
                },
            )
            item.weekCard.setBackgroundResource(
                when {
                    isWeekCompleted -> R.drawable.bg_card_success
                    isCurrent -> R.drawable.bg_card_selected
                    else -> R.drawable.bg_card
                },
            )
            item.textWeekBadge.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    requireContext(),
                    when {
                        isWeekCompleted -> R.color.success
                        isCurrent -> R.color.primary
                        else -> R.color.surface
                    },
                ),
            )
            item.weekSessionContainer.isVisible = canOpen
            item.buttonWeeklyReview.isVisible = canOpen
            sessions.forEach { session ->
                val review = reviews.firstOrNull { it.sessionId == session.id }
                item.weekSessionContainer.addView(
                    createDayButton(
                        weekNumber = weekNumber,
                        theme = theme,
                        session = session,
                        review = review,
                    ),
                )
            }
            item.buttonWeeklyReview.setOnClickListener {
                openWeeklyReview(weekNumber)
            }
            if (isCurrent) {
                item.weekCard.setOnClickListener { openCurrentWeek() }
            }
            binding.weekContainer.addView(item.root)
        }
    }

    private fun createDayButton(
        weekNumber: Int,
        theme: String,
        session: DailySession,
        review: DailyReview?,
    ): MaterialButton {
        val completed = review?.let(::isCompleted) == true
        return MaterialButton(
            requireContext(),
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle,
        ).apply {
            text = "${if (completed) "✓" else "○"}  Day ${session.dayNumber}  ${session.title}"
            isAllCaps = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setOnClickListener {
                if (completed) {
                    openDailyReview(checkNotNull(review))
                } else {
                    openDay(weekNumber, theme, session.id, session.dayNumber)
                }
            }
        }
    }

    private fun fallbackSessions(theme: String): List<DailySession> =
        (1..guide.sessionsPerWeek).map { day ->
            DailySession(
                dayNumber = day,
                title = RoadmapCurriculum.sessionTitle(theme, day),
                description = "",
                estimatedMinutes = guide.minutesPerSession,
                checklist = emptyList(),
            )
        }

    private fun openCurrentWeek() {
        val week = generatedPlan?.weeks
            ?.firstOrNull { it.weekNumber == currentWeek }
        val session = week?.sessions
            ?.firstOrNull { candidate ->
                reviews.none { it.sessionId == candidate.id && isCompleted(it) }
            }
            ?: week?.sessions?.firstOrNull()
        openDay(
            weekNumber = currentWeek,
            theme = week?.theme.orEmpty(),
            sessionId = session?.id ?: 0L,
            dayNumber = session?.dayNumber ?: 1,
        )
    }

    private fun openDay(
        weekNumber: Int,
        theme: String,
        sessionId: Long,
        dayNumber: Int,
    ) {
        findNavController().navigate(
            R.id.action_roadmapFragment_to_sessionListFragment,
            bundleOf(
                ARG_HOBBY_ID to guide.hobbyId,
                ARG_HOBBY_GOAL to guide.goal,
                ARG_WEEK_NUMBER to weekNumber,
                ARG_WEEK_THEME to theme,
                ARG_SESSIONS_PER_WEEK to guide.sessionsPerWeek,
                ARG_SESSION_ID to sessionId,
                ARG_DAY_NUMBER to dayNumber,
            ),
        )
    }

    private fun openDailyReview(review: DailyReview) {
        findNavController().navigate(
            R.id.dailyReviewFragment,
            bundleOf(
                ARG_SESSION_ID to review.sessionId,
                ARG_HOBBY_ID to review.hobbyId,
                ARG_WEEK_NUMBER to review.weekNumber,
                ARG_SESSIONS_PER_WEEK to guide.sessionsPerWeek,
                "reviewTitle" to review.title,
                "actualMinutes" to review.actualMinutes,
                "completedSteps" to review.completedSteps,
                "totalSteps" to review.totalSteps,
                "currentStage" to review.currentStage,
                "note" to review.note,
                "hardPart" to review.hardPart,
                "satisfaction" to review.satisfaction,
                "imageUri" to review.imageUri,
            ),
        )
    }

    private fun openWeeklyReview(weekNumber: Int) {
        findNavController().navigate(
            R.id.weeklyReviewFragment,
            bundleOf(
                ARG_HOBBY_ID to guide.hobbyId,
                ARG_WEEK_NUMBER to weekNumber,
                ARG_SESSIONS_PER_WEEK to guide.sessionsPerWeek,
            ),
        )
    }

    private fun navigateHome() {
        if (!findNavController().popBackStack(R.id.homeFragment, false)) {
            findNavController().navigate(R.id.homeFragment)
        }
    }

    private fun confirmDeleteHobby() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("${hobby.name} 취미 삭제")
            .setMessage("저장된 로드맵과 리뷰를 포함한 이 취미의 기록을 삭제할까요?")
            .setNegativeButton("취소", null)
            .setPositiveButton("삭제") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    userDataRepository.deleteHobby(guide.hobbyId)
                    selectedHobbyStore.remove(guide.hobbyId)
                    activeGuideStore.remove(guide.hobbyId)
                    navigateHome()
                }
            }
            .show()
    }

    private fun isCompleted(review: DailyReview): Boolean =
        review.totalSteps > 0 && review.completedSteps >= review.totalSteps

    private fun guideFromArguments(): ActiveGuideConfig {
        val stored = activeGuideStore.get()
        val hobbyId = arguments?.getString(ARG_HOBBY_ID)
            .orEmpty()
            .ifBlank { stored?.hobbyId ?: DEFAULT_HOBBY_ID }
        return ActiveGuideConfig(
            hobbyId = hobbyId,
            level = arguments?.getString(ARG_LEVEL)
                .orEmpty()
                .ifBlank { stored?.level ?: "first" },
            levelLabel = arguments?.getString(ARG_LEVEL_LABEL)
                .orEmpty()
                .ifBlank { stored?.levelLabel ?: getString(R.string.level_first) },
            goal = arguments?.getString(ARG_GOAL)
                .orEmpty()
                .ifBlank {
                    stored?.goal ?: DEFAULT_GOAL
                },
            durationWeeks = (
                arguments?.getInt(ARG_DURATION_WEEKS, stored?.durationWeeks ?: 12)
                    ?: stored?.durationWeeks
                    ?: 12
                ).coerceAtLeast(1),
            minutesPerSession = (
                arguments?.getInt(
                    ARG_MINUTES_PER_SESSION,
                    stored?.minutesPerSession ?: 30,
                )
                    ?: stored?.minutesPerSession
                    ?: 30
                ).coerceAtLeast(1),
            sessionsPerWeek = (
                arguments?.getInt(
                    ARG_SESSIONS_PER_WEEK,
                    stored?.sessionsPerWeek ?: 5,
                )
                    ?: stored?.sessionsPerWeek
                    ?: 5
                ).coerceAtLeast(1),
            createdAt = stored?.createdAt ?: System.currentTimeMillis(),
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val ARG_HOBBY_ID = "hobbyId"
        const val ARG_LEVEL = "level"
        const val ARG_LEVEL_LABEL = "levelLabel"
        const val ARG_GOAL = "goal"
        const val ARG_HOBBY_GOAL = "hobbyGoal"
        const val ARG_DURATION_WEEKS = "durationWeeks"
        const val ARG_MINUTES_PER_SESSION = "minutesPerSession"
        const val ARG_SESSIONS_PER_WEEK = "sessionsPerWeek"
        const val ARG_WEEK_NUMBER = "weekNumber"
        const val ARG_WEEK_THEME = "weekTheme"
        const val ARG_SESSION_ID = "sessionId"
        const val ARG_DAY_NUMBER = "dayNumber"
        const val DEFAULT_HOBBY_ID = "climbing"
        const val DEFAULT_GOAL = "기초부터 차근차근 익히기"
    }
}
