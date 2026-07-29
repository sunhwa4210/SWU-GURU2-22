package com.example.hobbymate.ui.hobby

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import android.graphics.Typeface
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.core.view.children
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.hobbymate.R
import com.example.hobbymate.data.local.SelectedHobbyStore
import com.example.hobbymate.databinding.FragmentHobbySelectBinding
import com.example.hobbymate.data.repository.CatalogRepository
import com.example.hobbymate.data.repository.UserDataRepository
import com.example.hobbymate.model.Hobby
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HobbySelectFragment : Fragment() {

    private var _binding: FragmentHobbySelectBinding? = null
    private val binding get() = checkNotNull(_binding)

    @Inject
    lateinit var selectedHobbyStore: SelectedHobbyStore
    @Inject
    lateinit var catalogRepository: CatalogRepository
    @Inject
    lateinit var userDataRepository: UserDataRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHobbySelectBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.buttonSelectHobby.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val hobbies = catalogRepository.hobbies()
            val categories = catalogRepository.categories()
            val groups = renderCategories(categories, hobbies)
            updateSelectedCount(groups)
            binding.buttonSelectHobby.setOnClickListener {
                val selectedIds = selectedIds(groups)
                binding.buttonSelectHobby.isEnabled = false
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching {
                        userDataRepository.markSelected(selectedIds)
                    }.onSuccess {
                        selectedHobbyStore.saveAll(selectedIds)
                        findNavController().navigate(
                            R.id.action_hobbySelectFragment_to_hobbyReadyFragment,
                            bundleOf(ARG_HOBBY_IDS to selectedIds.toTypedArray()),
                        )
                    }.onFailure {
                        binding.buttonSelectHobby.isEnabled = true
                        Toast.makeText(
                            requireContext(),
                            "선택한 취미를 저장하지 못했어요. 다시 시도해 주세요.",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    private fun renderCategories(
        categories: List<String>,
        hobbies: List<Hobby>,
    ): List<ChipGroup> {
        val container = binding.categoryContainer
        if (container.childCount > STATIC_HEADER_COUNT) {
            container.removeViews(
                STATIC_HEADER_COUNT,
                container.childCount - STATIC_HEADER_COUNT,
            )
        }
        val savedSelections = selectedHobbyStore.getAll().toSet()
        return categories.map { category ->
            val title = TextView(requireContext()).apply {
                text = category.replace("/", " / ")
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(resources.getColor(R.color.on_surface_variant, null))
                layoutParams = ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(26) }
            }
            val group = ChipGroup(requireContext()).apply {
                isSingleSelection = false
                isSingleLine = false
                chipSpacingHorizontal = dp(7)
                chipSpacingVertical = dp(7)
                layoutParams = ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(8) }
            }
            hobbies.filter { it.categoryLabel == category }.forEach { hobby ->
                val chip = layoutInflater.inflate(
                    R.layout.item_hobby_filter_chip,
                    group,
                    false,
                ) as Chip
                group.addView(chip.apply {
                    text = hobby.name
                    tag = hobby.id
                    isCheckable = true
                    isChecked = hobby.id in savedSelections
                    setOnCheckedChangeListener { _, _ ->
                        updateSelectedCount(
                            container.children.filterIsInstance<ChipGroup>().toList(),
                        )
                    }
                })
            }
            container.addView(title)
            container.addView(group)
            group
        }
    }

    private fun selectedIds(groups: List<ChipGroup>): List<String> =
        groups.flatMap { group ->
            group.children
                .filterIsInstance<Chip>()
                .filter(Chip::isChecked)
                .map { it.tag.toString() }
                .toList()
        }.distinct()

    private fun updateSelectedCount(groups: List<ChipGroup>) {
        val count = groups.sumOf { group ->
            group.children.filterIsInstance<Chip>().count { it.isChecked }
        }
        binding.textSelectedCount.text = getString(R.string.selected_count, count)
        binding.buttonSelectHobby.isEnabled = count > 0
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val ARG_HOBBY_IDS = "hobbyIds"
        const val STATIC_HEADER_COUNT = 2
    }
}
