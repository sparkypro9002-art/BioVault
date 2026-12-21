package com.personal.biovault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ConnectWithoutContact
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.biovault.R
import com.personal.biovault.data.db.PersonEntity
import com.personal.biovault.ui.components.AvatarView
import com.personal.biovault.ui.components.RelationshipChip
import com.personal.biovault.ui.viewmodel.BioVaultViewModel
import com.personal.biovault.util.IntentLauncher
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDetailScreen(
    personId: Long,
    viewModel: BioVaultViewModel,
    onNavigateBack: () -> Unit,
    onEditPerson: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val person by viewModel.observePerson(personId).collectAsStateWithLifecycle(initialValue = null)
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = person?.fullName ?: "Profile",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    val currentPerson = person
                    if (currentPerson != null) {
                        IconButton(onClick = { onEditPerson(currentPerson.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit"
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete)
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val currentPerson = person
        if (currentPerson == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Record not found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            ProfileDetailContent(
                person = currentPerson,
                innerPadding = innerPadding,
                onCall = {
                    IntentLauncher.dialPhone(
                        context = context,
                        phoneNumber = currentPerson.phoneNumber,
                        onBeforeLaunch = viewModel::suppressNextBackgroundLock,
                        onError = { err ->
                            viewModel.clearSuppressedLock()
                            showMessage(err)
                        }
                    )
                },
                onWhatsApp = {
                    IntentLauncher.openWhatsApp(
                        context = context,
                        whatsappNumber = currentPerson.whatsappNumber,
                        fallbackPhoneNumber = currentPerson.phoneNumber,
                        onBeforeLaunch = viewModel::suppressNextBackgroundLock,
                        onError = { err ->
                            viewModel.clearSuppressedLock()
                            showMessage(err)
                        }
                    )
                },
                onOpenMaps = {
                    IntentLauncher.openMaps(
                        context = context,
                        mapsLocation = currentPerson.mapsLocation,
                        fullName = currentPerson.fullName,
                        onBeforeLaunch = viewModel::suppressNextBackgroundLock,
                        onError = { err ->
                            viewModel.clearSuppressedLock()
                            showMessage(err)
                        }
                    )
                },
                onOpenInstagram = {
                    IntentLauncher.openInstagram(
                        context = context,
                        instagramInput = currentPerson.instagramHandle,
                        onBeforeLaunch = viewModel::suppressNextBackgroundLock,
                        onError = { err ->
                            viewModel.clearSuppressedLock()
                            showMessage(err)
                        }
                    )
                },
                onOpenFacebook = {
                    IntentLauncher.openFacebook(
                        context = context,
                        facebookInput = currentPerson.facebookLink,
                        onBeforeLaunch = viewModel::suppressNextBackgroundLock,
                        onError = { err ->
                            viewModel.clearSuppressedLock()
                            showMessage(err)
                        }
                    )
                },
                onCopyText = { label, value ->
                    IntentLauncher.copyToClipboard(
                        context = context,
                        label = label,
                        text = value,
                        onCopied = { showMessage("$label copied to clipboard.") },
                        onError = { err -> showMessage(err) }
                    )
                }
            )
        }
    }

    val currentPerson = person
    if (showDeleteDialog && currentPerson != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(R.string.delete_person_title)) },
            text = { Text(text = stringResource(R.string.delete_person_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deletePerson(
                            person = currentPerson,
                            onDeleted = onNavigateBack,
                            onError = { err -> showMessage(err) }
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun ProfileDetailContent(
    person: PersonEntity,
    innerPadding: PaddingValues,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenFacebook: () -> Unit,
    onCopyText: (String, String) -> Unit
) {
    val hasPhone = person.phoneNumber.isNotBlank()
    val hasWhatsApp = person.whatsappNumber.isNotBlank() || hasPhone
    val hasMaps = person.mapsLocation.isNotBlank()
    val hasInstagram = person.instagramHandle.isNotBlank()
    val hasFacebook = person.facebookLink.isNotBlank()

    val familySummary = person.siblingsAndFamily.ifBlank { person.familyDetails }
    val hasRelationshipDetails = person.relationChain.isNotBlank() ||
        person.connectionContext.isNotBlank() ||
        familySummary.isNotBlank()

    val addressParts = listOf(person.houseName, person.fullAddress, person.landmarks)
        .filter { it.isNotBlank() }
    val combinedAddress = addressParts.joinToString("\n")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AvatarView(
                    avatarPath = person.avatarPath,
                    fullName = person.fullName,
                    size = 92.dp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = person.fullName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (person.nickname.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "aka ${person.nickname}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                RelationshipChip(tag = person.relationshipTag)

                if (hasRelationshipDetails) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (person.relationChain.isNotBlank()) {
                            DetailRow(
                                icon = Icons.Default.AccountTree,
                                label = "Relation Chain",
                                value = person.relationChain
                            )
                        }
                        if (person.connectionContext.isNotBlank()) {
                            DetailRow(
                                icon = Icons.Default.ConnectWithoutContact,
                                label = "Where / How We Know Each Other",
                                value = person.connectionContext
                            )
                        }
                        if (familySummary.isNotBlank()) {
                            DetailRow(
                                icon = Icons.Default.Groups,
                                label = "Brothers / Sisters / Family",
                                value = familySummary
                            )
                        }
                    }
                }
            }
        }

        if (hasPhone || hasWhatsApp || hasMaps || hasInstagram || hasFacebook) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                if (hasPhone) {
                    item {
                        ActionChipButton(
                            icon = Icons.Default.Phone,
                            label = "Call",
                            onClick = onCall
                        )
                    }
                }
                if (hasWhatsApp) {
                    item {
                        ActionChipButton(
                            icon = Icons.Default.Chat,
                            label = "WhatsApp",
                            onClick = onWhatsApp
                        )
                    }
                }
                if (hasMaps) {
                    item {
                        ActionChipButton(
                            icon = Icons.Default.Map,
                            label = "Maps",
                            onClick = onOpenMaps
                        )
                    }
                }
                if (hasInstagram) {
                    item {
                        ActionChipButton(
                            icon = Icons.Default.Share,
                            label = "Instagram",
                            onClick = onOpenInstagram
                        )
                    }
                }
                if (hasFacebook) {
                    item {
                        ActionChipButton(
                            icon = Icons.Default.Public,
                            label = "Facebook",
                            onClick = onOpenFacebook
                        )
                    }
                }
            }
        }

        if (combinedAddress.isNotEmpty() || hasMaps) {
            DetailSectionCard(title = "House & Location") {
                if (person.houseName.isNotBlank()) {
                    DetailRow(
                        icon = Icons.Default.Home,
                        label = "House Name",
                        value = person.houseName
                    )
                }
                if (person.fullAddress.isNotBlank()) {
                    DetailRow(
                        icon = Icons.Default.LocationOn,
                        label = "Full Address",
                        value = person.fullAddress
                    )
                }
                if (person.landmarks.isNotBlank()) {
                    DetailRow(
                        icon = Icons.Default.LocationOn,
                        label = "Nearby Landmarks",
                        value = person.landmarks
                    )
                }
                if (hasMaps) {
                    DetailRow(
                        icon = Icons.Default.Map,
                        label = "Maps Link / Coordinates",
                        value = person.mapsLocation
                    )
                }

                if (combinedAddress.isNotEmpty() || hasMaps) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (combinedAddress.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onCopyText("Address", combinedAddress) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Address")
                            }
                        }
                        if (hasMaps) {
                            FilledTonalButton(
                                onClick = onOpenMaps,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Map,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Maps")
                            }
                        }
                    }
                }
            }
        }

        if (hasPhone || person.whatsappNumber.isNotBlank() || hasInstagram || hasFacebook) {
            DetailSectionCard(title = "Contact & Socials") {
                if (hasPhone) {
                    DetailRow(
                        icon = Icons.Default.Phone,
                        label = "Phone Number",
                        value = person.phoneNumber,
                        trailingAction = {
                            IconButton(onClick = { onCopyText("Phone number", person.phoneNumber) }) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy phone number"
                                )
                            }
                        }
                    )
                }
                if (person.whatsappNumber.isNotBlank()) {
                    DetailRow(
                        icon = Icons.Default.Chat,
                        label = "WhatsApp Number",
                        value = person.whatsappNumber,
                        trailingAction = {
                            IconButton(onClick = { onCopyText("WhatsApp number", person.whatsappNumber) }) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy WhatsApp number"
                                )
                            }
                        }
                    )
                }
                if (hasInstagram) {
                    DetailRow(
                        icon = Icons.Default.Share,
                        label = "Instagram",
                        value = person.instagramHandle
                    )
                }
                if (hasFacebook) {
                    DetailRow(
                        icon = Icons.Default.Public,
                        label = "Facebook",
                        value = person.facebookLink
                    )
                }
            }
        }

        if (person.jobOrSchool.isNotBlank()) {
            DetailSectionCard(title = "Work & Education") {
                DetailRow(
                    icon = Icons.Default.Work,
                    label = "Job / School / College",
                    value = person.jobOrSchool
                )
            }
        }

        if (person.birthday.isNotBlank() || person.generalNotes.isNotBlank()) {
            DetailSectionCard(title = "Personal & Notes") {
                if (person.birthday.isNotBlank()) {
                    DetailRow(
                        icon = Icons.Default.Cake,
                        label = "Birthday",
                        value = person.birthday
                    )
                }
                if (person.generalNotes.isNotBlank()) {
                    DetailRow(
                        icon = Icons.Default.Description,
                        label = "General Notes",
                        value = person.generalNotes
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionChipButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    FilledTonalButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label)
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        if (trailingAction != null) {
            trailingAction()
        }
    }
}
