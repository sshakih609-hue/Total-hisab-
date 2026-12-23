package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLang
import com.example.data.AppStrings
import com.example.data.AppTab
import com.example.data.ChartScope
import com.example.data.ChartTab
import com.example.data.ControlStatusFilter
import com.example.data.DailyMarketGroup
import com.example.data.FullChartSnapshot
import com.example.data.HisabConstants
import com.example.data.HisabRepository
import com.example.data.HistoryViewMode
import com.example.data.LedgerDoc
import com.example.data.LedgerMemberDoc
import com.example.data.PannaFilter
import com.example.data.ParsedResult
import com.example.data.SavedChartRecord
import com.example.data.SharedLedgerRepository
import com.example.data.SlipCardData
import com.example.data.SlipFormat
import com.example.data.SlipRecord
import com.example.data.SlipViewMode
import com.example.data.UnitMode
import com.example.data.formatAmount
import com.example.data.mergeInto
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HisabUiState(
    val lang: AppLang = AppLang.HI,
    val unit: UnitMode = UnitMode.RS,
    val currentTab: AppTab = AppTab.HISAB,
    val lockedMarket: String = "कल्याण",
    val lockedSession: String = "ओपन",
    val inputText: String = "",
    val livePreview: ParsedResult = ParsedResult(),
    val allSlips: List<SlipRecord> = emptyList(),
    // Active market+session today
    val activeSlips: List<SlipRecord> = emptyList(),
    val activeMap1: Map<String, Int> = emptyMap(),
    val activeMap2: Map<String, Int> = emptyMap(),
    val activeMap3: Map<String, Int> = emptyMap(),
    val totS1: Int = 0,
    val totS2: Int = 0,
    val totS3: Int = 0,
    val totGrand: Int = 0,
    val totalCount: Int = 0,
    val loadCount: Int = 0,
    // Chart screen
    val chartTab: ChartTab = ChartTab.ANK1,
    val chartScope: ChartScope = ChartScope.SESSION,
    val pannaFilter: PannaFilter = PannaFilter.ALL,
    val chartMap1: Map<String, Int> = emptyMap(),
    val chartMap2: Map<String, Int> = emptyMap(),
    val chartMap3: Map<String, Int> = emptyMap(),
    val chartGrandTotal: Int = 0,
    val chartOpenTotal: Int = 0,
    val chartCloseTotal: Int = 0,
    val chartJodiFullTotal: Int = 0,
    // Slip screen
    val slipViewMode: SlipViewMode = SlipViewMode.MARKET,
    val slipFormat: SlipFormat = SlipFormat.ALL,
    val slipMarketFilter: String = "ALL",
    val slipSessionFilter: String = "ALL",
    val slipDateFilter: String = "",
    val slipCards: List<SlipCardData> = emptyList(),
    // History & Saved Charts
    val historyViewMode: HistoryViewMode = HistoryViewMode.DAILY,
    val historyMarketFilter: String = "ALL",
    val historyDateFilter: String = "",
    val historyTotal: Int = 0,
    val historyFilteredSlips: List<SlipRecord> = emptyList(),
    val dailyGroups: List<DailyMarketGroup> = emptyList(),
    val allSavedCharts: List<SavedChartRecord> = emptyList(),
    val filteredSavedCharts: List<SavedChartRecord> = emptyList(),
    // Control (ON/OFF) screen
    val controlMarketFilter: String = "ALL",
    val controlSessionFilter: String = "ALL",
    val controlDateFilter: String = "",
    val controlStatusFilter: ControlStatusFilter = ControlStatusFilter.ALL,
    val controlSlips: List<SlipRecord> = emptyList(),
    val controlTotalSum: Int = 0,
    val controlLoadingSum: Int = 0,
    val controlTotalOnCount: Int = 0,
    val controlLoadOnCount: Int = 0,
    val controlExcludedCount: Int = 0,
    // Modals
    val selectedDayKey: String? = null,
    val activeChartPreview: FullChartSnapshot? = null,
    val showFriendsSheet: Boolean = false,
    val todayISO: String = "",
    // Shared Friend Groups (Cloud)
    val currentUserId: String = "",
    val userDisplayName: String = "",
    val activeLedgerId: String = "",
    val userLedgers: List<LedgerDoc> = emptyList(),
    val activeLedgerMembers: List<LedgerMemberDoc> = emptyList(),
    val isCloudBusy: Boolean = false,
    val cloudError: String? = null,
) {
    val activeLoadingTotal: Int
        get() = activeMap1.values.sum() + activeMap2.values.sum() + activeMap3.values.sum()

    val chartLoadingTotal: Int
        get() = chartMap1.values.sum() + chartMap2.values.sum() + chartMap3.values.sum()

    val selectedDayGroup: DailyMarketGroup?
        get() = selectedDayKey?.let { key ->
            dailyGroups.firstOrNull { it.key == key }
                ?: buildGroupsFromAll(allSlips).firstOrNull { it.key == key }
        }

    val activeLedger: LedgerDoc?
        get() = userLedgers.firstOrNull { it.id == activeLedgerId }

    val isFriendMode: Boolean
        get() {
            val ledger = activeLedger ?: return false
            return currentUserId.isNotBlank() && ledger.ownerId != currentUserId
        }
}

