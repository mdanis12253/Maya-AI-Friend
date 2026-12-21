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
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val Pink = Color(0xFFE83E80)
private val PalePink = Color(0xFFFFF1F6)
private val Ink = Color(0xFF382630)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    private fun loadMessages(): List<Pair<String, String>> {
        val raw = getSharedPreferences("maya_chat", MODE_PRIVATE)
            .getString("messages", null) ?: return listOf(
            "মায়া" to "হ্যালো! আমি মায়া। তোমার কথা শুনতে প্রস্তুত। 🌸"
        )

        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                item.getString("speaker") to item.getString("text")
            }
        } catch (_: Exception) {
            listOf("মায়া" to "হ্যালো! আমি মায়া। 🌸")
        }
    }

    private fun saveMessages(messages: List<Pair<String, String>>) {
        val array = JSONArray()
        messages.forEach { (speaker, text) ->
            array.put(
                JSONObject()
                    .put("speaker", speaker)
                    .put("text", text)
            )
        }
        getSharedPreferences("maya_chat", MODE_PRIVATE)
            .edit().putString("messages", array.toString()).apply()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Firebase Debug App Check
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
            var showSettings by remember { mutableStateOf(false) }
            var showClearConfirm by remember { mutableStateOf(false) }
            var speakReplies by remember { mutableStateOf(true) }
            var messages by remember { mutableStateOf(loadMessages()) }

            fun reply(question: String): String {
                val q = question.lowercase(Locale.ROOT).trim()
                return when {
                    q.contains("কেমন") ->
                        "আমি মায়া—তোমার কথা শুনছি। তোমার দিন কেমন যাচ্ছে?"
                    q.contains("নাম") ->
                        "আমার নাম মায়া। আমি একটি AI সহায়ক বন্ধু। 🌸"
                    q.contains("মন খারাপ") || q.contains("কষ্ট") ||
                    q.contains("দুঃখ") ->
                        "তোমার এমন লাগছে শুনে খারাপ লাগল। চাইলে কী হয়েছে ধীরে ধীরে বলতে পারো।"
                    q.contains("ধন্যবাদ") ->
                        "তোমাকে স্বাগতম! 🌸"
                    q.contains("হ্যালো") || q.contains("হাই") ->
                        "হ্যালো! আজ কী নিয়ে কথা বলতে চাও?"
                    q.contains("পড়াশোনা") || q.contains("পড়তে") ->
                        "চলো, কাজটাকে ছোট ছোট ধাপে ভাগ করি। কোন বিষয়টি নিয়ে পড়তে চাও?"
                    q.contains("একা") || q.contains("একাকী") ->
                        "একা লাগলে বিশ্বাসযোগ্য কারও সঙ্গে কথা বলাও সাহায্য করতে পারে। চাইলে এখানেও বলতে পারো।"
                    else ->
                        "তোমার কথাটা বুঝতে চাই। আরেকটু বিস্তারিত বলবে? পূর্ণ AI সংযোগ পরের ধাপে যুক্ত করতে হবে।"
                }
            }

            fun sendMessage(text: String) {
                if (text.isBlank()) return

                val answer = reply(text)
                val updated = messages + listOf(
                    "তুমি" to text.trim(),
                    "মায়া" to answer
                )
                messages = updated
                saveMessages(updated)

                if (speakReplies) {
                    tts?.speak(
                        answer,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "maya_reply"
                    )
                }
                input = ""
            }

            val speechLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val spoken = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                if (!spoken.isNullOrBlank()) sendMessage(spoken)
            }

            val permissionLauncher = rememberLauncherForActivityResult(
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
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                        putExtra(
                            RecognizerIntent.EXTRA_PROMPT,
                            "মায়াকে বলুন"
                        )
                    }
                    try {
                        speechLauncher.launch(intent)
                    } catch (_: Exception) {
                        messages = messages + (
                            "মায়া" to "এই ফোনে ভয়েস ইনপুট সেবা পাওয়া যাচ্ছে না।"
                        )
                    }
                }
            }

            MaterialTheme {
                Column(
                    Modifier.fillMaxSize().background(PalePink)
                ) {
                    Row(
                        Modifier.fillMaxWidth()
                            .background(Color.White)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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

                        Column(Modifier.weight(1f)) {
                            Text(
                                "Maya AI Friend",
                                color = Pink,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "তোমার কথা, মায়ার সাথে",
                                color = Ink,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        IconButton(onClick = { showSettings = true }) {
                            Text("⚙", color = Pink)
                        }
                    }

                    if (callInfo) {
                        Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "🌸",
                                style = MaterialTheme.typography.displayLarge
                            )
                            Spacer(Modifier.height(20.dp))
                            Text(
                                "মায়ার লাইভ ভয়েস কল",
                                color = Pink,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "লাইভ কথোপকথনের সুবিধাটি এখনো প্রস্তুত নয়। বর্তমানে মাইক্রোফোন দিয়ে কথা লিখে পাঠাতে এবং উত্তর শুনতে পারবে।",
                                color = Ink
                            )
                            Spacer(Modifier.height(24.dp))
                            Button(
                                onClick = { callInfo = false },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Pink
                                )
                            ) {
                                Text("চ্যাটে ফিরে যান")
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
                                .padding(bottom = 10.dp)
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
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Text(
                                        "☎  লাইভ ভয়েস কল",
                                        color = Pink
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages) { message ->
                                Column(
                                    Modifier.fillMaxWidth(),
                                    horizontalAlignment =
                                        if (message.first == "তুমি")
                                            Alignment.End
                                        else Alignment.Start
                                ) {
                                    Surface(
                                        color =
                                            if (message.first == "তুমি")
                                                Color(0xFFFFD7E6)
                                            else Color.White,
                                        shape = RoundedCornerShape(18.dp)
                                    ) {
                                        Column(Modifier.padding(13.dp)) {
                                            Text(
                                                message.first,
                                                color = Pink,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(message.second, color = Ink)
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            Modifier.fillMaxWidth()
                                .background(Color.White)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.weight(1f),
                                placeholder = {
                                    Text("মায়াকে কিছু বলো...")
                                },
                                shape = RoundedCornerShape(22.dp),
                                maxLines = 3
                            )

                            Spacer(Modifier.width(5.dp))

                            IconButton(
                                onClick = {
                                    permissionLauncher.launch(
                                        Manifest.permission.RECORD_AUDIO
                                    )
                                }
                            ) {
                                Text("🎤")
                            }

                            Button(
                                onClick = { sendMessage(input) },
                                enabled = input.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Pink
                                ),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("পাঠান")
                            }
                        }
                    }
                }

                if (showSettings) {
                    AlertDialog(
                        onDismissRequest = { showSettings = false },
                        title = { Text("মায়ার সেটিংস", color = Pink) },
                        text = {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "উত্তর পড়ে শোনাবে",
                                        modifier = Modifier.weight(1f),
                                        color = Ink
                                    )
                                    Switch(
                                        checked = speakReplies,
                                        onCheckedChange = {
                                            speakReplies = it
                                        }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                TextButton(
                                    onClick = {
                                        showSettings = false
                                        showClearConfirm = true
                                    }
                                ) {
                                    Text(
                                        "চ্যাটের ইতিহাস মুছুন",
                                        color = Pink
                                    )
                                }
                                Text(
                                    "চ্যাটের ইতিহাস এই ফোনেই সংরক্ষিত থাকে।",
                                    color = Ink,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = { showSettings = false }
                            ) {
                                Text("বন্ধ করুন", color = Pink)
                            }
                        }
                    )
                }

                if (showClearConfirm) {
                    AlertDialog(
                        onDismissRequest = {
                            showClearConfirm = false
                        },
                        title = { Text("চ্যাট মুছবেন?") },
                        text = {
                            Text("এই ফোনে সংরক্ষিত কথোপকথন মুছে যাবে।")
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val fresh = listOf(
                                        "মায়া" to "হ্যালো! আমি মায়া। 🌸"
                                    )
                                    messages = fresh
                                    saveMessages(fresh)
                                    showClearConfirm = false
                                }
                            ) {
                                Text("মুছে ফেলুন", color = Pink)
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showClearConfirm = false
                                }
                            ) {
                                Text("বাতিল")
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
