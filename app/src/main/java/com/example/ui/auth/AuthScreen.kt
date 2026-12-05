package com.example.ui.auth

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.MeyraLanguage
import com.example.ui.theme.*

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    selectedLanguage: MeyraLanguage = MeyraLanguage.ENGLISH,
    onLanguageSelected: (MeyraLanguage) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Attempt silent auto-sign in on screen launch
    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Keep sign in UI visible */ },
            scope = coroutineScope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MeyraBgLight)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MeyraCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Meyra Logo Icon
                Surface(
                    shape = CircleShape,
                    color = MeyraGreenLight,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.img_meyra_icon_1786398008630),
                            contentDescription = "Meyra Digital Clinic Logo",
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                // Title & Subtitle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Meyra AI Plant Doctor",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MeyraGreenDark,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (selectedLanguage) {
                            MeyraLanguage.AMHARIC -> "ዲጂታል የእፅዋት ጤና ክሊኒክ (MDPHC)"
                            MeyraLanguage.OROMO -> "Kiliniikii Fayyaa Muldhata Meyra (MDPHC)"
                            else -> "Digital Plant Health Clinic (MDPHC)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MeyraGreenPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Language Selection Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    MeyraLanguage.entries.forEach { lang ->
                        val isSel = lang == selectedLanguage
                        FilterChip(
                            selected = isSel,
                            onClick = { onLanguageSelected(lang) },
                            label = { Text(lang.nativeName, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MeyraGreenPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Feature Highlights Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MeyraLeafMint.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudSync, contentDescription = null, tint = MeyraGreenPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (selectedLanguage) {
                                    MeyraLanguage.AMHARIC -> "የደመና ምትኬ እና የሰብል ጤና መዝገብ"
                                    MeyraLanguage.OROMO -> "Kuusaa Duumessaa fi Galmee Fayyaa"
                                    else -> "Firebase Cloud Sync & Secure Farm Logs"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MeyraGreenDark
                            )
                        }
                        Text(
                            text = when (selectedLanguage) {
                                MeyraLanguage.AMHARIC -> "የምርመራ ታሪክዎ፣ የድህረ-ምርት ክምችት እና የባዮሳይንስ ማስታወሻዎች በደመና ላይ በሰላም ይቀመጣሉ።"
                                MeyraLanguage.OROMO -> "Seenaan qorannoo midhaanii, oomisha boodaa fi qorichi uumamaa qilleensa irra qophaa'a."
                                else -> "Sign in to synchronize plant health diagnoses, post-harvest batches, and bioscience treatments across all your devices."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MeyraTextDark.copy(alpha = 0.85f),
                            lineHeight = 16.sp
                        )
                    }
                }

                // Error Message Banner if any
                AnimatedVisibility(visible = errorMessage != null) {
                    errorMessage?.let { errorText ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MeyraAlertRed.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MeyraAlertRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorText,
                                    color = MeyraAlertRed,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Visible Google Sign-In Button
                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        AuthManager.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { err ->
                                isLoading = false
                                errorMessage = err
                            },
                            scope = coroutineScope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MeyraGreenPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Signing in with Google...", color = Color.White)
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Google Sign In",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when (selectedLanguage) {
                                MeyraLanguage.AMHARIC -> "በ Google ይግቡ"
                                MeyraLanguage.OROMO -> "Google'n Seenaa"
                                else -> "Sign in with Google"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }
                }

                // Privacy Note
                Text(
                    text = "Zero-trust encrypted database powered by Firebase Firestore",
                    style = MaterialTheme.typography.labelSmall,
                    color = MeyraTextMuted,
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp
                )
            }
        }
    }
}
