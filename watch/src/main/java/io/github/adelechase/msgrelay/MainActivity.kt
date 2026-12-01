package io.github.adelechase.msgrelay

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.SharedPreferences
import android.widget.*
import com.google.android.gms.wearable.Wearable
import org.json.*

class MainActivity : Activity(), SharedPreferences.OnSharedPreferenceChangeListener {
    private val prefs by lazy { getSharedPreferences("messages", MODE_PRIVATE) }
    private var showingDetail = false
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); render() }
    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(this)
        if (!showingDetail) render()
    }
    override fun onStop() { prefs.unregisterOnSharedPreferenceChangeListener(this); super.onStop() }
    override fun onSharedPreferenceChanged(p: SharedPreferences?, key: String?) {
        if (key == "items" && !showingDetail) render()
        if (key == "status") Toast.makeText(this, prefs.getString("status", ""), Toast.LENGTH_LONG).show()
    }

    private fun column() = LinearLayout(this).apply {
        orientation = 1
        val d = resources.displayMetrics.density
        setPadding((28*d).toInt(), (44*d).toInt(), (28*d).toInt(), (44*d).toInt())
    }

    private fun render() {
        showingDetail = false
        val col = column()
        col.addView(TextView(this).apply { text = "msgRelay"; textSize = 20f })
        val arr = JSONArray(prefs.getString("items", "[]"))
        if (arr.length() == 0) col.addView(TextView(this).apply { text = "No messages yet. Send a test from the phone app." })
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            col.addView(Button(this).apply {
                text = item.optString("sender") + "\n" + item.optString("body")
                isAllCaps = false
                setOnClickListener { detail(item) }
            })
        }
        col.addView(Button(this).apply {
            text = "Clear history"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setMessage("Delete local watch history?")
                    .setPositiveButton("Delete") { _, _ -> prefs.edit().remove("items").apply(); render() }
                    .setNegativeButton("Cancel", null).show()
            }
        })
        setContentView(ScrollView(this).apply { addView(col) })
    }

    private fun detail(item: JSONObject) {
        showingDetail = true
        val col = column()
        col.addView(TextView(this).apply { text = item.optString("sender") + "\n\n" + item.optString("body") })
        if (item.optBoolean("reply")) {
            val input = EditText(this).apply { hint = "Reply"; maxLines = 4 }
            col.addView(input)
            col.addView(Button(this).apply {
                text = "Send"
                setOnClickListener {
                    val msg = input.text.toString().trim()
                    if (msg.isNotEmpty() && msg.length <= 4000) {
                        val data = JSONObject().put("id", item.optString("id")).put("token", item.optString("token")).put("body", msg)
                        isEnabled = false
                        Wearable.getMessageClient(this@MainActivity)
                            .sendMessage(item.optString("node"), "/msgrelay/reply", data.toString().toByteArray())
                            .addOnSuccessListener { Toast.makeText(this@MainActivity, "Dispatched to phone", Toast.LENGTH_LONG).show() }
                            .addOnFailureListener { isEnabled = true; Toast.makeText(this@MainActivity, "Phone connection failed", Toast.LENGTH_LONG).show() }
                    }
                }
            })
        } else col.addView(TextView(this).apply { text = "Reply not available" })
        col.addView(Button(this).apply { text = "Back"; setOnClickListener { render() } })
        setContentView(ScrollView(this).apply { addView(col) })
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() { if (showingDetail) render() else super.onBackPressed() }
}
