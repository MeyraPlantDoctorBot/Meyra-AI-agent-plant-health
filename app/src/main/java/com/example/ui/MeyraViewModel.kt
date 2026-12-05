package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MeyraRepository
import com.example.data.ai.AiDomain
import com.example.data.ai.ConsultationAudience
import com.example.data.ai.QuotaStatus
import com.example.data.api.AiServiceException
import com.example.data.api.DiagnosticResult
import com.example.data.api.PlantDoctorAiEngine
import com.example.data.firebase.FirestoreOfficialAdvisory
import com.example.data.local.AiAdvisoryEntity
import com.example.data.local.AiMonitoringLogEntity
import com.example.data.local.CropHealthRecordEntity
import com.example.data.local.FarmerProfileEntity
import com.example.data.local.PostHarvestRecordEntity
import com.example.data.local.TreatmentHistoryEntity
import com.example.data.voice.VoiceSpeechManager
import com.example.data.weather.AgroWeatherCondition
import com.example.data.weather.AgroWeatherService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class MeyraLanguage(val code: String, val displayName: String, val nativeName: String) {
    ENGLISH("EN", "English", "English"),
    AMHARIC("AM", "Amharic", "አማርኛ"),
    OROMO("OM", "Afaan Oromo", "Afaan Oromo")
}

data class BioscienceUiState(
    val selectedCategory: String = "Bio-Control",
    val searchQuery: String = "",
    val calcVolumeLiters: Double = 15.0,
    val calcCropType: String = "Maize / Coffee",
    val selectedAgentA: String = "Trichoderma harzianum (Bio-Fungus)",
    val selectedAgentB: String = "Copper Oxychloride (Synthetic Fungicide)",
    val selectedAudience: ConsultationAudience = ConsultationAudience.FARMER,
    val selectedCropContext: String = "Coffee / Maize / Teff",
    val aiQuestion: String = "",
    val streamingAnswer: String = "",
    val aiAnswer: String? = null,
    val aiModelUsed: String? = null,
    val latestAdvisory: AiAdvisoryEntity? = null,
    val aiError: String? = null,
    val isAiLoading: Boolean = false,
    val commandResponseText: String? = null
)

data class AdminDevUiState(
    val question: String = "",
    val streamingResponse: String = "",
    val responseText: String? = null,
    val modelUsed: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val approvalMessage: String? = null
)

data class DiagnosisUiState(
    val selectedCrop: String = "Coffee",
    val symptomInput: String = "",
    val growthStage: String = "Vegetative / Flowering",
    val locationRegion: String = "Jimma, Oromia",
    val capturedImage: Bitmap? = null,
    val isRecordingVoice: Boolean = false,
    val voiceTranscript: String = "",
    val isLoading: Boolean = false,
    val streamingPreview: String = "",
    val currentResult: DiagnosticResult? = null,
    val errorMessage: String? = null,
    val followUpQuestions: List<String> = emptyList(),
    val followUpAnswers: Map<String, String> = emptyMap(),
    val isDetectingGps: Boolean = false,
    val showCameraGuide: Boolean = false
)

class MeyraViewModel(application: Application) : AndroidViewModel(application) {

    val repository = MeyraRepository(application.applicationContext)
    private val speechManager = VoiceSpeechManager(application.applicationContext)
    private val agroWeatherService = AgroWeatherService(application.applicationContext)

    private val _selectedLanguage = MutableStateFlow(MeyraLanguage.ENGLISH)
    val selectedLanguage: StateFlow<MeyraLanguage> = _selectedLanguage.asStateFlow()

    private val _diagnosisUiState = MutableStateFlow(DiagnosisUiState())
    val diagnosisUiState: StateFlow<DiagnosisUiState> = _diagnosisUiState.asStateFlow()

    private val _bioscienceUiState = MutableStateFlow(BioscienceUiState())
    val bioscienceUiState: StateFlow<BioscienceUiState> = _bioscienceUiState.asStateFlow()

