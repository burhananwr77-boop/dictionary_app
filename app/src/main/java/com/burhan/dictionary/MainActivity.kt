package com.burhan.dictionary

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

data class Entry(val en: String, val ar: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this)
        setContent { MaterialTheme { App() } }
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<Entry>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var showCamera by remember { mutableStateOf(false) }
    var ocrResult by remember { mutableStateOf("") }
    var interstitial by remember { mutableStateOf<InterstitialAd?>(null) }

    LaunchedEffect(Unit) {
        InterstitialAd.load(context, "ca-app-pub-3940256099942544/1033173712",
            AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
            })
        entries = withContext(Dispatchers.IO) {
            try {
                context.assets.open("dict.txt").bufferedReader().readLines()
                    .mapNotNull { line ->
                        val p = line.split("\t", limit = 2)
                        if (p.size == 2) Entry(p[0], p[1]) else null
                    }
            } catch (e: Exception) { emptyList() }
        }
    }

    val results = remember(query, entries) {
        if (query.isBlank()) emptyList()
        else entries.filter {
            it.en.startsWith(query, true) || it.ar.startsWith(query)
        }.take(100)
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("English - Arabic Dictionary", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        if (entries.isEmpty()) Text("Loading dictionary...")
        else Text("${entries.size} words, works offline")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search English or Arabic") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(results) { e ->
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(e.en, style = MaterialTheme.typography.titleMedium)
                    Text(e.ar, style = MaterialTheme.typography.bodyLarge)
                }
                HorizontalDivider()
            }
        }
    }
}
