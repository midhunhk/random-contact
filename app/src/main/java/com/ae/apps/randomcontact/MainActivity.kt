package com.ae.apps.randomcontact

import android.Manifest
import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.ae.apps.lib.permissions.PermissionResult
import com.ae.apps.lib.permissions.permissionRequester
import com.ae.apps.randomcontact.databinding.ActivityMainBinding
import com.ae.apps.randomcontact.fragments.AboutFragment
import com.ae.apps.randomcontact.fragments.ManageGroupsFragment
import com.ae.apps.randomcontact.fragments.NoAccessFragment
import com.ae.apps.randomcontact.fragments.RandomContactFragment
import com.ae.apps.randomcontact.preferences.AppPreferences
import com.ae.apps.randomcontact.support.SupportViewModel
import com.ae.apps.randomcontact.utils.hide
import com.ae.apps.randomcontact.utils.show
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch

/**
 * Entry point to the application
 */
class MainActivity : AppCompatActivity(), AppRequestPermission {

    private val contactsPermission = permissionRequester(Manifest.permission.READ_CONTACTS) { result ->
        when (result) {
            PermissionResult.Granted -> onPermissionsGranted()
            is PermissionResult.Denied -> showPermissionsRequiredView()
        }
    }

    private val supportViewModel: SupportViewModel by viewModels()
    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var bottomSheetDialog: BottomSheetDialog
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNavigation()
        bottomNavigationView.hide()

        // Check for permissions first and display the appropriate screen
        if (contactsPermission.isGranted()) onPermissionsGranted() else showPermissionsRequiredView()

        lifecycleScope.launch { completePendingTip() }
    }

    /**
     * Google Play refunds a purchase the app does not complete within three days, so do not wait for
     * the user to open the About tab. Without a pending tip this does not connect to Google Play.
     */
    private suspend fun completePendingTip() {
        if (AppPreferences.getInstance(this).isTipPending()) {
            supportViewModel.tipJar.completePendingTips()
        }
    }

    private fun setupBottomNavigation() {
        bottomNavigationView = binding.bottomNavigation
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.action_manage_group -> showFragment(ManageGroupsFragment.newInstance())
                R.id.action_random_contact -> showFragment(RandomContactFragment.newInstance())
                R.id.action_about -> showFragment(AboutFragment.newInstance())
            }
            true
        }
    }

    override fun invokeRequestPermissions() = contactsPermission.request()

    private fun onPermissionsGranted() {
        // Show bottom navigation bar and load the Random contact fragment.
        // Selecting the item invokes the item selected listener, which shows the fragment;
        // showing it again here would create a second fragment and read the contacts twice.
        bottomNavigationView.show()
        // After a rotation or process death the FragmentManager has already restored the tab the
        // user was on (and any dialog it showed); only pick the default tab on a fresh start or
        // when coming from the permissions screen
        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (null == currentFragment || currentFragment is NoAccessFragment) {
            bottomNavigationView.selectedItemId = R.id.action_random_contact
        }

        lifecycleScope.launch { showMessageAsBottomSheet() }
    }

    @SuppressLint("InflateParams")
    private suspend fun showMessageAsBottomSheet() {
        val appPreferences = AppPreferences.getInstance(this)
        if (!appPreferences.isRedesignMessageShown()) {
            val bottomSheetLayout = layoutInflater.inflate(R.layout.bottom_sheet_dialog, null)
            val messageCloseButton = bottomSheetLayout.findViewById<View>(R.id.btnMessageClose)
            messageCloseButton.setOnClickListener {
                bottomSheetDialog.dismiss()
                lifecycleScope.launch { appPreferences.setRedesignMessageShown() }
            }
            bottomSheetDialog = BottomSheetDialog(this)
            bottomSheetDialog.setContentView(bottomSheetLayout)
            bottomSheetDialog.show()
        }
    }

    private fun showPermissionsRequiredView() {
        showFragment(NoAccessFragment.newInstance())
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commitAllowingStateLoss()
    }

}

interface AppRequestPermission {
    fun invokeRequestPermissions()
}