    private val _adminDevUiState = MutableStateFlow(AdminDevUiState())
    val adminDevUiState: StateFlow<AdminDevUiState> = _adminDevUiState.asStateFlow()

    private val _agroWeather = MutableStateFlow(AgroWeatherCondition())
    val agroWeather: StateFlow<AgroWeatherCondition> = _agroWeather.asStateFlow()

    private val _isAuthorizedAdmin = MutableStateFlow(false)
    val isAuthorizedAdmin: StateFlow<Boolean> = _isAuthorizedAdmin.asStateFlow()

    private val _isAuthorizedExpert = MutableStateFlow(false)
    val isAuthorizedExpert: StateFlow<Boolean> = _isAuthorizedExpert.asStateFlow()

    private val _agriQuotaStatus = MutableStateFlow<QuotaStatus?>(null)
    val agriQuotaStatus: StateFlow<QuotaStatus?> = _agriQuotaStatus.asStateFlow()

    private val _devQuotaStatus = MutableStateFlow<QuotaStatus?>(null)
    val devQuotaStatus: StateFlow<QuotaStatus?> = _devQuotaStatus.asStateFlow()

    val isSpeaking: StateFlow<Boolean> = speechManager.isSpeaking
    val spokenText: StateFlow<String> = speechManager.spokenText

    val farmerProfile: StateFlow<FarmerProfileEntity> = repository.farmerProfile
        .map { it ?: FarmerProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FarmerProfileEntity())

