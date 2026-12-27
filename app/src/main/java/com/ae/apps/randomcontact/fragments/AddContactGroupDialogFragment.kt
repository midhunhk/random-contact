package com.ae.apps.randomcontact.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.VisibleForTesting
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.multicontact.PickContacts
import com.ae.apps.lib.multicontact.PickContactsRequest
import com.ae.apps.randomcontact.R
import com.ae.apps.randomcontact.adapters.GroupMemberRecyclerAdapter
import com.ae.apps.randomcontact.databinding.FragmentAddContactGroupDialogBinding
import com.ae.apps.randomcontact.listeners.ContactGroupInteractionListener
import com.ae.apps.randomcontact.listeners.GroupMemberInteractionListener
import com.ae.apps.randomcontact.room.entities.ContactGroup
import com.ae.apps.randomcontact.utils.CONTACT_ID_SEPARATOR
import com.ae.apps.randomcontact.utils.showShortToast
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * AddContactGroupDialogFragment
 * A dialog fragment used to add a new contact group or edit an existing one.
 *
 * The parent fragment (or else the activity) must implement [ContactGroupInteractionListener].
 * The group to edit is passed through the fragment arguments, so that Android can recreate this
 * dialog after a configuration change or process death.
 */
class AddContactGroupDialogFragment :
    AppCompatDialogFragment(), GroupMemberInteractionListener {

    private val contacts by lazy { ContactsRepository(requireContext()) }
    private val pickContacts = registerForActivityResult(PickContacts()) { contactIds ->
        // Empty when the user went back without confirming
        if (contactIds.isNotEmpty()) {
            selectedContactIdStr = contactIds.joinToString(CONTACT_ID_SEPARATOR)
            showSelectedMembers()
        }
    }
    private lateinit var binding:FragmentAddContactGroupDialogBinding
    /** Comma separated ids of the members picked so far */
    @VisibleForTesting
    internal var selectedContactIdStr: String = ""
    private var selectedContactInfoList: List<ContactInfo> = emptyList()
    private var viewAdapter: GroupMemberRecyclerAdapter? = null
    private var loadingJob: Job? = null

    companion object {
        private const val ARG_GROUP_ID = "contact_group_id"
        private const val ARG_GROUP_NAME = "contact_group_name"
        private const val ARG_GROUP_CONTACTS = "contact_group_contacts"
        private const val STATE_SELECTED_CONTACT_IDS = "selected_contact_ids"

        /**
         * @param contactGroup the group to edit, or null to add a new group
         */
        @JvmStatic
        fun newInstance(contactGroup: ContactGroup? = null) = AddContactGroupDialogFragment().apply {
            if (null != contactGroup) {
                arguments = Bundle().apply {
                    contactGroup.id?.let { putInt(ARG_GROUP_ID, it) }
                    putString(ARG_GROUP_NAME, contactGroup.name)
                    putString(ARG_GROUP_CONTACTS, contactGroup.selectedContacts)
                }
            }
        }
    }

    /** The group being edited, or null when adding a new group. */
    private val contactGroupToUpdate: ContactGroup? by lazy {
        val args = arguments ?: return@lazy null
        val name = args.getString(ARG_GROUP_NAME) ?: return@lazy null
        ContactGroup(
            id = if (args.containsKey(ARG_GROUP_ID)) args.getInt(ARG_GROUP_ID) else null,
            name = name,
            selectedContacts = args.getString(ARG_GROUP_CONTACTS).orEmpty()
        )
    }

    private val interactionListener: ContactGroupInteractionListener
        get() = (parentFragment ?: activity) as? ContactGroupInteractionListener
            ?: throw IllegalStateException(
                "Parent of AddContactGroupDialogFragment must implement ContactGroupInteractionListener"
            )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep the members picked so far when the dialog is recreated; otherwise start from the
        // group being edited, if any
        selectedContactIdStr = savedInstanceState?.getString(STATE_SELECTED_CONTACT_IDS)
            ?: contactGroupToUpdate?.selectedContacts.orEmpty()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAddContactGroupDialogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnSelectMembers.setOnClickListener {
            startMultiContactPicker()
        }

        binding.btnClose.setOnClickListener {
            dismiss()
        }

        binding.btnSave.setOnClickListener {
            try {
                val contactGroup = validateContactGroup()
                val originalGroup = contactGroupToUpdate
                if (originalGroup != null) {
                    // Update the validated contact group with the existing contactGroup id
                    // if this is the update flow
                    contactGroup.id = originalGroup.id
                    interactionListener.onContactGroupUpdated(originalGroup, contactGroup)
                } else {
                    interactionListener.onContactGroupAdded(contactGroup)
                }

                dismiss()
            } catch (e: ContactGroupValidationException) {
                Snackbar.make(
                    binding.addContactGroupCoordinatorLayout,
                    e.message.toString(),
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }

        // Prepopulate the UI with an existing contact group details if this is an update flow
        contactGroupToUpdate?.let {
            binding.btnSave.setText(R.string.str_contact_group_update)
            // When recreated, the EditText restores whatever the user had typed
            if (null == savedInstanceState) {
                binding.txtGroupName.setText(it.name)
            }
        }

        setupRecyclerView()

        showSelectedMembers()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_SELECTED_CONTACT_IDS, selectedContactIdStr)
    }

    /** Reads the picked members from the address book; Save waits until they are shown */
    private fun showSelectedMembers() {
        binding.btnSave.isEnabled = false
        loadingJob?.cancel()
        loadingJob = viewLifecycleOwner.lifecycleScope.launch {
            val members = try {
                findSelectedContacts()
            } catch (_: SecurityException) {
                // The permission was revoked and Android restored this screen; MainActivity
                // replaces it with the one that asks for the permission
                return@launch
            }
            selectedContactInfoList = members
            viewAdapter?.setList(members)
            binding.btnSave.isEnabled = true
        }
    }

    private suspend fun findSelectedContacts(): List<ContactInfo> {
        val contactIds = selectedContactIdStr.split(CONTACT_ID_SEPARATOR).filter { it.isNotEmpty() }
        val members = contactIds.mapNotNull { contacts.getContact(it) }
        if (members.size < contactIds.size) {
            requireContext().showShortToast(R.string.str_contact_not_found)
        }
        return members
    }

    private fun setupRecyclerView() {
        val recyclerView = binding.list
        viewAdapter = GroupMemberRecyclerAdapter(this, selectedContactInfoList)
        recyclerView.adapter = viewAdapter
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.itemAnimator = DefaultItemAnimator()
    }

    private fun startMultiContactPicker() {
        val contactIds = selectedContactIdStr.split(CONTACT_ID_SEPARATOR).filter { it.isNotEmpty() }
        pickContacts.launch(PickContactsRequest(preselectedContactIds = contactIds))
    }

    override fun getTheme(): Int = R.style.DialogTheme

    private fun validateContactGroup(): ContactGroup {
        val groupName = binding.txtGroupName.text.toString()
        if (groupName.isEmpty()) {
            throw ContactGroupValidationException(getString(R.string.str_group_enter_name))
        }

        if (selectedContactInfoList.isEmpty()) {
            throw ContactGroupValidationException(getString(R.string.str_group_select_contacts))
        }

        return ContactGroup(
            name = groupName,
            selectedContacts = selectedContactInfoList.joinIds()
        )
    }

    override fun onGroupMemberRemoved(contactId: String) {
        selectedContactInfoList = selectedContactInfoList.filterNot { it.id == contactId }
        selectedContactIdStr = selectedContactInfoList.joinIds()
        viewAdapter?.setList(selectedContactInfoList)
    }

    private fun List<ContactInfo>.joinIds() = joinToString(CONTACT_ID_SEPARATOR) { it.id }

    /**
     * Internal Exception that is thrown when validating a ContactGroup
     */
    internal class ContactGroupValidationException(message: String) : Exception(message)

}