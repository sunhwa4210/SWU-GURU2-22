package com.example.hobbymate.ui.onboarding

import android.os.Bundle
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.findNavController
import androidx.lifecycle.lifecycleScope
import com.example.hobbymate.R
import com.example.hobbymate.data.repository.CatalogRepository
import com.example.hobbymate.data.repository.UserDataRepository
import com.example.hobbymate.databinding.FragmentOnboardingBinding
import com.example.hobbymate.model.PreferenceQuestion
import com.example.hobbymate.model.UserPreference
import com.google.android.material.card.MaterialCardView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class OnboardingFragment : Fragment() {
    @Inject
    lateinit var catalogRepository: CatalogRepository
    @Inject
    lateinit var userDataRepository: UserDataRepository

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = checkNotNull(_binding)
    private var currentQuestion = 0
    private var selectedAnswers = IntArray(QUESTION_COUNT) { NEUTRAL_OPTION_INDEX }
    private var isSaving = false

    private var questions: List<PreferenceQuestion> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        currentQuestion = savedInstanceState?.getInt(KEY_QUESTION_INDEX) ?: 0
        selectedAnswers = savedInstanceState
            ?.getIntArray(KEY_SELECTED_ANSWERS)
            ?: IntArray(QUESTION_COUNT) { NEUTRAL_OPTION_INDEX }
        viewLifecycleOwner.lifecycleScope.launch {
            questions = catalogRepository.questions()
            renderQuestion()
        }
        binding.buttonSkip.setOnClickListener {
            findNavController().navigate(
                R.id.action_onboardingFragment_to_hobbySelectFragment,
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_QUESTION_INDEX, currentQuestion)
        outState.putIntArray(KEY_SELECTED_ANSWERS, selectedAnswers)
        super.onSaveInstanceState(outState)
    }

    private fun renderQuestion() {
        if (questions.isEmpty()) return
        val question = questions[currentQuestion]
        binding.textQuestion.text = question.question
        binding.textStep.text = getString(
            R.string.step_format,
            currentQuestion + 1,
        )
        updateProgress()

        binding.optionsContainer.removeAllViews()
        question.options.forEachIndexed { index, option ->
            binding.optionsContainer.addView(createOptionCard(option.text, index))
        }
    }

    private fun createOptionCard(option: String, optionIndex: Int): View {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(18).toFloat()
            strokeWidth = dp(1)
            strokeColor = ContextCompat.getColor(requireContext(), R.color.outline)
            cardElevation = 0f
            setCardBackgroundColor(
                ContextCompat.getColor(requireContext(), R.color.surface),
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(64),
            ).apply {
                bottomMargin = dp(11)
            }
            isClickable = true
            isFocusable = true
        }

        val row = LinearLayout(requireContext()).apply {
            gravity = android.view.Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(21), 0, dp(18), 0)
        }
        val label = TextView(requireContext()).apply {
            text = option
            setTextColor(ContextCompat.getColor(requireContext(), R.color.on_background))
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val arrow = TextView(requireContext()).apply {
            text = "›"
            setTextColor(
                ContextCompat.getColor(requireContext(), R.color.on_surface_variant),
            )
            textSize = 22f
        }
        row.addView(label)
        row.addView(arrow)
        card.addView(row)
        card.setOnClickListener { moveNext(optionIndex) }
        return card
    }

    private fun moveNext(optionIndex: Int) {
        if (isSaving) return
        selectedAnswers[currentQuestion] = optionIndex
        if (currentQuestion == questions.lastIndex) {
            val selectedWeights = selectedAnswers.mapIndexed { index, selectedIndex ->
                questions[index].options[selectedIndex].weights
            }
            val preference = UserPreference(
                environment = selectedWeights[0].environment,
                social = (
                    selectedWeights[1].social * SOCIAL_PRIMARY_WEIGHT +
                        selectedWeights[4].social * SOCIAL_AUXILIARY_WEIGHT
                    ).coerceIn(-1.0, 1.0),
                physicalIntensity = selectedWeights[2].physicalIntensity,
                budget = selectedWeights[3].budget,
                structureCreativity = selectedWeights[4].structureCreativity,
            )
            isSaving = true
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching {
                    userDataRepository.saveOnboardingAnswers(
                        optionIndices = selectedAnswers.toList(),
                        tagScores = listOf(
                            selectedWeights[0].environment,
                            selectedWeights[1].social,
                            selectedWeights[2].physicalIntensity,
                            selectedWeights[3].budget,
                            selectedWeights[4].structureCreativity,
                        ),
                    )
                }.onSuccess {
                    findNavController().navigate(
                        R.id.action_onboardingFragment_to_hobbyRecommendFragment,
                        bundleOf(
                            ARG_ENVIRONMENT to preference.environment,
                            ARG_SOCIAL to preference.social,
                            ARG_PHYSICAL to preference.physicalIntensity,
                            ARG_BUDGET to preference.budget,
                            ARG_CREATIVITY to preference.structureCreativity,
                        ),
                    )
                }.onFailure {
                    isSaving = false
                    Toast.makeText(
                        requireContext(),
                        "온보딩 결과를 저장하지 못했어요. 다시 시도해 주세요.",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        } else {
            currentQuestion += 1
            renderQuestion()
        }
    }

    private fun updateProgress() {
        val segments = listOf(
            binding.progressOne,
            binding.progressTwo,
            binding.progressThree,
            binding.progressFour,
            binding.progressFive,
        )
        segments.forEachIndexed { index, segment ->
            segment.background = ContextCompat.getDrawable(
                requireContext(),
                if (index <= currentQuestion) {
                    R.drawable.bg_progress_active
                } else {
                    R.drawable.bg_progress_track
                },
            )
            segment.layoutParams = (segment.layoutParams as LinearLayout.LayoutParams).apply {
                width = dp(if (index <= currentQuestion) 25 else 10)
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val KEY_QUESTION_INDEX = "question_index"
        const val KEY_SELECTED_ANSWERS = "selected_answers"
        const val ARG_ENVIRONMENT = "preferenceEnvironment"
        const val ARG_SOCIAL = "preferenceSocial"
        const val ARG_PHYSICAL = "preferencePhysical"
        const val ARG_BUDGET = "preferenceBudget"
        const val ARG_CREATIVITY = "preferenceCreativity"
        const val QUESTION_COUNT = 5
        const val NEUTRAL_OPTION_INDEX = 2
        const val SOCIAL_PRIMARY_WEIGHT = 0.8
        const val SOCIAL_AUXILIARY_WEIGHT = 0.2
    }
}
