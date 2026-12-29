package ai.nova.mobile

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private lateinit var status: TextView
    private lateinit var transcript: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var prompt: EditText
    private lateinit var sendButton: Button
    private lateinit var modelButton: Button
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        restoreHistory()
        updateModelStatus()
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(9, 11, 17))
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "✦  NOVA"
            textSize = 22f
            setTextColor(Color.rgb(207, 194, 255))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(48), 1f))
        val clear = Button(this).apply {
            text = "Clear"
            setOnClickListener { clearHistory() }
        }
        header.addView(clear)
        page.addView(header)

        status = TextView(this).apply {
            text = "Choose a local .litertlm model to begin."
            textSize = 12f
            setTextColor(Color.rgb(151, 160, 181))
            setPadding(0, dp(4), 0, dp(12))
        }
        page.addView(status)

        modelButton = Button(this).apply {
            text = "Import AI model"
            setOnClickListener { launchModelPicker() }
        }
        page.addView(modelButton)

        scroll = ScrollView(this)
        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(12))
        }
        scroll.addView(transcript)
        page.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        prompt = EditText(this).apply {
            hint = "Message NOVA…"
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.rgb(24, 29, 42))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            minHeight = dp(48)
        }
        composer.addView(prompt, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        sendButton = Button(this).apply {
            text = "Send"
            isEnabled = false
            setOnClickListener { sendPrompt() }
        }
        composer.addView(sendButton)
        page.addView(composer)
        setContentView(page)
    }

    private fun launchModelPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, REQUEST_MODEL)
    }

    @Deprecated("Uses the platform document picker for broad Android compatibility.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_MODEL && resultCode == RESULT_OK) {
            data?.data?.let { importModel(it) }
        }
    }

    private fun importModel(uri: Uri) {
        status.text = "Copying model into app storage…"
        modelButton.isEnabled = false
        scope.launch {
            try {
                val destination = withContext(Dispatchers.IO) {
                    val file = File(filesDir, "nova-model.litertlm")
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(file).use { output -> input.copyTo(output) }
                    } ?: error("Android could not open that file.")
                    file
                }
                closeModel()
                loadModel(destination)
            } catch (error: Exception) {
                status.text = "Model import failed: ${error.message ?: "unknown error"}"
                modelButton.isEnabled = true
            }
        }
    }

    private suspend fun loadModel(file: File) {
        status.text = "Loading model. This can take a while…"
        val loaded = withContext(Dispatchers.IO) {
            try {
                createEngine(file, Backend.GPU(), "GPU")
            } catch (_: Exception) {
                createEngine(file, Backend.CPU(), "CPU fallback")
            }
        }
        engine = loaded.first
        conversation = loaded.second
        status.text = "Ready · Local inference · ${loaded.third}"
        modelButton.text = "Replace model"
        modelButton.isEnabled = true
        sendButton.isEnabled = true
        if (loaded.third == "CPU fallback") {
            Toast.makeText(this, "GPU backend unavailable; using CPU.", Toast.LENGTH_LONG).show()
        }
    }

    private fun createEngine(file: File, backend: Backend, backendLabel: String): Triple<Engine, Conversation, String> {
        val instance = Engine(
            EngineConfig(
                modelPath = file.absolutePath,
                backend = backend,
                cacheDir = cacheDir.absolutePath
            )
        )
        try {
            instance.initialize()
            val chat = instance.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(
                        "You are NOVA, a helpful on-device AI assistant. Be accurate, " +
                        "explain uncertainty, and never claim access to the internet. " +
                        "You run locally and may have limited knowledge."
                    )
                )
            )
            return Triple(instance, chat, backendLabel)
        } catch (error: Exception) {
            instance.close()
            throw error
        }
    }

    private fun sendPrompt() {
        val text = prompt.text.toString().trim()
        val active = conversation
        if (text.isEmpty() || active == null || busy) return
        prompt.setText("")
        addBubble("YOU", text, true)
        val answerView = addBubble("NOVA", "", false)
        setBusy(true)

        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    active.sendMessageStream(text).collect { piece ->
                        withContext(Dispatchers.Main) {
                            answerView.append(piece.toString())
                            scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                        }
                    }
                }
                saveHistory()
            } catch (error: Exception) {
                answerView.text = "Generation failed: ${error.message ?: "unknown error"}"
            } finally {
                setBusy(false)
            }
        }
    }

    private fun addBubble(label: String, text: String, user: Boolean): TextView {
        val bubble = TextView(this).apply {
            this.text = "$label\n$text"
            textSize = 15f
            setTextColor(if (user) Color.rgb(224, 228, 240) else Color.rgb(238, 239, 247))
            setPadding(dp(13), dp(11), dp(13), dp(11))
            setBackgroundColor(if (user) Color.rgb(29, 36, 52) else Color.rgb(17, 22, 33))
        }
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(10)
        }
        transcript.addView(bubble, params)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        return bubble
    }

    private fun setBusy(value: Boolean) {
        busy = value
        sendButton.isEnabled = !value && conversation != null
        prompt.isEnabled = !value
        sendButton.text = if (value) "…" else "Send"
    }

    private fun updateModelStatus() {
        val file = File(filesDir, "nova-model.litertlm")
        if (file.exists() && file.length() > 0) {
            modelButton.text = "Load saved model"
            modelButton.setOnClickListener {
                scope.launch {
                    try {
                        closeModel()
                        loadModel(file)
                    } catch (error: Exception) {
                        status.text = "Model load failed: ${error.message}"
                        modelButton.isEnabled = true
                    }
                }
            }
        }
    }

    private fun saveHistory() {
        val rows = JSONArray()
        for (i in 0 until transcript.childCount) {
            val view = transcript.getChildAt(i) as? TextView ?: continue
            rows.put(view.text.toString())
        }
        getSharedPreferences("nova", MODE_PRIVATE).edit()
            .putString("history", rows.toString()).apply()
    }

    private fun restoreHistory() {
        val raw = getSharedPreferences("nova", MODE_PRIVATE).getString("history", "[]") ?: "[]"
        try {
            val rows = JSONArray(raw)
            for (i in 0 until rows.length()) {
                val item = rows.optString(i)
                val isUser = item.startsWith("YOU\n")
                val label = if (isUser) "YOU" else "NOVA"
                val body = item.substringAfter("\n", item)
                addBubble(label, body, isUser)
            }
        } catch (_: Exception) {
            getSharedPreferences("nova", MODE_PRIVATE).edit().remove("history").apply()
        }
    }

    private fun clearHistory() {
        transcript.removeAllViews()
        getSharedPreferences("nova", MODE_PRIVATE).edit().remove("history").apply()
    }

    private fun closeModel() {
        try { conversation?.close() } catch (_: Exception) {}
        try { engine?.close() } catch (_: Exception) {}
        conversation = null
        engine = null
        sendButton.isEnabled = false
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_MODEL = 1001
    }

    override fun onDestroy() {
        closeModel()
        scope.cancel()
        super.onDestroy()
    }
}
