package io.github.adelechase.msgrelay

import com.google.android.gms.wearable.*
import org.json.JSONObject

class ReplyReceiver : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != "/msgrelay/reply") return
        val data = runCatching { JSONObject(String(event.data, Charsets.UTF_8)) }.getOrNull() ?: return
        val result = runCatching {
            VoiceListener.dispatch(this, data.getString("id"), data.getString("token"), data.getString("body").trim())
        }.fold(
            { "Reply handed to Google Voice; delivery not verified." },
            { "Reply failed or expired. Open Google Voice on phone." }
        )
        Wearable.getMessageClient(this).sendMessage(event.sourceNodeId, "/msgrelay/status", result.toByteArray(Charsets.UTF_8))
    }
}
