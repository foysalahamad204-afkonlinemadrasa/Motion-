package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val jsonContent: String,
    val width: Int,
    val height: Int,
    val duration: Float,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "snapshots")
data class SnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: String,
    val nameBn: String,
    val jsonContent: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "licenses")
data class LicenseEntity(
    @PrimaryKey val id: String,
    val keyPrefix: String, // e.g. "AB-2026-****"
    val keyHash: String,   // SHA-256 hash of uppercase key
    val customerLabel: String,
    val durationDays: Int, // 0 = lifetime
    val deviceLimit: Int,
    val dailyTokenCap: Int,
    val note: String,
    val status: String,    // "active" | "revoked" | "expired"
    val createdAt: Long,
    val expiresAt: Long?,  // null if lifetime
    val exportsCount: Int = 0,
    val agentTokensUsed: Int = 0
)

@Entity(tableName = "device_bindings", primaryKeys = ["licenseId", "deviceId"])
data class DeviceBindingEntity(
    val licenseId: String,
    val deviceId: String,
    val deviceName: String,
    val lastSeen: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_assets")
data class UserAssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // "image" | "font" | "audio"
    val localPath: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Per-user persisted AI Provider configuration in Room SQLite Database.
 * All API keys are stored encrypted (AES-GCM) inside encryptedApiKeysJson and isolated by ownerUserId.
 */
@Entity(tableName = "ai_providers")
data class AiProviderEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String, // Per-user / per-license isolation
    val name: String,
    val format: String = "openai", // "openai" | "anthropic"
    val baseUrl: String,
    val encryptedApiKeysJson: String, // AES-GCM encrypted JSON array of API keys
    val modelId: String,
    val modelsListJson: String, // JSON array of available model IDs
    val priorityOrder: Int = 0,
    val enabled: Boolean = true,
    val isDefault: Boolean = false,
    val allowAgent: Boolean = true,
    val allowAutoFix: Boolean = true,
    val allowRewrite: Boolean = true,
    val allowPlanner: Boolean = true,
    val lastStatus: String = "প্রস্তুত",
    val failoverCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface AppDao {
    // Projects
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun getAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    suspend fun getAllProjectsOnce(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    // Snapshots
    @Query("SELECT * FROM snapshots WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun getSnapshotsForProject(projectId: String): Flow<List<SnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: SnapshotEntity)

    @Query("DELETE FROM snapshots WHERE id = :id")
    suspend fun deleteSnapshot(id: Long)

    // Licenses
    @Query("SELECT * FROM licenses ORDER BY createdAt DESC")
    fun getAllLicenses(): Flow<List<LicenseEntity>>

    @Query("SELECT * FROM licenses WHERE keyHash = :hash LIMIT 1")
    suspend fun getLicenseByHash(hash: String): LicenseEntity?

    @Query("SELECT * FROM licenses WHERE id = :id LIMIT 1")
    suspend fun getLicenseById(id: String): LicenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLicense(license: LicenseEntity)

    @Query("DELETE FROM licenses WHERE id = :id")
    suspend fun deleteLicenseById(id: String)

    // Devices
    @Query("SELECT * FROM device_bindings ORDER BY lastSeen DESC")
    fun getAllDeviceBindings(): Flow<List<DeviceBindingEntity>>

    @Query("SELECT * FROM device_bindings WHERE licenseId = :licenseId")
    suspend fun getDevicesForLicense(licenseId: String): List<DeviceBindingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeviceBinding(binding: DeviceBindingEntity)

    @Query("DELETE FROM device_bindings WHERE licenseId = :licenseId")
    suspend fun clearDevicesForLicense(licenseId: String)

    // Assets
    @Query("SELECT * FROM user_assets ORDER BY createdAt DESC")
    fun getAllUserAssets(): Flow<List<UserAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserAsset(asset: UserAssetEntity)

    @Query("DELETE FROM user_assets WHERE id = :id")
    suspend fun deleteUserAsset(id: String)

    // AI Providers (Per-user isolated in Room DB)
    @Query("SELECT * FROM ai_providers WHERE ownerUserId = :ownerUserId ORDER BY isDefault DESC, priorityOrder ASC, updatedAt DESC")
    fun getAiProvidersForUser(ownerUserId: String): Flow<List<AiProviderEntity>>

    @Query("SELECT * FROM ai_providers WHERE ownerUserId = :ownerUserId ORDER BY isDefault DESC, priorityOrder ASC, updatedAt DESC")
    suspend fun getAiProvidersForUserOnce(ownerUserId: String): List<AiProviderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiProvider(provider: AiProviderEntity)

    @Query("UPDATE ai_providers SET isDefault = CASE WHEN id = :providerId THEN 1 ELSE 0 END WHERE ownerUserId = :ownerUserId")
    suspend fun setDefaultAiProviderForUser(ownerUserId: String, providerId: String)

    @Query("DELETE FROM ai_providers WHERE id = :providerId AND ownerUserId = :ownerUserId")
    suspend fun deleteAiProviderForUser(ownerUserId: String, providerId: String)
}

@Database(
    entities = [
        ProjectEntity::class,
        SnapshotEntity::class,
        LicenseEntity::class,
        DeviceBindingEntity::class,
        UserAssetEntity::class,
        AiProviderEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "automation_bangla.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object LicenseCrypto {
    // Allowed chars excluding 0, O, 1, I per Section 5 spec
    private const val ALLOWED_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    const val DEFAULT_STARTER_KEY = "AB-2026-BANG-PRO9"

    // Default admin credentials hash (admin:ab2026) — never requires environment variables
    const val DEFAULT_ADMIN_USER = "admin"
    const val DEFAULT_ADMIN_PASS = "ab2026"

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.trim().uppercase().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun sha256CaseSensitive(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.trim().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun isValidKeyFormat(key: String): Boolean {
        val normalized = key.trim().uppercase()
        val regex = Regex("^AB-[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}$")
        return regex.matches(normalized)
    }

    fun generateRandomKey(): String {
        val rng = java.security.SecureRandom()
        fun block(): String = (1..4).map { ALLOWED_CHARS[rng.nextInt(ALLOWED_CHARS.length)] }.joinToString("")
        return "AB-${block()}-${block()}-${block()}"
    }

    fun maskKeyPrefix(fullKey: String): String {
        val clean = fullKey.trim().uppercase()
        return if (clean.length >= 7) "${clean.take(7)}-XXXX-XXXX" else clean
    }

    /**
     * Retrieves or generates the internal backend JWT signing secret on the device
     * without ever asking the user for a JWT_SECRET environment variable.
     */
    fun getOrCreateInternalJwtSecret(context: Context): String {
        val prefs = context.getSharedPreferences("ab_internal_server_vault", Context.MODE_PRIVATE)
        val existing = prefs.getString("internal_jwt_secret", null)
        if (!existing.isNullOrBlank()) return existing
        val bytes = ByteArray(32)
        java.security.SecureRandom().nextBytes(bytes)
        val generated = bytes.joinToString("") { "%02x".format(it) }
        prefs.edit().putString("internal_jwt_secret", generated).apply()
        return generated
    }
}

class AppRepository(private val dao: AppDao) {
    val allProjects: Flow<List<ProjectEntity>> = dao.getAllProjects()
    val allLicenses: Flow<List<LicenseEntity>> = dao.getAllLicenses()
    val allDeviceBindings: Flow<List<DeviceBindingEntity>> = dao.getAllDeviceBindings()
    val allUserAssets: Flow<List<UserAssetEntity>> = dao.getAllUserAssets()

    fun getSnapshots(projectId: String): Flow<List<SnapshotEntity>> = dao.getSnapshotsForProject(projectId)
    fun getAiProvidersForUser(ownerUserId: String): Flow<List<AiProviderEntity>> = dao.getAiProvidersForUser(ownerUserId)

    suspend fun getAiProvidersForUserOnce(ownerUserId: String): List<AiProviderEntity> =
        dao.getAiProvidersForUserOnce(ownerUserId)

    suspend fun upsertAiProvider(provider: AiProviderEntity) = dao.upsertAiProvider(provider)

    suspend fun setDefaultAiProvider(ownerUserId: String, providerId: String) =
        dao.setDefaultAiProviderForUser(ownerUserId, providerId)

    suspend fun deleteAiProvider(ownerUserId: String, providerId: String) =
        dao.deleteAiProviderForUser(ownerUserId, providerId)

    suspend fun getAllProjectsOnce(): List<ProjectEntity> = dao.getAllProjectsOnce()
    suspend fun getProjectById(id: String): ProjectEntity? = dao.getProjectById(id)
    suspend fun upsertProject(project: ProjectEntity) = dao.upsertProject(project)
    suspend fun deleteProjectById(id: String) = dao.deleteProjectById(id)

    suspend fun insertSnapshot(snapshot: SnapshotEntity) = dao.insertSnapshot(snapshot)
    suspend fun deleteSnapshot(id: Long) = dao.deleteSnapshot(id)

    suspend fun getLicenseByHash(hash: String): LicenseEntity? = dao.getLicenseByHash(hash)
    suspend fun getLicenseById(id: String): LicenseEntity? = dao.getLicenseById(id)
    suspend fun upsertLicense(license: LicenseEntity) = dao.upsertLicense(license)
    suspend fun deleteLicenseById(id: String) = dao.deleteLicenseById(id)

    suspend fun getDevicesForLicense(licenseId: String): List<DeviceBindingEntity> = dao.getDevicesForLicense(licenseId)
    suspend fun upsertDeviceBinding(binding: DeviceBindingEntity) = dao.upsertDeviceBinding(binding)
    suspend fun clearDevicesForLicense(licenseId: String) = dao.clearDevicesForLicense(licenseId)

    suspend fun insertUserAsset(asset: UserAssetEntity) = dao.insertUserAsset(asset)
    suspend fun deleteUserAsset(id: String) = dao.deleteUserAsset(id)

    suspend fun ensureStarterDataSeeded(defaultProjectJson: String) {
        val starterHash = LicenseCrypto.sha256(LicenseCrypto.DEFAULT_STARTER_KEY)
        if (dao.getLicenseByHash(starterHash) == null) {
            dao.upsertLicense(
                LicenseEntity(
                    id = "lic-starter-pro",
                    keyPrefix = LicenseCrypto.maskKeyPrefix(LicenseCrypto.DEFAULT_STARTER_KEY),
                    keyHash = starterHash,
                    customerLabel = "স্টুডিও প্রো লাইসেন্স",
                    durationDays = 0, // Lifetime
                    deviceLimit = 5,
                    dailyTokenCap = 500000,
                    note = "ডিফল্ট মাস্টার কী: ${LicenseCrypto.DEFAULT_STARTER_KEY}",
                    status = "active",
                    createdAt = System.currentTimeMillis(),
                    expiresAt = null,
                    exportsCount = 1,
                    agentTokensUsed = 1240
                )
            )
        }
        if (dao.getAllProjectsOnce().isEmpty()) {
            dao.upsertProject(
                ProjectEntity(
                    id = "proj-default-intro",
                    title = "আমার ইন্ট্রো",
                    jsonContent = defaultProjectJson,
                    width = 1080,
                    height = 1920,
                    duration = 10f
                )
            )
        }
    }
}
