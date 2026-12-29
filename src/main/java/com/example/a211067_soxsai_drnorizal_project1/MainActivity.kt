package com.example.a211067_soxsai_drnorizal_project1

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.a211067_soxsai_drnorizal_project1.ui.theme.A211067_Soxsai_DrNorizal_Project1Theme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 9 Navigation Routes: 4 Core Screens + 5 Project 2 Feature/Detail Screens
enum class Project2Screen {
    Home,           // Screen 1: Home Menu & Catalog
    AddSighting,    // Screen 2: Form Input + CameraX & GPS Integration
    Detail,         // Screen 3: Sighting Profile + Photo + Share to Firebase
    SummaryList,    // Screen 4: Local Room Sightings Summary List
    Explorer,       // Screen 5: Live iNaturalist Web API Explorer (Retrofit)
    Camera,         // Screen 6: CameraX Live Capture Sensor
    Location,       // Screen 7: GPS Location Hardware Sensor
    Community,      // Screen 8: Firebase Firestore Community Cloud
    CloudDetail     // Screen 9: Community Cloud Sighting Detail Profile
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            A211067_Soxsai_DrNorizal_Project1Theme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .safeDrawingPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    VerdentEyeProject2App()
                }
            }
        }
    }
}

@Composable
fun VerdentEyeProject2App(
    navController: NavHostController = rememberNavController(),
    viewModel: VerdentEyeViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(state.communityMessage) {
        state.communityMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearCommunityMessage()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Project2Screen.Home.name
    ) {
        // SCREEN 1: HOME MENU (EXACT PROJECT 1 DESIGN & LAYOUT)
        composable(route = Project2Screen.Home.name) {
            VerdentEyeHomeScreen(
                state = state,
                onNavigateToAddForm = { navController.navigate(Project2Screen.AddSighting.name) },
                onNavigateToList = { navController.navigate(Project2Screen.SummaryList.name) },
                onNavigateToExplorer = { navController.navigate(Project2Screen.Explorer.name) },
                onNavigateToCommunity = {
                    viewModel.loadCommunity()
                    navController.navigate(Project2Screen.Community.name)
                },
                onInspectCatalogItem = { species ->
                    viewModel.selectSighting(
                        SightingEntity(
                            id = 0,
                            speciesName = species.title,
                            location = "Malaysian Tropical Forest",
                            threatLevel = "Protected",
                            populationCount = 1,
                            notes = "${species.subtitle}. ${species.careDetails}",
                            photoUri = ""
                        )
                    )
                    navController.navigate(Project2Screen.Detail.name)
                }
            )
        }

        // SCREEN 2: FORM INPUT (PROJECT 1 FORM + CAMERAX & GPS BUTTONS -> ROOM)
        composable(route = Project2Screen.AddSighting.name) {
            AddSightingScreen(
                state = state,
                onSpeciesChange = { viewModel.setSpecies(it) },
                onLocationChange = { viewModel.setLocation(it) },
                onOpenCamera = { navController.navigate(Project2Screen.Camera.name) },
                onOpenLocation = { navController.navigate(Project2Screen.Location.name) },
                onSaveSighting = { name, location, threat, count, notes ->
                    viewModel.addSighting(name, location, threat, count, notes)
                    Toast.makeText(context, "Saved to Local Room DB!", Toast.LENGTH_SHORT).show()
                    navController.navigate(Project2Screen.SummaryList.name) {
                        popUpTo(Project2Screen.Home.name)
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }

        // SCREEN 3: ITEM DETAIL / PROFILE (DETAIL + PHOTO + FIREBASE SYNC)
        composable(route = Project2Screen.Detail.name) {
            SightingDetailScreen(
                sighting = state.selectedSighting,
                onShareToCloud = { item ->
                    viewModel.syncSightingToCloud(item)
                    navController.navigate(Project2Screen.Community.name)
                },
                onDeleteLocal = { item ->
                    viewModel.deleteSighting(item)
                    Toast.makeText(context, "Deleted from Local Room DB", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        // SCREEN 4: SUMMARY LIST (ROOM DATABASE PERSISTED SIGHTINGS)
        composable(route = Project2Screen.SummaryList.name) {
            SightingsListScreen(
                state = state,
                onSelectSighting = { sighting ->
                    viewModel.selectSighting(sighting)
                    navController.navigate(Project2Screen.Detail.name)
                },
                onAddAnother = { navController.navigate(Project2Screen.AddSighting.name) },
                onBackToHome = {
                    navController.popBackStack(Project2Screen.Home.name, inclusive = false)
                }
            )
        }

        // SCREEN 5: LIVE BIODIVERSITY EXPLORER (RETROFIT + INATURALIST API)
        composable(route = Project2Screen.Explorer.name) {
            BiodiversityExplorerScreen(
                state = state,
                onSearch = { query -> viewModel.searchSpecies(query) },
                onUseSpecies = { result ->
                    viewModel.setSpecies(result.name)
                    viewModel.setLocation(result.place)
                    navController.navigate(Project2Screen.AddSighting.name)
                },
                onBack = { navController.popBackStack() }
            )
        }

        // SCREEN 6: CAMERAX CAPTURE
        composable(route = Project2Screen.Camera.name) {
            CameraCaptureScreen(
                onCaptured = { uri ->
                    viewModel.setPhoto(uri.toString())
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        // SCREEN 7: GPS LOCATION SENSOR
        composable(route = Project2Screen.Location.name) {
            GpsLocationScreen(
                onLocated = { lat, lon ->
                    viewModel.setLocation("Lat: %.4f, Lng: %.4f".format(lat, lon))
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        // SCREEN 8: COMMUNITY CONSERVATION (FIREBASE FIRESTORE)
        composable(route = Project2Screen.Community.name) {
            CommunityCloudScreen(
                state = state,
                onSelectCloudSighting = { sighting ->
                    viewModel.selectCloudSighting(sighting)
                    navController.navigate(Project2Screen.CloudDetail.name)
                },
                onSyncLatest = { viewModel.syncLatestToCloud() },
                onRefresh = { viewModel.loadCommunity() },
                onBackToHome = {
                    navController.popBackStack(Project2Screen.Home.name, inclusive = false)
                }
            )
        }

        // SCREEN 9: COMMUNITY CLOUD SIGHTING DETAIL (READ-ONLY FIRESTORE RECORD)
        composable(route = Project2Screen.CloudDetail.name) {
            CloudSightingDetailScreen(
                sighting = state.selectedCloudSighting,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

data class SpeciesItem(
    val imageRes: Int,
    val title: String,
    val subtitle: String,
    val category: String,
    val careDetails: String
)

// -----------------------------------------------------------------------------
// SCREEN 1: HOME MENU (EXACT PROJECT 1 LAYOUT + PROJECT 2 PILLAR SHORTCUTS)
// -----------------------------------------------------------------------------
@Composable
fun VerdentEyeHomeScreen(
    state: AppState,
    onNavigateToAddForm: () -> Unit,
    onNavigateToList: () -> Unit,
    onNavigateToExplorer: () -> Unit,
    onNavigateToCommunity: () -> Unit,
    onInspectCatalogItem: (SpeciesItem) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }

    val allSpecies = listOf(
        SpeciesItem(R.drawable.leaf, "Monstera Deliciosa", "Native to tropical forests", "Flora", "Care: Requires bright indirect light and watering once per week."),
        SpeciesItem(R.drawable.fern, "Boston Fern", "Thrives in moist ecosystems", "Flora", "Care: Keep soil consistently moist and maintain high humidity."),
        SpeciesItem(R.drawable.tree, "Meranti Tree", "Indigenous hardwood tree", "Trees", "Conservation: Protected species under Malaysian forest reserve act."),
        SpeciesItem(R.drawable.fungi, "Reishi Mushroom", "Medicinal forest fungus", "Fungi", "Habitat: Grows at the base of deciduous trees in humid zones."),
        SpeciesItem(R.drawable.pest, "Aphid Infestation", "Common foliage pest", "Pests", "Treatment: Apply neem oil spray to affected leaves immediately.")
    )

    val filteredSpecies = allSpecies.filter { species ->
        (selectedCategory == "All" || species.category == selectedCategory) &&
                (activeFilter.isEmpty() || species.title.contains(activeFilter, ignoreCase = true) ||
                        species.subtitle.contains(activeFilter, ignoreCase = true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // TOP HEADER: LOCATION TAG + PROJECT 2 NAME
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_location),
                        contentDescription = "Location Icon",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Malaysia",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "A211067_Soxsai_DrNorizal_Project2",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // SEARCH BAR & BUTTON (EXACT PROJECT 1 STYLE)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search species...", fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { activeFilter = searchQuery },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(56.dp)
                ) {
                    Text(text = "Search", color = MaterialTheme.colorScheme.onPrimary)
                }
            }

            if (activeFilter.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Results for: $activeFilter",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Clear",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            searchQuery = ""
                            activeFilter = ""
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // HERO BANNER (EXACT PROJECT 1 STYLE -> LINKS TO ADD SIGHTING WITH CAMERA & GPS)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .clickable { onNavigateToAddForm() }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.hero_leaf_bg),
                        contentDescription = "Background",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alpha = 0.3f
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_camera_scan),
                            contentDescription = "Scan Icon",
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Snap & Report Land Species",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap to log SDG 15 sighting with Camera & GPS >",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // QUICK NAVIGATION CARD: LOCAL ROOM SIGHTINGS LOG
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToList() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Sightings Log (${state.sightings.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(
                        text = "View All >",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // QUICK NAVIGATION ROW 2 (PROJECT 2 PILLARS: INATURALIST API + FIREBASE CLOUD)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToExplorer() }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Live Species",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "iNaturalist Explorer >",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToCommunity() }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Community Cloud",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Firebase Firestore >",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // QUICK CATEGORIES (EXACT PROJECT 1 DESIGN)
            Text(
                text = "Explore Quick Categories",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val categories = listOf("Trees", "Flora", "Fungi", "Pests")
                val iconMap = mapOf(
                    "Trees" to R.drawable.tree,
                    "Flora" to R.drawable.flora,
                    "Fungi" to R.drawable.fungi,
                    "Pests" to R.drawable.pest
                )

                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    CategoryItem(
                        iconRes = iconMap[cat] ?: R.drawable.tree,
                        label = cat,
                        isSelected = isSelected,
                        onClick = { selectedCategory = if (isSelected) "All" else cat }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // FEATURED SPECIES CARDS (EXACT PROJECT 1 DESIGN)
            Text(
                text = if (selectedCategory == "All") "Featured Species Care" else "$selectedCategory Species",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                filteredSpecies.forEach { species ->
                    SpeciesCard(
                        species = species,
                        onViewFullProfile = { onInspectCatalogItem(species) }
                    )
                }
            }
        }

        // BOTTOM NAVIGATION BAR (EXACT PROJECT 1 STYLE + PROJECT 2 DESTINATIONS)
        BottomNavigationBar(
            selectedTab = "Home",
            onTabSelected = { tab ->
                when (tab) {
                    "Diagnose" -> onNavigateToAddForm()
                    "My Plants" -> onNavigateToList()
                    "Explorer" -> onNavigateToExplorer()
                    "Cloud" -> onNavigateToCommunity()
                }
            }
        )
    }
}

// -----------------------------------------------------------------------------
// SCREEN 2: FORM INPUT (PROJECT 1 LAYOUT + CAMERAX & GPS HARDWARE SENSORS)
// -----------------------------------------------------------------------------
@Composable
fun AddSightingScreen(
    state: AppState,
    onSpeciesChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenLocation: () -> Unit,
    onSaveSighting: (String, String, String, Int, String) -> Unit,
    onCancel: () -> Unit
) {
    var speciesName by remember(state.draftName) { mutableStateOf(state.draftName) }
    var location by remember(state.draftLocation) { mutableStateOf(state.draftLocation) }
    var countText by rememberSaveable { mutableStateOf("1") }
    var threatLevel by rememberSaveable { mutableStateOf("Low") }
    var notes by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Log New Species Sighting",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Form Input • Room DB + CameraX + GPS Sensor",
            fontSize = 12.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = speciesName,
            onValueChange = {
                speciesName = it
                onSpeciesChange(it)
            },
            label = { Text("Species Name (e.g., Rafflesia)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = location,
            onValueChange = {
                location = it
                onLocationChange(it)
            },
            label = { Text("Forest Reserve / GPS Coordinates") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(10.dp))

        // HARDWARE SENSORS ROW (GPS + CAMERAX)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenLocation() }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Capture GPS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = if (location.isBlank()) "Tap for live GPS >" else "Location set",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenCamera() }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Capture Photo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (state.draftPhoto.isNullOrBlank()) "Open CameraX >" else "Photo attached",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (!state.draftPhoto.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            AsyncImage(
                model = state.draftPhoto,
                contentDescription = "Captured species photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = countText,
            onValueChange = { countText = it.filter { char -> char.isDigit() } },
            label = { Text("Estimated Count Observed") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(12.dp))

        Text("Threat / Vulnerability Level:", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Low", "Moderate", "High").forEach { level ->
                FilterChip(
                    selected = threatLevel == level,
                    onClick = { threatLevel = level },
                    label = { Text(level) }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Field Observations & Habitat Notes") },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            maxLines = 4
        )
        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(onClick = onCancel) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = {
                    val count = countText.toIntOrNull() ?: 1
                    onSaveSighting(speciesName.trim(), location.trim(), threatLevel, count, notes.trim())
                },
                enabled = speciesName.isNotBlank() && location.isNotBlank()
            ) {
                Text("Save to Room DB")
            }
        }
    }
}

// -----------------------------------------------------------------------------
// SCREEN 3: ITEM DETAIL / PROFILE (CARD + PHOTO + FIREBASE SYNC)
// -----------------------------------------------------------------------------
@Composable
fun SightingDetailScreen(
    sighting: SightingEntity?,
    onShareToCloud: (SightingEntity) -> Unit,
    onDeleteLocal: (SightingEntity) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Species Sighting Profile",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Detailed Record • Room Persistence & Cloud Sync",
                fontSize = 12.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (sighting == null) {
                Text("No sighting selected.")
            } else {
                if (sighting.photoUri.isNotBlank()) {
                    AsyncImage(
                        model = sighting.photoUri,
                        contentDescription = "Sighting photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        DetailRow("Species Name", sighting.speciesName)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Observed Location / GPS", sighting.location)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Threat Status", sighting.threatLevel)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Population Count", "${sighting.populationCount} specimen(s)")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Field Notes", sighting.notes.ifBlank { "No additional notes recorded." })
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { onShareToCloud(sighting) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Share to Community Cloud (Firebase)")
                }

                if (sighting.id != 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onDeleteLocal(sighting) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete from Local Room DB", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

// -----------------------------------------------------------------------------
// SCREEN 4: SUMMARY LIST (BACKED BY ROOM DATABASE)
// -----------------------------------------------------------------------------
@Composable
fun SightingsListScreen(
    state: AppState,
    onSelectSighting: (SightingEntity) -> Unit,
    onAddAnother: () -> Unit,
    onBackToHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "Recorded Sightings Summary",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Persisted in Room DB • Total Logged: ${state.sightings.size}",
            fontSize = 12.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (state.sightings.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No sightings saved yet. Tap '+ Add Sighting' to log one!",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.sightings.forEach { item ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSighting(item) }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = item.photoUri,
                                    contentDescription = item.speciesName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.speciesName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${item.location} • Count: ${item.populationCount}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = item.threatLevel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Details >",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onBackToHome, modifier = Modifier.weight(1f)) {
                Text("Home Menu")
            }
            Button(onClick = onAddAnother, modifier = Modifier.weight(1f)) {
                Text("+ Add Sighting")
            }
        }
    }
}

// -----------------------------------------------------------------------------
// SCREEN 5: LIVE BIODIVERSITY EXPLORER (RETROFIT + INATURALIST REST API)
// -----------------------------------------------------------------------------
@Composable
fun BiodiversityExplorerScreen(
    state: AppState,
    onSearch: (String) -> Unit,
    onUseSpecies: (SpeciesResult) -> Unit,
    onBack: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("Rafflesia") }

    // Auto-fetch live data on first open so results appear immediately
    LaunchedEffect(Unit) {
        if (state.apiResults.isEmpty() && !state.apiLoading) {
            onSearch(query)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "Biodiversity Explorer",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Live iNaturalist",
            fontSize = 12.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search iNaturalist (e.g., Rafflesia)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onSearch(query) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(56.dp)
            ) {
                Text("Fetch")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick SDG 15 Malaysian Flora Presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Rafflesia", "Nepenthes", "Meranti", "Fern").forEach { preset ->
                FilterChip(
                    selected = query.equals(preset, ignoreCase = true),
                    onClick = {
                        query = preset
                        onSearch(preset)
                    },
                    label = { Text(preset, fontSize = 11.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            state.apiLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            state.apiError != null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.apiError, color = MaterialTheme.colorScheme.error)
                }
            }
            state.apiResults.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap 'Fetch' to search live species from iNaturalist.",
                        color = Color.Gray
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    state.apiResults.forEach { result ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUseSpecies(result) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = result.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = result.place.ifBlank { "iNaturalist Research Observation" },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                }
                                Text(
                                    text = "Log >",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back to Home")
        }
    }
}

// -----------------------------------------------------------------------------
// SCREEN 6: CAMERAX CAPTURE SCREEN
// -----------------------------------------------------------------------------
@Composable
fun CameraCaptureScreen(
    onCaptured: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var permission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission = it
    }
    LaunchedEffect(Unit) {
        if (!permission) launcher.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "CameraX Field Capture",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Hardware Sensor • Attach Species Photo", fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(16.dp))

            if (permission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            try {
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val imageCapture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .build()
                                capture = imageCapture

                                val selector = when {
                                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                                    else -> null
                                }

                                if (selector != null) {
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        selector,
                                        preview,
                                        imageCapture
                                    )
                                } else {
                                    cameraError = "No camera detected on this device or emulator."
                                }
                            } catch (e: Exception) {
                                cameraError = "Camera initialization failed: ${e.localizedMessage}"
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                cameraError?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        val imageCapture = capture
                        if (imageCapture == null) {
                            Toast.makeText(context, "Camera is still starting...", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val output = File(context.filesDir, "sighting_${System.currentTimeMillis()}.jpg")
                        val opts = ImageCapture.OutputFileOptions.Builder(output).build()
                        imageCapture.takePicture(
                            opts,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                    onCaptured(Uri.fromFile(output))
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Toast.makeText(context, "Capture failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Take Photograph")
                }
            } else {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Camera permission is required to capture species photos.")
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                            Text("Grant Camera Permission")
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

// -----------------------------------------------------------------------------
// SCREEN 7: GPS LOCATION SENSOR SCREEN
// -----------------------------------------------------------------------------
@SuppressLint("MissingPermission")
@Composable
fun GpsLocationScreen(
    onLocated: (Double, Double) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf("Tap the button below to capture your live GPS coordinates.") }
    var isFetching by remember { mutableStateOf(false) }
    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    fun fetchLocation() {
        isFetching = true
        message = "Fetching live GPS coordinates..."
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    isFetching = false
                    onLocated(loc.latitude, loc.longitude)
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            isFetching = false
                            if (last != null) {
                                onLocated(last.latitude, last.longitude)
                            } else {
                                message = "Location unavailable. Set GPS in Emulator Extended Controls (...) or turn on Location."
                            }
                        }
                        .addOnFailureListener {
                            isFetching = false
                            message = "GPS error: ${it.localizedMessage}"
                        }
                }
            }
            .addOnFailureListener {
                isFetching = false
                message = "GPS error: ${it.localizedMessage}"
            }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchLocation()
        } else {
            message = "Location permission denied."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "GPS Location Sensor",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Hardware Sensor • FusedLocationProviderClient", fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(message, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (isFetching) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        enabled = !isFetching,
                        onClick = {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) {
                                fetchLocation()
                            } else {
                                launcher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isFetching) "Locating..." else "Get Current GPS Coordinates")
                    }
                }
            }
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

// -----------------------------------------------------------------------------
// SCREEN 8: COMMUNITY CONSERVATION CLOUD (FIREBASE FIRESTORE)
// -----------------------------------------------------------------------------
@Composable
fun CommunityCloudScreen(
    state: AppState,
    onSelectCloudSighting: (CloudSighting) -> Unit,
    onSyncLatest: () -> Unit,
    onRefresh: () -> Unit,
    onBackToHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "Community Conservation Cloud",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Shared Sightings (${state.communitySightings.size})",
            fontSize = 12.sp,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSyncLatest,
                enabled = state.sightings.isNotEmpty() && !state.communityLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text("Sync Latest")
            }
            OutlinedButton(
                onClick = onRefresh,
                enabled = !state.communityLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text("Refresh Cloud")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (state.communityLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (state.communitySightings.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No cloud sightings loaded yet.\nAdd google-services.json in app/ and tap 'Sync Latest' or share from Sighting Profile.",
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.communitySightings.forEach { item ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCloudSighting(item) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item.imageBytes?.let { bytes ->
                                    AsyncImage(
                                        model = bytes,
                                        contentDescription = item.speciesName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.speciesName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "${item.location.ifBlank { "Location not specified" }} • Count: ${item.populationCount}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = item.threatLevel.ifBlank { "Unknown" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Details >",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            if (item.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.notes,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(onClick = onBackToHome, modifier = Modifier.fillMaxWidth()) {
            Text("Back to Home")
        }
    }
}

// -----------------------------------------------------------------------------
// SCREEN 9: COMMUNITY CLOUD SIGHTING DETAIL (READ-ONLY FIRESTORE RECORD)
// -----------------------------------------------------------------------------
@Composable
fun CloudSightingDetailScreen(
    sighting: CloudSighting?,
    onBack: () -> Unit
) {
    val formattedDate = remember(sighting?.createdAt) {
        val ts = sighting?.createdAt ?: 0L
        if (ts > 0L) {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(ts))
        } else {
            "Not available"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Community Sighting Details",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Shared Record • Firebase Firestore Cloud",
                fontSize = 12.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (sighting == null) {
                Text("No cloud sighting selected.")
            } else {
                sighting.imageBytes?.let { bytes ->
                    AsyncImage(
                        model = bytes,
                        contentDescription = sighting.speciesName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        DetailRow("Species Name", sighting.speciesName)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Observed Location / GPS", sighting.location.ifBlank { "Not specified." })
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Threat Status", sighting.threatLevel.ifBlank { "Not specified." })
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Population Count", "${sighting.populationCount} specimen(s)")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Shared On", formattedDate)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        DetailRow("Field Notes", sighting.notes.ifBlank { "No additional notes recorded." })
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Read-only community record from Firebase Firestore.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back to Community Cloud")
        }
    }
}

// -----------------------------------------------------------------------------
// REUSABLE UI SUB-COMPOSABLES (EXACT PROJECT 1 COMPONENTS)
// -----------------------------------------------------------------------------
@Composable
fun DetailRow(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 12.sp, color = Color.Gray)
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SpeciesCard(species: SpeciesItem, onViewFullProfile: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = species.imageRes),
                    contentDescription = species.title,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = species.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = species.subtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = species.careDetails,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Open Full Species Profile >",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onViewFullProfile() }
                )
            }
        }
    }
}

@Composable
fun CategoryItem(iconRes: Int, label: String, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun BottomNavigationBar(selectedTab: String, onTabSelected: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val navItems = listOf(
            Triple("Home", R.drawable.home, "Home"),
            Triple("Report", R.drawable.diagnose, "Diagnose"),
            Triple("Sightings", R.drawable.myplant, "My Plants"),
            Triple("Explorer", R.drawable.ic_search, "Explorer"),
            Triple("Cloud", R.drawable.ic_more, "Cloud")
        )

        navItems.forEach { (label, iconRes, tabName) ->
            val isSelected = selectedTab == tabName
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onTabSelected(tabName) }
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = label,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
