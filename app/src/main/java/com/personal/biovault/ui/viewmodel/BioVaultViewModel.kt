package com.personal.biovault.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personal.biovault.BioVaultApp
import com.personal.biovault.data.db.PersonEntity
import com.personal.biovault.util.InputParsers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PersonFormState(
    val id: Long = 0L,
    val fullName: String = "",
    val nickname: String = "",
    val avatarPath: String? = null,
    val relationshipTag: String = "Friend",
    val relationChain: String = "",
    val siblingsAndFamily: String = "",
    val connectionContext: String = "",
    val houseName: String = "",
    val fullAddress: String = "",
    val landmarks: String = "",
    val mapsLocation: String = "",
    val phoneNumber: String = "",
    val instagramHandle: String = "",
    val facebookLink: String = "",
    val whatsappNumber: String = "",
    val jobOrSchool: String = "",
    val birthday: String = "",
    val generalNotes: String = "",
    val createdAt: Long = 0L,
    val fullNameError: String? = null,
    val isProcessingAvatar: Boolean = false,
    val isLoaded: Boolean = false,
    val isDirty: Boolean = false
) {
    val phoneError: String?
        get() = if (InputParsers.isValidPhoneNumber(phoneNumber)) null
        else "Enter a valid 10-digit mobile (6-9...) or +country number"

    val whatsappError: String?
        get() = if (InputParsers.isValidPhoneNumber(whatsappNumber)) null
        else "Enter a valid 10-digit mobile (6-9...) or +country number"

    val instagramError: String?
        get() = if (InputParsers.isValidInstagram(instagramHandle)) null
        else "Invalid Instagram handle (1-30 chars, no '..' or edge dots) or URL"

    val facebookError: String?
        get() = if (InputParsers.isValidFacebook(facebookLink)) null
        else "Invalid Facebook handle (5-50 chars) or URL"

    val hasValidationErrors: Boolean
        get() = fullName.isBlank() ||
            fullNameError != null ||
            phoneError != null ||
            whatsappError != null ||
            instagramError != null ||
            facebookError != null
}

class BioVaultViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BioVaultApp
    private val repository = app.repository
    private val preferences = app.preferences

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val hasAnyPeople: StateFlow<Boolean> = repository.getAllPeople()
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val people: StateFlow<List<PersonEntity>> = _searchQuery
        .flatMapLatest { query -> repository.searchPeople(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isAppLockEnabled: StateFlow<Boolean> = preferences.isAppLockEnabled

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _formState = MutableStateFlow(PersonFormState())
    val formState: StateFlow<PersonFormState> = _formState.asStateFlow()

    private var activeFormTargetId: Long? = null
    private var initialSnapshot: PersonFormState? = null
    private var originalAvatarPath: String? = null
    private val tempAvatarPaths = mutableSetOf<String>()

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun observePerson(id: Long): Flow<PersonEntity?> = repository.getPersonById(id)

    fun setAppLockEnabled(enabled: Boolean) {
        preferences.setAppLockEnabled(enabled)
        if (!enabled) {
            app.unlock()
        }
    }

    fun lockVaultNow() {
        app.lockNow()
    }

    fun suppressNextBackgroundLock() {
        app.suppressNextBackgroundLock()
    }

    fun clearSuppressedLock() {
        app.onActivityResumed()
    }

    fun initForm(personId: Long) {
        if (activeFormTargetId == personId && _formState.value.isLoaded) {
            return
        }
        activeFormTargetId = personId
        tempAvatarPaths.clear()

        if (personId <= 0L) {
            val fresh = PersonFormState(
                id = 0L,
                relationshipTag = "Friend",
                isLoaded = true,
                isDirty = false
            )
            originalAvatarPath = null
            initialSnapshot = fresh
            _formState.value = fresh
        } else {
            _formState.value = PersonFormState(isLoaded = false)
            viewModelScope.launch {
                val existing = try {
                    repository.getPersonById(personId).firstOrNull()
                } catch (_: Exception) {
                    null
                }
                if (existing != null) {
                    val loaded = PersonFormState(
                        id = existing.id,
                        fullName = existing.fullName,
                        nickname = existing.nickname,
                        avatarPath = existing.avatarPath,
                        relationshipTag = existing.relationshipTag,
                        relationChain = existing.relationChain,
                        siblingsAndFamily = existing.siblingsAndFamily.ifBlank { existing.familyDetails },
                        connectionContext = existing.connectionContext,
                        houseName = existing.houseName,
                        fullAddress = existing.fullAddress,
                        landmarks = existing.landmarks,
                        mapsLocation = existing.mapsLocation,
                        phoneNumber = existing.phoneNumber,
                        instagramHandle = existing.instagramHandle,
                        facebookLink = existing.facebookLink,
                        whatsappNumber = existing.whatsappNumber,
                        jobOrSchool = existing.jobOrSchool,
                        birthday = existing.birthday,
                        generalNotes = existing.generalNotes,
                        createdAt = existing.createdAt,
                        isLoaded = true,
                        isDirty = false
                    )
                    originalAvatarPath = existing.avatarPath
                    initialSnapshot = loaded
                    _formState.value = loaded
                } else {
                    val fallback = PersonFormState(isLoaded = true, isDirty = false)
                    originalAvatarPath = null
                    initialSnapshot = fallback
                    _formState.value = fallback
                }
            }
        }
    }

    fun updateForm(transform: (PersonFormState) -> PersonFormState) {
        _formState.update { current ->
            val updated = transform(current)
            val snapshot = initialSnapshot
            val dirty = if (snapshot == null) {
                true
            } else {
                hasEditableChanges(snapshot, updated)
            }
            updated.copy(isDirty = dirty)
        }
    }

    fun pickAvatar(uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            _formState.update { it.copy(isProcessingAvatar = true) }
            val currentPath = _formState.value.avatarPath
            val previousTempPath = if (currentPath != null && currentPath != originalAvatarPath) {
                currentPath
            } else {
                null
            }
            val savedPath = try {
                repository.saveAvatarFromPicker(uri, previousTempPath)
            } catch (_: Exception) {
                null
            }
            if (savedPath != null) {
                if (previousTempPath != null) {
                    tempAvatarPaths.remove(previousTempPath)
                }
                tempAvatarPaths.add(savedPath)
                updateForm { it.copy(avatarPath = savedPath, isProcessingAvatar = false) }
            } else {
                _formState.update { it.copy(isProcessingAvatar = false) }
                onError("Could not process selected photo.")
            }
        }
    }

    fun removeAvatar() {
        val currentPath = _formState.value.avatarPath
        if (currentPath != null && currentPath != originalAvatarPath) {
            tempAvatarPaths.remove(currentPath)
            viewModelScope.launch {
                repository.removeAvatarFile(currentPath)
            }
        }
        updateForm { it.copy(avatarPath = null) }
    }

    fun savePerson(onSaved: () -> Unit, onError: (String) -> Unit) {
        if (_isSaving.value) return
        val current = _formState.value
        val trimmedName = current.fullName.trim()
        if (trimmedName.isEmpty()) {
            _formState.update { it.copy(fullNameError = "Full name is required") }
            return
        }
        if (current.hasValidationErrors) {
            onError("Fix invalid contact or social fields before saving.")
            return
        }

        _isSaving.value = true
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val cleanedMaps = InputParsers.extractMapsInput(current.mapsLocation)
                val cleanedFamily = current.siblingsAndFamily.trim()
                val entity = PersonEntity(
                    id = current.id,
                    fullName = trimmedName,
                    nickname = current.nickname.trim(),
                    avatarPath = current.avatarPath,
                    relationshipTag = current.relationshipTag.trim().ifEmpty { "Other" },
                    relationChain = current.relationChain.trim(),
                    siblingsAndFamily = cleanedFamily,
                    connectionContext = current.connectionContext.trim(),
                    houseName = current.houseName.trim(),
                    fullAddress = current.fullAddress.trim(),
                    landmarks = current.landmarks.trim(),
                    mapsLocation = cleanedMaps,
                    phoneNumber = current.phoneNumber.trim(),
                    instagramHandle = current.instagramHandle.trim(),
                    facebookLink = current.facebookLink.trim(),
                    whatsappNumber = current.whatsappNumber.trim(),
                    familyDetails = cleanedFamily,
                    jobOrSchool = current.jobOrSchool.trim(),
                    birthday = current.birthday.trim(),
                    generalNotes = current.generalNotes.trim(),
                    createdAt = if (current.createdAt > 0L) current.createdAt else now,
                    updatedAt = now
                )

                val result = repository.savePerson(
                    person = entity,
                    previousAvatarPath = originalAvatarPath
                )

                result.fold(
                    onSuccess = {
                        tempAvatarPaths.clear()
                        activeFormTargetId = null
                        initialSnapshot = null
                        originalAvatarPath = null
                        _formState.value = PersonFormState()
                        onSaved()
                    },
                    onFailure = {
                        onError("Failed to save profile.")
                    }
                )
            } catch (_: Exception) {
                onError("Failed to save profile.")
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun discardFormChanges() {
        val pathsToDelete = tempAvatarPaths.filter { it != originalAvatarPath }
        tempAvatarPaths.clear()
        activeFormTargetId = null
        initialSnapshot = null
        originalAvatarPath = null
        _formState.value = PersonFormState()
        if (pathsToDelete.isNotEmpty()) {
            viewModelScope.launch {
                pathsToDelete.forEach { path ->
                    repository.removeAvatarFile(path)
                }
            }
        }
    }

    fun deletePerson(person: PersonEntity, onDeleted: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.deletePerson(person)
            result.fold(
                onSuccess = { onDeleted() },
                onFailure = { onError("Failed to delete profile.") }
            )
        }
    }

    private fun hasEditableChanges(a: PersonFormState, b: PersonFormState): Boolean {
        return a.fullName != b.fullName ||
            a.nickname != b.nickname ||
            a.avatarPath != b.avatarPath ||
            a.relationshipTag != b.relationshipTag ||
            a.relationChain != b.relationChain ||
            a.siblingsAndFamily != b.siblingsAndFamily ||
            a.connectionContext != b.connectionContext ||
            a.houseName != b.houseName ||
            a.fullAddress != b.fullAddress ||
            a.landmarks != b.landmarks ||
            a.mapsLocation != b.mapsLocation ||
            a.phoneNumber != b.phoneNumber ||
            a.instagramHandle != b.instagramHandle ||
            a.facebookLink != b.facebookLink ||
            a.whatsappNumber != b.whatsappNumber ||
            a.jobOrSchool != b.jobOrSchool ||
            a.birthday != b.birthday ||
            a.generalNotes != b.generalNotes
    }
}
