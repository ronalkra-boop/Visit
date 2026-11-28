package com.example.visits.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.visits.data.AppDatabase
import com.example.visits.data.BackupData
import com.example.visits.data.MemberLastVisitRow
import com.example.visits.data.User
import com.example.visits.data.Visit
import com.example.visits.data.Visitor
import com.example.visits.data.VisitsRepository
import com.example.visits.util.AppPreferences
import com.example.visits.util.ThemeMode
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VisitsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = VisitsRepository(
        database = AppDatabase.getDatabase(application),
        firestore = Firebase.firestore
    )
    private val appPrefs = AppPreferences(application)

    val allVisits: StateFlow<List<Visit>> = repository.allVisits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allVisitors: StateFlow<List<Visitor>> = repository.allVisitors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val membersWithLastVisit: StateFlow<List<MemberLastVisitRow>> = repository.membersWithLastVisit
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val churchName: StateFlow<String> = appPrefs.churchName
    val countryCode: StateFlow<String> = appPrefs.countryCode
    val themeMode: StateFlow<ThemeMode> = appPrefs.themeMode

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isUserRegistered = MutableStateFlow(true)
    val isUserRegistered: StateFlow<Boolean> = _isUserRegistered.asStateFlow()

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    init {
        viewModelScope.launch {
            refreshRegistrationState()
            val savedUsername = appPrefs.loggedUsername
            if (!savedUsername.isNullOrBlank()) {
                _currentUser.value = repository.getUserByUsername(savedUsername)
            }
            _isInitializing.value = false

            repository.startCloudSync(viewModelScope) {
                refreshRegistrationState()
                val activeUsername = appPrefs.loggedUsername
                if (!activeUsername.isNullOrBlank() && _currentUser.value == null) {
                    _currentUser.value = repository.getUserByUsername(activeUsername)
                }
            }
        }
    }

    private suspend fun refreshRegistrationState() {
        _isUserRegistered.value = repository.getUserCount() > 0
    }

    override fun onCleared() {
        super.onCleared()
        repository.stopCloudSync()
    }

    fun saveVisit(visit: Visit) {
        viewModelScope.launch {
            repository.saveVisit(visit)
        }
    }

    fun deleteVisit(visit: Visit) {
        viewModelScope.launch {
            repository.deleteVisit(visit)
        }
    }

    fun updateVisitCounts(visitId: String, mAd: Int, mCh: Int, vAd: Int, vCh: Int) {
        viewModelScope.launch {
            val visit = allVisits.value.find { it.id == visitId } ?: return@launch
            val updatedVisit = visit.copy(
                memberAdultCount = mAd.coerceAtLeast(0),
                memberChildCount = mCh.coerceAtLeast(0),
                newVisitorAdultCount = vAd.coerceAtLeast(0),
                newVisitorChildCount = vCh.coerceAtLeast(0)
            )
            repository.saveVisit(updatedVisit)
        }
    }

    fun syncVisitCountsFromRollCall(visitId: String) {
        viewModelScope.launch {
            val visit = allVisits.value.find { it.id == visitId } ?: return@launch
            val present = repository.getVisitorsForVisit(visitId).first()
            val mAd = present.count { it.esMiembro && !it.isChild }
            val mCh = present.count { it.esMiembro && it.isChild }
            val vAd = present.count { !it.esMiembro && !it.isChild }
            val vCh = present.count { !it.esMiembro && it.isChild }
            repository.saveVisit(
                visit.copy(
                    memberAdultCount = mAd,
                    memberChildCount = mCh,
                    newVisitorAdultCount = vAd,
                    newVisitorChildCount = vCh
                )
            )
        }
    }

    fun addVisitor(visitor: Visitor) {
        viewModelScope.launch {
            repository.saveVisitor(visitor)
        }
    }

    fun updateVisitor(visitor: Visitor) {
        viewModelScope.launch {
            repository.saveVisitor(visitor)
        }
    }

    fun deleteVisitor(visitor: Visitor) {
        viewModelScope.launch {
            repository.deleteVisitor(visitor)
        }
    }

    fun toggleAttendance(visitId: String, visitorId: String, isPresent: Boolean) {
        viewModelScope.launch {
            repository.setAttendance(visitId, visitorId, isPresent)
        }
    }

    fun loginUser(username: String, password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val authenticated = withContext(Dispatchers.Default) {
                repository.authenticateUser(username, password)
            }
            if (authenticated != null) {
                appPrefs.loggedUsername = authenticated.username
                _currentUser.value = authenticated
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun registerUser(
        username: String,
        password: String,
        isAdmin: Boolean = false,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val created = withContext(Dispatchers.Default) {
                repository.registerNewUser(username, password, isAdmin)
            }
            if (created != null) {
                _isUserRegistered.value = true
                if (_currentUser.value == null) {
                    appPrefs.loggedUsername = created.username
                    _currentUser.value = created
                }
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun deleteUserAccount(user: User) {
        if (user.username.equals(_currentUser.value?.username, ignoreCase = true)) return
        viewModelScope.launch {
            repository.deleteUserAccount(user)
            refreshRegistrationState()
        }
    }

    fun logout() {
        appPrefs.loggedUsername = null
        _currentUser.value = null
    }

    fun updateChurchName(name: String) = appPrefs.updateChurchName(name)
    fun updateCountryCode(code: String) = appPrefs.updateCountryCode(code)
    fun updateThemeMode(mode: ThemeMode) = appPrefs.updateThemeMode(mode)

    fun getVisitorsForVisit(visitId: String): Flow<List<Visitor>> =
        repository.getVisitorsForVisit(visitId)

    fun getVisitsForVisitor(visitorId: String): Flow<List<Visit>> =
        repository.getVisitsForVisitor(visitorId)

    suspend fun createBackupJson(): String = withContext(Dispatchers.IO) {
        repository.createBackupJson(
            visits = allVisits.value,
            visitors = allVisitors.value,
            churchName = churchName.value
        )
    }

    fun restoreFromJson(jsonString: String, onComplete: (Result<BackupData>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { repository.restoreBackupJson(jsonString) }
            }
            result.getOrNull()?.let { backup ->
                if (backup.churchName.isNotBlank()) {
                    appPrefs.updateChurchName(backup.churchName)
                }
            }
            onComplete(result)
        }
    }
}