    val cropHealthRecords: StateFlow<List<CropHealthRecordEntity>> = repository.cropHealthRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val postHarvestRecords: StateFlow<List<PostHarvestRecordEntity>> = repository.postHarvestRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val treatmentHistory: StateFlow<List<TreatmentHistoryEntity>> = repository.treatmentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiMonitoringLogs: StateFlow<List<AiMonitoringLogEntity>> = repository.aiMonitoringLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiAdvisories: StateFlow<List<AiAdvisoryEntity>> = repository.aiAdvisories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val officialAdvisories: StateFlow<List<FirestoreOfficialAdvisory>> = repository.observeOfficialAdvisories()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        updateSelectedCrop("Coffee")
        fetchGpsWeather()
        syncCloudData()
        refreshAccessAndQuotas()
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.shutdown()
    }

    fun refreshAccessAndQuotas() {
        viewModelScope.launch {
            _isAuthorizedAdmin.value = repository.isAuthorizedAdmin()
            _isAuthorizedExpert.value = repository.isAuthorizedExpert()
            _agriQuotaStatus.value = repository.getQuotaStatus(AiDomain.AGRICULTURAL)
            _devQuotaStatus.value = repository.getQuotaStatus(AiDomain.DEV_MAINTENANCE)
        }
    }

    fun selectLanguage(language: MeyraLanguage) {
        _selectedLanguage.value = language
        _diagnosisUiState.update {
            it.copy(followUpQuestions = generateFollowUpQuestions(it.selectedCrop, language.code))
        }
    }

    fun updateSelectedCrop(crop: String) {
        _diagnosisUiState.update {
            it.copy(
                selectedCrop = crop,
                followUpQuestions = generateFollowUpQuestions(crop, _selectedLanguage.value.code)
            )
        }
    }

    fun updateSymptomInput(symptoms: String) {
        _diagnosisUiState.update { it.copy(symptomInput = symptoms) }
    }

    fun updateGrowthStage(stage: String) {
        _diagnosisUiState.update { it.copy(growthStage = stage) }
    }

    fun updateLocationRegion(region: String) {
        _diagnosisUiState.update { it.copy(locationRegion = region) }
    }

    fun setCapturedImage(bitmap: Bitmap?) {
        _diagnosisUiState.update { it.copy(capturedImage = bitmap) }
    }

    fun toggleCameraGuide(show: Boolean) {
        _diagnosisUiState.update { it.copy(showCameraGuide = show) }
    }

    fun fetchGpsWeather() {
        _diagnosisUiState.update { it.copy(isDetectingGps = true) }
        viewModelScope.launch {
            try {
                val location = agroWeatherService.getCurrentLocation()
                if (location != null) {
                    val weather = agroWeatherService.getAgroWeatherForCoordinates(
                        location.latitude,
                        location.longitude
                    )
                    _agroWeather.value = weather
                    _diagnosisUiState.update {
                        it.copy(
                            locationRegion = weather.locationName,
                            isDetectingGps = false
                        )
                    }
                } else {
                    val fallbackWeather = agroWeatherService.getAgroWeatherForCoordinates(7.6734, 36.8344)
                    _agroWeather.value = fallbackWeather
                    _diagnosisUiState.update { it.copy(isDetectingGps = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _diagnosisUiState.update { it.copy(isDetectingGps = false) }
            }
        }
    }

    fun speakDiagnosisResult(result: DiagnosticResult) {
        val speechText = buildString {
            append("${result.cropName}: ${result.diagnosisTitle}. ")
            append("Explanation: ${result.fullExplanation}. ")
            append("Recommended IPM: ${result.ipmStrategy}. ")
            if (result.safeChemicalOptions.isNotBlank()) {
                append("Safety Warning: ${result.dosageAndSafety}")
            }
        }
        speechManager.speak(speechText, _selectedLanguage.value.code)
    }

    fun speakCustomText(text: String) {
        speechManager.speak(text, _selectedLanguage.value.code)
    }

    fun stopSpeaking() {
        speechManager.stop()
    }

    fun toggleVoiceRecording() {
        val currentlyRecording = _diagnosisUiState.value.isRecordingVoice
        if (!currentlyRecording) {
            _diagnosisUiState.update { it.copy(isRecordingVoice = true) }
        } else {
            val transcript = when (_selectedLanguage.value) {
                MeyraLanguage.AMHARIC -> "በቡናው ቅጠል ላይ ቢጫና ብርቱካናማ ነጠብጣቦች ታይተዋል። ቅጠሎቹም እየረገፉ ነው"
                MeyraLanguage.OROMO -> "Baala bunnaa irra waanti dimaafi keelloon mul'ata. Baallis harca'aa jira"
                MeyraLanguage.ENGLISH -> "Yellow orange spots appear under coffee leaves and leaves are dropping prematurely."
            }
            _diagnosisUiState.update {
                it.copy(
                    isRecordingVoice = false,
                    symptomInput = transcript,
                    voiceTranscript = transcript
                )
            }
        }
    }

    fun onSpeechRecognized(text: String) {
        _diagnosisUiState.update {
            it.copy(
                isRecordingVoice = false,
                symptomInput = if (it.symptomInput.isBlank()) text else "${it.symptomInput}. $text",
                voiceTranscript = text
            )
        }
    }

    fun answerFollowUpQuestion(question: String, answer: String) {
        _diagnosisUiState.update {
            val updatedAnswers = it.followUpAnswers.toMutableMap()
            updatedAnswers[question] = answer
            it.copy(followUpAnswers = updatedAnswers)
        }
    }

    fun runDiagnosis() {
        val state = _diagnosisUiState.value
        val answersText = state.followUpAnswers.entries.joinToString("; ") { "${it.key}: ${it.value}" }
        val currentWeather = _agroWeather.value
        val weatherContext = "Microclimate: ${currentWeather.temperatureCelsius}°C, ${currentWeather.humidityPercent}% humidity (${currentWeather.conditionDescription})"

        val combinedSymptoms = if (answersText.isNotBlank()) {
            "${state.symptomInput}. Additional observations: $answersText. [Weather: $weatherContext]"
        } else {
            "${state.symptomInput.ifBlank { "Unusual spot marks and yellowing on foliage" }}. [Weather: $weatherContext]"
        }

        _diagnosisUiState.update {
            it.copy(isLoading = true, errorMessage = null, streamingPreview = "")
        }

        viewModelScope.launch {
            try {
                val result = repository.performDiagnosisAndSave(
                    cropName = state.selectedCrop,
                    symptoms = combinedSymptoms,
                    bitmapImage = state.capturedImage,
                    languageCode = _selectedLanguage.value.code,
                    regionLocation = state.locationRegion,
                    growthStage = state.growthStage,
                    audience = _bioscienceUiState.value.selectedAudience,
                    onStreamUpdate = { partial ->
                        _diagnosisUiState.update { it.copy(streamingPreview = partial) }
                    }
                )
                _diagnosisUiState.update {
                    it.copy(isLoading = false, currentResult = result, streamingPreview = "")
                }
                refreshAccessAndQuotas()
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiServiceException) {
                _diagnosisUiState.update {
                    it.copy(isLoading = false, streamingPreview = "", errorMessage = e.message)
                }
                refreshAccessAndQuotas()
            } catch (e: Exception) {
                _diagnosisUiState.update {
                    it.copy(
                        isLoading = false,
                        streamingPreview = "",
                        errorMessage = e.localizedMessage ?: "Diagnosis failed."
                    )
                }
            }
        }
    }

    fun logManualFieldCaseWithoutAi() {
        val state = _diagnosisUiState.value
        _diagnosisUiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val result = repository.logManualFieldDiagnosis(
                    cropName = state.selectedCrop,
                    symptoms = state.symptomInput.ifBlank { "Manual field inspection recorded offline/without AI" },
                    languageCode = _selectedLanguage.value.code
                )
                _diagnosisUiState.update { it.copy(isLoading = false, currentResult = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _diagnosisUiState.update {
                    it.copy(isLoading = false, errorMessage = "Record save failed: ${e.message}")
                }
            }
        }
    }

    fun resetDiagnosisForm() {
        _diagnosisUiState.value = DiagnosisUiState(
            selectedCrop = _diagnosisUiState.value.selectedCrop,
            followUpQuestions = generateFollowUpQuestions(
                _diagnosisUiState.value.selectedCrop,
                _selectedLanguage.value.code
            )
        )
    }

    fun syncCloudData() {
        viewModelScope.launch {
            repository.syncCloudToLocal()
        }
    }

    fun validateDiagnosis(
        localId: Long,
        firestoreId: String?,
        agronomistName: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.validateCropDiagnosis(localId, firestoreId, agronomistName, notes)
            val current = _diagnosisUiState.value.currentResult
            if (current != null && current.localRecordId == localId) {
                _diagnosisUiState.update {
                    it.copy(
                        currentResult = current.copy(
                            validationStatus = "VALIDATED",
                            agronomistName = agronomistName,
                            agronomistNotes = notes
                        )
                    )
                }
            }
        }
    }

    fun toggleRecordResolved(id: Long, currentStatus: Boolean, firestoreId: String? = null) {
        viewModelScope.launch {
            repository.markRecordResolved(id, !currentStatus, firestoreId)
        }
    }

    fun updateProfile(name: String, phone: String, region: String, zone: String, hectares: Double) {
        viewModelScope.launch {
            repository.saveProfile(
                FarmerProfileEntity(
                    id = "default_farmer",
                    name = name,
                    phone = phone,
                    region = region,
                    zoneWoreda = zone,
                    farmSizeHectares = hectares,
                    preferredLanguage = _selectedLanguage.value.code
                )
            )
        }
    }

    fun savePostHarvestRecord(crop: String, kg: Double, moisture: Double, method: String) {
        viewModelScope.launch {
            repository.addPostHarvestRecord(
                PostHarvestRecordEntity(
                    cropName = crop,
                    harvestQuantityKg = kg,
                    moistureContentPercent = moisture,
                    storageMethod = method,
                    expectedLossReductionPercent = if (method.contains("PICS")) 85 else 45,
                    marketTarget = "Local Cooperative Union"
                )
            )
        }
    }

    fun saveTreatmentRecord(
        cropRecordId: Long = 0,
        cropName: String,
        treatmentName: String,
        treatmentType: String,
        dosage: String,
        notes: String = "",
        effectiveness: String = "Effective"
    ) {
        viewModelScope.launch {
            repository.addTreatmentRecord(
                TreatmentHistoryEntity(
                    cropRecordId = cropRecordId,
                    cropName = cropName,
                    treatmentName = treatmentName,
                    treatmentType = treatmentType,
                    appliedDosage = dosage,
                    notes = notes,
                    effectiveness = effectiveness
                )
            )
        }
    }

    private fun generateFollowUpQuestions(crop: String, langCode: String): List<String> {
        return when (crop) {
            "Coffee" -> when (langCode) {
                "AM" -> listOf("በቅጠሉ ስር ብርቱካናማ ብናኝ አለ?", "የቡና ፍሬዎች ጥቁር እና የደረቁ ናቸው?", "የፀሐይ ብርሃን የሚያገኝበት ደረጃ?")
                "OM" -> listOf("Baala jala daaraa keelloon ni jiraa?", "Iji bunnaa gurraacha'ee qoraa?", "Sadarkaa gaaddisa mukaa?")
                else -> listOf("Is there orange dust on leaf undersides?", "Are coffee berries turning black and dry?", "What is the shade tree coverage density?")
            }
            "Maize" -> when (langCode) {
                "AM" -> listOf("በቆሎው እምብርት ውስጥ ጉድጓድና ፍግ አለ?", "የቅጠል ስንጥቆች አሉ?", "የወደቁ እንቁላሎች ታይተዋል?")
                "OM" -> listOf("Sondii boqolloo keessa boojitoonni ni jiru?", "Baalli tarsa'eeraa?", "Hanqaaquun raammos mul'ateeraa?")
                else -> listOf("Is there chewed whorl damage and frass?", "Are leaves torn with saw-tooth edges?", "Are caterpillars visible in central leaves?")
            }
            "Teff" -> when (langCode) {
                "AM" -> listOf("ቅጠሎች ላይ ቀይ ወይም ቡናማ ነጠብጣብ አለ?", "እፅዋቱ መሬት ላይ ወድቋል?", "የአፈር እርጥበት ደረጃ?")
                "OM" -> listOf("Baala allaa irra mallattoon diimaan jiraa?", "Midhaan lafatti kuffiseeraa?", "Bishaan lafaa fi dhiibbaa biyyee?")
                else -> listOf("Are there reddish-brown rust pustules?", "Is the teff crop lodging (falling over)?", "Is field drainage adequate?")
            }
            else -> when (langCode) {
                "AM" -> listOf("የተጎዳው ክፍል ቅጠል፣ ግንድ ወይስ ፍሬ ነው?", "ምልክቱ መቼ ተጀመረ?", "በአቅራቢያ ያሉ ሌሎች ተክሎች ተጎድተዋል?")
                "OM" -> listOf("Miidhaan baala, mujaas ykn fira irra jiraa?", "Mallattoon yoom eegale?", "Biqiltuun biraa ni miidhameeraa?")
                else -> listOf("Is damage primarily on leaves, stems, or fruit?", "How many days ago did symptoms appear?", "Are neighboring farm plots affected?")
            }
        }
    }

    // ==========================================
    // CAPABILITY 1: AGRICULTURAL AI ASSISTANT
    // ==========================================

    fun updateBioscienceCategory(category: String) {
        _bioscienceUiState.update { it.copy(selectedCategory = category) }
    }

    fun updateCalcVolume(liters: Double) {
        _bioscienceUiState.update { it.copy(calcVolumeLiters = liters) }
    }

    fun updateAgriculturalAudience(audience: ConsultationAudience) {
        _bioscienceUiState.update { it.copy(selectedAudience = audience) }
    }

    fun askBioscienceAi(question: String) {
        if (question.isBlank()) return
        val state = _bioscienceUiState.value
        val zone = _diagnosisUiState.value.locationRegion
        _bioscienceUiState.update {
            it.copy(
                aiQuestion = question,
                isAiLoading = true,
                streamingAnswer = "",
                aiAnswer = null,
                aiError = null
            )
        }
        viewModelScope.launch {
            try {
                val advisory = repository.askAgriculturalAssistant(
                    question = question,
                    cropContext = state.selectedCropContext,
                    agroZone = zone,
                    audience = state.selectedAudience,
                    languageCode = _selectedLanguage.value.code,
                    onStreamUpdate = { partial ->
                        _bioscienceUiState.update { it.copy(streamingAnswer = partial) }
                    }
                )
                _bioscienceUiState.update {
                    it.copy(
                        isAiLoading = false,
                        streamingAnswer = "",
                        aiAnswer = advisory.aiDraftRecommendation,
                        aiModelUsed = advisory.modelUsed,
                        latestAdvisory = advisory,
                        aiError = null
                    )
                }
                refreshAccessAndQuotas()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bioscienceUiState.update {
                    it.copy(
                        isAiLoading = false,
                        streamingAnswer = "",
                        aiError = e.localizedMessage ?: "Agricultural AI request failed."
                    )
                }
                refreshAccessAndQuotas()
            }
        }
    }

    fun approveAdvisoryAsOfficial(
        advisory: AiAdvisoryEntity,
        expertName: String,
        expertNotes: String
    ) {
        viewModelScope.launch {
            val result = repository.approveAiAdvisoryAsOfficial(advisory, expertName, expertNotes)
            result.onSuccess {
                _bioscienceUiState.update {
                    it.copy(
                        latestAdvisory = if (it.latestAdvisory?.id == advisory.id) {
                            advisory.copy(
                                reviewStatus = "OFFICIAL_APPROVED",
                                expertName = expertName,
                                expertNotes = expertNotes
                            )
                        } else {
                            it.latestAdvisory
                        }
                    )
                }
                _adminDevUiState.update {
                    it.copy(approvalMessage = "Official advisory published for ${advisory.cropName}.")
                }
            }.onFailure { err ->
                _bioscienceUiState.update {
                    it.copy(aiError = err.message ?: "Official advisory approval rejected.")
                }
                _adminDevUiState.update {
                    it.copy(errorMessage = err.message ?: "Approval denied.")
                }
            }
        }
    }

    fun runTelegramCommand(command: String) {
        val result = PlantDoctorAiEngine.executeTelegramBotCommand(
            command = command,
            languageCode = _selectedLanguage.value.code
        )
        _bioscienceUiState.update { it.copy(commandResponseText = result) }
    }

    fun clearCommandResponse() {
        _bioscienceUiState.update { it.copy(commandResponseText = null) }
    }

    // ==========================================
    // CAPABILITY 2: ADMIN SOFTWARE DEV & MAINTENANCE ASSISTANT
    // ==========================================

    fun askAdminDevAssistant(question: String) {
        if (question.isBlank()) return
        _adminDevUiState.update {
            it.copy(
                question = question,
                isLoading = true,
                streamingResponse = "",
                responseText = null,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            try {
                val (reply, modelUsed) = repository.askAdminDevAssistant(
                    adminQuestion = question,
                    languageCode = _selectedLanguage.value.code,
                    onStreamUpdate = { partial ->
                        _adminDevUiState.update { it.copy(streamingResponse = partial) }
                    }
                )
                _adminDevUiState.update {
                    it.copy(
                        isLoading = false,
                        streamingResponse = "",
                        responseText = reply,
                        modelUsed = modelUsed,
                        errorMessage = null
                    )
                }
                refreshAccessAndQuotas()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _adminDevUiState.update {
                    it.copy(
                        isLoading = false,
                        streamingResponse = "",
                        errorMessage = e.localizedMessage ?: "Admin AI error."
                    )
                }
                refreshAccessAndQuotas()
            }
        }
    }

    fun clearAdminMessages() {
        _adminDevUiState.update { it.copy(errorMessage = null, approvalMessage = null) }
    }
}
