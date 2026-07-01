package com.dds.discipline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dds.discipline.ui.navigation.NavGraph
import com.dds.discipline.ui.theme.DigitalDisciplineSystemTheme

/**
 * Single-Activity entry point for the Digital Discipline System.
 *
 * MainActivity's only responsibility is to bootstrap the theme and hand
 * control to [NavGraph]. All UI composition happens inside the navigation
 * graph — never directly in this class.
 *
 * Future sprints may add:
 *  - Permission pre-checks before setContent.
 *  - Deep-link intent handling via [NavController.handleDeepLink].
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DigitalDisciplineSystemTheme {
                NavGraph()
            }
        }
    }
}