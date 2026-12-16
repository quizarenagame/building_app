
package ir.pgem.building_app

import android.content.Intent
import android.net.Uri
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {

    private val CHANNEL = "ir.pgem.building_app/browser"

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            CHANNEL
        ).setMethodCallHandler { call, result ->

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
                        uri.fragment.isNullOrEmpty() &&
                        authority != null &&
                        Regex("^[A-Za-z0-9_-]{1,128}$").matches(authority)

                    if (!isValid) {
                        result.error(
                            "INVALID_URL",
                            "Payment URL is invalid",
                            null
                        )
                        return@setMethodCallHandler
                    }

                    try {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            uri
                        )
                        startActivity(intent)
                        result.success(true)
                    } catch (e: Exception) {
                        result.error(
                            "OPEN_FAILED",
                            e.message,
                            null
                        )
                    }
                }

                else -> result.notImplemented()
            }
        }
    }
}
