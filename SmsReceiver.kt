package ir.dakhlokharj.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.Build

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val body = messages.joinToString(" ") { it.messageBody ?: "" }
        val sender = messages.firstOrNull()?.originatingAddress ?: "بانک"
        val lower = body.lowercase()
        // Basic filter: notify only when the SMS looks like a card debit/transaction.
        val looksLikeTransaction = listOf("برداشت", "خرید", "کسر", "انتقال", "مانده", "تراکنش", "واریز", "rial", "ریال", "تومان")
            .any { lower.contains(it) }
        if (!looksLikeTransaction) return

        val prefs = context.getSharedPreferences("transactions", Context.MODE_PRIVATE)
        val id = System.currentTimeMillis().toString()
        prefs.edit().putString("pending_$id", "$sender|$body").apply()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("expenses", "ثبت هزینه‌ها", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = Intent(context, MainActivity::class.java).apply {
            putExtra("pending_id", id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pi = PendingIntent.getActivity(context, id.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, "expenses")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("تراکنش بانکی جدید")
            .setContentText("برای ثبت علت خرج لمس کنید")
            .setStyle(NotificationCompat.BigTextStyle().bigText("پیام تراکنش از $sender دریافت شد. برای ثبت علت خرج لمس کنید."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try { NotificationManagerCompat.from(context).notify(id.hashCode(), notification) } catch (_: SecurityException) { }
    }
}
