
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
import java.util.Locale

private val Pink = Color(0xFFE83E80)
private val PalePink = Color(0xFFFFF1F6)
private val Ink = Color(0xFF382630)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("bn", "BD")
            }
        }

        setContent {
            var input by remember { mutableStateOf("") }
            var callInfo by remember { mutableStateOf(false) }

            var messages by remember {
                mutableStateOf(
                    listOf(
                        "মায়া" to "হ্যালো! আমি মায়া। তোমার কথা শুনতে প্রস্তুত। 🌸"
                    )
                )
            }

            fun reply(question: String): String {
                val q = question.lowercase()

                return when {
                    "কেমন" in q ->
                        "আমি ভালো আছি! তোমার দিন কেমন যাচ্ছে?"

                    "নাম" in q ->
                        "আমার নাম মায়া। আমি তোমার AI বন্ধু।"

                    "মন খারাপ" in q || "কষ্ট" in q ->
                        "তোমার কথা শুনতে আমি প্রস্তুত। কী হয়েছে, বলতে চাও?"

                    "ধন্যবাদ" in q ->
                        "তোমাকে স্বাগতম! 🌸"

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

                tts?.speak(
                    answer,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "maya"
                )

                input = ""
            }

            val speechLauncher =
                rememberLauncherForActivityResult(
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

            val permissionLauncher =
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

                        speechLauncher.launch(intent)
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

                        Column(Modifier.weight(1f)) {
                            Text(
                                "Maya AI Friend",
                                color = Pink,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "তোমার কথা, মায়ার সাথে",
                                color = Ink
                            )
                        }

                        Text("♡", color = Pink)
                    }

                    if (callInfo) {

                        Column(
                            Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("🌸", style = MaterialTheme.typography.displayLarge)

                            Spacer(Modifier.height(20.dp))

                            Text(
                                "মায়ার লাইভ ভয়েস কল",
                                color = Pink,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(14.dp))

                            Text(
                                "এখানে ভবিষ্যতে মায়ার সঙ্গে সরাসরি কথা বলা যাবে। সত্যিকারের লাইভ কথোপকথন চালুর জন্য Realtime AI সার্ভার সংযোগ প্রয়োজন।",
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
                            modifier = Modifier
                                .fillMaxWidth()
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
                            modifier = Modifier
                                .weight(1f)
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
                                        Column(
                                            Modifier.padding(13.dp)
                                        ) {
                                            Text(
                                                message.first,
                                                color = Pink,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                message.second,
                                                color = Ink
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            Modifier
                                .fillMaxWidth()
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
                                shape = RoundedCornerShape(22.dp)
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
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
