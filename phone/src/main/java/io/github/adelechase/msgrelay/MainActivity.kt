package io.github.adelechase.msgrelay

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*
import com.google.android.gms.wearable.Wearable
import org.json.JSONObject
import java.util.UUID

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = 1; setPadding(32, 96, 32, 64) }
        val status = TextView(this).apply { text = "Grant notification access to relay Google Voice notifications, or test the watch connection first." }
        layout.addView(status)
        layout.addView(Button(this).apply {
            text = "Notification access"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        })
        layout.addView(Button(this).apply {
            text = "Send test to watch"
            setOnClickListener {
                Wearable.getNodeClient(this@MainActivity).connectedNodes.addOnSuccessListener { nodes ->
                    status.text = "Connected nodes: ${nodes.size}"
                    nodes.forEach { node ->
                        val data = JSONObject().put("id", "test").put("token", UUID.randomUUID().toString())
                            .put("sender", "msgRelay test").put("body", "Phone-to-watch connection works")
                            .put("reply", false).put("time", System.currentTimeMillis()).toString().toByteArray()
                        Wearable.getMessageClient(this@MainActivity).sendMessage(node.id, "/msgrelay/message", data)
                            .addOnSuccessListener { status.text = "Test dispatched. Check watch." }
                            .addOnFailureListener { status.text = "Send failed. Check watch connection and matching APKs." }
                    }
                }.addOnFailureListener { status.text = "Connection check failed" }
            }
        })
        setContentView(ScrollView(this).apply { addView(layout) })
    }
}
