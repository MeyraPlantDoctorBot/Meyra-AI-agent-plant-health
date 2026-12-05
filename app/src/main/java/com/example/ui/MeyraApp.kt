package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.auth.AuthManager
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

enum class MeyraScreenTab(
    val route: String,
    val titleEn: String,
    val titleAm: String,
    val titleOm: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DOCTOR(
        route = "doctor",
        titleEn = "Doctor",
        titleAm = "ዶክተር",
        titleOm = "Doktor",
        selectedIcon = Icons.Filled.Healing,
        unselectedIcon = Icons.Outlined.Healing
    ),
    BIOSCIENCE(
        route = "bioscience",
        titleEn = "Bioscience",
        titleAm = "ባዮሳይንስ",
        titleOm = "Baayosaayinsii",
        selectedIcon = Icons.Filled.Biotech,
        unselectedIcon = Icons.Outlined.Biotech
    ),
    CROP_CARE(
        route = "crop_care",
        titleEn = "Crop Care",
        titleAm = "እፅዋት እንክብካቤ",
        titleOm = "Kunnoottii",
        selectedIcon = Icons.Filled.Eco,
        unselectedIcon = Icons.Outlined.Eco
    ),
    OUTBREAKS(
        route = "outbreaks",
        titleEn = "Alerts",
        titleAm = "ማስጠንቀቂያ",
        titleOm = "Akeekkachiisa",
        selectedIcon = Icons.Filled.WarningAmber,
        unselectedIcon = Icons.Outlined.WarningAmber
    ),
    RECORDS(
        route = "records",
        titleEn = "Records",
        titleAm = "መዝገብ",
        titleOm = "Galmee",
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong
    ),
    ADMIN_DEV(
        route = "admin_dev",
        titleEn = "Admin AI",
        titleAm = "አስተዳዳሪ",
        titleOm = "Bulchaa",
        selectedIcon = Icons.Filled.AdminPanelSettings,
        unselectedIcon = Icons.Outlined.AdminPanelSettings
    )
}


@Composable
fun MeyraApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    if (currentUser == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(currentUser!!.uid) {
            MeyraMainContent(
                currentUser = currentUser!!,
                onSignOut = {
                    currentUser = null
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeyraMainContent(
    currentUser: FirebaseUser,
    onSignOut: () -> Unit,
    viewModel: MeyraViewModel = viewModel(key = currentUser.uid)
) {
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val isAuthorizedAdmin by viewModel.isAuthorizedAdmin.collectAsState()
    var currentTab by remember { mutableStateOf(MeyraScreenTab.DOCTOR) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val visibleTabs = remember(isAuthorizedAdmin) {
        if (isAuthorizedAdmin) {
            MeyraScreenTab.entries
        } else {
            MeyraScreenTab.entries.filter { it != MeyraScreenTab.ADMIN_DEV }
        }
    }

    LaunchedEffect(isAuthorizedAdmin, currentTab) {
        if (!isAuthorizedAdmin && currentTab == MeyraScreenTab.ADMIN_DEV) {
            currentTab = MeyraScreenTab.DOCTOR
        }
    }

    BackHandler(enabled = currentTab != MeyraScreenTab.DOCTOR) {
        currentTab = MeyraScreenTab.DOCTOR
    }

    Scaffold(
        topBar = {
            MeyraTopBar(
                selectedLanguage = selectedLang,
                onLanguageSelected = { viewModel.selectLanguage(it) },
                userEmail = currentUser.email,
                userName = currentUser.displayName,
                onSignOutClicked = {
                    AuthManager.signOut(
                        context = context,
                        credentialManager = credentialManager,
                        onSignOutComplete = onSignOut,
                        scope = coroutineScope
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 0.dp,
                modifier = Modifier.border(1.dp, MeyraCardBorder)
            ) {
                visibleTabs.forEach { tab ->
                    val isSelected = currentTab == tab
                    val tabTitle = when (selectedLang) {
                        MeyraLanguage.AMHARIC -> tab.titleAm
                        MeyraLanguage.OROMO -> tab.titleOm
                        else -> tab.titleEn
                    }

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentTab = tab },
                        modifier = Modifier.testTag("nav_tab_${tab.route}"),
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tabTitle
                            )
                        },
                        label = {
                            Text(
                                text = tabTitle,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MeyraGreenPrimary,
                            selectedTextColor = MeyraGreenPrimary,
                            indicatorColor = MeyraGreenLight,
                            unselectedIconColor = MeyraTextMuted,
                            unselectedTextColor = MeyraTextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MeyraScreenTab.DOCTOR -> DoctorScreen(viewModel = viewModel)
                MeyraScreenTab.BIOSCIENCE -> BioscienceScreen(viewModel = viewModel)
                MeyraScreenTab.CROP_CARE -> CropCareScreen(viewModel = viewModel)
                MeyraScreenTab.OUTBREAKS -> OutbreakScreen(viewModel = viewModel)
                MeyraScreenTab.RECORDS -> RecordsScreen(viewModel = viewModel)
                MeyraScreenTab.ADMIN_DEV -> AdminDevScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MeyraTopBar(
    selectedLanguage: MeyraLanguage,
    onLanguageSelected: (MeyraLanguage) -> Unit,
    userEmail: String? = null,
    userName: String? = null,
    onSignOutClicked: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_meyra_icon_1786398008630),
                        contentDescription = "Meyra Logo",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Meyra AI Plant Doctor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MeyraGreenDark
                        )
                        Text(
                            text = if (!userEmail.isNullOrBlank()) "Cloud: $userEmail" else "Digital Plant Health Clinic (DPHC)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MeyraGreenPrimary,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MeyraGreenPrimary.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MeyraGreenPrimary,
                                modifier = Modifier.size(8.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Cloud Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MeyraGreenPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!userEmail.isNullOrBlank()) {
                        IconButton(
                            onClick = onSignOutClicked,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExitToApp,
                                contentDescription = "Sign out",
                                tint = MeyraTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Language Bar Selector (Afaan Oromo, Amharic, English)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MeyraLanguage.entries.forEach { lang ->
                    val isSelected = lang == selectedLanguage
                    FilterChip(
                        selected = isSelected,
                        onClick = { onLanguageSelected(lang) },
                        label = { Text(lang.nativeName, fontSize = 11.sp) },
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("lang_chip_${lang.code}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MeyraGreenPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }
    }
}