private fun buildGroupsFromAll(recs: List<SlipRecord>): List<DailyMarketGroup> {
    val buckets = LinkedHashMap<String, MutableDayBucket>()
    for (r in recs) {
        val sess = r.session.ifBlank { "ओपन" }
        val key = "${r.dateISO}||${r.market}"
        val b = buckets.getOrPut(key) { MutableDayBucket(key, r.dateISO, r.market) }
        if (r.inTotal) {
            b.tc++
            b.s1 += r.s1
            b.s2 += r.s2
            b.s3 += r.s3
            b.total += r.total
            when (sess) {
                "ओपन" -> b.op += r.total
                "क्लोज़" -> b.cl += r.total
                else -> b.jf += r.total
            }
        }
        if (r.inLoading) {
            b.lc++
            b.lTot += r.total
            mergeInto(b.m1, r.map1)
            mergeInto(b.m2, r.map2)
            mergeInto(b.m3, r.map3)
        }
        b.slips.add(r)
    }
    return buckets.values
        .sortedWith(compareByDescending<MutableDayBucket> { it.dateISO }.thenByDescending { it.total })
        .map { b ->
            DailyMarketGroup(
                key = b.key,
                dateISO = b.dateISO,
                market = b.market,
                s1 = b.s1,
                s2 = b.s2,
                s3 = b.s3,
                total = b.total,
                lTot = b.lTot,
                openTotal = b.op,
                closeTotal = b.cl,
                jodiFullTotal = b.jf,
                totalCount = b.tc,
                loadCount = b.lc,
                map1 = b.m1,
                map2 = b.m2,
                map3 = b.m3,
                slips = b.slips,
            )
        }
}

private class MutableDayBucket(
    val key: String,
    val dateISO: String,
    val market: String,
    var s1: Int = 0,
    var s2: Int = 0,
    var s3: Int = 0,
    var total: Int = 0,
    var lTot: Int = 0,
    var op: Int = 0,
    var cl: Int = 0,
    var jf: Int = 0,
    var tc: Int = 0,
    var lc: Int = 0,
    val m1: MutableMap<String, Int> = LinkedHashMap(),
    val m2: MutableMap<String, Int> = LinkedHashMap(),
    val m3: MutableMap<String, Int> = LinkedHashMap(),
    val slips: MutableList<SlipRecord> = ArrayList(),
)

