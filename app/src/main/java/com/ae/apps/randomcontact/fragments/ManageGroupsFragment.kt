package com.ae.apps.randomcontact.fragments

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactLabel
import com.ae.apps.randomcontact.R
import com.ae.apps.randomcontact.adapters.ContactGroupRecyclerAdapter
import com.ae.apps.randomcontact.adapters.LabelRecyclerAdapter
import com.ae.apps.randomcontact.databinding.FragmentManageGroupsBinding
import com.ae.apps.randomcontact.listeners.ContactGroupInteractionListener
import com.ae.apps.randomcontact.preferences.AppPreferences
import com.ae.apps.randomcontact.room.AppDatabase
import com.ae.apps.randomcontact.room.entities.ContactGroup
import com.ae.apps.randomcontact.room.repositories.ContactGroupRepositoryImpl
import com.ae.apps.randomcontact.room.viewmodels.ContactGroupViewModel
import com.ae.apps.randomcontact.room.viewmodels.ContactGroupViewModelFactory
import com.ae.apps.randomcontact.utils.DEFAULT_CONTACT_GROUP
import com.ae.apps.randomcontact.utils.labelIdOf
import com.ae.apps.randomcontact.utils.labelSelection
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Manage Groups Fragment
 * This fragment is used to manage the contact groups, and to choose a group or label to pick
 * random contacts from.
 */
class ManageGroupsFragment : Fragment(),
    ContactGroupInteractionListener {

    private lateinit var appPreferences: AppPreferences
    private lateinit var viewModel: ContactGroupViewModel
    private lateinit var binding: FragmentManageGroupsBinding
    private var viewAdapter: ContactGroupRecyclerAdapter? = null
    private val labelAdapter = LabelRecyclerAdapter { label -> saveSelectedContactGroup(labelSelection(label.id)) }

    companion object {
        @JvmStatic
        fun newInstance(): ManageGroupsFragment {
            return ManageGroupsFragment()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize non-visual components and variables.
        appPreferences = AppPreferences.getInstance(context = requireContext())
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentManageGroupsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews()

        loadDataIntoView()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { showLabels() }
                appPreferences.observeSelectedContactGroup().collect(::showSelectedContactGroup)
            }
        }
    }

    private fun loadDataIntoView() {
        val contactGroupDao = AppDatabase.getInstance(context = requireContext()).contactGroupDao()
        val repository = ContactGroupRepositoryImpl.getInstance(contactGroupDao)
        val viewModelFactory = ContactGroupViewModelFactory(repository)
        viewModel = ViewModelProvider(owner = this, viewModelFactory)[ContactGroupViewModel::class.java]
        viewModel.getAllContactGroups()
            .observe(viewLifecycleOwner) { contactGroups ->
                run {
                    viewAdapter?.setList(contactGroups)

                    // Set the empty view only after loading the contactGroups data for the first time
                    binding.list.setEmptyView(binding.emptyView)
                }
            }
    }

    /** Shows the labels of the address book and follows changes made in the contacts app */
    private suspend fun showLabels() {
        ContactsRepository(requireContext()).observeLabels()
            .catch { error ->
                // Without the permission MainActivity replaces this screen with the one that asks for it
                if (error !is SecurityException) throw error
            }
            .collect { labels: List<ContactLabel> ->
                labelAdapter.setLabels(labels)
                binding.labelsSection.isVisible = labels.isNotEmpty()

                // Go back to All Contacts if the selected label was deleted, as for a contact group
                val selectedLabelId = labelIdOf(appPreferences.selectedContactGroup())
                if (null != selectedLabelId && labels.none { it.id == selectedLabelId }) {
                    appPreferences.setSelectedContactGroup(DEFAULT_CONTACT_GROUP)
                }
            }
    }

    private fun initViews() {
        viewAdapter = ContactGroupRecyclerAdapter(listener = this)

        val recyclerView = binding.list
        recyclerView.adapter = viewAdapter
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.itemAnimator = DefaultItemAnimator()

        binding.labelList.adapter = labelAdapter

        binding.radioAllContacts.setOnClickListener {
            saveSelectedContactGroup(DEFAULT_CONTACT_GROUP)
        }

        binding.btnAddGroup.setOnClickListener {
            launchContactGroupDialog()
        }

        binding.btnAddGroupEmptyView.setOnClickListener {
            launchContactGroupDialog()
        }
    }

    /** Called with the saved choice when the screen is shown, and after each change to it */
    @SuppressLint("NotifyDataSetChanged")
    private fun showSelectedContactGroup(groupId: String) {
        val allContactsSelected = DEFAULT_CONTACT_GROUP == groupId
        binding.radioAllContacts.isSelected = allContactsSelected
        binding.radioAllContacts.isChecked = allContactsSelected
        labelAdapter.setSelectedLabelId(labelIdOf(groupId))
        viewAdapter?.setSelectedGroupId(groupId)
        viewAdapter?.notifyDataSetChanged()
    }

    private fun saveSelectedContactGroup(groupId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            appPreferences.setSelectedContactGroup(groupId)
        }
    }

    override fun onContactGroupAdded(contactGroup: ContactGroup) {
        viewModel.createContactGroup(contactGroup)
    }

    override fun onContactGroupUpdated(originalItem: ContactGroup, updatedItem: ContactGroup) {
        viewModel.updateContactGroup(updatedItem)
    }

    override fun selectContactGroup(contactGroup: ContactGroup) {
        saveSelectedContactGroup(contactGroup.id.toString())
    }

    override fun editContactGroup(contactGroup: ContactGroup) {
        launchContactGroupDialog(contactGroup)
    }

    private fun launchContactGroupDialog(contactGroup: ContactGroup? = null) {
        val dialogFragment = AddContactGroupDialogFragment.newInstance(contactGroup)
        dialogFragment.show(childFragmentManager, "addContactGroupDialog")
    }

    override fun deleteContactGroup(contactGroup: ContactGroup) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(resources.getString(R.string.str_contact_group_delete_title))
            .setNegativeButton(resources.getString(R.string.str_dialog_cancel)) { dialog, _ ->
                // Respond to negative button press
                dialog.dismiss()
            }
            .setPositiveButton(resources.getString(R.string.str_dialog_delete)) { dialog, _ ->
                // Respond to positive button press
                processContactGroupRemoval(contactGroup)
                dialog.dismiss()
            }
            .show()
    }

    private fun processContactGroupRemoval(item: ContactGroup) {
        // Remove the contact group item from the database
        viewModel.deleteContactGroup(item)

        // Make the All Contacts radio checked if the deleted item was previously selected
        viewLifecycleOwner.lifecycleScope.launch {
            if (appPreferences.selectedContactGroup() == item.id.toString()) {
                appPreferences.setSelectedContactGroup(DEFAULT_CONTACT_GROUP)
            }
        }
    }

}
