package com.personal.biovault.data.repository

import android.content.Context
import android.net.Uri
import com.personal.biovault.data.db.PersonDao
import com.personal.biovault.data.db.PersonEntity
import com.personal.biovault.util.AvatarStorage
import com.personal.biovault.util.InputParsers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Coordinates private Room storage and local avatar file lifecycle.
 */
class PersonRepository(
    private val personDao: PersonDao,
    context: Context
) {
    private val appContext = context.applicationContext

    fun getAllPeople(): Flow<List<PersonEntity>> = personDao.getAllPeople()

    fun searchPeople(rawQuery: String): Flow<List<PersonEntity>> {
        val sanitized = InputParsers.sanitizeSearchQuery(rawQuery)
        return if (sanitized.isEmpty()) {
            personDao.getAllPeople()
        } else {
            personDao.searchPeople(sanitized)
        }
    }

    fun getPersonById(id: Long): Flow<PersonEntity?> = personDao.getPersonById(id)

    suspend fun saveAvatarFromPicker(uri: Uri, previousAvatarPath: String?): String? {
        return AvatarStorage.saveAvatarFromUri(
            context = appContext,
            uri = uri,
            previousAvatarPath = previousAvatarPath
        )
    }

    suspend fun removeAvatarFile(avatarPath: String?) {
        AvatarStorage.deleteAvatar(appContext, avatarPath)
    }

    suspend fun savePerson(
        person: PersonEntity,
        previousAvatarPath: String? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val rowId = personDao.upsertPerson(person)
            if (!previousAvatarPath.isNullOrBlank() && previousAvatarPath != person.avatarPath) {
                AvatarStorage.deleteAvatar(appContext, previousAvatarPath)
            }
            val savedId = if (person.id > 0L) person.id else rowId
            Result.success(savedId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePerson(person: PersonEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            personDao.deletePerson(person)
            AvatarStorage.deleteAvatar(appContext, person.avatarPath)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
