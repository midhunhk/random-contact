package com.ae.apps.randomcontact.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.common.utils.isPackageInstalled
import com.ae.apps.lib.common.utils.showContact
import com.ae.apps.randomcontact.R
import com.ae.apps.randomcontact.adapters.ContactDetailsRecyclerAdapter
import com.ae.apps.randomcontact.contacts.RandomContactProvider
import com.ae.apps.randomcontact.contacts.RandomContactResult
import com.ae.apps.randomcontact.databinding.FragmentRandomContactBinding
import com.ae.apps.randomcontact.utils.PACKAGE_NAME_WHATSAPP
import com.ae.apps.randomcontact.utils.showIfFailed
import com.ae.apps.randomcontact.utils.showShortToast
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * RandomContactFragment
 * This fragment is responsible for showing the random contact details
 */
class RandomContactFragment : Fragment() {

    private lateinit var binding: FragmentRandomContactBinding
    private lateinit var recyclerAdapter: ContactDetailsRecyclerAdapter
    private var currentContact: ContactInfo? = null
    private var loadingJob: Job? = null

    companion object {

        @JvmStatic
        fun newInstance(): RandomContactFragment {
            return RandomContactFragment()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentRandomContactBinding.inflate(inflater, container, false)

        setupRecyclerView()
        setupViews()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showRandomContact()
    }

    private fun setupViews() {
        binding.btnRefresh.setOnClickListener {
            showRandomContact()
        }
        binding.btnAddressBook.setOnClickListener {
            val contactId = currentContact?.id?.toLongOrNull() ?: return@setOnClickListener
            requireContext().showShortToast(R.string.str_opening_contact)
            requireActivity().let { it.showIfFailed(it.showContact(contactId)) }
        }
    }

    private fun setupRecyclerView() {
        recyclerAdapter = ContactDetailsRecyclerAdapter(
            items = emptyList(),
            context = requireContext(),
            layoutResourceId = R.layout.contact_info_item,
            enableWhatsAppIntegration = requireContext().isPackageInstalled(PACKAGE_NAME_WHATSAPP)
        )

        // We don't need the EmptyRecyclerView because we filter out any contacts that don't have any contact method
        val recyclerView: RecyclerView = binding.list
        recyclerView.setHasFixedSize(true)
        recyclerView.adapter = recyclerAdapter
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.itemAnimator = DefaultItemAnimator()
    }

    private fun showRandomContact() {
        // Ignore taps while a contact is loading, so that no contact is skipped unseen
        if (true == loadingJob?.isActive) return

        val provider = RandomContactProvider.getInstance(requireContext())
        // Cancelled with the view, so a result never arrives after the user switched tabs
        loadingJob = viewLifecycleOwner.lifecycleScope.launch {
            val result = try {
                provider.nextContact()
            } catch (_: SecurityException) {
                // The permission was revoked and Android restored this screen; MainActivity
                // replaces it with the one that asks for the permission
                return@launch
            }
            when (result) {
                is RandomContactResult.Found -> displayContact(result.contact)
                RandomContactResult.NoContacts -> showMessage(R.string.str_empty_contact_list)
                RandomContactResult.GroupMembersNotFound ->
                    showMessage(R.string.str_group_contacts_not_found)
                RandomContactResult.NobodyInLabel -> showMessage(R.string.str_label_no_contacts)
            }
        }
    }

    private fun showMessage(messageRes: Int) {
        Toast.makeText(requireContext(), messageRes, Toast.LENGTH_LONG).show()
    }

    private fun displayContact(contactInfo: ContactInfo) {
        binding.contactName.text = contactInfo.name
        binding.contactImage.setImageURI(contactInfo.photoUri)
        // No photo, or one that could not be read
        if (null == binding.contactImage.drawable) {
            binding.contactImage.setImageResource(R.drawable.profile_icon_3)
        }

        recyclerAdapter.setList(contactInfo.phoneNumbers.orEmpty())

        currentContact = contactInfo
    }

}
