package com.ae.apps.randomcontact.fragments

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.ae.apps.lib.common.utils.showInfoDialog
import com.ae.apps.randomcontact.R
import com.ae.apps.randomcontact.databinding.FragmentAboutBinding
import com.ae.apps.randomcontact.utils.showWebPage

/**
 * A About [Fragment] which displays meta information.
 */
class AboutFragment : Fragment(R.layout.fragment_about) {

    companion object {
        fun newInstance() = AboutFragment()
    }

    private lateinit var binding: FragmentAboutBinding

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentAboutBinding.bind(view)
        setupViews()
    }

    private fun setupViews() {
        binding.viewSourceCode.setOnClickListener {
            requireActivity().showWebPage(getString(R.string.github_source_url))
        }

        binding.viewLicense.setOnClickListener {
            requireActivity().showInfoDialog(R.string.action_license, R.string.str_license)
        }

        binding.viewPrivacyPolicy.setOnClickListener {
            requireActivity().showWebPage(getString(R.string.privacy_policy_url))
        }
    }

}