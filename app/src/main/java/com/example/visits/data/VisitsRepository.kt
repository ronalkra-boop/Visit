package com.example.visits.data

import com.example.visits.util.PasswordHasher
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class VisitsRepository(
    private val database: AppDatabase,
    private val firestore: FirebaseFirestore
) {
    private val visitDao = database.visitDao()
    private val visitorDao = database.visitorDao()
    private val attendanceDao = database.attendanceDao()
    private val userDao = database.userDao()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val activeListeners = mutableListOf<ListenerRegistration>()

    val allVisits: Flow<List<Visit>> = visitDao.getAllVisits()
    val allVisitors: Flow<List<Visitor>> = visitorDao.getAllVisitors()
    val membersWithLastVisit: Flow<List<MemberLastVisitRow>> = visitorDao.getMembersWithLastVisit()
    val allUsers: Flow<List<User>> = userDao.getAllUsers()

    fun getVisitorsForVisit(visitId: String): Flow<List<Visitor>> =
        attendanceDao.getFullVisitorsForVisit(visitId)

    fun getVisitsForVisitor(visitorId: String): Flow<List<Visit>> =
        attendanceDao.getVisitsForVisitor(visitorId)

    fun startCloudSync(scope: CoroutineScope, onUsersUpdated: suspend () -> Unit = {}) {
        stopCloudSync()

        val membersListener = firestore.collection("members")
            .addSnapshotListener { snapshots, error ->
                if (error != null || snapshots == null) return@addSnapshotListener
                val toUpsert = mutableListOf<Visitor>()
                val toDelete = mutableListOf<String>()

                for (change in snapshots.documentChanges) {
                    when (change.type) {
                        DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                            val raw = runCatching { change.document.toObject(Visitor::class.java) }.getOrNull()
                            if (raw != null && raw.id.isNotBlank()) {
                                val normalized = if (!raw.esNuevo && !raw.esMiembro) {
                                    raw.copy(esNuevo = true, esMiembro = false)
                                } else {
                                    raw
                                }
                                // Preservar foto local si la nube aún tiene null o ruta de otro dispositivo inexistente
                                toUpsert.add(normalized)
                            }
                        }
                        DocumentChange.Type.REMOVED -> {
                            val removedId = change.document.id
                            if (removedId.isNotBlank()) toDelete.add(removedId)
                        }
                    }
                }
                scope.launch {
                    if (toUpsert.isNotEmpty()) visitorDao.insertAll(toUpsert)
                    toDelete.forEach { visitorDao.deleteById(it) }
                }
            }

        val visitsListener = firestore.collection("visits")
            .addSnapshotListener { snapshots, error ->
                if (error != null || snapshots == null) return@addSnapshotListener
                val toUpsert = mutableListOf<Visit>()
                val toDelete = mutableListOf<String>()

                for (change in snapshots.documentChanges) {
                    when (change.type) {
                        DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                            val visit = runCatching { change.document.toObject(Visit::class.java) }.getOrNull()
                            if (visit != null && visit.id.isNotBlank()) toUpsert.add(visit)
                        }
                        DocumentChange.Type.REMOVED -> {
                            val removedId = change.document.id
                            if (removedId.isNotBlank()) toDelete.add(removedId)
                        }
                    }
                }
                scope.launch {
                    if (toUpsert.isNotEmpty()) visitDao.insertAll(toUpsert)
                    toDelete.forEach { visitDao.deleteById(it) }
                }
            }

        val attendanceListener = firestore.collection("attendance")
            .addSnapshotListener { snapshots, error ->
                if (error != null || snapshots == null) return@addSnapshotListener
                val toUpsert = mutableListOf<Attendance>()
                val toDelete = mutableListOf<Attendance>()

                for (change in snapshots.documentChanges) {
                    val att = runCatching { change.document.toObject(Attendance::class.java) }.getOrNull()
                    if (att == null || att.visitId.isBlank() || att.visitorId.isBlank()) continue
                    when (change.type) {
                        DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> toUpsert.add(att)
                        DocumentChange.Type.REMOVED -> toDelete.add(att)
                    }
                }
                scope.launch {
                    toUpsert.forEach { att ->
                        runCatching { attendanceDao.insertAttendance(att) }
                    }
                    toDelete.forEach { att ->
                        runCatching { attendanceDao.deleteByIds(att.visitId, att.visitorId) }
                    }
                }
            }

        val usersListener = firestore.collection("users")
            .addSnapshotListener { snapshots, error ->
                if (error != null || snapshots == null) return@addSnapshotListener
                scope.launch {
                    for (change in snapshots.documentChanges) {
                        val cloudUser = runCatching { change.document.toObject(User::class.java) }.getOrNull()
                            ?: continue
                        val cleanName = cloudUser.username.trim()
                        if (cleanName.isBlank()) continue
                        when (change.type) {
                            DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                                val existing = userDao.getUserByUsername(cleanName)
                                val safeHash = if (PasswordHasher.isHashed(cloudUser.passwordHash)) {
                                    cloudUser.passwordHash
                                } else {
                                    PasswordHasher.hash(cloudUser.passwordHash)
                                }
                                if (existing != null) {
                                    userDao.updateUser(
                                        existing.copy(passwordHash = safeHash, isAdmin = cloudUser.isAdmin)
                                    )
                                } else {
                                    userDao.registerUser(
                                        User(
                                            id = 0,
                                            username = cleanName,
                                            passwordHash = safeHash,
                                            isAdmin = cloudUser.isAdmin
                                        )
                                    )
                                }
                            }
                            DocumentChange.Type.REMOVED -> {
                                val existing = userDao.getUserByUsername(cleanName)
                                if (existing != null) userDao.deleteUser(existing)
                            }
                        }
                    }
                    onUsersUpdated()
                }
            }

        activeListeners.addAll(listOf(membersListener, visitsListener, attendanceListener, usersListener))
    }

    fun stopCloudSync() {
        activeListeners.forEach { it.remove() }
        activeListeners.clear()
    }

    suspend fun saveVisit(visit: Visit) {
        visitDao.insertVisit(visit)
        firestore.collection("visits").document(visit.id).set(visit)
    }

    suspend fun deleteVisit(visit: Visit) {
        visitDao.deleteVisit(visit)
        firestore.collection("visits").document(visit.id).delete()
    }

    suspend fun saveVisitor(visitor: Visitor) {
        visitorDao.insertVisitor(visitor)
        firestore.collection("members").document(visitor.id).set(visitor)
    }

    suspend fun deleteVisitor(visitor: Visitor) {
        visitorDao.deleteVisitor(visitor)
        firestore.collection("members").document(visitor.id).delete()
    }

    suspend fun setAttendance(visitId: String, visitorId: String, isPresent: Boolean) {
        val att = Attendance(visitId, visitorId)
        val docId = "${visitId}_${visitorId}"
        if (isPresent) {
            attendanceDao.insertAttendance(att)
            firestore.collection("attendance").document(docId).set(att)
        } else {
            attendanceDao.deleteAttendance(att)
            firestore.collection("attendance").document(docId).delete()
        }
    }

    suspend fun getUserCount(): Int = userDao.getUserCount()

    suspend fun getUserByUsername(username: String): User? =
        userDao.getUserByUsername(username.trim())

    suspend fun authenticateUser(username: String, password: String): User? {
        val user = userDao.getUserByUsername(username.trim()) ?: return null
        if (!PasswordHasher.verify(password, user.passwordHash)) return null

        // Migración transparente a PBKDF2 si la cuenta venía en texto plano de la versión anterior
        return if (!PasswordHasher.isHashed(user.passwordHash)) {
            val upgraded = user.copy(passwordHash = PasswordHasher.hash(password))
            userDao.updateUser(upgraded)
            syncUserToCloud(upgraded)
            upgraded
        } else {
            // Asegurar que la cuenta esté respaldada también en la nube con su hash
            syncUserToCloud(user)
            user
        }
    }

    suspend fun registerNewUser(username: String, rawPassword: String, isAdmin: Boolean): User? {
        val cleanUsername = username.trim()
        if (cleanUsername.isBlank() || rawPassword.isBlank()) return null
        if (userDao.getUserByUsername(cleanUsername) != null) return null

        val count = userDao.getUserCount()
        val finalIsAdmin = if (count == 0) true else isAdmin
        val hashed = PasswordHasher.hash(rawPassword)
        val newUser = User(username = cleanUsername, passwordHash = hashed, isAdmin = finalIsAdmin)
        val insertedId = userDao.registerUser(newUser)
        if (insertedId == -1L) return null

        val saved = newUser.copy(id = insertedId.toInt())
        syncUserToCloud(saved)
        return saved
    }

    suspend fun deleteUserAccount(user: User) {
        userDao.deleteUser(user)
        val docKey = user.username.trim().lowercase()
        if (docKey.isNotBlank()) {
            firestore.collection("users").document(docKey).delete()
        }
    }

    private fun syncUserToCloud(user: User) {
        val docKey = user.username.trim().lowercase()
        if (docKey.isBlank()) return
        val payload = mapOf(
            "username" to user.username.trim(),
            "passwordHash" to user.passwordHash,
            "isAdmin" to user.isAdmin
        )
        firestore.collection("users").document(docKey).set(payload)
    }

    suspend fun createBackupJson(
        visits: List<Visit>,
        visitors: List<Visitor>,
        churchName: String
    ): String {
        val attendance = attendanceDao.getAllAttendance().first()
        val backup = BackupData(
            visits = visits,
            visitors = visitors,
            attendance = attendance,
            exportedAt = System.currentTimeMillis(),
            churchName = churchName
        )
        return json.encodeToString(backup)
    }

    suspend fun restoreBackupJson(jsonString: String): BackupData {
        val backup = json.decodeFromString<BackupData>(jsonString)
        visitDao.insertAll(backup.visits)
        visitorDao.insertAll(backup.visitors)
        backup.attendance.forEach { att ->
            runCatching { attendanceDao.insertAttendance(att) }
        }
        // Sincronizar también hacia Firestore
        backup.visitors.forEach { visitor ->
            firestore.collection("members").document(visitor.id).set(visitor)
        }
        backup.visits.forEach { visit ->
            firestore.collection("visits").document(visit.id).set(visit)
        }
        backup.attendance.forEach { att ->
            firestore.collection("attendance").document("${att.visitId}_${att.visitorId}").set(att)
        }
        return backup
    }
}
