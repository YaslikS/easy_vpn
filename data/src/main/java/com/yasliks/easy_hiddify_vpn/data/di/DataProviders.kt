package com.yasliks.easy_hiddify_vpn.data.di

import com.yasliks.business.vpn.VpnCoreVersions
import com.yasliks.easy_hiddify_vpn.data.BuildConfig
import com.yasliks.singbox.SingBox

import android.content.Context
import androidx.datastore.core.DataStore
import com.yas.database.repo.AppsRepo
import com.yas.database.repo.ServerRepo
import com.yas.database.utils.settingsDataStore
import com.yasliks.business.apps.AppSelectionGate
import com.yasliks.database.data.SettingsData
import com.yasliks.hiddify_library_lib.EasyHiddify
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DataProviders {
    @Provides
    @Singleton
    fun provideEasyHiddify(): EasyHiddify = EasyHiddify.instance

    @Provides
    fun provideVpnCoreVersions(sdk: EasyHiddify): VpnCoreVersions = object : VpnCoreVersions {
        override val hiddifySdk: String get() = BuildConfig.HIDDIFY_SDK_REVISION
        override val singBoxSdk: String get() = BuildConfig.SING_BOX_SDK_REVISION
        // Upstream release of the bundled AAR introduced by easy_hiddify_lib commit 2182983.
        override val hiddifyCoreRelease: String get() = "5.5.5"
        override val hiddify: String get() = sdk.coreVersion
        override val singBox: String get() = SingBox.CORE_VERSION
    }

    @Provides
    @Singleton
    fun provideAppSelectionGate(): AppSelectionGate = AppSelectionGate()

    @Provides
    @Singleton
    fun provideAppsRepo(@ApplicationContext context: Context): AppsRepo = AppsRepo.provide(context)

    @Provides
    @Singleton
    fun provideServerRepo(@ApplicationContext context: Context): ServerRepo = ServerRepo.provide(context)

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<SettingsData> = context.settingsDataStore
}
