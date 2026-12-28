package com.ae.apps.randomcontact.support

import android.app.Application
import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ae.apps.lib.billingclient.AeBillingClient
import com.ae.apps.lib.tipjar.TipJar
import com.ae.apps.lib.tipjar.TipJarMessage
import com.ae.apps.randomcontact.preferences.AppPreferences
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Holds the tip jar of the About tab. Scoped to the activity, so it outlives a tab change. */
class SupportViewModel(app: Application) : AndroidViewModel(app) {

    companion object {
        /** Ids of the consumable products in the Play Console, in the order to show them */
        val TIP_PRODUCT_IDS = listOf("tip_small", "tip_medium", "tip_large")

        @VisibleForTesting
        internal var createBillingClient: (Context) -> AeBillingClient = { AeBillingClient(it) }
    }

    private val billing = createBillingClient(app)
    val tipJar = TipJar(billing, TIP_PRODUCT_IDS, viewModelScope)

    init {
        // Remember a tip that waits for payment, so that the next start of the app can complete it
        val appPreferences = AppPreferences.getInstance(app)
        viewModelScope.launch {
            tipJar.state.map { it.message }.distinctUntilChanged().collect { message ->
                when (message) {
                    TipJarMessage.Pending -> appPreferences.setTipPending(true)
                    is TipJarMessage.Thanks -> appPreferences.setTipPending(false)
                    else -> Unit
                }
            }
        }
    }

    override fun onCleared() = billing.endConnection()
}
