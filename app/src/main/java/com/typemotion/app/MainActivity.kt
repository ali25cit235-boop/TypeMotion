package com.typemotion.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.ui.theme.TypeMotionTheme

/**
 * TypeMotion — Step 1 placeholder home screen.
 *
 * Proves the bundled SFX libraries are reachable: counts the files in
 * assets/sfx (MyInstants 100) and assets/sfx-cc0 (CC0 37) at runtime.
 * Real editor UI (text, fonts, animation, export) lands in Step 2.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TypeMotionTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HomeScreen(
                        sfxCount = assets.list("sfx")?.size ?: 0,
                        sfxCc0Count = assets.list("sfx-cc0")?.size ?: 0
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(sfxCount: Int, sfxCc0Count: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "TypeMotion",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Typography video maker — Step 1 skeleton.",
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = "SFX library (MyInstants): $sfxCount sounds",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "SFX library (CC0, safe): $sfxCc0Count sounds",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Editor, fonts, animation and export arrive in Step 2. No ads, ever.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
