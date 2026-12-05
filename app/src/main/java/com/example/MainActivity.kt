package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.data.firebase.configureAppCheck
import com.example.ui.MeyraApp
import com.example.ui.theme.MeyraTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Must run before any UI, ViewModel, or Firebase operation to enable App Check attestation
    configureAppCheck(this, intent)

    enableEdgeToEdge()
    setContent {
      MeyraTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
          MeyraApp()
        }
      }
    }
  }
}
