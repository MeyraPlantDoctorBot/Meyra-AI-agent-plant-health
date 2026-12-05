package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AiAdvisoryEntity
import com.example.data.local.AiMonitoringLogEntity
import com.example.ui.MeyraLanguage
import com.example.ui.MeyraViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminDevScreen(
    viewModel: MeyraViewModel,
    modifier: Modifier = Modifier
) {
    val isAdmin by viewModel.isAuthorizedAdmin.collectAsState()
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val devState by viewModel.adminDevUiState.collectAsState()
    val logs by viewModel.aiMonitoringLogs.collectAsState()
    val advisories by viewModel.aiAdvisories.collectAsState()
    val agriQuota by viewModel.agriQuotaStatus.collectAsState()
    val devQuota by viewModel.devQuotaStatus.collectAsState()

    var selectedSubtab by remember { mutableIntStateOf(0) } // 0=Dev Assistant, 1=AI Monitoring, 2=Expert Review Queue
    var promptInput by remember { mutableStateOf("") }
    var reviewTarget by remember { mutableStateOf<AiAdvisoryEntity?>(null) }

    if (!isAdmin) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MeyraAlertRed.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, MeyraAlertRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_access_denied_card")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Restricted Access",
                        tint = MeyraAlertRed,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = when (selectedLang) {
                            MeyraLanguage.AMHARIC -> "ለአስተዳዳሪዎች ብቻ የተወሰነ"
                            MeyraLanguage.OROMO -> "Bulchitoota Hayyamaman Qofaaf"
                            else -> "Administrator Access Required"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MeyraAlertRed
                    )
                    Text(
                        text = when (selectedLang) {
                            MeyraLanguage.AMHARIC -> "የሶፍትዌር ልማትና ጥገና ረዳት እንዲሁም የAI ቁጥጥር መረጃ ለተፈቀደላቸው አስተዳዳሪዎች ብቻ ነው።"
                            MeyraLanguage.OROMO -> "Gargaaraan misoomaa fi hordoffiin AI bulchitoota hayyamaman qofaaf eeyyamame."
                            else -> "The Software Development & Maintenance AI Assistant and service telemetry are restricted to verified Meyra ILM administrators."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        return
    }

    val quickDevPrompts = when (selectedLang) {
        MeyraLanguage.AMHARIC -> listOf(
            "የFirebase AI Logic እና App Check ጤና ሁኔታን ገምግም",
            "የFirestore ደህንነት ደንቦችን እና PII ጥበቃን አረጋግጥ",
            "ከመስመር ውጭ የRoom ማመሳሰልን እንዴት ማሻሻል ይቻላል?"
        )
        MeyraLanguage.OROMO -> listOf(
            "Haala fayyaa Firebase AI Logic fi App Check qoradhu",
            "Seera nageenya Firestore fi eegumsa PII mirkaneessi",
            "Wal-simsiisa Room offline akkamitti fooyyessina?"
        )
        else -> listOf(
            "Audit current AI latency, fallback frequency, and quota health",
            "Review Firestore security rules for farmer PII isolation and RBAC",
            "Diagnose offline Room-to-Firestore sync recovery checklist"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MeyraGreenDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (selectedLang) {
                            MeyraLanguage.AMHARIC -> "የአስተዳዳሪ ልማት እና AI ቁጥጥር"
                            MeyraLanguage.OROMO -> "Bulchaa: Misooma fi Hordoffii AI"
                            else -> "Admin Dev & AI Operations"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Free-Tier Gemini • App Check Attested • Zero Frontend Key",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "Admin Verified",
                    tint = MeyraAccentHighlight,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        TabRow(
            selectedTabIndex = selectedSubtab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MeyraGreenPrimary
        ) {
            Tab(
                selected = selectedSubtab == 0,
                onClick = { selectedSubtab = 0 },
                modifier = Modifier.testTag("admin_tab_dev_assistant"),
                text = {
                    Text(
                        when (selectedLang) {
                            MeyraLanguage.AMHARIC -> "ልማት AI"
                            MeyraLanguage.OROMO -> "Dev AI"
                            else -> "Dev AI"
                        },
                        fontSize = 12.sp
                    )
                }
            )
            Tab(
                selected = selectedSubtab == 1,
                onClick = { selectedSubtab = 1 },
                modifier = Modifier.testTag("admin_tab_monitoring"),
                text = { Text("Monitoring (${logs.size})", fontSize = 12.sp) }
            )
            Tab(
                selected = selectedSubtab == 2,
                onClick = { selectedSubtab = 2 },
                modifier = Modifier.testTag("admin_tab_review_queue"),
                text = {
                    val pendingCount = advisories.count { it.reviewStatus == "PENDING_EXPERT_REVIEW" }
                    Text("Review ($pendingCount)", fontSize = 12.sp)
                }
            )
        }

        when (selectedSubtab) {
            0 -> {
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
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = when (selectedLang) {
                                        MeyraLanguage.AMHARIC -> "የሶፍትዌር ልማትና ጥገና AI ረዳት"
                                        MeyraLanguage.OROMO -> "Gargaaraa AI Misoomaa fi Suphaa"
                                        else -> "Software Development & Maintenance Assistant"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MeyraGreenDark
                                )
                                Text(
                                    text = "Dev Quota: ${devQuota?.usedToday ?: 0}/${devQuota?.dailyLimit ?: 40} today • Agri Quota: ${agriQuota?.usedToday ?: 0}/${agriQuota?.dailyLimit ?: 25}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MeyraTextMuted
                                )
                                OutlinedTextField(
                                    value = promptInput,
                                    onValueChange = { promptInput = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_dev_prompt_input"),
                                    placeholder = { Text("Ask about Kotlin architecture, Firestore rules, sync bugs, telemetry...") },
                                    minLines = 2,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(quickDevPrompts) { quick ->
                                        SuggestionChip(
                                            onClick = {
                                                promptInput = quick
                                                viewModel.askAdminDevAssistant(quick)
                                            },
                                            label = { Text(quick, fontSize = 11.sp) }
                                        )
                                    }
                                }
                                Button(
                                    onClick = { viewModel.askAdminDevAssistant(promptInput) },
                                    enabled = !devState.isLoading && promptInput.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MeyraGreenPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_dev_send_button")
                                ) {
                                    if (devState.isLoading) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Analyzing System Telemetry...")
                                    } else {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Run Maintenance Analysis", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    devState.errorMessage?.let { err ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MeyraAlertRed.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, MeyraAlertRed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    color = MeyraAlertRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    val outputText = devState.streamingResponse.ifBlank { devState.responseText.orEmpty() }
                    if (outputText.isNotBlank()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.5.dp, MeyraGreenPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Maintenance Output (${devState.modelUsed ?: "Streaming..."})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MeyraGreenPrimary
                                        )
                                        IconButton(
                                            onClick = { viewModel.speakCustomText(outputText) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.VolumeUp, contentDescription = "Read output", tint = MeyraGreenPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(text = outputText, style = MaterialTheme.typography.bodySmall, lineHeight = 18.sp)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                MonitoringDashboardList(logs = logs)
            }

            2 -> {
                ExpertReviewQueueList(
                    advisories = advisories,
                    approvalMessage = devState.approvalMessage,
                    onApproveClick = { reviewTarget = it }
                )
            }
        }
    }

    reviewTarget?.let { target ->
        var expertName by remember { mutableStateOf("Dr. Admin / Lead Agronomist") }
        var expertNotes by remember { mutableStateOf("Verified against Ethiopian DPHC standards.") }
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { Text("Publish Official Advisory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Promote AI preliminary guidance for ${target.cropName} (${target.agroZone}) into an Official Verified Advisory.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = expertName,
                        onValueChange = { expertName = it },
                        label = { Text("Authorizing Expert Name") },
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
                        viewModel.approveAdvisoryAsOfficial(target, expertName, expertNotes)
                        reviewTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MeyraGreenPrimary)
                ) {
                    Text("Approve Official")
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MonitoringDashboardList(logs: List<AiMonitoringLogEntity>) {
    val total = logs.size
    val successCount = logs.count { it.status == "SUCCESS" || it.status == "FALLBACK_SUCCESS" }
    val errorCount = logs.count { it.status in listOf("TIMEOUT", "API_ERROR", "QUOTA_EXCEEDED", "UNAUTHORIZED_DENIED") }
    val avgLatency = if (logs.isEmpty()) 0L else logs.map { it.latencyMs }.average().toLong()
    val sdf = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard("Total Calls", "$total", "Logged requests", MeyraInfoBlue, Modifier.weight(1f))
                MetricCard("Success", "$successCount", "Online Gemini", MeyraGreenPrimary, Modifier.weight(1f))
                MetricCard("Avg Latency", "${avgLatency}ms", "Errors: $errorCount", MeyraWarningOrange, Modifier.weight(1f))
            }
        }

        if (logs.isEmpty()) {
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No AI telemetry events recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(logs) { log ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MeyraCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${log.domain} • ${log.status}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (log.status.contains("SUCCESS")) MeyraGreenDark else MeyraWarningOrange
                            )
                            Text(
                                text = "${log.latencyMs}ms • ${sdf.format(Date(log.createdAt))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MeyraTextMuted
                            )
                        }
                        Text(
                            text = "Model: ${log.modelUsed} | Lang: ${log.languageCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MeyraInfoBlue
                        )
                        if (log.redactedPromptPreview.isNotBlank()) {
                            Text(
                                text = "Sanitized Preview: ${log.redactedPromptPreview}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2
                            )
                        }
                        if (log.errorSummary.isNotBlank()) {
                            Text(
                                text = "Detail: ${log.errorSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MeyraAlertRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpertReviewQueueList(
    advisories: List<AiAdvisoryEntity>,
    approvalMessage: String?,
    onApproveClick: (AiAdvisoryEntity) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        approvalMessage?.let { msg ->
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MeyraGreenLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = MeyraGreenDark,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        if (advisories.isEmpty()) {
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No AI advisories awaiting review yet.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(advisories) { adv ->
                val isApproved = adv.reviewStatus == "OFFICIAL_APPROVED"
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isApproved) MeyraGreenPrimary else MeyraWarningOrange),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${adv.cropName} • ${adv.targetAudience}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = adv.reviewStatus,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isApproved) MeyraGreenDark else MeyraWarningOrange
                            )
                        }
                        Text(text = "Q: ${adv.question}", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = adv.aiDraftRecommendation.take(260),
                            style = MaterialTheme.typography.bodySmall,
                            color = MeyraTextMuted
                        )
                        if (!isApproved) {
                            Button(
                                onClick = { onApproveClick(adv) },
                                colors = ButtonDefaults.buttonColors(containerColor = MeyraGreenPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Review & Publish Official Advisory")
                            }
                        } else {
                            Text(
                                text = "Official Approval: ${adv.expertName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MeyraGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