class HisabViewModel(
    appContext: Context,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val sharedRepo: SharedLedgerRepository,
) : ViewModel() {
    private val repository = HisabRepository(appContext.applicationContext)
    private val today = todayDateIso()
    private var localSlipsCache: List<SlipRecord> = emptyList()
    private var cloudSlipsCache: List<SlipRecord> = emptyList()
    private var activeLedgerJobs: MutableList<Job> = mutableListOf()
    private var pendingLedgerId: String? = null
    private var activeLedgerIsOwner: Boolean? = null

    private val _uiState = MutableStateFlow(
        HisabUiState(
            lang = repository.getLanguage(),
            unit = repository.getUnitMode(),
            lockedMarket = repository.getLockedMarket(),
            lockedSession = repository.getLockedSession(),
            slipDateFilter = today,
            historyDateFilter = today,
            controlDateFilter = today,
            todayISO = today,
            currentUserId = currentUserId,
            userDisplayName = userDisplayName,
        ),
    )
    val uiState: StateFlow<HisabUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.allSlips.collect { slips ->
                localSlipsCache = slips
                if (_uiState.value.activeLedgerId.isBlank()) {
                    _uiState.update { recompute(it.copy(allSlips = slips, todayISO = todayDateIso())) }
                }
            }
        }
        viewModelScope.launch {
            repository.allSavedCharts.collect { saved ->
                _uiState.update { recompute(it.copy(allSavedCharts = saved)) }
            }
        }
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                val profRes = sharedRepo.ensureUserProfile(userDisplayName)
                profRes.onSuccess { prof ->
                    val savedLedger = prof.activeLedgerId
                    if (savedLedger.isNotBlank()) {
                        val existing = _uiState.value.userLedgers.firstOrNull { it.id == savedLedger }
                        if (existing != null) {
                            attachLedgerListeners(savedLedger, isOwner = existing.ownerId == currentUserId)
                        } else {
                            pendingLedgerId = savedLedger
                        }
                    }
                }.onFailure { err ->
                    Log.w("HisabVM", "Could not sync user profile", err)
                }
            }
            viewModelScope.launch {
                sharedRepo.observeUserLedgers(currentUserId)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w("HisabVM", "Error observing user ledgers", fsErr ?: error)
                        _uiState.update { it.copy(cloudError = (fsErr ?: error).localizedMessage) }
                    }
                    .collect { ledgers ->
                        val pending = pendingLedgerId
                        if (!pending.isNullOrBlank()) {
                            val match = ledgers.firstOrNull { it.id == pending }
                            pendingLedgerId = null
                            if (match != null) {
                                _uiState.update { it.copy(userLedgers = ledgers) }
                                attachLedgerListeners(match.id, isOwner = match.ownerId == currentUserId)
                                return@collect
                            }
                        }

                        var reattachLedger: LedgerDoc? = null
                        _uiState.update { st ->
                            val activeId = st.activeLedgerId
                            val match = if (activeId.isBlank()) null else ledgers.firstOrNull { it.id == activeId }
                            if (activeId.isNotBlank() && match == null) {
                                detachLedgerListeners()
                                recompute(
                                    st.copy(
                                        userLedgers = ledgers,
                                        activeLedgerId = "",
                                        activeLedgerMembers = emptyList(),
                                        allSlips = localSlipsCache,
                                    ),
                                )
                            } else {
                                if (match != null) {
                                    val shouldBeOwner = match.ownerId == currentUserId
                                    if (activeLedgerIsOwner != shouldBeOwner) {
                                        reattachLedger = match
                                    }
                                }
                                val nextTab = if (match != null && match.ownerId != currentUserId &&
                                    st.currentTab != AppTab.HISAB && st.currentTab != AppTab.SLIP
                                ) {
                                    AppTab.HISAB
                                } else {
                                    st.currentTab
                                }
                                st.copy(userLedgers = ledgers, currentTab = nextTab)
                            }
                        }
                        reattachLedger?.let { l ->
                            attachLedgerListeners(l.id, isOwner = l.ownerId == currentUserId)
                        }
                    }
            }
        }
    }

    private fun detachLedgerListeners() {
        activeLedgerJobs.forEach { it.cancel() }
        activeLedgerJobs.clear()
        cloudSlipsCache = emptyList()
        activeLedgerIsOwner = null
    }

    private fun attachLedgerListeners(ledgerId: String, isOwner: Boolean) {
        detachLedgerListeners()
        if (ledgerId.isBlank()) {
            pendingLedgerId = null
            _uiState.update {
                recompute(
                    it.copy(
                        activeLedgerId = "",
                        activeLedgerMembers = emptyList(),
                        allSlips = localSlipsCache,
                        cloudError = null,
                    ),
                )
            }
            return
        }
        activeLedgerIsOwner = isOwner
        _uiState.update { st ->
            val nextTab = if (!isOwner && st.currentTab != AppTab.HISAB && st.currentTab != AppTab.SLIP) {
                AppTab.HISAB
            } else {
                st.currentTab
            }
            st.copy(
                activeLedgerId = ledgerId,
                currentTab = nextTab,
                activeLedgerMembers = if (isOwner) st.activeLedgerMembers else emptyList(),
                cloudError = null,
            )
        }
        val slipsJob = viewModelScope.launch {
            sharedRepo.observeLedgerSlips(ledgerId, isOwner = isOwner)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w("HisabVM", "Error observing shared slips", fsErr ?: error)
                    _uiState.update { it.copy(cloudError = (fsErr ?: error).localizedMessage) }
                }
                .collect { slips ->
                    cloudSlipsCache = slips
                    _uiState.update { recompute(it.copy(allSlips = slips, todayISO = todayDateIso())) }
                }
        }
        activeLedgerJobs.add(slipsJob)
        if (isOwner) {
            val membersJob = viewModelScope.launch {
                sharedRepo.observeLedgerMembers(ledgerId, isOwner = true)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w("HisabVM", "Error observing members", fsErr ?: error)
                    }
                    .collect { members ->
                        _uiState.update { it.copy(activeLedgerMembers = members) }
                    }
            }
            activeLedgerJobs.add(membersJob)
        }
    }

    fun openFriendsSheet() {
        _uiState.update { it.copy(showFriendsSheet = true, cloudError = null) }
    }

    fun closeFriendsSheet() {
        _uiState.update { it.copy(showFriendsSheet = false, cloudError = null) }
    }

    fun selectLedger(ledgerId: String) {
        if (ledgerId.isBlank()) {
            attachLedgerListeners("", isOwner = true)
        } else {
            val target = _uiState.value.userLedgers.firstOrNull { it.id == ledgerId }
            val isOwner = target?.ownerId == currentUserId
            attachLedgerListeners(ledgerId, isOwner = isOwner)
        }
        viewModelScope.launch {
            sharedRepo.setActiveLedgerId(ledgerId)
        }
        closeFriendsSheet()
    }

    fun createFriendGroup(groupName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCloudBusy = true, cloudError = null) }
            val res = sharedRepo.createLedger(groupName, userDisplayName)
            res.onSuccess { ledger ->
                attachLedgerListeners(ledger.id, isOwner = true)
                sharedRepo.setActiveLedgerId(ledger.id)
                emitToast("${ledger.name} • ${strings().inviteCodeLabel}: ${ledger.inviteCode}")
            }.onFailure { err ->
                _uiState.update { it.copy(cloudError = err.localizedMessage ?: "Failed to create group") }
            }
            _uiState.update { it.copy(isCloudBusy = false) }
        }
    }

    fun joinFriendGroup(inviteCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCloudBusy = true, cloudError = null) }
            val res = sharedRepo.joinLedgerByCode(inviteCode, userDisplayName)
            res.onSuccess { ledgerId ->
                attachLedgerListeners(ledgerId, isOwner = false)
                sharedRepo.setActiveLedgerId(ledgerId)
                emitToast("Group joined!")
                closeFriendsSheet()
            }.onFailure { err ->
                _uiState.update { it.copy(cloudError = err.localizedMessage ?: "Invalid invite code") }
            }
            _uiState.update { it.copy(isCloudBusy = false) }
        }
    }

    fun leaveGroup(ledger: LedgerDoc) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCloudBusy = true, cloudError = null) }
            sharedRepo.leaveLedger(ledger.id).onSuccess {
                attachLedgerListeners("", isOwner = true)
                sharedRepo.setActiveLedgerId("")
                emitToast("Left ${ledger.name}")
            }.onFailure { err ->
                _uiState.update { it.copy(cloudError = err.localizedMessage ?: "Failed to leave group") }
            }
            _uiState.update { it.copy(isCloudBusy = false) }
        }
    }

    fun removeMember(ledger: LedgerDoc, member: LedgerMemberDoc) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCloudBusy = true, cloudError = null) }
            sharedRepo.removeMember(ledger.id, member.userId).onSuccess {
                emitToast("${member.displayName} removed")
            }.onFailure { err ->
                _uiState.update { it.copy(cloudError = err.localizedMessage ?: "Failed to remove member") }
            }
            _uiState.update { it.copy(isCloudBusy = false) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        detachLedgerListeners()
    }

    private fun strings() = AppStrings.of(_uiState.value.lang)

    private fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { recompute(it.copy(currentTab = tab)) }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.lang == AppLang.HI) AppLang.EN else AppLang.HI
        repository.saveLanguage(next)
        _uiState.update { recompute(it.copy(lang = next)) }
        emitToast(if (next == AppLang.EN) "Language: English" else "भाषा: हिंदी")
    }

    fun toggleUnit() {
        val next = if (_uiState.value.unit == UnitMode.RS) UnitMode.PTS else UnitMode.RS
        repository.saveUnitMode(next)
        _uiState.update { recompute(it.copy(unit = next)) }
    }

    fun selectMarket(market: String) {
        val session = _uiState.value.lockedSession
        repository.saveLockedSelection(market, session)
        _uiState.update { recompute(it.copy(lockedMarket = market)) }
        emitToast(
            "${HisabConstants.marketLabel(market, _uiState.value.lang)} • " +
                HisabConstants.sessionLabel(session, _uiState.value.lang),
        )
    }

    fun selectSession(session: String) {
        val market = _uiState.value.lockedMarket
        repository.saveLockedSelection(market, session)
        _uiState.update { recompute(it.copy(lockedSession = session)) }
        emitToast(
            "${HisabConstants.marketLabel(market, _uiState.value.lang)} • " +
                HisabConstants.sessionLabel(session, _uiState.value.lang),
        )
    }

    fun updateInput(text: String) {
        _uiState.update { it.copy(inputText = text, livePreview = com.example.data.MessageParser.parse(text)) }
    }

    fun clearInput() {
        _uiState.update { it.copy(inputText = "", livePreview = ParsedResult()) }
        emitToast(strings().cleared)
    }

    fun calculateAndSave(overrideText: String? = null) {
        val text = overrideText ?: _uiState.value.inputText
        val parsed = com.example.data.MessageParser.parse(text)
        if (parsed.total <= 0) {
            emitToast(strings().badInput)
            return
        }
        val state = _uiState.value
        val nowIso = todayDateIso()
        val timeStr = currentTimeStr()
        viewModelScope.launch {
            val activeLedgerId = state.activeLedgerId
            if (activeLedgerId.isNotBlank()) {
                val res = sharedRepo.postSlip(
                    ledgerId = activeLedgerId,
                    dateISO = nowIso,
                    timeStr = timeStr,
                    market = state.lockedMarket,
                    session = state.lockedSession,
                    parsed = parsed,
                    rawText = text.trim(),
                    authorName = state.userDisplayName,
                )
                res.onSuccess {
                    _uiState.update { it.copy(inputText = "", livePreview = ParsedResult()) }
                    emitToast("+${formatAmount(parsed.total, state.unit)}!")
                }.onFailure { err ->
                    emitToast(err.localizedMessage ?: "Failed to post slip")
                }
            } else {
                repository.saveSlip(
                    dateISO = nowIso,
                    timeStr = timeStr,
                    market = state.lockedMarket,
                    session = state.lockedSession,
                    parsed = parsed,
                    rawText = text.trim(),
                )
                _uiState.update { it.copy(inputText = "", livePreview = ParsedResult()) }
                emitToast("+${formatAmount(parsed.total, state.unit)}!")
            }
        }
    }

    fun toggleInTotal(slip: SlipRecord) {
        val ledgerId = _uiState.value.activeLedgerId
        viewModelScope.launch {
            if (ledgerId.isNotBlank() && slip.cloudId.isNotBlank()) {
                sharedRepo.updateSlipToggles(ledgerId, slip.cloudId, !slip.inTotal, slip.inLoading)
                    .onFailure { emitToast(it.localizedMessage ?: "Update failed") }
            } else {
                repository.toggleInTotal(slip)
            }
            val s = strings()
            emitToast("${s.total} ${if (!slip.inTotal) "ON" else "OFF"}")
        }
    }

    fun toggleInLoading(slip: SlipRecord) {
        val ledgerId = _uiState.value.activeLedgerId
        viewModelScope.launch {
            if (ledgerId.isNotBlank() && slip.cloudId.isNotBlank()) {
                sharedRepo.updateSlipToggles(ledgerId, slip.cloudId, slip.inTotal, !slip.inLoading)
                    .onFailure { emitToast(it.localizedMessage ?: "Update failed") }
            } else {
                repository.toggleInLoading(slip)
            }
            val s = strings()
            emitToast("${s.loading} ${if (!slip.inLoading) "ON" else "OFF"}")
        }
    }

    fun setControlMarketFilter(market: String) {
        _uiState.update { recompute(it.copy(controlMarketFilter = market)) }
    }

    fun setControlSessionFilter(session: String) {
        _uiState.update { recompute(it.copy(controlSessionFilter = session)) }
    }

    fun setControlDateFilter(dateISO: String) {
        _uiState.update { recompute(it.copy(controlDateFilter = dateISO)) }
    }

    fun setControlStatusFilter(filter: ControlStatusFilter) {
        _uiState.update { recompute(it.copy(controlStatusFilter = filter)) }
    }

    fun setAllControlInTotal(value: Boolean) {
        val slips = _uiState.value.controlSlips
        if (slips.isEmpty()) return
        val ledgerId = _uiState.value.activeLedgerId
        viewModelScope.launch {
            if (ledgerId.isNotBlank()) {
                sharedRepo.setToggleForSlips(ledgerId, slips, inTotalValue = value)
                    .onFailure { emitToast(it.localizedMessage ?: "Update failed") }
            } else {
                repository.setInTotalForIds(slips.map { it.id }, value)
            }
            val s = strings()
            emitToast("${s.total} ${if (value) "ON" else "OFF"} (${slips.size})")
        }
    }

    fun setAllControlInLoading(value: Boolean) {
        val slips = _uiState.value.controlSlips
        if (slips.isEmpty()) return
        val ledgerId = _uiState.value.activeLedgerId
        viewModelScope.launch {
            if (ledgerId.isNotBlank()) {
                sharedRepo.setToggleForSlips(ledgerId, slips, inLoadingValue = value)
                    .onFailure { emitToast(it.localizedMessage ?: "Update failed") }
            } else {
                repository.setInLoadingForIds(slips.map { it.id }, value)
            }
            val s = strings()
            emitToast("${s.loading} ${if (value) "ON" else "OFF"} (${slips.size})")
        }
    }

    fun deleteSlip(slip: SlipRecord) {
        val ledgerId = _uiState.value.activeLedgerId
        viewModelScope.launch {
            if (ledgerId.isNotBlank() && slip.cloudId.isNotBlank()) {
                sharedRepo.deleteSlip(ledgerId, slip.cloudId)
                    .onFailure { emitToast("Delete failed: only author or owner can delete") }
            } else {
                repository.deleteSlip(slip.id)
            }
        }
    }

    fun deleteDay(group: DailyMarketGroup) {
        val ledgerId = _uiState.value.activeLedgerId
        viewModelScope.launch {
            if (ledgerId.isNotBlank()) {
                val ids = group.slips.map { it.cloudId }.filter { it.isNotBlank() }
                sharedRepo.deleteSlipsBatch(ledgerId, ids)
                    .onFailure { emitToast("Delete failed: only owner can delete all slips") }
            } else {
                repository.deleteDay(group.dateISO, group.market)
            }
            if (_uiState.value.selectedDayKey == group.key) {
                _uiState.update { it.copy(selectedDayKey = null) }
            }
        }
    }

    fun clearTodayActiveMarket() {
        val state = _uiState.value
        val ledgerId = state.activeLedgerId
        viewModelScope.launch {
            if (ledgerId.isNotBlank()) {
                val td = todayDateIso()
                val ids = state.allSlips
                    .filter { it.dateISO == td && it.market == state.lockedMarket && it.session.ifBlank { "ओपन" } == state.lockedSession }
                    .map { it.cloudId }
                    .filter { it.isNotBlank() }
                sharedRepo.deleteSlipsBatch(ledgerId, ids)
                    .onFailure { emitToast("Clear failed: only owner can delete others' slips") }
            } else {
                repository.deleteMarketSession(todayDateIso(), state.lockedMarket, state.lockedSession)
            }
            emitToast(strings().cleared)
        }
    }

    fun loadSlipMarket(slip: SlipRecord) {
        val session = slip.session.ifBlank { "ओपन" }
        repository.saveLockedSelection(slip.market, session)
        _uiState.update {
            recompute(
                it.copy(
                    lockedMarket = slip.market,
                    lockedSession = session,
                    currentTab = AppTab.HISAB,
                ),
            )
        }
        emitToast(HisabConstants.marketLabel(slip.market, _uiState.value.lang))
    }

    fun setChartTab(tab: ChartTab) {
        _uiState.update { it.copy(chartTab = tab) }
    }

    fun setChartScope(scope: ChartScope) {
        _uiState.update { recompute(it.copy(chartScope = scope)) }
    }

    fun setPannaFilter(filter: PannaFilter) {
        _uiState.update { it.copy(pannaFilter = filter) }
    }

    fun setSlipViewMode(mode: SlipViewMode) {
        _uiState.update { recompute(it.copy(slipViewMode = mode)) }
    }

    fun setSlipFormat(format: SlipFormat) {
        _uiState.update { recompute(it.copy(slipFormat = format)) }
    }

    fun setSlipMarketFilter(market: String) {
        _uiState.update { recompute(it.copy(slipMarketFilter = market)) }
    }

    fun setSlipSessionFilter(session: String) {
        _uiState.update { recompute(it.copy(slipSessionFilter = session)) }
    }

    fun setSlipDateFilter(dateISO: String) {
        _uiState.update { recompute(it.copy(slipDateFilter = dateISO)) }
    }

    fun setHistoryViewMode(mode: HistoryViewMode) {
        _uiState.update { recompute(it.copy(historyViewMode = mode)) }
    }

    fun setHistoryMarketFilter(market: String) {
        _uiState.update { recompute(it.copy(historyMarketFilter = market)) }
    }

    fun setHistoryDateFilter(dateISO: String) {
        _uiState.update { recompute(it.copy(historyDateFilter = dateISO)) }
    }

    fun openDayDetails(key: String) {
        _uiState.update { it.copy(selectedDayKey = key) }
    }

    fun closeDayDetails() {
        _uiState.update { it.copy(selectedDayKey = null) }
    }

    fun openFullChartForMarketDate(market: String, dateISO: String) {
        val state = _uiState.value
        val recs = state.allSlips.filter { it.market == market && it.dateISO == dateISO }
        val group = buildGroupsFromAll(recs).firstOrNull() ?: DailyMarketGroup(
            key = "$dateISO||$market",
            dateISO = dateISO,
            market = market,
            s1 = 0, s2 = 0, s3 = 0,
            total = 0, lTot = 0,
            openTotal = 0, closeTotal = 0, jodiFullTotal = 0,
            totalCount = 0, loadCount = 0,
            map1 = emptyMap(), map2 = emptyMap(), map3 = emptyMap(),
            slips = emptyList(),
        )
        openFullChartForDay(group)
    }

    fun openFullChartForDay(group: DailyMarketGroup) {
        val lang = _uiState.value.lang
        val str = AppStrings.of(lang)
        val mName = HisabConstants.marketLabel(group.market, lang)
        _uiState.update {
            it.copy(
                activeChartPreview = FullChartSnapshot(
                    title = "$mName — ${str.openToClose} ${str.chart}",
                    dateISO = group.dateISO,
                    market = group.market,
                    sessionScope = "OPEN_CLOSE",
                    s1 = group.map1.values.sum(),
                    s2 = group.map2.values.sum(),
                    s3 = group.map3.values.sum(),
                    total = group.total,
                    lTot = group.lTot,
                    openTotal = group.openTotal,
                    closeTotal = group.closeTotal,
                    jodiFullTotal = group.jodiFullTotal,
                    map1 = group.map1,
                    map2 = group.map2,
                    map3 = group.map3,
                    isSavedCopy = false,
                ),
            )
        }
    }

    fun openSavedChart(saved: SavedChartRecord) {
        val lang = _uiState.value.lang
        val str = AppStrings.of(lang)
        val mName = HisabConstants.marketLabel(saved.market, lang)
        val scopeLabel = if (saved.sessionScope == "OPEN_CLOSE") str.openToClose else HisabConstants.sessionLabel(saved.sessionScope, lang)
        _uiState.update {
            it.copy(
                activeChartPreview = FullChartSnapshot(
                    title = "$mName — $scopeLabel ${str.chart}",
                    dateISO = saved.dateISO,
                    market = saved.market,
                    sessionScope = saved.sessionScope,
                    s1 = saved.s1,
                    s2 = saved.s2,
                    s3 = saved.s3,
                    total = saved.total,
                    lTot = saved.lTot,
                    openTotal = saved.openTotal,
                    closeTotal = saved.closeTotal,
                    jodiFullTotal = saved.jodiFullTotal,
                    map1 = saved.map1,
                    map2 = saved.map2,
                    map3 = saved.map3,
                    isSavedCopy = true,
                    savedChartId = saved.id,
                    savedTimeLabel = saved.savedTimeLabel,
                ),
            )
        }
    }

    fun closeFullChart() {
        _uiState.update { it.copy(activeChartPreview = null) }
    }

    fun buildActiveChartTabSnapshot(): FullChartSnapshot {
        val state = _uiState.value
        val str = AppStrings.of(state.lang)
        val mName = HisabConstants.marketLabel(state.lockedMarket, state.lang)
        val isOc = state.chartScope == ChartScope.OPEN_CLOSE
        val scopeKey = if (isOc) "OPEN_CLOSE" else state.lockedSession
        val scopeLabel = if (isOc) str.openToClose else HisabConstants.sessionLabel(state.lockedSession, state.lang)
        val m1 = state.chartMap1
        val m2 = state.chartMap2
        val m3 = state.chartMap3
        val lt = m1.values.sum() + m2.values.sum() + m3.values.sum()
        return FullChartSnapshot(
            title = "$mName — $scopeLabel ${str.chart}",
            dateISO = state.todayISO.ifBlank { todayDateIso() },
            market = state.lockedMarket,
            sessionScope = scopeKey,
            s1 = m1.values.sum(),
            s2 = m2.values.sum(),
            s3 = m3.values.sum(),
            total = state.chartGrandTotal,
            lTot = lt,
            openTotal = state.chartOpenTotal,
            closeTotal = state.chartCloseTotal,
            jodiFullTotal = state.chartJodiFullTotal,
            map1 = m1,
            map2 = m2,
            map3 = m3,
            isSavedCopy = false,
        )
    }

    fun saveChartSnapshot(snapshot: FullChartSnapshot) {
        if (snapshot.lTot <= 0 && snapshot.total <= 0) {
            emitToast(strings().noChartData)
            return
        }
        val stamp = "${todayDateIso()} ${currentTimeStr()}"
        viewModelScope.launch {
            repository.saveChartSnapshot(snapshot, stamp)
            emitToast(strings().chartSavedPermanent)
        }
    }

    fun saveDayChart(group: DailyMarketGroup) {
        val lang = _uiState.value.lang
        val str = AppStrings.of(lang)
        val mName = HisabConstants.marketLabel(group.market, lang)
        saveChartSnapshot(
            FullChartSnapshot(
                title = "$mName — ${str.openToClose} ${str.chart}",
                dateISO = group.dateISO,
                market = group.market,
                sessionScope = "OPEN_CLOSE",
                s1 = group.map1.values.sum(),
                s2 = group.map2.values.sum(),
                s3 = group.map3.values.sum(),
                total = group.total,
                lTot = group.lTot,
                openTotal = group.openTotal,
                closeTotal = group.closeTotal,
                jodiFullTotal = group.jodiFullTotal,
                map1 = group.map1,
                map2 = group.map2,
                map3 = group.map3,
            ),
        )
    }

    fun deleteSavedChart(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedChart(id)
            if (_uiState.value.activeChartPreview?.savedChartId == id) {
                _uiState.update { it.copy(activeChartPreview = null) }
            }
        }
    }

    fun showToast(message: String) = emitToast(message)

    fun formatSingleSlipCopy(slip: SlipRecord): String {
        val lang = _uiState.value.lang
        val str = AppStrings.of(lang)
        val lines = ArrayList<String>()
        lines.add("${HisabConstants.marketLabel(slip.market, lang)} ${HisabConstants.sessionLabel(slip.session.ifBlank { "ओपन" }, lang)}")
        slip.map1.forEach { (k, v) -> if (v > 0) lines.add("$k = $v") }
        slip.map2.forEach { (k, v) -> if (v > 0) lines.add("$k = $v") }
        slip.map3.forEach { (k, v) -> if (v > 0) lines.add("$k = $v") }
        lines.add("${str.total} = ${slip.total}")
        return lines.joinToString("\n")
    }

    private fun recompute(state: HisabUiState): HisabUiState {
        val td = state.todayISO.ifBlank { todayDateIso() }
        val active = state.allSlips.filter {
            it.dateISO == td &&
                it.market == state.lockedMarket &&
                it.session.ifBlank { "ओपन" } == state.lockedSession
        }
        val aMap1 = LinkedHashMap<String, Int>()
        val aMap2 = LinkedHashMap<String, Int>()
        val aMap3 = LinkedHashMap<String, Int>()
        var s1 = 0
        var s2 = 0
        var s3 = 0
        var grand = 0
        var tc = 0
        var lc = 0
        for (x in active) {
            if (x.inLoading) {
                lc++
                mergeInto(aMap1, x.map1)
                mergeInto(aMap2, x.map2)
                mergeInto(aMap3, x.map3)
            }
            if (x.inTotal) {
                tc++
                s1 += x.s1
                s2 += x.s2
                s3 += x.s3
                grand += x.total
            }
        }

        // Chart screen scope: current session vs combined Open-to-Close for today's locked market
        val dayForChart = state.allSlips.filter { it.dateISO == td && it.market == state.lockedMarket }
        val dayChartGroup = buildGroupsFromAll(dayForChart).firstOrNull()
        val cMap1: Map<String, Int>
        val cMap2: Map<String, Int>
        val cMap3: Map<String, Int>
        val cGrand: Int
        val cOpen: Int
        val cClose: Int
        val cJodiFull: Int
        if (state.chartScope == ChartScope.OPEN_CLOSE) {
            cMap1 = dayChartGroup?.map1.orEmpty()
            cMap2 = dayChartGroup?.map2.orEmpty()
            cMap3 = dayChartGroup?.map3.orEmpty()
            cGrand = dayChartGroup?.total ?: 0
            cOpen = dayChartGroup?.openTotal ?: 0
            cClose = dayChartGroup?.closeTotal ?: 0
            cJodiFull = dayChartGroup?.jodiFullTotal ?: 0
        } else {
            cMap1 = aMap1
            cMap2 = aMap2
            cMap3 = aMap3
            cGrand = grand
            cOpen = dayChartGroup?.openTotal ?: 0
            cClose = dayChartGroup?.closeTotal ?: 0
            cJodiFull = dayChartGroup?.jodiFullTotal ?: 0
        }

        // Direct Slip Cards
        val slipFiltered = state.allSlips.filter { x ->
            (state.slipDateFilter.isEmpty() || x.dateISO == state.slipDateFilter) &&
                (state.slipMarketFilter == "ALL" || x.market == state.slipMarketFilter) &&
                (state.slipSessionFilter == "ALL" || x.session.ifBlank { "ओपन" } == state.slipSessionFilter) &&
                x.inLoading
        }
        val slipCards = buildSlipCards(slipFiltered, state)

        // History
        val hFiltered = state.allSlips.filter { x ->
            (state.historyDateFilter.isEmpty() || x.dateISO == state.historyDateFilter) &&
                (state.historyMarketFilter == "ALL" || x.market == state.historyMarketFilter)
        }
        val hTotal = if (state.historyViewMode == HistoryViewMode.SAVED_CHARTS) {
            state.allSavedCharts.filter { sc ->
                (state.historyDateFilter.isEmpty() || sc.dateISO == state.historyDateFilter) &&
                    (state.historyMarketFilter == "ALL" || sc.market == state.historyMarketFilter)
            }.sumOf { it.lTot }
        } else {
            hFiltered.filter { it.inTotal }.sumOf { it.total }
        }
        val groups = buildGroupsFromAll(hFiltered)
        val filteredSaved = state.allSavedCharts.filter { sc ->
            (state.historyDateFilter.isEmpty() || sc.dateISO == state.historyDateFilter) &&
                (state.historyMarketFilter == "ALL" || sc.market == state.historyMarketFilter)
        }

        // Control (ON/OFF) screen filtering
        val controlBase = state.allSlips.filter { x ->
            (state.controlDateFilter.isEmpty() || x.dateISO == state.controlDateFilter) &&
                (state.controlMarketFilter == "ALL" || x.market == state.controlMarketFilter) &&
                (state.controlSessionFilter == "ALL" || x.session.ifBlank { "ओपन" } == state.controlSessionFilter)
        }
        val controlFiltered = when (state.controlStatusFilter) {
            ControlStatusFilter.ALL -> controlBase
            ControlStatusFilter.TOTAL_OFF -> controlBase.filter { !it.inTotal }
            ControlStatusFilter.LOAD_OFF -> controlBase.filter { !it.inLoading }
            ControlStatusFilter.BOTH_OFF -> controlBase.filter { !it.inTotal && !it.inLoading }
        }
        val cTotalSum = controlBase.filter { it.inTotal }.sumOf { it.total }
        val cLoadSum = controlBase.filter { it.inLoading }.sumOf { it.total }
        val cTotalOn = controlBase.count { it.inTotal }
        val cLoadOn = controlBase.count { it.inLoading }
        val cExcluded = controlBase.count { !it.inTotal || !it.inLoading }

        // Keep modal closed if day got deleted
        val stillOpenKey = state.selectedDayKey?.takeIf { key ->
            buildGroupsFromAll(state.allSlips).any { it.key == key }
        }

        return state.copy(
            activeSlips = active,
            activeMap1 = aMap1,
            activeMap2 = aMap2,
            activeMap3 = aMap3,
            totS1 = s1,
            totS2 = s2,
            totS3 = s3,
            totGrand = grand,
            totalCount = tc,
            loadCount = lc,
            chartMap1 = cMap1,
            chartMap2 = cMap2,
            chartMap3 = cMap3,
            chartGrandTotal = cGrand,
            chartOpenTotal = cOpen,
            chartCloseTotal = cClose,
            chartJodiFullTotal = cJodiFull,
            slipCards = slipCards,
            historyFilteredSlips = hFiltered,
            historyTotal = hTotal,
            dailyGroups = groups,
            filteredSavedCharts = filteredSaved,
            controlSlips = controlFiltered,
            controlTotalSum = cTotalSum,
            controlLoadingSum = cLoadSum,
            controlTotalOnCount = cTotalOn,
            controlLoadOnCount = cLoadOn,
            controlExcludedCount = cExcluded,
            selectedDayKey = stillOpenKey,
        )
    }

    private fun buildSlipCards(records: List<SlipRecord>, state: HisabUiState): List<SlipCardData> {
        val str = AppStrings.of(state.lang)
        val out = ArrayList<SlipCardData>()

        fun buildText(
            head: String,
            m1: Map<String, Int>,
            m2: Map<String, Int>,
            m3: Map<String, Int>,
            tVal: Int,
        ): String {
            val lines = ArrayList<String>()
            lines.add(head)
            fun push(map: Map<String, Int>) {
                for ((k, v) in map) if (v > 0) lines.add("$k = $v")
            }
            when (state.slipFormat) {
                SlipFormat.ALL, SlipFormat.COMPACT -> {
                    push(m1); push(m2); push(m3)
                }
                SlipFormat.ANK1 -> push(m1)
                SlipFormat.ANK2 -> push(m2)
                SlipFormat.ANK3 -> push(m3)
            }
            if (lines.size == 1) return ""
            if (state.slipFormat == SlipFormat.COMPACT) {
                val lg = m1.values.sum() + m2.values.sum() + m3.values.sum()
                lines.add("")
                lines.add("${str.loading} = $lg")
                if (tVal != lg) lines.add("${str.total} = $tVal")
            }
            return lines.joinToString("\n")
        }

        if (state.slipViewMode == SlipViewMode.MARKET) {
            data class SlipBucket(
                val dateISO: String,
                val market: String,
                val session: String,
                val m1: MutableMap<String, Int> = LinkedHashMap(),
                val m2: MutableMap<String, Int> = LinkedHashMap(),
                val m3: MutableMap<String, Int> = LinkedHashMap(),
                var cnt: Int = 0,
                var tVal: Int = 0,
            )
            val buckets = LinkedHashMap<String, SlipBucket>()
            for (r in records) {
                val sess = r.session.ifBlank { "ओपन" }
                val key = "${r.dateISO}||${r.market}||$sess"
                val b = buckets.getOrPut(key) { SlipBucket(r.dateISO, r.market, sess) }
                b.cnt++
                mergeInto(b.m1, r.map1)
                mergeInto(b.m2, r.map2)
                mergeInto(b.m3, r.map3)
                if (r.inTotal) b.tVal += r.total
            }
            val sorted = buckets.values.sortedWith(
                compareByDescending<SlipBucket> { it.dateISO }.thenBy { it.market },
            )
            for (b in sorted) {
                val mName = HisabConstants.marketLabel(b.market, state.lang)
                val sName = HisabConstants.sessionLabel(b.session, state.lang)
                val txt = buildText("$mName $sName (${b.dateISO})", b.m1, b.m2, b.m3, b.tVal)
                if (txt.isEmpty()) continue
                val lg = b.m1.values.sum() + b.m2.values.sum() + b.m3.values.sum()
                out.add(
                    SlipCardData(
                        id = "${b.dateISO}||${b.market}||${b.session}",
                        title = "$mName • $sName",
                        subtitle = "${b.dateISO} • ${b.cnt} ${str.msgWord} • ${formatAmount(lg, state.unit)}",
                        text = txt,
                        dateISO = b.dateISO,
                        market = b.market,
                        session = b.session,
                    ),
                )
            }
        } else {
            for (r in records) {
                val sess = r.session.ifBlank { "ओपन" }
                val mName = HisabConstants.marketLabel(r.market, state.lang)
                val sName = HisabConstants.sessionLabel(sess, state.lang)
                val txt = buildText(
                    "$mName $sName • ${r.timeStr}",
                    r.map1,
                    r.map2,
                    r.map3,
                    if (r.inTotal) r.total else 0,
                )
                if (txt.isEmpty()) continue
                out.add(
                    SlipCardData(
                        id = "msg_${r.id}",
                        title = "$mName • $sName",
                        subtitle = "${r.dateISO} • ${r.timeStr} • ${formatAmount(r.total, state.unit)}",
                        text = txt,
                        dateISO = r.dateISO,
                        market = r.market,
                        session = sess,
                    ),
                )
            }
        }
        return out
    }

    companion object {
        fun todayDateIso(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun currentTimeStr(): String =
            SimpleDateFormat("HH:mm", Locale.US).format(Date())
    }
}
