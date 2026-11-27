package io.github.luffy016.roottoreal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.luffy016.roottoreal.ui.RtrTheme
import io.github.luffy016.roottoreal.ui.EmptyState

enum class Tab(val label: String, val icon: ImageVector) {
    Today("Today", Icons.Filled.Home),
    Recite("Recite", Icons.Filled.Refresh),
    Championship("Champ", Icons.Filled.Star),
    Roadmap("Roadmap", Icons.Filled.DateRange),
    Progress("Progress", Icons.Filled.List),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RtrTheme {
                var tab by rememberSaveable { mutableStateOf(Tab.Today) }
                Scaffold(bottomBar = {
                    NavigationBar {
                        Tab.entries.forEach {
                            NavigationBarItem(
                                selected = tab == it, onClick = { tab = it },
                                icon = { Icon(it.icon, contentDescription = null) },
                                label = { Text(it.label) },
                            )
                        }
                    }
                }) { pad ->
                    EmptyState(Modifier.padding(pad), "No roadmap active", "Import one from the Roadmap tab.")
                }
            }
        }
    }
}
