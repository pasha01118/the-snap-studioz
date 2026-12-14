package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class StudioAsset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val prompt: String = "",
    val category: String = "GENERATED",
    val drawableKey: String? = null,
    val contentUri: String? = null,
    val styleTitan: String = "Adobe",
    val model: String = "SDXL Commercial",
    val sampler: String = "DPM++ 2M SDE Karras",
    val steps: Long = 35L,
    val cfgScale: Double = 7.5,
    val aspectRatio: String = "1:1",
    val resolution: String = "1K",
    val seed: Long = -1L,
    val denoisingStrength: Double = 0.0,
    val modelHash: String = "snap_v1",
    val metadataJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * Exact Kotlin-to-Firestore payload map matching firestore.rules (no "id" field, null optionals omitted).
     */
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val allowedCategories = setOf("GENERATED", "EDITED", "DEVICE")
        val safeCategory = if (category in allowedCategories) category else "GENERATED"
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "title" to title.trim().ifBlank { "Untitled Creation" }.take(120),
            "prompt" to prompt.take(2000),
            "category" to safeCategory,
            "drawableKey" to drawableKey?.take(64),
            "contentUri" to contentUri?.take(1000),
            "styleTitan" to styleTitan.ifBlank { "Adobe" }.take(60),
            "model" to model.ifBlank { "SDXL Commercial" }.take(80),
            "sampler" to sampler.ifBlank { "DPM++ 2M SDE Karras" }.take(80),
            "steps" to steps.coerceIn(0L, 200L),
            "cfgScale" to cfgScale.coerceIn(0.0, 40.0),
            "aspectRatio" to aspectRatio.ifBlank { "1:1" }.take(20),
            "resolution" to resolution.ifBlank { "1K" }.take(20),
            "seed" to seed.coerceAtLeast(-1L),
            "denoisingStrength" to denoisingStrength.coerceIn(0.0, 1.0),
            "modelHash" to modelHash.ifBlank { "snap_v1" }.take(64),
            "metadataJson" to metadataJson.take(4000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

class FirestoreAssetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Cloud Firestore.")
        }
        return uid
    }

    fun observeAssets(userId: String): Flow<List<StudioAsset>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user listener." }
        val path = "users/$uid/assets"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("assets")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioAsset::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String?,
        photoUrl: String?,
        preferredTitan: String = "Adobe"
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snapshot = ref.get().await()
            val safeName = displayName?.trim()?.ifBlank { null }?.take(80) ?: "Snap Creator"
            if (!snapshot.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to photoUrl?.take(500),
                    "preferredTitan" to preferredTitan.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updateMap = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "photoUrl" to photoUrl?.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                ref.update(updateMap as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addAsset(asset: StudioAsset): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assets"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("assets").document()
            docPath = docRef.path
            docRef.set(asset.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(assetId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assets/$assetId"
        return try {
            val uid = requireUserId()
            require(assetId.isNotBlank()) { "Asset ID must not be blank for deletion." }
            val docRef = db.collection("users").document(uid).collection("assets").document(assetId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterAssetsIfEmpty(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assets"
        return try {
            val uid = requireUserId()
            path = "users/$uid/assets"
            val existing = db.collection("users").document(uid)
                .collection("assets")
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return Result.success(Unit)

            val starters = listOf(
                StudioAsset(
                    title = "Cinema Prime Lens — Adobe Pipeline",
                    prompt = "Matte black anodized aluminum 24mm cinema lens on dark volcanic slate, neon cyan rim light, high-end commercial photography, 8k, professionally color graded",
                    category = "GENERATED",
                    drawableKey = "adobe",
                    styleTitan = "Adobe",
                    model = "SDXL Commercial",
                    sampler = "DPM++ 2M SDE Karras",
                    steps = 35L,
                    cfgScale = 7.5,
                    aspectRatio = "1:1",
                    resolution = "2K",
                    seed = 84729104L,
                    modelHash = "a9f4c21e88",
                    metadataJson = """{"titan":"Adobe","nodes":["Studio_Prompt_Enhancer","Adobe_Checkpoint_Loader","Precision_Sampler","Contrast_Control","Detail_Elegance","Safe_Guard_Export"],"sampler":"DPM++ 2M SDE Karras","steps":35,"cfg":7.5,"seed":84729104,"vae":"ClearVAE"}"""
                ),
                StudioAsset(
                    title = "Iridescent Cosmic Orb — Nano Banana",
                    prompt = "Iridescent chrome and crystal cosmic orb hovering above glowing cyan and violet liquid waves, hyper-stylized pop-futurism, ultra crisp specular highlights",
                    category = "GENERATED",
                    drawableKey = "nano",
                    styleTitan = "Nano Banana",
                    model = "Gemini Nano Banana",
                    sampler = "Adaptive Turbo",
                    steps = 25L,
                    cfgScale = 9.0,
                    aspectRatio = "1:1",
                    resolution = "1K",
                    seed = 51029384L,
                    modelHash = "nb21f7b009",
                    metadataJson = """{"titan":"Nano Banana","model":"Gemini Nano Banana","sampler":"Adaptive Turbo","steps":25,"cfg":9.0,"lora":"Vibrant Pop +1.0","seed":51029384}"""
                ),
                StudioAsset(
                    title = "Twilight Glass Pavilion — Photoshop Mask",
                    prompt = "Sky twilight starfield enhancement + reflection pool relight pass with soft 12px edge feathering",
                    category = "EDITED",
                    drawableKey = "edit",
                    styleTitan = "Photoshop",
                    model = "SDXL Commercial",
                    sampler = "DPM++ 2M SDE Karras",
                    steps = 35L,
                    cfgScale = 7.0,
                    aspectRatio = "1:1",
                    resolution = "2K",
                    seed = 33910421L,
                    denoisingStrength = 0.45,
                    modelHash = "ps77e90d12",
                    metadataJson = """{"titan":"Photoshop","mode":"Inpaint","denoising":0.45,"featherPx":12,"faceRestore":"CodeFormer","edgeDetect":"Off","seed":33910421}"""
                )
            )
            for (item in starters) {
                addAsset(item).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
