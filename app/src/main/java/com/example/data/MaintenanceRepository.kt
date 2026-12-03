package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MaintenanceRepository(
  private val db: FirebaseFirestore?,
  val localStore: LocalBackupStore,
  private val auth: FirebaseAuth = Firebase.auth,
) {

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observeSettings(userId: String): Flow<WorkspaceSettings?> = flow {
    val firestore = db ?: return@flow
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch" }
    val docRef = firestore.collection("users").document(uid).collection("workspace").document("settings")
    emitAll(
      docRef.snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(WorkspaceSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  fun observeTabs(userId: String): Flow<List<TabTemplate>> = flow {
    val firestore = db ?: return@flow
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch" }
    val colRef = firestore.collection("users").document(uid).collection("tabs")
    emitAll(
      colRef.orderBy("sortOrder", Query.Direction.ASCENDING)
        .snapshots()
        .map { snap ->
          snap.toObjects(TabTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, colRef.path)
          }
          throw error
        }
    )
  }

  fun observeReports(userId: String): Flow<List<MaintenanceReport>> = flow {
    val firestore = db ?: return@flow
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch" }
    val colRef = firestore.collection("users").document(uid).collection("reports")
    emitAll(
      colRef.snapshots()
        .map { snap ->
          snap.toObjects(MaintenanceReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.reportDate + "_" + (it.updatedAt?.seconds ?: 0L) }
        }
        .catch { error ->
          val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, colRef.path)
          }
          throw error
        }
    )
  }

  suspend fun saveSettings(settings: WorkspaceSettings): Result<Unit> {
    val firestore = db
    if (firestore == null || auth.currentUser == null) {
      val localKey = settings.userId.ifBlank { LOCAL_DEVICE_ID }
      localStore.saveSettingsLocal(localKey, settings)
      return Result.success(Unit)
    }
    var path = "users/unauthenticated/workspace/settings"
    return try {
      val uid = requireUserId()
      localStore.saveSettingsLocal(uid, settings)
      val docRef = firestore.collection("users").document(uid).collection("workspace").document("settings")
      path = docRef.path
      val existingSnap = docRef.get().await()
      if (existingSnap.exists()) {
        docRef.update(settings.toUpdateMap()).await()
      } else {
        docRef.set(settings.toCreateMap(uid)).await()
      }
      localStore.clearPendingSync(uid, "settings")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      auth.currentUser?.uid?.let { localStore.markPendingSync(it, "settings") }
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun saveTab(tab: TabTemplate): Result<Unit> {
    val firestore = db
    if (firestore == null || auth.currentUser == null) {
      return Result.success(Unit)
    }
    val safeId = sanitizeId(tab.id.ifBlank { "tab_${System.currentTimeMillis()}" })
    var path = "users/unauthenticated/tabs/$safeId"
    return try {
      val uid = requireUserId()
      val docRef = firestore.collection("users").document(uid).collection("tabs").document(safeId)
      path = docRef.path
      val existingSnap = docRef.get().await()
      if (existingSnap.exists()) {
        docRef.update(tab.toUpdateMap()).await()
      } else {
        docRef.set(tab.toCreateMap(uid)).await()
      }
      localStore.clearPendingSync(uid, "tab:$safeId")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      auth.currentUser?.uid?.let { localStore.markPendingSync(it, "tab:$safeId") }
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun saveAllTabs(tabs: List<TabTemplate>): Result<Unit> {
    val firestore = db
    if (firestore == null || auth.currentUser == null) {
      val localKey = tabs.firstOrNull()?.userId?.ifBlank { LOCAL_DEVICE_ID } ?: LOCAL_DEVICE_ID
      localStore.saveTabsLocal(localKey, tabs)
      return Result.success(Unit)
    }
    return try {
      val uid = requireUserId()
      localStore.saveTabsLocal(uid, tabs)
      for (tab in tabs) {
        val res = saveTab(tab)
        if (res.isFailure) return res
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteTab(tabId: String): Result<Unit> {
    val firestore = db
    if (firestore == null || auth.currentUser == null) {
      return Result.success(Unit)
    }
    val safeId = sanitizeId(tabId)
    var path = "users/unauthenticated/tabs/$safeId"
    return try {
      val uid = requireUserId()
      val docRef = firestore.collection("users").document(uid).collection("tabs").document(safeId)
      path = docRef.path
      docRef.delete().await()
      localStore.clearPendingSync(uid, "tab:$safeId")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun saveReport(report: MaintenanceReport): Result<MaintenanceReport> {
    val safeId = sanitizeId(report.id.ifBlank { "rep_${System.currentTimeMillis()}" })
    val firestore = db
    if (firestore == null || auth.currentUser == null) {
      val localKey = report.userId.ifBlank { LOCAL_DEVICE_ID }
      val normalized = report.copy(id = safeId, userId = localKey)
      val localList = localStore.loadReportsLocal(localKey).toMutableList()
      val idx = localList.indexOfFirst { it.id == safeId }
      if (idx >= 0) localList[idx] = normalized else localList.add(0, normalized)
      localStore.saveReportsLocal(localKey, localList)
      return Result.success(normalized)
    }
    var path = "users/unauthenticated/reports/$safeId"
    return try {
      val uid = requireUserId()
      val normalized = report.copy(id = safeId, userId = uid)
      // Always persist locally first for offline durability
      val localList = localStore.loadReportsLocal(uid).toMutableList()
      val idx = localList.indexOfFirst { it.id == safeId }
      if (idx >= 0) localList[idx] = normalized else localList.add(0, normalized)
      localStore.saveReportsLocal(uid, localList)

      val docRef = firestore.collection("users").document(uid).collection("reports").document(safeId)
      path = docRef.path
      val existingSnap = docRef.get().await()
      if (existingSnap.exists()) {
        docRef.update(normalized.toUpdateMap()).await()
      } else {
        docRef.set(normalized.toCreateMap(uid)).await()
      }
      localStore.clearPendingSync(uid, "report:$safeId")
      Result.success(normalized)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      auth.currentUser?.uid?.let { localStore.markPendingSync(it, "report:$safeId") }
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteReport(reportId: String): Result<Unit> {
    val safeId = sanitizeId(reportId)
    val firestore = db
    if (firestore == null || auth.currentUser == null) {
      val localList = localStore.loadReportsLocal(LOCAL_DEVICE_ID).filterNot { it.id == safeId }
      localStore.saveReportsLocal(LOCAL_DEVICE_ID, localList)
      return Result.success(Unit)
    }
    var path = "users/unauthenticated/reports/$safeId"
    return try {
      val uid = requireUserId()
      val localList = localStore.loadReportsLocal(uid).filterNot { it.id == safeId }
      localStore.saveReportsLocal(uid, localList)
      val docRef = firestore.collection("users").document(uid).collection("reports").document(safeId)
      path = docRef.path
      docRef.delete().await()
      localStore.clearPendingSync(uid, "report:$safeId")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun ensureDefaultTemplatesIfEmpty(userId: String): Result<Unit> {
    val firestore = db
    if (firestore == null || auth.currentUser == null) {
      val localKey = userId.ifBlank { LOCAL_DEVICE_ID }
      if (localStore.loadSettingsLocal(localKey) == null) {
        localStore.saveSettingsLocal(localKey, DefaultTemplates.defaultSettings(localKey))
      }
      if (localStore.loadTabsLocal(localKey).isEmpty()) {
        localStore.saveTabsLocal(localKey, DefaultTemplates.defaultTabs(localKey))
      }
      return Result.success(Unit)
    }
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val settingsRef = firestore.collection("users").document(uid).collection("workspace").document("settings")
      if (!settingsRef.get().await().exists()) {
        val defaults = localStore.loadSettingsLocal(uid) ?: DefaultTemplates.defaultSettings(uid)
        settingsRef.set(defaults.toCreateMap(uid)).await()
        localStore.saveSettingsLocal(uid, defaults)
      }
      val tabsSnap = firestore.collection("users").document(uid).collection("tabs").limit(1).get().await()
      if (tabsSnap.isEmpty) {
        val defaultTabs = localStore.loadTabsLocal(uid).ifEmpty { DefaultTemplates.defaultTabs(uid) }
        for (tab in defaultTabs) {
          saveTab(tab)
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$userId/init")
      Result.failure(e)
    }
  }

  suspend fun syncPendingToCloud(userId: String): Result<Int> {
    val firestore = db
    if (firestore == null || auth.currentUser == null) {
      return Result.success(0)
    }
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val pending = localStore.getPendingSyncKeys(uid)
      if (pending.isEmpty()) return Result.success(0)
      var synced = 0
      val localSettings = localStore.loadSettingsLocal(uid)
      val localTabs = localStore.loadTabsLocal(uid).associateBy { sanitizeId(it.id) }
      val localReports = localStore.loadReportsLocal(uid).associateBy { sanitizeId(it.id) }
      for (key in pending) {
        when {
          key == "settings" && localSettings != null -> {
            if (saveSettings(localSettings).isSuccess) synced++
          }
          key.startsWith("tab:") -> {
            val id = key.removePrefix("tab:")
            localTabs[id]?.let { if (saveTab(it).isSuccess) synced++ }
          }
          key.startsWith("report:") -> {
            val id = key.removePrefix("report:")
            localReports[id]?.let { if (saveReport(it).isSuccess) synced++ }
          }
        }
      }
      Result.success(synced)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun sanitizeId(raw: String): String {
    val clean = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return clean.take(120).ifBlank { "id_${System.currentTimeMillis()}" }
  }

  companion object {
    const val LOCAL_DEVICE_ID = "local_device"
  }
}
