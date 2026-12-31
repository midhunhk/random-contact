package com.ae.apps.randomcontact.fragments

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ae.apps.lib.common.utils.showInfoDialog
import com.ae.apps.randomcontact.R
import com.ae.apps.randomcontact.databinding.FragmentAboutBinding
import com.ae.apps.randomcontact.support.SupportViewModel
import com.ae.apps.randomcontact.utils.showWebPage
import kotlinx.coroutines.launch

/**
 * A About [Fragment] which displays meta information.
 */
class AboutFragment : Fragment(R.layout.fragment_about) {

    companion object {
        fun newInstance() = AboutFragment()
    }

    private lateinit var binding: FragmentAboutBinding
    private val supportViewModel: SupportViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentAboutBinding.bind(view)
        setupViews()
        setupTipJar()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // A message stays until the user leaves the tab, but not when the screen only rotates
        if (!requireActivity().isChangingConfigurations) {
            supportViewModel.tipJar.clearMessage()
        }
    }

    /** Shows the tip jar only when it has something to offer or to say, for example not without Google Play */
    private fun setupTipJar() {
        val tipJar = supportViewModel.tipJar
        binding.tipJarCard.tipJar.bind(tipJar, viewLifecycleOwner)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Try again if there were no tips last time, for example because the phone was offline
                if (tipJar.state.value.run { !loading && tips.isEmpty() }) tipJar.loadTips()

                tipJar.state.collect { state ->
                    binding.tipJarCard.root.isVisible = state.tips.isNotEmpty() || null != state.message
                }
            }
        }
    }

    private fun setupViews() {
        val context = requireContext()
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        binding.header.appVersion.text = getString(R.string.app_version, version, getString(R.string.app_codename))

        binding.links.viewWhatsNew.setOnClickListener {
            requireActivity().showWebPage(getString(R.string.blog_url))
        }

        binding.links.viewSourceCode.setOnClickListener {
            requireActivity().showWebPage(getString(R.string.github_source_url))
        }

        binding.links.viewLicense.setOnClickListener {
            requireActivity().showInfoDialog(R.string.action_license, R.string.str_license)
        }

        binding.links.viewPrivacyPolicy.setOnClickListener {
            requireActivity().showWebPage(getString(R.string.privacy_policy_url))
        }
    }

}