package com.jarvis.assistant.contacts

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle

/**
 * A see-through screen that requests contacts access so Jarvis can resolve a name before opening the native dialer.
 */
class PermissionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val wanted = intent.getStringArrayExtra(EXTRA_PERMISSIONS) ?: DEFAULT_PERMISSIONS
        val missing = wanted.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) finish() else requestPermissions(missing.toTypedArray(), REQUEST)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        finish()
    }

    companion object {
        private const val EXTRA_PERMISSIONS = "permissions"
        private const val REQUEST = 41

        /** Only contacts access is needed; the user places calls in Android's own dialer. */
        val DEFAULT_PERMISSIONS = arrayOf(Manifest.permission.READ_CONTACTS)

        fun intent(context: Context): Intent = Intent(context, PermissionActivity::class.java)
            .putExtra(EXTRA_PERMISSIONS, DEFAULT_PERMISSIONS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
