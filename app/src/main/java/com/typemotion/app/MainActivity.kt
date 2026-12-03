package com.typemotion.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.export.ExportStateHolder
import com.typemotion.app.model.Project
import com.typemotion.app.model.ProjectRepository
import com.typemotion.app.ui.editor.EditorScreen
import com.typemotion.app.ui.effects.EffectsScreen
import com.typemotion.app.ui.export.ExportScreen
import com.typemotion.app.ui.home.HomeScreen
import com.typemotion.app.ui.navigation.BottomSection
import com.typemotion.app.ui.navigation.Screen
import com.typemotion.app.ui.sounds.SoundsScreen
import com.typemotion.app.ui.voices.VoicesScreen
import com.typemotion.app.ui.theme.ThemeMode
import com.typemotion.app.ui.theme.TypeMotionTheme

/**
 * TypeMotion — single-activity host (Part A / Step 2).
 *
 * The Step 1 placeholder HomeScreen is replaced by the real Projects
 * home; the SFX-count proof it carried now lives as a footer line on
 * that home (same counts, same source — not a regression, the real Home
 * replaced the placeholder). Navigation is hand-rolled sealed-class
 * state ([Screen]) with an extensible bottom nav ([BottomSection]):
 * Projects is live; Sounds is live since Step 3 (SFX + sticker
 * library); Voices is live since Step 4 (Gemini + offline voices);
 * Effects is live since Step 5 (colour effects, background remover,
 * flight map, emoji); the AI Agent opens a labelled
 * "coming in Step N" screen, so later parts slot in with no dead ends
 * and no navigation rewrite.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var themeMode by remember { mutableStateOf(ThemeMode.LIGHT) }
            var screen by remember { mutableStateOf<Screen>(Screen.Home) }
            var projects by remember { mutableStateOf(emptyList<Project>()) }

            fun refreshProjects() {
                projects = ProjectRepository.loadAll(this@MainActivity)
            }
            LaunchedEffect(Unit) { refreshProjects() }

            val sfxCount = remember {
                assets.list("sfx")?.count { it.endsWith(".mp3") } ?: 0
            }
            val sfxCc0Count = remember {
                assets.list("sfx-cc0")?.count { it.endsWith(".mp3") } ?: 0
            }

            TypeMotionTheme(mode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            when (val current = screen) {
                                is Screen.Home -> HomeScreen(
                                    projects = projects,
                                    themeMode = themeMode,
                                    onThemeModeChange = { themeMode = it },
                                    sfxCount = sfxCount,
                                    sfxCc0Count = sfxCc0Count,
                                    onNewProject = {
                                        val project = Project(
                                            title = "Video ${projects.size + 1}"
                                        )
                                        ProjectRepository.save(this@MainActivity, project)
                                        refreshProjects()
                                        screen = Screen.Editor(project.id)
                                    },
                                    onOpenProject = { project ->
                                        screen = Screen.Editor(project.id)
                                    },
                                    onDeleteProject = { project ->
                                        ProjectRepository.delete(this@MainActivity, project.id)
                                        refreshProjects()
                                    }
                                )
                                is Screen.Editor -> {
                                    val project = projects.firstOrNull { it.id == current.projectId }
                                        ?: ProjectRepository.load(this@MainActivity, current.projectId)
                                    if (project == null) {
                                        // Redirect outside composition (state
                                        // writes during composition are illegal).
                                        LaunchedEffect(current.projectId) {
                                            screen = Screen.Home
                                        }
                                    } else {
                                        EditorScreen(
                                            project = project,
                                            onProjectChange = { updated ->
                                                ProjectRepository.save(this@MainActivity, updated)
                                                projects = projects.map {
                                                    if (it.id == updated.id) updated else it
                                                }
                                            },
                                            onBack = {
                                                refreshProjects()
                                                screen = Screen.Home
                                            },
                                            onExport = { screen = Screen.Export(it.id) }
                                        )
                                    }
                                }
                                is Screen.Export -> {
                                    val project = projects.firstOrNull { it.id == current.projectId }
                                        ?: ProjectRepository.load(this@MainActivity, current.projectId)
                                    if (project == null) {
                                        LaunchedEffect(current.projectId) {
                                            screen = Screen.Home
                                        }
                                    } else {
                                        ExportScreen(
                                            project = project,
                                            onBack = { screen = Screen.Editor(project.id) },
                                            onDone = {
                                                ExportStateHolder.reset()
                                                refreshProjects()
                                                screen = Screen.Home
                                            }
                                        )
                                    }
                                }
                                is Screen.ComingSoon -> ComingSoonScreen(
                                    section = current.section,
                                    onBackToProjects = { screen = Screen.Home }
                                )
                                is Screen.Sounds -> SoundsScreen(
                                    onBackToProjects = { screen = Screen.Home }
                                )
                                is Screen.Voices -> VoicesScreen(
                                    onBackToProjects = { screen = Screen.Home }
                                )
                                is Screen.Effects -> EffectsScreen(
                                    onBackToProjects = { screen = Screen.Home }
                                )
                            }
                        }
                        // Bottom nav on the top-level sections only —
                        // the editor and export screens are full-screen.
                        if (screen is Screen.Home || screen is Screen.ComingSoon || screen is Screen.Sounds || screen is Screen.Voices || screen is Screen.Effects) {
                            val currentSection = when (val current = screen) {
                                is Screen.Sounds -> BottomSection.SOUNDS
                                is Screen.Voices -> BottomSection.VOICES
                                is Screen.Effects -> BottomSection.EFFECTS
                                is Screen.ComingSoon -> current.section
                                else -> BottomSection.PROJECTS
                            }
                            NavigationBar {
                                for (section in BottomSection.values()) {
                                    NavigationBarItem(
                                        selected = section == currentSection,
                                        onClick = {
                                            screen = when (section) {
                                                BottomSection.PROJECTS -> Screen.Home
                                                BottomSection.SOUNDS -> Screen.Sounds
                                                BottomSection.VOICES -> Screen.Voices
                                                BottomSection.EFFECTS -> Screen.Effects
                                                else -> Screen.ComingSoon(section)
                                            }
                                        },
                                        icon = { Text(section.label.first().toString()) },
                                        label = { Text(section.label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComingSoonScreen(section: BottomSection, onBackToProjects: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = section.label,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Coming in ${section.stepNote}.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "The core editor (Step 2) is ready now — make a video from the Projects tab.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onBackToProjects) {
            Text("Back to Projects")
        }
    }
}
