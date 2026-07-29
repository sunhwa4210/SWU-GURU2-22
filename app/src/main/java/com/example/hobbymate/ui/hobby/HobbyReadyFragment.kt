package com.example.hobbymate.ui.hobby

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.lifecycle.lifecycleScope
import com.example.hobbymate.R
import com.example.hobbymate.data.local.SelectedHobbyStore
import com.example.hobbymate.databinding.FragmentHobbyReadyBinding
import com.example.hobbymate.data.repository.CatalogRepository
import com.example.hobbymate.model.Hobby
import com.example.hobbymate.ui.common.renderHobbyIcon
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HobbyReadyFragment : Fragment() {

    private var _binding: FragmentHobbyReadyBinding? = null
    private val binding get() = checkNotNull(_binding)

    @Inject
    lateinit var selectedHobbyStore: SelectedHobbyStore
    @Inject
    lateinit var catalogRepository: CatalogRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHobbyReadyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val selectedIds = arguments
            ?.getStringArray(ARG_HOBBY_IDS)
            ?.toList()
            .orEmpty()
            .ifEmpty { selectedHobbyStore.getAll() }
        viewLifecycleOwner.lifecycleScope.launch {
            val selected = catalogRepository.hobbies().filter { it.id in selectedIds }
            renderSelectedHobbies(selected)
        }
        binding.buttonCreateGuide.setOnClickListener {
            findNavController().navigate(
                R.id.action_hobbyReadyFragment_to_homeFragment,
            )
        }
    }

    private fun renderSelectedHobbies(hobbies: List<Hobby>) {
        binding.selectedHobbyContainer.removeAllViews()
        hobbies.forEachIndexed { index, hobby ->
            binding.selectedHobbyContainer.addView(
                LinearLayout(requireContext()).apply {
                    gravity = android.view.Gravity.CENTER
                    orientation = LinearLayout.HORIZONTAL
                    setBackgroundResource(R.drawable.bg_input)
                    setPadding(dp(7), dp(5), dp(18), dp(5))
                    layoutParams = ViewGroup.MarginLayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        dp(54),
                    ).apply {
                        topMargin = if (index == 0) 0 else dp(8)
                    }
                    addView(
                        TextView(requireContext()).apply {
                            gravity = android.view.Gravity.CENTER
                            textSize = 20f
                            renderHobbyIcon(hobby)
                        },
                        LinearLayout.LayoutParams(dp(42), dp(42)),
                    )
                    addView(
                        TextView(requireContext()).apply {
                            text = hobby.name
                            setTextColor(
                                ContextCompat.getColor(
                                    requireContext(),
                                    R.color.on_background,
                                ),
                            )
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                        },
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ).apply {
                            marginStart = dp(12)
                        },
                    )
                },
            )
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val ARG_HOBBY_IDS = "hobbyIds"
    }
}
