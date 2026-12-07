package com.enthes.di

import com.enthes.domain.backup.ExportBackupJsonUseCase
import com.enthes.domain.backup.ImportBackupJsonUseCase
import org.koin.dsl.module

val domainModule = module {
    factory { ExportBackupJsonUseCase(repository = get(), clock = get()) }
    factory { ImportBackupJsonUseCase(repository = get()) }
}
