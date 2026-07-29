package com.example.hobbymate.ui.hobby

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.hobbymate.R
import com.example.hobbymate.data.local.SelectedHobbyStore
import com.example.hobbymate.data.repository.UserDataRepository
import com.example.hobbymate.data.repository.CatalogRepository
import com.example.hobbymate.databinding.FragmentHobbyInfoBinding
import com.example.hobbymate.ui.common.renderHobbyIcon
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class HobbyInfoFragment : Fragment() {

    private var _binding: FragmentHobbyInfoBinding? = null
    private val binding get() = checkNotNull(_binding)

    @Inject
    lateinit var selectedHobbyStore: SelectedHobbyStore

    @Inject
    lateinit var userDataRepository: UserDataRepository
    @Inject
    lateinit var catalogRepository: CatalogRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHobbyInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.buttonBack.text = ""
        binding.buttonHome.text = ""
        binding.buttonBack.setOnClickListener { findNavController().navigateUp() }
        binding.buttonHome.setOnClickListener { navigateHome() }
        val hobbyId = arguments?.getString(ARG_HOBBY_ID) ?: DEFAULT_HOBBY_ID
        binding.buttonChooseHobby.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val hobby = catalogRepository.hobby(hobbyId) ?: return@launch
            binding.textHobbyIcon.renderHobbyIcon(hobby)
            binding.textHobbyName.text = hobby.name
            binding.textCostValue.text = hobby.estimatedCost
            binding.textPlaceValue.text = hobby.locations.firstOrNull().orEmpty()
            binding.textDifficultyValue.text = "난이도 ${hobby.difficulty}/5"
            binding.textSuppliesValue.text = hobby.supplies.joinToString(" · ")
            binding.buttonChooseHobby.isEnabled = true
            binding.buttonChooseHobby.setOnClickListener {
                binding.buttonChooseHobby.isEnabled = false
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching {
                        userDataRepository.markSelected(hobby.id)
                    }.onSuccess {
                        selectedHobbyStore.save(hobby.id)
                        findNavController().navigate(
                            R.id.action_hobbyInfoFragment_to_guideSetupFragment,
                            bundleOf(
                                ARG_HOBBY_ID to hobby.id,
                            ),
                        )
                    }.onFailure {
                        binding.buttonChooseHobby.isEnabled = true
                        Toast.makeText(
                            requireContext(),
                            "취미를 저장하지 못했어요. 다시 시도해 주세요.",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun navigateHome() {
        if (!findNavController().popBackStack(R.id.homeFragment, false)) {
            findNavController().navigate(R.id.homeFragment)
        }
    }

    private companion object {
        const val ARG_HOBBY_ID = "hobbyId"
        const val DEFAULT_HOBBY_ID = "climbing"
    }
}
