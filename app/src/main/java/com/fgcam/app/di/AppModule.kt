package com.fgcam.app.di

import android.content.Context
import androidx.room.Room
import com.fgcam.app.camera.CameraController
import com.fgcam.app.camera.CameraXSetup
import com.fgcam.app.camera.CapabilityChecker
import com.fgcam.app.camera.EisIndicatorController
import com.fgcam.app.camera.FocusController
import com.fgcam.app.camera.HorizonLevelController
import com.fgcam.app.camera.PhotoCaptureManager
import com.fgcam.app.camera.ThermalMonitor
import com.fgcam.app.camera.VideoRecorder
import com.fgcam.app.camera.ZebraAnalyzer
import com.fgcam.app.data.local.AppDatabase
import com.fgcam.app.data.local.LutDao
import com.fgcam.app.data.local.PresetDao
import com.fgcam.app.data.repository.LutRepository
import com.fgcam.app.data.repository.PresetRepository
import com.fgcam.app.data.settings.CameraSettingsDataStore
import com.fgcam.app.domain.usecase.ApplyLutUseCase
import com.fgcam.app.domain.usecase.ApplyNoiseReductionUseCase
import com.fgcam.app.domain.usecase.ApplyPresetUseCase
import com.fgcam.app.domain.usecase.ApplySharpeningUseCase
import com.fgcam.app.domain.usecase.CheckFeatureSupportUseCase
import com.fgcam.app.domain.usecase.DetectDeviceTierUseCase
import com.fgcam.app.domain.usecase.MergeHdrBracketUseCase
import com.fgcam.app.processing.AdaptiveSharpening
import com.fgcam.app.processing.BitmapPool
import com.fgcam.app.processing.HdrMerger
import com.fgcam.app.processing.ImageProcessor
import com.fgcam.app.processing.LutApplier
import com.fgcam.app.processing.LutLoader
import com.fgcam.app.processing.NoiseReducer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "fgcam_db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun providePresetDao(db: AppDatabase): PresetDao = db.presetDao()

    @Provides
    fun provideLutDao(db: AppDatabase): LutDao = db.lutDao()

    @Provides
    @Singleton
    fun provideCameraSettingsDataStore(@ApplicationContext context: Context): CameraSettingsDataStore =
        CameraSettingsDataStore(context)

    @Provides
    @Singleton
    fun provideLutLoader(): LutLoader = LutLoader()

    @Provides
    @Singleton
    fun provideLutRepository(
        @ApplicationContext context: Context,
        lutDao: LutDao,
        lutLoader: LutLoader
    ): LutRepository = LutRepository(context, lutDao, lutLoader)

    @Provides
    @Singleton
    fun providePresetRepository(presetDao: PresetDao): PresetRepository =
        PresetRepository(presetDao)

    @Provides
    @Singleton
    fun provideBitmapPool(): BitmapPool = BitmapPool(maxPoolSize = 8)

    @Provides
    @Singleton
    fun provideAdaptiveSharpening(
        @ApplicationContext context: Context,
        bitmapPool: BitmapPool
    ): AdaptiveSharpening = AdaptiveSharpening(context, bitmapPool)

    @Provides
    @Singleton
    fun provideNoiseReducer(bitmapPool: BitmapPool): NoiseReducer = NoiseReducer(bitmapPool)

    @Provides
    @Singleton
    fun provideLutApplier(
        @ApplicationContext context: Context,
        bitmapPool: BitmapPool
    ): LutApplier = LutApplier(context, bitmapPool)

    @Provides
    @Singleton
    fun provideHdrMerger(bitmapPool: BitmapPool): HdrMerger = HdrMerger(bitmapPool)

    @Provides
    @Singleton
    fun provideImageProcessor(
        adaptiveSharpening: AdaptiveSharpening,
        noiseReducer: NoiseReducer,
        lutApplier: LutApplier,
        hdrMerger: HdrMerger,
        bitmapPool: BitmapPool
    ): ImageProcessor = ImageProcessor(
        adaptiveSharpening = adaptiveSharpening,
        noiseReducer = noiseReducer,
        lutApplier = lutApplier,
        hdrMerger = hdrMerger,
        bitmapPool = bitmapPool
    )

    @Provides
    @Singleton
    fun provideDetectDeviceTierUseCase(@ApplicationContext context: Context): DetectDeviceTierUseCase =
        DetectDeviceTierUseCase(context)

    @Provides
    @Singleton
    fun provideCheckFeatureSupportUseCase(@ApplicationContext context: Context): CheckFeatureSupportUseCase =
        CheckFeatureSupportUseCase(context)

    @Provides
    @Singleton
    fun provideApplySharpeningUseCase(adaptiveSharpening: AdaptiveSharpening): ApplySharpeningUseCase =
        ApplySharpeningUseCase(adaptiveSharpening)

    @Provides
    @Singleton
    fun provideApplyNoiseReductionUseCase(noiseReducer: NoiseReducer): ApplyNoiseReductionUseCase =
        ApplyNoiseReductionUseCase(noiseReducer)

    @Provides
    @Singleton
    fun provideApplyLutUseCase(lutApplier: LutApplier): ApplyLutUseCase =
        ApplyLutUseCase(lutApplier)

    @Provides
    @Singleton
    fun provideMergeHdrBracketUseCase(hdrMerger: HdrMerger): MergeHdrBracketUseCase =
        MergeHdrBracketUseCase(hdrMerger)

    @Provides
    @Singleton
    fun provideApplyPresetUseCase(
        presetRepository: PresetRepository,
        settingsDataStore: CameraSettingsDataStore
    ): ApplyPresetUseCase = ApplyPresetUseCase(presetRepository, settingsDataStore)

    @Provides
    @Singleton
    fun provideThermalMonitor(
        @ApplicationContext context: Context,
        settingsDataStore: CameraSettingsDataStore
    ): ThermalMonitor = ThermalMonitor(context, settingsDataStore)

    @Provides
    @Singleton
    fun provideEisIndicatorController(): EisIndicatorController = EisIndicatorController()

    @Provides
    @Singleton
    fun provideHorizonLevelController(@ApplicationContext context: Context): HorizonLevelController =
        HorizonLevelController(context)

    @Provides
    @Singleton
    fun provideFocusController(): FocusController = FocusController()

    @Provides
    @Singleton
    fun provideZebraAnalyzer(settingsDataStore: CameraSettingsDataStore): ZebraAnalyzer =
        ZebraAnalyzer(isEnabledProvider = { true })

    @Provides
    @Singleton
    fun provideCapabilityChecker(
        @ApplicationContext context: Context,
        checkFeatureSupportUseCase: CheckFeatureSupportUseCase
    ): CapabilityChecker = CapabilityChecker(context, checkFeatureSupportUseCase)

    @Provides
    @Singleton
    fun provideCameraXSetup(@ApplicationContext context: Context): CameraXSetup =
        CameraXSetup(context)

    @Provides
    @Singleton
    fun providePhotoCaptureManager(
        @ApplicationContext context: Context,
        imageProcessor: ImageProcessor,
        bitmapPool: BitmapPool
    ): PhotoCaptureManager = PhotoCaptureManager(context, imageProcessor, bitmapPool)

    @Provides
    @Singleton
    fun provideVideoRecorder(@ApplicationContext context: Context): VideoRecorder =
        VideoRecorder(context)

    @Provides
    @Singleton
    fun provideCameraController(
        @ApplicationContext context: Context,
        cameraXSetup: CameraXSetup,
        photoCaptureManager: PhotoCaptureManager,
        videoRecorder: VideoRecorder,
        capabilityChecker: CapabilityChecker,
        eisIndicatorController: EisIndicatorController,
        focusController: FocusController,
        zebraAnalyzer: ZebraAnalyzer
    ): CameraController = CameraController(
        context = context,
        cameraXSetup = cameraXSetup,
        photoCaptureManager = photoCaptureManager,
        videoRecorder = videoRecorder,
        capabilityChecker = capabilityChecker,
        eisIndicatorController = eisIndicatorController,
        focusController = focusController,
        zebraAnalyzer = zebraAnalyzer
    )
}
