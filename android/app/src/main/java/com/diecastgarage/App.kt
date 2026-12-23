package com.diecastgarage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.diecastgarage.ui.screens.CarDetailScreen
import com.diecastgarage.ui.screens.GarageScreen
import com.diecastgarage.ui.screens.HomeScreen
import com.diecastgarage.ui.screens.ProfileScreen
import com.diecastgarage.scan.ScanScreen
import com.diecastgarage.ui.screens.SearchScreen
import com.diecastgarage.ui.theme.Ground
import com.diecastgarage.ui.theme.Ink
import com.diecastgarage.ui.theme.Ink2
import com.diecastgarage.ui.theme.OutlineSoft
import com.diecastgarage.ui.theme.SurfaceWhite
import com.diecastgarage.ui.theme.Track
import com.diecastgarage.ui.theme.TrackSoft
import kotlinx.coroutines.launch

private enum class Dest(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Search("Search", Icons.Rounded.Search),
    Garage("Garage", Icons.Rounded.DirectionsCar),
    Profile("Profile", Icons.Rounded.Person),
}

@Composable
fun DieCastApp() {
    var dest by remember { mutableStateOf(Dest.Home) }
    var scanning by rememberSaveable { mutableStateOf(false) }
    val detail = remember { mutableStateListOf<String>() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = detail.isNotEmpty() || dest != Dest.Home) {
        if (detail.isNotEmpty()) detail.removeAt(detail.lastIndex) else dest = Dest.Home
    }

    if (scanning) {
        ScanScreen(
            onClose = { scanning = false },
            onConfirmed = { name ->
                scanning = false
                // Saving to the garage arrives with the garage database step; for now just acknowledge.
                scope.launch { snackbar.showSnackbar("$name noted. Saving to your garage comes with the garage database step.") }
            },
        )
        return
    }

    val inDetail = detail.isNotEmpty()
    Scaffold(
        containerColor = Ground,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!inDetail) {
                ExtendedFloatingActionButton(
                    onClick = { scanning = true },
                    containerColor = Track, contentColor = Ink,
                    shape = RoundedCornerShape(18.dp),
                    elevation = FloatingActionButtonDefaults.elevation(4.dp),
                    icon = { Icon(Icons.Rounded.QrCodeScanner, null) },
                    text = { Text("SCAN", style = MaterialTheme.typography.titleLarge) },
                )
            }
        },
        bottomBar = {
            if (!inDetail) {
                NavigationBar(containerColor = SurfaceWhite, tonalElevation = 0.dp) {
                    Dest.entries.forEach { d ->
                        NavigationBarItem(
                            selected = dest == d, onClick = { dest = d },
                            icon = { Icon(d.icon, null) },
                            label = { Text(d.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF7A2E00), selectedTextColor = Ink,
                                indicatorColor = TrackSoft, unselectedIconColor = Ink2, unselectedTextColor = Ink2,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            if (inDetail) {
                CarDetailScreen(detail.last(), onBack = { detail.removeAt(detail.lastIndex) })
            } else when (dest) {
                Dest.Home -> HomeScreen({ detail.add(it) }, { dest = Dest.Search }, { dest = Dest.Garage })
                Dest.Search -> SearchScreen { detail.add(it) }
                Dest.Garage -> GarageScreen({ detail.add(it) }, { dest = Dest.Search })
                Dest.Profile -> ProfileScreen()
            }
        }
    }
}
