package com.example.data.billing

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.StudioGlass
import org.json.JSONObject

/**
 * Razorpay Checkout & Pending Subscription Email Report helper.
 *
 * Security boundary:
 * - Uses ONLY the public Razorpay Key ID (rzp_test_... or rzp_live_...) configured in Admin Panel.
 * - Razorpay Secret Key is NEVER stored or referenced in Android or frontend code; payment
 *   signature HMAC-SHA256 verification happens strictly server-side / via Admin review.
 */
object RazorpayCheckoutHelper {

    fun buildPendingIssueEmailIntent(
        supportEmail: String,
        subscriptionId: String,
        fsqId: String,
        userUid: String,
        userEmail: String,
        planName: String,
        totalPayableInr: Double,
    ): Intent {
        val safeSupportEmail = supportEmail.trim().ifBlank { "support@minesaf.in" }
        val subject = "Fasynq Pending Subscription Report - $subscriptionId"
        val body = buildString {
            appendLine("Hello Fasynq Support Team,")
            appendLine()
            appendLine("My subscription payment is currently showing as Pending. Please review and verify it.")
            appendLine()
            appendLine("Subscription ID: $subscriptionId")
            appendLine("Fasynq User ID: ${fsqId.ifBlank { "Not assigned" }}")
            appendLine("Account UID: $userUid")
            appendLine("User Email: ${userEmail.ifBlank { "Not provided" }}")
            appendLine("Plan: $planName (${SubscriptionBillingEngine.formatInr(totalPayableInr)})")
            appendLine()
            appendLine("IMPORTANT: I have attached my bank / UPI payment screenshot to this email for verification.")
        }

        val mailtoUri = Uri.parse(
            "mailto:${Uri.encode(safeSupportEmail)}" +
                "?subject=${Uri.encode(subject)}" +
                "&body=${Uri.encode(body)}",
        )
        return Intent(Intent.ACTION_SENDTO, mailtoUri)
    }

    fun launchPendingIssueEmail(
        context: Context,
        supportEmail: String,
        subscriptionId: String,
        fsqId: String,
        userUid: String,
        userEmail: String,
        planName: String,
        totalPayableInr: Double,
    ): Boolean {
        val intent = buildPendingIssueEmailIntent(
            supportEmail = supportEmail,
            subscriptionId = subscriptionId,
            fsqId = fsqId,
            userUid = userUid,
            userEmail = userEmail,
            planName = planName,
            totalPayableInr = totalPayableInr,
        )
        return runCatching {
            context.startActivity(Intent.createChooser(intent, "Send Payment Issue Report"))
            true
        }.getOrDefault(false)
    }

    fun buildRazorpayCheckoutHtml(
        razorpayKeyId: String,
        amountPaise: Long,
        subscriptionId: String,
        planName: String,
        userName: String,
        userEmail: String,
        fsqId: String,
    ): String {
        val optionsJson = JSONObject().apply {
            put("key", razorpayKeyId.trim())
            put("amount", amountPaise)
            put("currency", "INR")
            put("name", "Fasynq · Minesaf.in")
            put("description", "$planName ($subscriptionId)")
            put(
                "prefill",
                JSONObject().apply {
                    put("name", userName.take(60))
                    put("email", userEmail.take(120))
                },
            )
            put(
                "notes",
                JSONObject().apply {
                    put("subscription_id", subscriptionId)
                    put("fsq_id", fsqId)
                },
            )
            put(
                "theme",
                JSONObject().apply {
                    put("color", "#14B8A6")
                },
            )
        }.toString()

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
              <style>
                body { background: #0B0F17; color: #E2E8F0; font-family: sans-serif; display:flex; align-items:center; justify-content:center; height:100vh; margin:0; text-align:center; }
              </style>
            </head>
            <body>
              <div>Opening secure Razorpay Checkout...</div>
              <script>
                (function() {
                  try {
                    var options = $optionsJson;
                    options.handler = function(response) {
                      if (window.FasynqPayBridge) {
                        window.FasynqPayBridge.onPaymentSuccess(response.razorpay_payment_id || "");
                      }
                    };
                    options.modal = {
                      ondismiss: function() {
                        if (window.FasynqPayBridge) {
                          window.FasynqPayBridge.onPaymentDismissed();
                        }
                      }
                    };
                    var rzp = new Razorpay(options);
                    rzp.on('payment.failed', function(resp) {
                      var reason = (resp && resp.error && resp.error.description) ? resp.error.description : "Payment failed";
                      if (window.FasynqPayBridge) {
                        window.FasynqPayBridge.onPaymentError(reason);
                      }
                    });
                    rzp.open();
                  } catch (e) {
                    if (window.FasynqPayBridge) {
                      window.FasynqPayBridge.onPaymentError(String(e));
                    }
                  }
                })();
              </script>
            </body>
            </html>
        """.trimIndent()
    }
}

private class FasynqRazorpayBridge(
    private val onSuccess: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onDismiss: () -> Unit,
) {
    @JavascriptInterface
    fun onPaymentSuccess(paymentId: String) {
        onSuccess(paymentId)
    }

    @JavascriptInterface
    fun onPaymentError(reason: String) {
        onError(reason)
    }

    @JavascriptInterface
    fun onPaymentDismissed() {
        onDismiss()
    }
}

@Composable
fun RazorpayCheckoutDialog(
    razorpayKeyId: String,
    paymentMode: String,
    amountPaise: Long,
    subscriptionId: String,
    planName: String,
    userName: String,
    userEmail: String,
    fsqId: String,
    onPaymentSuccess: (paymentId: String) -> Unit,
    onPaymentError: (reason: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val html = RazorpayCheckoutHelper.buildRazorpayCheckoutHtml(
        razorpayKeyId = razorpayKeyId,
        amountPaise = amountPaise,
        subscriptionId = subscriptionId,
        planName = planName,
        userName = userName,
        userEmail = userEmail,
        fsqId = fsqId,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioGlass.modalContainerColor(),
        title = {
            Text(
                text = "Razorpay Checkout ($paymentMode)",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(440.dp),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase()
                                    if (scheme == "upi" || scheme == "intent" || scheme == "tez" || scheme == "phonepe" || scheme == "paytmmp") {
                                        runCatching {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, request.url))
                                        }
                                        return true
                                    }
                                    return false
                                }
                            }
                            addJavascriptInterface(
                                FasynqRazorpayBridge(
                                    onSuccess = { pid -> post { onPaymentSuccess(pid) } },
                                    onError = { err -> post { onPaymentError(err) } },
                                    onDismiss = { post { onDismiss() } },
                                ),
                                "FasynqPayBridge",
                            )
                            loadDataWithBaseURL("https://checkout.razorpay.com", html, "text/html", "UTF-8", null)
                        }
                    },
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
