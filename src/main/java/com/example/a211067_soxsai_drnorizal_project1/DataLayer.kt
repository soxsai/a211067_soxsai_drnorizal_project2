package com.example.a211067_soxsai_drnorizal_project1

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query as FirestoreQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query as RetrofitQuery
import java.io.ByteArrayOutputStream
import kotlin.math.max

@Entity(tableName = "sightings")
data class SightingEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val speciesName: String,
    val location: String,
    val threatLevel: String,
    val populationCount: Int,
    val notes: String,
    val photoUri: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface SightingDao {
    @Query("SELECT * FROM sightings ORDER BY createdAt DESC")
    suspend fun getAll(): List<SightingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SightingEntity)

    @Delete
    suspend fun delete(item: SightingEntity)
}

@Database(entities = [SightingEntity::class], version = 1, exportSchema = false)
abstract class VerdentEyeDatabase : RoomDatabase() {
    abstract fun sightingDao(): SightingDao

    companion object {
        @Volatile
        private var INSTANCE: VerdentEyeDatabase? = null

        fun get(context: Context): VerdentEyeDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VerdentEyeDatabase::class.java,
                    "verdenteye.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

// Retrofit Web API (iNaturalist)
data class INatResponse(val results: List<INatResult> = emptyList())
data class INatResult(val taxon: INatTaxon? = null, val place_guess: String? = null)
data class INatTaxon(val name: String? = null, val preferred_common_name: String? = null)
data class SpeciesResult(val name: String, val place: String)

interface INaturalistApi {
    @GET("observations")
    suspend fun observations(
        @RetrofitQuery("q") query: String,
        @RetrofitQuery("per_page") perPage: Int = 12,
        @RetrofitQuery("quality_grade") quality: String = "research"
    ): INatResponse
}

object ApiClient {
    val api: INaturalistApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.inaturalist.org/v1/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(INaturalistApi::class.java)
    }
}

// Cloud Community Model (Firebase Firestore + compressed image Blob)
data class CloudSighting(
    val speciesName: String = "",
    val location: String = "",
    val threatLevel: String = "",
    val populationCount: Int = 1,
    val notes: String = "",
    val createdAt: Long = 0L,
    val imageBytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CloudSighting) return false
        if (speciesName != other.speciesName) return false
        if (location != other.location) return false
        if (threatLevel != other.threatLevel) return false
        if (populationCount != other.populationCount) return false
        if (notes != other.notes) return false
        if (createdAt != other.createdAt) return false
        if (imageBytes != null) {
            if (other.imageBytes == null) return false
            if (!imageBytes.contentEquals(other.imageBytes)) return false
        } else if (other.imageBytes != null) {
            return false
        }
        return true
    }

    override fun hashCode(): Int {
        var result = speciesName.hashCode()
        result = 31 * result + location.hashCode()
        result = 31 * result + threatLevel.hashCode()
        result = 31 * result + populationCount
        result = 31 * result + notes.hashCode()
        result = 31 * result + createdAt.hashCode()
        result = 31 * result + (imageBytes?.contentHashCode() ?: 0)
        return result
    }
}

class VerdentEyeRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = VerdentEyeDatabase.get(appContext).sightingDao()

    suspend fun all(): List<SightingEntity> = dao.getAll()

    suspend fun save(item: SightingEntity) = dao.insert(item)

    suspend fun delete(item: SightingEntity) = dao.delete(item)

    suspend fun search(query: String): List<SpeciesResult> = withContext(Dispatchers.IO) {
        ApiClient.api.observations(query).results.mapNotNull { r ->
            val n = r.taxon?.preferred_common_name ?: r.taxon?.name
            n?.let { SpeciesResult(it, r.place_guess.orEmpty()) }
        }
    }

    private fun rotateIfNeeded(bitmap: Bitmap, uri: Uri): Bitmap {
        return try {
            val orientation = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            if (degrees == 0f) {
                bitmap
            } else {
                val matrix = Matrix().apply { postRotate(degrees) }
                val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                if (rotated !== bitmap) bitmap.recycle()
                rotated
            }
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun compressImageToBytes(
        uriString: String,
        maxDim: Int = 640,
        maxBytes: Int = 250 * 1024
    ): ByteArray? {
        if (uriString.isBlank()) return null
        return try {
            val uri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }

            val decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(
                    stream,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )
            } ?: return null

            val scale = maxDim.toFloat() / max(decoded.width, decoded.height)
            val scaled = if (scale < 1f) {
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val resized = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                if (resized !== decoded) decoded.recycle()
                resized
            } else {
                decoded
            }

            val upright = rotateIfNeeded(scaled, uri)
            val out = ByteArrayOutputStream()
            var quality = 75
            upright.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > maxBytes && quality > 25) {
                out.reset()
                quality -= 10
                upright.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }

            val bytes = out.toByteArray()
            upright.recycle()
            bytes.takeIf { it.isNotEmpty() && it.size <= maxBytes }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun sync(item: SightingEntity): String = withContext(Dispatchers.IO) {
        try {
            val hasLocalPhoto = item.photoUri.isNotBlank()
            val imageBytes = if (hasLocalPhoto) compressImageToBytes(item.photoUri) else null

            val data = hashMapOf<String, Any>(
                "speciesName" to item.speciesName,
                "location" to item.location,
                "threatLevel" to item.threatLevel,
                "populationCount" to item.populationCount,
                "notes" to item.notes,
                "createdAt" to item.createdAt
            )
            imageBytes?.let { bytes ->
                data["imageBlob"] = Blob.fromBytes(bytes)
            }

            val db = FirebaseFirestore.getInstance()
            db.collection("community_sightings").add(data).await()

            when {
                hasLocalPhoto && imageBytes != null -> "Sighting & photo shared to Firebase Cloud!"
                hasLocalPhoto -> "Sighting saved, but photo could not be attached."
                else -> "Sighting successfully shared to Firebase Cloud!"
            }
        } catch (e: Exception) {
            "Firebase sync failed: ${e.localizedMessage ?: "Check google-services.json & internet."}"
        }
    }

    suspend fun fetchCommunity(): Pair<List<CloudSighting>, String?> = withContext(Dispatchers.IO) {
        try {
            val db = FirebaseFirestore.getInstance()
            val snapshot = db.collection("community_sightings")
                .orderBy("createdAt", FirestoreQuery.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
            val items = snapshot.documents.mapNotNull { doc ->
                val blobBytes = try {
                    doc.getBlob("imageBlob")?.toBytes()
                } catch (_: Exception) {
                    null
                }
                CloudSighting(
                    speciesName = doc.getString("speciesName") ?: return@mapNotNull null,
                    location = doc.getString("location").orEmpty(),
                    threatLevel = doc.getString("threatLevel") ?: "Low",
                    populationCount = (doc.getLong("populationCount") ?: 1L).toInt(),
                    notes = doc.getString("notes").orEmpty(),
                    createdAt = doc.getLong("createdAt") ?: 0L,
                    imageBytes = blobBytes
                )
            }
            items to null
        } catch (e: Exception) {
            emptyList<CloudSighting>() to (e.localizedMessage ?: "Firebase not configured yet.")
        }
    }
}