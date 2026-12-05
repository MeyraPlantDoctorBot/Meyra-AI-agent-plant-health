package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.ConsultationAudience
import com.example.data.knowledge.*
import com.example.ui.MeyraLanguage
import com.example.ui.MeyraViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BioscienceScreen(
    viewModel: MeyraViewModel,
    modifier: Modifier = Modifier
) {
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val bioscienceState by viewModel.bioscienceUiState.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()

    val categories = listOf(
        "Bio-Control" to "🔬 Beneficial Microbes",
        "Botanicals" to "🌿 Biopesticides",
        "Nutrition" to "🧬 Cellular Nutrition",
        "Pathogens" to "🦠 Pathogen Biology",
        "Lab Calculator" to "🧮 Bioscience Lab",
        "Compatibility" to "⚡ Compatibility",
        "AI Bioscience" to "💬 /bioscience AI"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Screen Header Banner
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MeyraLeafMint.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, MeyraCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MeyraGreenPrimary,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Biotech,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (selectedLang) {
                                MeyraLanguage.AMHARIC -> "የግብርና ባዮሳይንስ ክህሎት"
                                MeyraLanguage.OROMO -> "Dandeettii Baayosaayinsii Qonnaa"
                                else -> "Agricultural Bioscience Skill"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MeyraGreenDark
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (selectedLang) {
                            MeyraLanguage.AMHARIC -> "ተፈጥሯዊ ማይክሮቦች • የኒም ውህድ • የሴሉላር ንጥረ-ነገር እና ባዮ-ላብ"
                            MeyraLanguage.OROMO -> "Tooftaa baayoloojii • Qoricha Niimii • Soorata seelii fi lab"
                            else -> "Biological Control • Botanicals • Cellular Nutrition & Bio-Calculators"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MeyraTextDark.copy(alpha = 0.8f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MeyraGreenPrimary,
                    modifier = Modifier.clickable {
                        viewModel.runTelegramCommand("/bioscience")
                    }
                ) {
                    Text(
                        text = "/bioscience",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Telegram Bot Command Response Dialog / Banner if triggered
        bioscienceState.commandResponseText?.let { cmdResponse ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = MeyraGreenPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MDPHC Bioscience Assistant Output",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        IconButton(
                            onClick = { viewModel.clearCommandResponse() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = cmdResponse,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Horizontal Category Tabs
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { (catId, catLabel) ->
                val isSelected = bioscienceState.selectedCategory == catId
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.updateBioscienceCategory(catId) },
                    label = { Text(catLabel, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MeyraGreenPrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // Content Display based on selected category
        when (bioscienceState.selectedCategory) {
            "Bio-Control" -> BioControlAgentsList(
                agents = MeyraKnowledgeBase.bioControlAgents,
                onListen = { viewModel.speakCustomText(it) }
            )
            "Botanicals" -> BotanicalBiopesticidesList(
                botanicals = MeyraKnowledgeBase.botanicalBiopesticides,
                onListen = { viewModel.speakCustomText(it) }
            )
            "Nutrition" -> PlantNutritionList(
                nutrients = MeyraKnowledgeBase.plantNutrients,
                onListen = { viewModel.speakCustomText(it) }
            )
            "Pathogens" -> BiosciencePathogensList(
                pathogens = MeyraKnowledgeBase.biosciencePathogens,
                onListen = { viewModel.speakCustomText(it) }
            )
            "Lab Calculator" -> BioscienceLabCalculator(
                calcVolumeLiters = bioscienceState.calcVolumeLiters,
                onVolumeChange = { viewModel.updateCalcVolume(it) }
            )
            "Compatibility" -> BioCompatibilityScreen(
                rules = MeyraKnowledgeBase.bioCompatibilityRules
            )
            "AI Bioscience" -> AskBioscienceAiSection(
                viewModel = viewModel,
                state = bioscienceState,
                selectedLang = selectedLang,
                isSpeaking = isSpeaking
            )
        }
    }
}

@Composable
fun BioControlAgentsList(
    agents: List<BioControlAgent>,
    onListen: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(agents) { agent ->
            var expanded by remember { mutableStateOf(false) }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MeyraCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MeyraLeafMint.copy(alpha = 0.2f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Biotech,
                                        contentDescription = null,
                                        tint = MeyraGreenPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = agent.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = agent.scientificName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MeyraTextMuted
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MeyraGreenPrimary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = agent.organismType,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MeyraGreenDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🎯 Targets: ${agent.targetThreats}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MeyraTextDark
                    )

                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Divider()

                            Text(
                                text = "Biological Mode of Action:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MeyraGreenPrimary
                            )
                            Text(
                                text = agent.modeOfAction,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 18.sp
                            )

                            Text(
                                text = "Application Method & Dosage:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MeyraSoilGold
                            )
                            Text(
                                text = agent.applicationMethod,
                                style = MaterialTheme.typography.bodySmall
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MeyraWarningOrange.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "⚠️ Field Tip: ${agent.localFieldTips}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MeyraTextDark,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        onListen("${agent.name}. ${agent.modeOfAction}. ${agent.applicationMethod}")
                                    }
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Listen Readout", fontSize = 12.sp)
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
fun BotanicalBiopesticidesList(
    botanicals: List<BotanicalBiopesticide>,
    onListen: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(botanicals) { botanical ->
            var expanded by remember { mutableStateOf(false) }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MeyraCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MeyraGreenLight,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Eco,
                                        contentDescription = null,
                                        tint = MeyraGreenPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = botanical.plantName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = botanical.localName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MeyraTextMuted
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MeyraLeafMint.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = "100% Bio-Organic",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MeyraGreenDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "🧪 Active Compound: ${botanical.activeBiomolecule}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MeyraGreenDark
                    )
                    Text(
                        text = "🎯 Controls: ${botanical.targetPests}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MeyraTextMuted
                    )

                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Divider()

                            Text(
                                text = "Biological Mode of Action:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MeyraGreenPrimary
                            )
                            Text(
                                text = botanical.biologicalMechanism,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 18.sp
                            )

                            Text(
                                text = "Farmer Preparation Recipe:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MeyraSoilGold
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = botanical.preparationRecipe,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            Text(
                                text = "Timing & Safety Precautions:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MeyraWarningOrange
                            )
                            Text(
                                text = botanical.safetyAndTiming,
                                style = MaterialTheme.typography.bodySmall
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        onListen("${botanical.plantName}. Recipe: ${botanical.preparationRecipe}. Safety: ${botanical.safetyAndTiming}")
                                    }
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Listen Recipe", fontSize = 12.sp)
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
fun PlantNutritionList(
    nutrients: List<PlantNutrientBioscience>,
    onListen: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(nutrients) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MeyraCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MeyraSoilGold.copy(alpha = 0.2f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = item.symbol,
                                        fontWeight = FontWeight.Bold,
                                        color = MeyraSoilGold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = item.nutrient,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.mobility,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.mobility.startsWith("Mobile")) MeyraInfoBlue else MeyraWarningOrange
                                )
                            }
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = "Physiological Role in Plant:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MeyraGreenPrimary
                    )
                    Text(
                        text = item.physiologicalRole,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "Deficiency Symptoms:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MeyraAlertRed
                    )
                    Text(
                        text = item.deficiencySymptoms,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "Biological & Organic Correction:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MeyraGreenDark
                    )
                    Text(
                        text = item.biologicalCorrection,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun BiosciencePathogensList(
    pathogens: List<BiosciencePathogen>,
    onListen: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(pathogens) { p ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MeyraCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = p.commonName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(text = "${p.scientificName} • ${p.primaryHosts}", style = MaterialTheme.typography.labelSmall, color = MeyraTextMuted)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when (p.category) {
                                "Fungal" -> MeyraSoilGold.copy(alpha = 0.2f)
                                "Bacterial" -> MeyraWarningOrange.copy(alpha = 0.2f)
                                "Viral" -> MeyraAlertRed.copy(alpha = 0.2f)
                                else -> MeyraInfoBlue.copy(alpha = 0.2f)
                            }
                        ) {
                            Text(
                                text = p.category,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(text = "Cellular Mechanism of Infection:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MeyraGreenDark)
                    Text(text = p.cellularMechanism, style = MaterialTheme.typography.bodySmall)

                    Text(text = "Field Diagnosis Symptoms:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MeyraAlertRed)
                    Text(text = p.fieldSymptoms, style = MaterialTheme.typography.bodySmall)

                    Text(text = "Bioscience Control Strategy:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MeyraGreenPrimary)
                    Text(text = p.bioscienceControl, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun BioscienceLabCalculator(
    calcVolumeLiters: Double,
    onVolumeChange: (Double) -> Unit
) {
    // Calculators for:
    // 1. 5% Neem Seed Kernel Extract (50g / L)
    // 2. Aerated Compost Tea (1:5 dilution)
    // 3. Trichoderma bio-seed slurry (10g / kg)
    val neemSeedsGrams = (calcVolumeLiters * 50).toInt()
    val soapMilliliters = (calcVolumeLiters * 1.5).toInt()
    val compostKg = (calcVolumeLiters * 0.2).toInt()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MeyraCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Select Knapsack Sprayer Volume",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10.0, 15.0, 20.0, 50.0).forEach { vol ->
                            val isSel = calcVolumeLiters == vol
                            FilterChip(
                                selected = isSel,
                                onClick = { onVolumeChange(vol) },
                                label = { Text("${vol.toInt()} Liters") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MeyraGreenPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MeyraGreenLight.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MeyraGreenPrimary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Eco, contentDescription = null, tint = MeyraGreenPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "5% Neem Aqueous Extract Recipe",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MeyraGreenDark
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("• Crushed Neem Kernels: $neemSeedsGrams grams (${neemSeedsGrams / 1000.0} kg)", fontWeight = FontWeight.Bold)
                            Text("• Clean Water: ${calcVolumeLiters.toInt()} Liters")
                            Text("• Bar Soap Emulsifier: $soapMilliliters ml (liquid or dissolved soap shavings)")
                            Text("• Soak time: 12 hours in darkness • Spray: Late afternoon", color = MeyraTextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MeyraLeafMint.copy(alpha = 0.3f)),
                border = BorderStroke(1.dp, MeyraCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Grass, contentDescription = null, tint = MeyraGreenDark)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Trichoderma Seed Inoculation Formula",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MeyraGreenDark
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("• Formulation Ratio: 10 grams Trichoderma per 1 kg of seed", fontWeight = FontWeight.Bold)
                            Text("• For 25 kg Seed (1 Timad/0.25 Hectare): 250 grams formulation")
                            Text("• Sticky carrier: Mix with 100ml of 10% jaggery/sugar solution to ensure spore adherence to seed coat before sowing in damp soil.")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BioCompatibilityScreen(
    rules: List<BioCompatibilityEntry>
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Biological Compatibility Matrix",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Never mix living beneficial bio-agents (Trichoderma, Rhizobium) with synthetic copper or broad-spectrum fungicides. Review chemical-microbe compatibility below.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        items(rules) { rule ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (rule.isCompatible) MeyraGreenPrimary else MeyraAlertRed
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "A: ${rule.agentA}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(text = "B: ${rule.agentB}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (rule.isCompatible) MeyraGreenLight else MeyraAlertRed.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = rule.ratingBadge,
                                color = if (rule.isCompatible) MeyraGreenDark else MeyraAlertRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Divider()

                    Text(
                        text = rule.scientificReason,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AskBioscienceAiSection(
    viewModel: MeyraViewModel,
    state: com.example.ui.BioscienceUiState,
    selectedLang: MeyraLanguage,
    isSpeaking: Boolean
) {
    var queryInput by remember { mutableStateOf("") }
    var showExpertApproveDialog by remember { mutableStateOf(false) }

    val agriQuota by viewModel.agriQuotaStatus.collectAsState()
    val isAuthorizedExpert by viewModel.isAuthorizedExpert.collectAsState()
    val officialAdvisories by viewModel.officialAdvisories.collectAsState()

    val quickQuestions = when (selectedLang) {
        MeyraLanguage.AMHARIC -> listOf(
            "ትሪኮደርማ የስር መበስበስን እንዴት ይከላከላል?",
            "የኒም ቅጠል እና የመዳብ ፈንገስ ማጥፊያ አብሮ መርጨት ይቻላል?",
            "ለበቆሎ ተምች (Fall Armyworm) የIPM እርምጃ ምንድነው?"
        )
        MeyraLanguage.OROMO -> listOf(
            "Trichoderma tortoraa hundee akkamitti ittisa?",
            "Qoricha Niimii fi koopparii walitti makuun ni danda'amaa?",
            "Raammoo boqolloo (Fall Armyworm) tooftaa IPMtiin akkamitti to'anna?"
        )
        else -> listOf(
            "How does Trichoderma suppress root rot?",
            "Can I spray neem with copper fungicide?",
            "What is the IPM threshold for Fall Armyworm in Maize?",
            "How does Rhizobium fix nitrogen in faba bean?"
        )
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MeyraCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = MeyraGreenPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (selectedLang) {
                                    MeyraLanguage.AMHARIC -> "የግብርና AI ረዳት"
                                    MeyraLanguage.OROMO -> "Gargaaraa AI Qonnaa"
                                    else -> "Meyra Agricultural AI Assistant"
                                },
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        agriQuota?.let { quota ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MeyraGreenLight
                            ) {
                                Text(
                                    text = "${quota.remainingToday}/${quota.dailyLimit} left",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MeyraGreenDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = when (selectedLang) {
                            MeyraLanguage.AMHARIC -> "ለገበሬዎች፣ ለልማት ሠራተኞች እና ለአግሮኖሚስቶች የAI ምክር (በባለሙያ ከመጽደቁ በፊት ቅድመ-ምክር ነው)።"
                            MeyraLanguage.OROMO -> "Gorsa AI qotee bultootaa, ogeeyyii misoomaa fi agronoomistootaaf (osoo hin mirkanaa'in dursaa dha)."
                            else -> "Tailored guidance for farmers, development agents, and agronomists in English, Afaan Oromo, and Amharic. AI guidance is preliminary pending expert verification."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MeyraTextMuted
                    )

                    Text(
                        text = when (selectedLang) {
                            MeyraLanguage.AMHARIC -> "ተጠቃሚ ሚና ይምረጡ፡"
                            MeyraLanguage.OROMO -> "Gahee fayyadamaa filadhu:"
                            else -> "Consultation Role:"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ConsultationAudience.entries) { audience ->
                            val isSelected = state.selectedAudience == audience
                            val roleLabel = when (selectedLang) {
                                MeyraLanguage.AMHARIC -> audience.labelAm
                                MeyraLanguage.OROMO -> audience.labelOm
                                else -> audience.labelEn
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateAgriculturalAudience(audience) },
                                label = { Text(roleLabel, fontSize = 11.sp) },
                                modifier = Modifier.testTag("audience_chip_${audience.wireValue}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MeyraGreenPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = queryInput,
                        onValueChange = { queryInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agri_ai_question_input"),
                        placeholder = {
                            Text(
                                when (selectedLang) {
                                    MeyraLanguage.AMHARIC -> "የሰብል ወይም የባዮሳይንስ ጥያቄ ይጠይቁ..."
                                    MeyraLanguage.OROMO -> "Gaaffii qonnaa ykn baayosaayinsii gaafadhu..."
                                    else -> "Ask any agricultural or bioscience question..."
                                },
                                fontSize = 13.sp
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (queryInput.isNotBlank() && !state.isAiLoading) {
                                        viewModel.askBioscienceAi(queryInput)
                                    }
                                },
                                modifier = Modifier.testTag("agri_ai_send_button")
                            ) {
                                Icon(Icons.Default.Send, contentDescription = "Ask Agricultural AI", tint = MeyraGreenPrimary)
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Text(
                        text = when (selectedLang) {
                            MeyraLanguage.AMHARIC -> "ፈጣን ጥያቄዎች፡"
                            MeyraLanguage.OROMO -> "Gaaffii Ariifataa:"
                            else -> "Quick Questions:"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickQuestions) { q ->
                            SuggestionChip(
                                onClick = {
                                    if (!state.isAiLoading) {
                                        queryInput = q
                                        viewModel.askBioscienceAi(q)
                                    }
                                },
                                label = { Text(q, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        if (state.isAiLoading) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MeyraCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = MeyraGreenPrimary,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Generating preliminary advisory...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MeyraGreenPrimary
                            )
                        }
                        if (state.streamingAnswer.isNotBlank()) {
                            Text(
                                text = state.streamingAnswer,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }

        state.aiError?.let { errorMsg ->
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MeyraAlertRed.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, MeyraAlertRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agri_ai_error_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = errorMsg,
                            color = MeyraAlertRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedButton(
                            onClick = {
                                if (queryInput.isNotBlank()) viewModel.askBioscienceAi(queryInput)
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }

        state.aiAnswer?.let { answer ->
            val advisory = state.latestAdvisory
            val isOfficialApproved = advisory?.reviewStatus == "OFFICIAL_APPROVED"
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, if (isOfficialApproved) MeyraGreenPrimary else MeyraWarningOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agri_ai_answer_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isOfficialApproved) "Official Approved Advisory" else "Preliminary AI Guidance",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isOfficialApproved) MeyraGreenDark else MeyraWarningOrange
                                )
                                Text(
                                    text = "Model: ${state.aiModelUsed ?: "gemini"} • ${state.selectedAudience.labelEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MeyraTextMuted
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (isSpeaking) viewModel.stopSpeaking() else viewModel.speakCustomText(answer)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                    contentDescription = "Voice Readout",
                                    tint = if (isSpeaking) MeyraAlertRed else MeyraGreenPrimary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isOfficialApproved) MeyraGreenLight else MeyraWarningOrange.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isOfficialApproved) {
                                    "OFFICIAL VERIFIED by ${advisory?.expertName}: ${advisory?.expertNotes}"
                                } else {
                                    when (selectedLang) {
                                        MeyraLanguage.AMHARIC -> "ቅድመ-ምክር፡ ይፋዊ ምክር ከመሆኑ በፊት በአግሮኖሚስት/ባለሙያ መረጋገጥ አለበት።"
                                        MeyraLanguage.OROMO -> "GORSA DURSAA: Ogeessa qonnaatiin osoo hin mirkanaa'in gorsa idilee miti."
                                        else -> "PRELIMINARY — REQUIRES EXPERT REVIEW before becoming an official farmer advisory."
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isOfficialApproved) MeyraGreenDark else MeyraWarningOrange,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Divider()

                        Text(
                            text = answer,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )

                        if (isAuthorizedExpert && advisory != null && !isOfficialApproved) {
                            Button(
                                onClick = { showExpertApproveDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MeyraGreenPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("approve_official_advisory_button")
                            ) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Approve Official Advisory")
                            }
                        }
                    }
                }
            }
        }

        if (officialAdvisories.isNotEmpty()) {
            item {
                Text(
                    text = when (selectedLang) {
                        MeyraLanguage.AMHARIC -> "በባለሙያ የጸደቁ ይፋዊ ምክሮች"
                        MeyraLanguage.OROMO -> "Gorsaalee Idilee Ogeessaan Mirkanaa'an"
                        else -> "Official Verified Advisories"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MeyraGreenDark
                )
            }
            items(officialAdvisories.take(5)) { official ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MeyraGreenLight.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MeyraGreenPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = official.title.ifBlank { "${official.cropName} Official Advisory" },
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MeyraGreenDark
                        )
                        Text(
                            text = "Verified by ${official.approvedByName} • ${official.agroZone}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MeyraGreenPrimary
                        )
                        Text(
                            text = official.advisoryText,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 5
                        )
                    }
                }
            }
        }
    }

    if (showExpertApproveDialog && state.latestAdvisory != null) {
        var expertName by remember { mutableStateOf("Authorized Meyra Agronomist") }
        var expertNotes by remember { mutableStateOf("Reviewed and approved for field extension.") }
        AlertDialog(
            onDismissRequest = { showExpertApproveDialog = false },
            title = { Text("Publish Official Advisory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = expertName,
                        onValueChange = { expertName = it },
                        label = { Text("Agronomist Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expertNotes,
                        onValueChange = { expertNotes = it },
                        label = { Text("Verification Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.approveAdvisoryAsOfficial(
                            advisory = state.latestAdvisory,
                            expertName = expertName.ifBlank { "Authorized Agronomist" },
                            expertNotes = expertNotes.ifBlank { "Approved for farmer guidance." }
                        )
                        showExpertApproveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MeyraGreenPrimary)
                ) {
                    Text("Publish Official")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpertApproveDialog = false }) { Text("Cancel") }
            }
        )
    }
}
