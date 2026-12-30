package ir.pgem.building_app

import android.content.Intent
import android.net.Uri
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterFragmentActivity() {

    private val CHANNEL = "ir.pgem.building_app/browser"
    private var browserChannel: MethodChannel? = null
    private var pendingInitialPaymentReturn = false

    private fun isPaymentReturn(uri: Uri?): Boolean {
        return uri != null &&
            uri.scheme == "pgem" &&
            uri.host == "sms-wallet-topup" &&
            uri.getQueryParameter("status") == "success"
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        val channel = MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            CHANNEL
        )
        browserChannel = channel

        // Handles the case where Android launches the app from a cold start.
        if (isPaymentReturn(intent?.data)) {
            pendingInitialPaymentReturn = true
        }

        channel.setMethodCallHandler { call, result ->
            when (call.method) {
                "openUrl" -> {
                    val url = call.argument<String>("url")
                    val uri = try {
                        if (url.isNullOrBlank()) null else Uri.parse(url)
                    } catch (e: Exception) {
                        null
                    }

                    val authority = uri?.getQueryParameter("authority")
                    val isValid =
                        uri != null &&
                        uri.scheme == "https" &&
                        uri.host == "pgem.ir" &&
                        uri.port == -1 &&
                        uri.userInfo == null &&
                        uri.path == "/sms-wallet-payment" &&
                        (uri.fragment == null || uri.fragment!!.isEmpty()) &&
                        authority != null &&
                        Regex("^[A-Za-z0-9_-]{1,128}$").matches(authority)

                    if (!isValid) {
                        result.error("INVALID_URL", "Payment URL is invalid", null)
                        return@setMethodCallHandler
                    }

                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, uri))
                        result.success(true)
                    } catch (e: Exception) {
                        result.error("OPEN_FAILED", e.message, null)
                    }
                }

                "consumeInitialPaymentReturn" -> {
                    val pending = pendingInitialPaymentReturn
                    pendingInitialPaymentReturn = false
                    result.success(pending)
                }

                else -> result.notImplemented()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        if (isPaymentReturn(intent.data)) {
            val channel = browserChannel
            if (channel != null) {
                channel.invokeMethod("paymentReturned", null)
            } else {
                pendingInitialPaymentReturn = true
            }
        }
    }
}
