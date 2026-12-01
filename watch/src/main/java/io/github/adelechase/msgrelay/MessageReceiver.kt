package io.github.adelechase.msgrelay

import com.google.android.gms.wearable.*
import org.json.JSONObject
import org.json.JSONArray

class MessageReceiver : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        val p = getSharedPreferences("messages", MODE_PRIVATE)
        when (event.path) {
            "/msgrelay/message" -> {
                val item = runCatching { JSONObject(String(event.data, Charsets.UTF_8)) }.getOrNull() ?: return
                item.put("node", event.sourceNodeId)
                val old = JSONArray(p.getString("items", "[]"))
                val list = JSONArray().put(item)
                for (i in 0 until old.length()) {
                    if (list.length() >= 50) break
                    val v = old.getJSONObject(i)
                    if (v.optString("id") != item.optString("id") || v.optString("body") != item.optString("body") ||
                        v.optString("node") != item.optString("node")) list.put(v)
                }
                p.edit().putString("items", list.toString()).apply()
            }
            "/msgrelay/status" -> p.edit().putString("status", String(event.data, Charsets.UTF_8)).apply()
        }
    }
}
