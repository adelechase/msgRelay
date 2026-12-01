package io.github.adelechase.msgrelay

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.google.android.gms.wearable.Wearable
import org.json.JSONObject
import java.util.UUID

class VoiceListener : NotificationListenerService() {
    companion object {
        const val SOURCE = "com.google.android.apps.googlevoice"
        private data class Entry(val token: String, val action: Notification.Action)
        private val actions = mutableMapOf<String, Entry>()

        @Synchronized
        private fun invalidate(key: String) { actions.remove(key) }

        @Synchronized
        private fun clear() { actions.clear() }

        @Synchronized
        private fun replace(key: String, token: String, action: Notification.Action?) {
            actions.remove(key)
            if (action != null) actions[key] = Entry(token, action)
        }

        // Consume only the exact notification revision presented on the watch.
        @Synchronized
        fun dispatch(context: Context, key: String, token: String, body: String) {
            require(body.isNotBlank() && body.length <= 4000)
            val entry = actions[key] ?: error("Expired")
            require(entry.token == token)
            val inputs = entry.action.remoteInputs.orEmpty().filter { it.allowFreeFormInput }.toTypedArray()
            require(inputs.isNotEmpty())
            val pending = entry.action.actionIntent ?: error("Missing action")
            require(pending.creatorPackage == SOURCE)
            val results = Bundle().apply { putCharSequence(inputs.first().resultKey, body) }
            val intent = Intent()
            RemoteInput.addResultsToIntent(inputs, intent, results)
            actions.remove(key)
            pending.send(context, 0, intent)
        }
    }

    override fun onListenerDisconnected() { clear(); super.onListenerDisconnected() }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == SOURCE) invalidate(sbn.key)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != SOURCE) return
        invalidate(sbn.key)
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val e = n.extras
        val sender = e.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val body = e.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: e.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return
        val action = n.actions?.firstOrNull { a ->
            a.actionIntent?.creatorPackage == SOURCE &&
                a.remoteInputs?.any { it.allowFreeFormInput } == true
        }
        val token = UUID.randomUUID().toString()
        replace(sbn.key, token, action)
        val payload = JSONObject().put("id", sbn.key).put("token", token)
            .put("sender", sender).put("body", body).put("reply", action != null)
            .put("time", sbn.postTime).toString().toByteArray(Charsets.UTF_8)
        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nodes ->
            nodes.forEach { Wearable.getMessageClient(this).sendMessage(it.id, "/msgrelay/message", payload) }
        }
    }
}
