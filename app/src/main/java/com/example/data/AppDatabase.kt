package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filePath: String? = null,
    val sampleResId: Int? = null,
    val capturedAtMillis: Long,
    val lensLabel: String,
    val apertureLabel: String,
    val shutterLabel: String,
    val isoValue: Int,
    val evValue: Float,
    val isRaw: Boolean,
    val isFavorite: Boolean,
    // Non-destructive edit recipe persisted inline
    val filmLookName: String,
    val lookIntensity: Float,
    val exposure: Float,
    val contrast: Float,
    val highlights: Float,
    val shadows: Float,
    val fade: Float,
    val saturation: Float,
    val warmth: Float,
    val tint: Float,
    val grain: Float,
    val halation: Float,
    val glow: Float,
    val vignette: Float,
    val dustScratches: Float,
    val lightLeakName: String,
    val splitToneName: String,
    val splitToneStrength: Float,
    val borderStyleName: String,
    val dateStampName: String,
    val cropAspectName: String,
    val specsCaption: String
)

fun PhotoEntity.toDomain(): PhotoRecord = PhotoRecord(
    id = id,
    title = title,
    filePath = filePath,
    sampleResId = sampleResId,
    capturedAtMillis = capturedAtMillis,
    lensLabel = lensLabel,
    apertureLabel = apertureLabel,
    shutterLabel = shutterLabel,
    isoValue = isoValue,
    evValue = evValue,
    isRaw = isRaw,
    isFavorite = isFavorite,
    recipe = EditRecipe(
        filmLook = FilmLook.entries.firstOrNull { it.name == filmLookName } ?: FilmLook.ORIGINAL,
        lookIntensity = lookIntensity,
        exposure = exposure,
        contrast = contrast,
        highlights = highlights,
        shadows = shadows,
        fade = fade,
        saturation = saturation,
        warmth = warmth,
        tint = tint,
        grain = grain,
        halation = halation,
        glow = glow,
        vignette = vignette,
        dustScratches = dustScratches,
        lightLeakStyle = LightLeakStyle.entries.firstOrNull { it.name == lightLeakName } ?: LightLeakStyle.OFF,
        splitTonePreset = SplitTonePreset.entries.firstOrNull { it.name == splitToneName } ?: SplitTonePreset.NONE,
        splitToneStrength = splitToneStrength,
        borderStyle = BorderStyle.entries.firstOrNull { it.name == borderStyleName } ?: BorderStyle.PLAIN,
        dateStampStyle = DateStampStyle.entries.firstOrNull { it.name == dateStampName } ?: DateStampStyle.OFF,
        cropAspect = AspectRatioOption.entries.firstOrNull { it.name == cropAspectName } ?: AspectRatioOption.RATIO_3_4,
        specsCaption = specsCaption
    )
)

fun PhotoRecord.toEntity(): PhotoEntity = PhotoEntity(
    id = id,
    title = title,
    filePath = filePath,
    sampleResId = sampleResId,
    capturedAtMillis = capturedAtMillis,
    lensLabel = lensLabel,
    apertureLabel = apertureLabel,
    shutterLabel = shutterLabel,
    isoValue = isoValue,
    evValue = evValue,
    isRaw = isRaw,
    isFavorite = isFavorite,
    filmLookName = recipe.filmLook.name,
    lookIntensity = recipe.lookIntensity,
    exposure = recipe.exposure,
    contrast = recipe.contrast,
    highlights = recipe.highlights,
    shadows = recipe.shadows,
    fade = recipe.fade,
    saturation = recipe.saturation,
    warmth = recipe.warmth,
    tint = recipe.tint,
    grain = recipe.grain,
    halation = recipe.halation,
    glow = recipe.glow,
    vignette = recipe.vignette,
    dustScratches = recipe.dustScratches,
    lightLeakName = recipe.lightLeakStyle.name,
    splitToneName = recipe.splitTonePreset.name,
    splitToneStrength = recipe.splitToneStrength,
    borderStyleName = recipe.borderStyle.name,
    dateStampName = recipe.dateStampStyle.name,
    cropAspectName = recipe.cropAspect.name,
    specsCaption = recipe.specsCaption
)

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY capturedAtMillis DESC")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PhotoEntity?

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PhotoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PhotoEntity>)

    @Update
    suspend fun update(entity: PhotoEntity)

    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [PhotoEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "framed_library.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
        }
    }
}
