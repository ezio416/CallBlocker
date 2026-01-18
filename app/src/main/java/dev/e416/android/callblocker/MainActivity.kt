package dev.e416.android.callblocker

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        bind()
    }

    private fun bind() {
        Log.d("bind", "binding service")

        val roleManager = getSystemService(ROLE_SERVICE) as RoleManager
        val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        val startForRequestRoleResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result: ActivityResult ->
            if (result.resultCode == RESULT_OK) {
                val mCallServiceIntent = Intent("android.telecom.CallScreeningService")
                mCallServiceIntent.setPackage(applicationContext.packageName)
                val mServiceConnection: ServiceConnection = object : ServiceConnection {
                    override fun onServiceConnected(componentName: ComponentName, iBinder: IBinder) {
                        // iBinder is an instance of CallScreeningService.CallScreenBinder
                        // CallScreenBinder is an inner class present inside CallScreenService
                    }
                    override fun onServiceDisconnected(componentName: ComponentName) {}
                    override fun onBindingDied(name: ComponentName) {}
                }
                bindService(mCallServiceIntent, mServiceConnection, BIND_AUTO_CREATE)
            }
        }
        startForRequestRoleResult.launch(intent)
    }
}

class CallBlockerService : CallScreeningService() {
    private fun extractPhoneNumber(callDetails: Call.Details): String? {
        val handle = callDetails.handle
        if (handle != null) {
            return handle.schemeSpecificPart
        }

        val gatewayInfo = callDetails.gatewayInfo
        if (gatewayInfo != null) {
            return gatewayInfo.originalAddress.schemeSpecificPart
        }

        return null
    }

    private fun getContacts() {
        Log.d("CallBlockerService", "getContacts")

//        val arr = arrayOf(ContactsContract.Contacts.DISPLAY_NAME)
//        Log.d("CallBlockerService", "contacts: $arr")
    }

    private fun numberInContacts(number: String?): Boolean {
        Log.d("CallBlockerService", "numberInContacts($number)")

        if (number != null) {
            getContacts()

            ;
        }

        return false
    }

    override fun onScreenCall(callDetails: Call.Details) {
        Log.d("CallBlockerService", "onScreenCall")

        if (callDetails.callDirection == Call.Details.DIRECTION_INCOMING) {
            val incomingNumber = extractPhoneNumber(callDetails)
            Log.d("CallBlockerService", "incoming: $incomingNumber")

            val block = !numberInContacts(incomingNumber)
            Log.d("CallBlockerService", "block: $block")

            val callResponse = CallResponse.Builder()
                .setDisallowCall(block)
//                .setRejectCall(false)
//                .setSilenceCall(false)
//                .setSkipCallLog(false)
//                .setSkipNotification(false)
                .build()
            // call this to notify user immediately, otherwise there will be a delay
            respondToCall(callDetails, callResponse)
        }
    }
}
