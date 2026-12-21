package com.maya.aifriend

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val Pink = Color(0xFFE83E80)
private val PalePink = Color(0xFFFFF1F6)
private val Ink = Color(0xFF382630)

@OptIn(PublicPreviewAPI::class)
class MainActivity : ComponentActivity() {

    private var tts: TextToSpeech? = null
    private var liveSession: LiveSession? = null

    private fun loadMessages(): List<Pair<String, String>> {
        val raw = getSharedPreferences("maya_chat", MODE_PRIVATE)
            .getString("messages", null)
            ?: return listOf(
                "মায়া" to "হ্যালো! আমি মায়া, একটি AI সহায়ক বন্ধু। 🌸"
            )

        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map {
                val item = a.getJSONObject(it)
                item.getString("speaker") to item.getString("text")
            }
        } catch (_: Exception) {
            listOf("মায়া" to "হ্যালো! আমি মায়া। 🌸")
        }
    }

    private fun saveMessages(messages: List<Pair<String, String>>) {
        val a = JSONArray()

        messages.forEach { (speaker, text) ->
            a.put(
                JSONObject()
                    .put("speaker", speaker)
                    .put("text", text)
            )
        }

        getSharedPreferences("maya_chat", MODE_PRIVATE)
            .edit()
            .putString("messages", a.toString())
            .apply()
    }

    private fun startLiveCall(onStatus: (String) -> Unit) {
        if (liveSession != null) {
            onStatus("কল ইতিমধ্যে চালু আছে।")
            return
        }

        onStatus("মায়ার সঙ্গে সংযোগ করা হচ্ছে…")

        lifecycleScope.launch {
            try {
                val model = Firebase.ai(
                    backend = GenerativeBackend.googleAI(),
                    useLimitedUseAppCheckTokens = true
                ).liveModel(
                    modelName = "gemini-4-live",
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                    }
                )

                val session = model.connect()
                liveSession = session
                session.startAudioConversation()

                onStatus("লাইভ কল চালু হয়েছে। কথা বলুন।")

            } catch (e: Exception) {
                liveSession = null
                onStatus(
                    "সংযোগ হয়নি: ${
                        e.localizedMessage ?: "আবার চেষ্টা করুন"
                    }"
                )
            }
        }
    }

    private fun stopLiveCall() {
        try {
            liveSession?.stopAudioConversation()
            liveSession = null
        } catch (_: Exception) {
            liveSession = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        FirebaseAppCheck.getInstance()
            .installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("bn", "BD")
            }
        }

        setContent {
            var input by remember { mutableStateOf("") }
            var callInfo by remember { mutableStateOf(false) }
            var callStatus by remember {
                mutableStateOf("কল শুরু করতে বোতাম চাপুন।")
            }
            var speakReplies by remember { mutableStateOf(true) }
            var isSending by remember { mutableStateOf(false) }
            var messages by remember { mutableStateOf(loadMessages()) }

            fun sendMessage(text: String) {
                val cleanText = text.trim()

                if (cleanText.isBlank() || isSending) return

                isSending = true
                input = ""

                val previousMessages = messages.takeLast(12)

                val updated = messages + ("তুমি" to cleanText)
                messages = updated
                saveMessages(updated)

                lifecycleScope.launch {
                    try {
                        val conversation = previousMessages.joinToString("\n") {
                            "${it.first}: ${it.second}"
                        }

                        val prompt = """
                            তুমি মায়া, Maya AI Friend অ্যাপের একটি AI সহায়ক বন্ধু।
                            তোমার কাজ হলো ব্যবহারকারীর কথা মনোযোগ দিয়ে বোঝা এবং
                            বন্ধুসুলভ, ভদ্র, সহানুভূতিশীল ভাষায় উত্তর দেওয়া।

                            নিয়ম:
                            ১. ব্যবহারকারী বাংলায় লিখলে বাংলায় উত্তর দেবে।
                            ২. ইংরেজিতে লিখলে ইংরেজিতে উত্তর দেবে।
                            ৩. উত্তর সহজ, স্বাভাবিক ও সংক্ষিপ্ত রাখবে।
                            ৪. আগের কথোপকথনের প্রসঙ্গ মাথায় রাখবে।
                            ৫. নিজেকে AI হিসেবে পরিচয় দেবে, মানুষ বলে দাবি করবে না।
                            ৬. কোনো উত্তর না জানলে সেটা পরিষ্কারভাবে বলবে।

                            আগের কথোপকথন:
                            $conversation

                            ব্যবহারকারীর নতুন বার্তা:
                            $cleanText
                        """.trimIndent()

                        val model = Firebase.ai(
                            backend = GenerativeBackend.googleAI()
                        ).generativeModel("gemini-4-hydrogen")

                        val response = model.generateContent(prompt)

                        val answer = response.text
                            ?.takeIf { it.isNotBlank() }
                            ?: "দুঃখিত, এবার উত্তর তৈরি করতে পারিনি। আবার চেষ্টা করবে?"

                        val finalMessages = messages + ("মায়া" to answer)
                        messages = finalMessages
                        saveMessages(finalMessages)

                        if (speakReplies) {
                            tts?.speak(
                                answer,
                                TextToSpeech.QUEUE_FLUSH,
                                null,
                                "maya_reply"
                            )
                        }

                    } catch (e: Exception) {
                        val errorMessage =
                            "দুঃখিত, AI-এর সঙ্গে সংযোগ করা যায়নি। ইন্টারনেট ও Firebase সেটিংস পরীক্ষা করে আবার চেষ্টা করো।"

                        val finalMessages =
                            messages + ("মায়া" to errorMessage)

                        messages = finalMessages
                        saveMessages(finalMessages)

                    } finally {
                        isSending = false
                    }
                }
            }

            val speechLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val spoken = result.data
                    ?.getStringArrayListExtra(
                        RecognizerIntent.EXTRA_RESULTS
                    )
                    ?.firstOrNull()

                if (!spoken.isNullOrBlank()) {
                    sendMessage(spoken)
                }
            }

            val speechPermission =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        val intent = Intent(
                            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
                        ).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE,
                                "bn-BD"
                            )
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                "মায়াকে বলুন"
                            )
                        }

                        try {
                            speechLauncher.launch(intent)
                        } catch (_: Exception) {
                            messages = messages +
                                ("মায়া" to "ভয়েস ইনপুট চালু করা যায়নি।")
                        }
                    }
                }

            val callPermission =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        startLiveCall { callStatus = it }
                    } else {
                        callStatus =
                            "লাইভ কলের জন্য মাইক্রোফোনের অনুমতি প্রয়োজন।"
                    }
                }

            MaterialTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(PalePink)
                ) {

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Pink,
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("🌸")
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column {
                            Text(
                                "Maya AI Friend",
                                color = Pink,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "আমি একটি AI সহায়ক বন্ধু",
                                color = Ink
                            )
                        }
                    }

                    if (callInfo) {

                        Column(
                            Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "🌸",
                                style = MaterialTheme.typography.displayLarge
                            )

                            Text(
                                "মায়ার লাইভ ভয়েস কল",
                                color = Pink,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(16.dp))

                            Text(callStatus, color = Ink)

                            Spacer(Modifier.height(24.dp))

                            Button(
                                onClick = {
                                    callPermission.launch(
                                        Manifest.permission.RECORD_AUDIO
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Pink
                                )
                            ) {
                                Text("☎ কল শুরু করুন")
                            }

                            OutlinedButton(
                                onClick = {
                                    stopLiveCall()
                                    callStatus = "কল শেষ হয়েছে।"
                                }
                            ) {
                                Text("কল শেষ করুন")
                            }

                            TextButton(
                                onClick = {
                                    stopLiveCall()
                                    callInfo = false
                                }
                            ) {
                                Text("চ্যাটে ফিরে যান", color = Pink)
                            }
                        }

                    } else {

                        Surface(
                            color = Pink,
                            shape = RoundedCornerShape(
                                bottomStart = 22.dp,
                                bottomEnd = 22.dp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp)) {

                                Text(
                                    "হ্যালো! আমি মায়া 🌷",
                                    color = Color.White,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "তোমার কথা শুনতে প্রস্তুত।",
                                    color = Color.White
                                )

                                Spacer(Modifier.height(12.dp))

                                Button(
                                    onClick = { callInfo = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White
                                    )
                                ) {
                                    Text(
                                        "☎ লাইভ ভয়েস কল",
                                        color = Pink
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages) { message ->

                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement =
                                        if (message.first == "তুমি")
                                            Arrangement.End
                                        else
                                            Arrangement.Start
                                ) {
                                    Surface(
                                        color =
                                            if (message.first == "তুমি")
                                                Color(0xFFFFD7E6)
                                            else
                                                Color.White,
                                        shape = RoundedCornerShape(18.dp)
                                    ) {
                                        Column(
                                            Modifier.padding(13.dp)
                                        ) {
                                            Text(
                                                message.first,
                                                color = Pink
                                            )
                                            Text(
                                                message.second,
                                                color = Ink
                                            )
                                        }
                                    }
                                }
                            }

                            if (isSending) {
                                item {
                                    Text(
                                        "মায়া উত্তর তৈরি করছে…",
                                        color = Pink
                                    )
                                }
                            }
                        }

                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.weight(1f),
                                placeholder = {
                                    Text("মায়াকে কিছু বলো...")
                                },
                                maxLines = 3,
                                enabled = !isSending
                            )

                            IconButton(
                                onClick = {
                                    speechPermission.launch(
                                        Manifest.permission.RECORD_AUDIO
                                    )
                                },
                                enabled = !isSending
                            ) {
                                Text("🎤")
                            }

                            Button(
                                onClick = { sendMessage(input) },
                                enabled = input.isNotBlank() && !isSending,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Pink
                                )
                            ) {
                                Text("পাঠান")
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        stopLiveCall()
        tts?.shutdown()
        super.onDestroy()
    }
}
