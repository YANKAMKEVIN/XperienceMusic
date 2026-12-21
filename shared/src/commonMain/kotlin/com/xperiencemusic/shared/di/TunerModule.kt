package com.xperiencemusic.shared.di

import com.xperiencemusic.shared.domain.usecase.ListenToTunerUseCase
import com.xperiencemusic.shared.presentation.tuner.TunerViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The tuner for guitars and basses, in "Mon compte". */
val tunerModule = module {
    factoryOf(::ListenToTunerUseCase)
    viewModelOf(::TunerViewModel)
}
