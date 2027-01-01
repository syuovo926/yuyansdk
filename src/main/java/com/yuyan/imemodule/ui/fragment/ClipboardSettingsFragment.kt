package com.yuyan.imemodule.ui.fragment

import com.yuyan.imemodule.prefs.AppPrefs
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.yuyan.imemodule.R
import com.yuyan.imemodule.service.OtpAccessibilityService
import com.yuyan.imemodule.service.VerificationNotificationService
import com.yuyan.imemodule.ui.fragment.base.ManagedPreferenceFragment

class ClipboardSettingsFragment: ManagedPreferenceFragment(AppPrefs.getInstance().clipboard) {
    override fun onPreferenceUiCreated(screen: PreferenceScreen) {
        screen.addPreference(Preference(screen.context).apply {
            key = "verification_notification_access"
            setTitle(R.string.verification_notification_access)
            setOnPreferenceClickListener {
                val component = ComponentName(requireContext(), VerificationNotificationService::class.java)
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
                } else Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                startActivity(intent)
                true
            }
        })
        screen.addPreference(Preference(screen.context).apply {
            key = "verification_accessibility_access"
            setTitle(R.string.verification_accessibility_access)
            setOnPreferenceClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                true
            }
        })
    }

    override fun onResume() {
        super.onResume()
        val enabled = requireContext().packageName in NotificationManagerCompat.getEnabledListenerPackages(requireContext())
        findPreference<Preference>("verification_notification_access")?.setSummary(
            if (enabled) R.string.verification_access_enabled else R.string.verification_access_disabled
        )
        val accessibilityEnabled = OtpAccessibilityService.isEnabled(requireContext())
        findPreference<Preference>("verification_accessibility_access")?.setSummary(
            if (accessibilityEnabled) R.string.verification_accessibility_enabled
            else R.string.verification_accessibility_disabled
        )
    }
}
