package com.maksimowiczm.foodyou.app.ui.activity

import com.maksimowiczm.foodyou.common.infrastructure.koin.userPreferencesRepository
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel

fun Module.activityUi() {
    viewModel {
        ManualActivityViewModel(
            repository = get(),
            settingsRepository = userPreferencesRepository(),
        )
    }
    viewModel {
        ActivitySettingsViewModel(
            settingsRepository = userPreferencesRepository(),
            bodyProfileRepository = get(),
            healthConnectActivitySync = get(),
        )
    }
    viewModel {
        StepExclusionsViewModel(
            repository = get(),
            healthConnectActivitySync = get(),
        )
    }
}
