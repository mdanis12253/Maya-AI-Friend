
package com.maya.aifriend

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) {
            tts?.language = Locale("bn", "BD")
        }

        setContent {
            var input by remember { mutableStateOf("") }
            var messages by remember {
                mutableStateOf(
                    listOf("মায়া" to "হ্যালো! আমি মায়া। তোমার কথা শুনতে প্রস্তুত।")
                )
            }

            fun reply(question: String): String {
                val q = question.lowercase()
                return when {
                    "কেমন" in q ->
                        "আমি ভালো আছি! তোমার দিন কেমন যাচ্ছে?"
                    "নাম" in q ->
                        "আমার নাম মায়া। আমি তোমার AI সহকারী।"
                    "মন খারাপ" in q || "কষ্ট" in q ->
                        "তোমার মন খারাপ শুনে খারাপ লাগছে। চাইলে কী হয়েছে আমাকে বলতে পারো।"
                    "ধন্যবাদ" in q ->
                        "তোমাকে স্বাগতম! আর কিছু জানতে চাও?"
                    "হ্যালো" in q || "হাই" in q ->
                        "হ্যালো! আজ কী নিয়ে কথা বলতে চাও?"
                    else ->
                        "তোমার কথা বুঝতে চেষ্টা করছি। আরেকটু বিস্তারিত বলবে?"
                }
            }

            fun sendMessage(text: String) {
                if (text.isBlank()) return
                val answer = reply(text)
                messages = messages + listOf(
                    "তুমি" to text,
                    "মায়া" to answer
                )
                tts?.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "maya")
                input = ""
            }

            val speechLauncher =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    val spoken = result.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                        ?.firstOrNull()
                    if (!spoken.isNullOrBlank()) sendMessage(spoken)
                }

            val permissionLauncher =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        intent.putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "মায়াকে বলুন")
                        speechLauncher.launch(intent)
                    }
                }

            MaterialTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF2F8F4))
                ) {
                    Text(
                        "🌸 মায়া AI বন্ধু",
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF087443))
                            .padding(20.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages) { message ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment =
                                    if (message.first == "তুমি")
                                        Alignment.End else Alignment.Start
                            ) {
                                Surface(
                                    color = if (message.first == "তুমি")
                                        Color(0xFFD6F2DF)
                                    else Color.White,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(message.first)
                                        Text(message.second)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("মায়াকে কিছু বলো...") }
                        )

                        Spacer(Modifier.width(6.dp))

                        IconButton(onClick = {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }) {
                            Text("🎤")
                        }

                        Button(onClick = {
                            sendMessage(input)
                        }) {
                            Text("পাঠান")
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
