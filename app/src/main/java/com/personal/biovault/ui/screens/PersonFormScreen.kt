package com.personal.biovault.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.biovault.R
import com.personal.biovault.ui.components.AvatarView
import com.personal.biovault.ui.viewmodel.BioVaultViewModel
import com.personal.biovault.util.InputParsers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val presetTags = listOf("Friend", "Relative", "Neighbor", "Classmate", "Colleague", "Other")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonFormScreen(
    personId: Long,
    viewModel: BioVaultViewModel,
    onNavigateBack: () -> Unit
) {
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var customTagSelected by remember { mutableStateOf(false) }

    LaunchedEffect(personId) {
        viewModel.initForm(personId)
    }

    LaunchedEffect(formState.isLoaded, formState.relationshipTag) {
        if (formState.isLoaded && formState.relationshipTag !in presetTags && formState.relationshipTag.isNotBlank()) {
            customTagSelected = true
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.pickAvatar(uri) { errorMsg ->
                scope.launch { snackbarHostState.showSnackbar(errorMsg) }
            }
        }
    }

    fun handleBackAttempt() {
        if (isSaving) return
        if (formState.isDirty) {
            showDiscardDialog = true
        } else {
            viewModel.discardFormChanges()
            onNavigateBack()
        }
    }

    BackHandler(enabled = formState.isDirty && !isSaving) {
        showDiscardDialog = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (personId > 0L) "Edit Person" else "Add Person",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = ::handleBackAttempt) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    TextButton(
                        enabled = !isSaving && !formState.isProcessingAvatar && formState.isLoaded,
                        onClick = {
                            viewModel.savePerson(
                                onSaved = onNavigateBack,
                                onError = { err ->
                                    scope.launch { snackbarHostState.showSnackbar(err) }
                                }
                            )
                        }
                    ) {
                        Text(text = stringResource(R.string.save))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        if (!formState.isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val extractedMapsPreview = remember(formState.mapsLocation) {
                InputParsers.extractMapsInput(formState.mapsLocation)
            }
            val birthdayInteractionSource = remember { MutableInteractionSource() }
            LaunchedEffect(birthdayInteractionSource) {
                birthdayInteractionSource.interactions.collect { interaction ->
                    if (interaction is PressInteraction.Release) {
                        showDatePicker = true
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Profile Photo Picker
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AvatarView(
                            avatarPath = formState.avatarPath,
                            fullName = formState.fullName.ifBlank { "BV" },
                            size = 96.dp
                        )
                        if (formState.isProcessingAvatar) {
                            CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            enabled = !formState.isProcessingAvatar && !isSaving,
                            onClick = {
                                viewModel.suppressNextBackgroundLock()
                                try {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                } catch (_: Exception) {
                                    viewModel.clearSuppressedLock()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Photo picker is unavailable on this device.")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (formState.avatarPath == null) "Add Photo" else "Change Photo")
                        }
                        if (formState.avatarPath != null) {
                            OutlinedButton(
                                enabled = !formState.isProcessingAvatar && !isSaving,
                                onClick = viewModel::removeAvatar
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Remove")
                            }
                        }
                    }
                }

                FormSectionHeader("Identity")

                OutlinedTextField(
                    value = formState.fullName,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(fullName = value, fullNameError = null) }
                    },
                    label = { Text("Full Name *") },
                    isError = formState.fullNameError != null,
                    supportingText = formState.fullNameError?.let { errorText ->
                        { Text(errorText) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.nickname,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(nickname = value) }
                    },
                    label = { Text("Nickname") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Relationship Tag",
                    style = MaterialTheme.typography.labelLarge
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presetTags) { tag ->
                        val selected = !customTagSelected && formState.relationshipTag == tag
                        FilterChip(
                            selected = selected,
                            onClick = {
                                customTagSelected = false
                                viewModel.updateForm { it.copy(relationshipTag = tag) }
                            },
                            label = { Text(tag) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = customTagSelected,
                            onClick = {
                                customTagSelected = true
                                if (formState.relationshipTag in presetTags) {
                                    viewModel.updateForm { it.copy(relationshipTag = "") }
                                }
                            },
                            label = { Text("Custom") }
                        )
                    }
                }

                if (customTagSelected) {
                    OutlinedTextField(
                        value = formState.relationshipTag,
                        onValueChange = { value ->
                            viewModel.updateForm { it.copy(relationshipTag = value) }
                        },
                        label = { Text("Custom Relationship") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                FormSectionHeader("House & Location")

                OutlinedTextField(
                    value = formState.houseName,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(houseName = value) }
                    },
                    label = { Text("House Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.fullAddress,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(fullAddress = value) }
                    },
                    label = { Text("Full Address") },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.landmarks,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(landmarks = value) }
                    },
                    label = { Text("Nearby Landmarks") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.mapsLocation,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(mapsLocation = value) }
                    },
                    label = { Text("Maps Link or GPS Pin (lat,lng)") },
                    supportingText = {
                        val hint = if (
                            formState.mapsLocation.isNotBlank() &&
                            extractedMapsPreview != formState.mapsLocation.trim()
                        ) {
                            "Will save extracted location: $extractedMapsPreview"
                        } else {
                            "Accepts Google Maps URL, pasted share text, or lat,lng"
                        }
                        Text(hint)
                    },
                    minLines = 1,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                FormSectionHeader("Contact & Socials")

                OutlinedTextField(
                    value = formState.phoneNumber,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(phoneNumber = value) }
                    },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.whatsappNumber,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(whatsappNumber = value) }
                    },
                    label = { Text("WhatsApp Number") },
                    supportingText = { Text("Uses Phone Number automatically if left blank") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.instagramHandle,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(instagramHandle = value) }
                    },
                    label = { Text("Instagram Handle or URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.facebookLink,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(facebookLink = value) }
                    },
                    label = { Text("Facebook Username or URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FormSectionHeader("Family & Background")

                OutlinedTextField(
                    value = formState.jobOrSchool,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(jobOrSchool = value) }
                    },
                    label = { Text("Job / School / College") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.familyDetails,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(familyDetails = value) }
                    },
                    label = { Text("Family Details") },
                    minLines = 2,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                FormSectionHeader("Personal")

                OutlinedTextField(
                    value = formState.birthday,
                    onValueChange = {},
                    readOnly = true,
                    interactionSource = birthdayInteractionSource,
                    label = { Text("Birthday (YYYY-MM-DD)") },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (formState.birthday.isNotBlank()) {
                                IconButton(
                                    onClick = { viewModel.updateForm { it.copy(birthday = "") } }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear birthday"
                                    )
                                }
                            }
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Pick birthday"
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formState.generalNotes,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(generalNotes = value) }
                    },
                    label = { Text("General Notes") },
                    minLines = 3,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    enabled = !isSaving && !formState.isProcessingAvatar,
                    onClick = {
                        viewModel.savePerson(
                            onSaved = onNavigateBack,
                            onError = { err ->
                                scope.launch { snackbarHostState.showSnackbar(err) }
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(text = if (personId > 0L) "Save Changes" else "Save Person")
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(text = stringResource(R.string.discard_changes_title)) },
            text = { Text(text = stringResource(R.string.discard_changes_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        viewModel.discardFormChanges()
                        onNavigateBack()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.discard),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(text = stringResource(R.string.keep_editing))
                }
            }
        )
    }

    if (showDatePicker) {
        val initialMillis = remember(formState.birthday) {
            try {
                if (formState.birthday.isNotBlank()) {
                    LocalDate.parse(formState.birthday, DateTimeFormatter.ISO_LOCAL_DATE)
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant()
                        .toEpochMilli()
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val formatted = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .format(DateTimeFormatter.ISO_LOCAL_DATE)
                            viewModel.updateForm { it.copy(birthday = formatted) }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun FormSectionHeader(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider()
    }
}
