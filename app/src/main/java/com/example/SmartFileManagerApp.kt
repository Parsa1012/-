package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.LocalDbRepository
import com.example.data.local.PreferencesRepository
import com.example.data.repository.FileRepository
import com.example.data.repository.OrganizerRepository
import com.example.data.repository.ZipRepository

class SmartFileManagerApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val localDbRepository: LocalDbRepository by lazy { LocalDbRepository(database) }
    val fileRepository: FileRepository by lazy { FileRepository(this) }
    val zipRepository: ZipRepository by lazy { ZipRepository(this) }
    val organizerRepository: OrganizerRepository by lazy { OrganizerRepository(fileRepository) }
}
