package com.nfctools.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nfctools.app.model.WritePayload
import com.nfctools.app.model.WriteType
import com.nfctools.app.viewmodel.NFCViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteScreen(viewModel: NFCViewModel) {
    var selectedType by remember { mutableStateOf(WriteType.TEXT) }
    var textContent by remember { mutableStateOf("") }
    var uriContent by remember { mutableStateOf("https://") }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var rawHex by remember { mutableStateOf("") }
    var mimeType by remember { mutableStateOf("text/plain") }
    var showPendingDialog by remember { mutableStateOf(false) }

    val pendingWrite = viewModel.pendingWrite.value
    val importedRawFile = viewModel.importedRawFile.value
    val importFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            viewModel.parseRawFile(it).fold(
                onSuccess = { viewModel.setImportedRawFile(it) },
                onFailure = { viewModel.errorMessage.value = "Import failed: ${it.message}" }
            )
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Write to NFC Tag", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Choose the data format, optionally import a raw file, then prepare your write.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ElevatedCard(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Write Mode", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WriteType.values().forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.name.replace("_", " ")) },
                            leadingIcon = { if (selectedType == type) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }

                if (selectedType in listOf(WriteType.RAW_NDEF, WriteType.RAW_DATA, WriteType.MIME)) {
                    OutlinedButton(
                        onClick = { importFileLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import raw file (.bin, .txt, .hex)")
                    }
                }

                importedRawFile?.let { file ->
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Imported file", style = MaterialTheme.typography.titleSmall)
                                Text(file.name, style = MaterialTheme.typography.bodyMedium)
                                Text("${file.sourceType} • ${file.bytes.size} bytes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.clearImportedRawFile() }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear imported file")
                            }
                        }
                    }
                }
            }
        }

        if (pendingWrite != null) {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Nfc, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Write Pending", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text("Scan a tag to complete the write operation.", style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { viewModel.clearPendingWrite() }) { Text("Cancel") }
                }
            }
        }

        ElevatedCard(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (selectedType) {
                    WriteType.TEXT -> {
                        Text("Text Content", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = textContent,
                            onValueChange = { textContent = it },
                            label = { Text("Text Content") },
                            placeholder = { Text("Enter text to write...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4
                        )
                    }
                    WriteType.URI -> {
                        Text("URI / URL", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = uriContent,
                            onValueChange = { uriContent = it },
                            label = { Text("URI / URL") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    WriteType.CONTACT -> {
                        Text("Contact (vCard)", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(value = contactName, onValueChange = { contactName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Phone Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it }, label = { Text("Email") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                    }
                    WriteType.WIFI -> {
                        Text("WiFi Configuration", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(value = wifiSsid, onValueChange = { wifiSsid = it }, label = { Text("SSID") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = wifiPassword, onValueChange = { wifiPassword = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
                    }
                    WriteType.RAW_NDEF, WriteType.RAW_DATA -> {
                        Text(if (selectedType == WriteType.RAW_NDEF) "Raw NDEF Hex" else "Raw Data Hex", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = rawHex,
                            onValueChange = { rawHex = it },
                            label = { Text("Hex Bytes") },
                            placeholder = { Text("E.g. D1010F5402656E48656C6C6F") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4
                        )
                    }
                    WriteType.MIME -> {
                        Text("MIME Payload", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(value = mimeType, onValueChange = { mimeType = it }, label = { Text("MIME Type") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = textContent, onValueChange = { textContent = it }, label = { Text("Content") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                    }
                    WriteType.SMART_POSTER -> {
                        Text("Smart Poster URI", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(value = uriContent, onValueChange = { uriContent = it }, label = { Text("URI") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        val isContentValid = when (selectedType) {
            WriteType.TEXT -> textContent.isNotBlank()
            WriteType.URI -> uriContent.isNotBlank()
            WriteType.CONTACT -> contactName.isNotBlank()
            WriteType.WIFI -> wifiSsid.isNotBlank()
            WriteType.RAW_NDEF, WriteType.RAW_DATA -> rawHex.isNotBlank() || importedRawFile != null
            WriteType.MIME -> (textContent.isNotBlank() || importedRawFile != null) && mimeType.isNotBlank()
            WriteType.SMART_POSTER -> uriContent.isNotBlank()
        }

        Button(
            onClick = {
                val payload = when (selectedType) {
                    WriteType.TEXT -> WritePayload(WriteType.TEXT, textContent)
                    WriteType.URI -> WritePayload(WriteType.URI, uriContent)
                    WriteType.CONTACT -> WritePayload(WriteType.CONTACT, "BEGIN:VCARD\nVERSION:3.0\nFN:$contactName\nTEL:$contactPhone\nEMAIL:$contactEmail\nEND:VCARD")
                    WriteType.WIFI -> WritePayload(WriteType.WIFI, "SSID:$wifiSsid;PWD:$wifiPassword")
                    WriteType.RAW_NDEF -> if (importedRawFile != null) WritePayload(WriteType.RAW_NDEF, importedRawFile.displayHex, rawBytes = importedRawFile.bytes) else WritePayload(WriteType.RAW_NDEF, rawHex)
                    WriteType.RAW_DATA -> if (importedRawFile != null) WritePayload(WriteType.RAW_DATA, importedRawFile.displayHex, rawBytes = importedRawFile.bytes, mimeType = mimeType) else WritePayload(WriteType.RAW_DATA, rawHex, mimeType = mimeType)
                    WriteType.MIME -> if (importedRawFile != null) WritePayload(WriteType.MIME, importedRawFile.displayHex, rawBytes = importedRawFile.bytes, mimeType = mimeType) else WritePayload(WriteType.MIME, textContent, mimeType = mimeType)
                    WriteType.SMART_POSTER -> WritePayload(WriteType.SMART_POSTER, uriContent)
                }
                viewModel.setPendingWrite(payload)
                showPendingDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = isContentValid && pendingWrite == null,
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Edit, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Prepare to Write")
        }

        ElevatedCard(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.08f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quick Tips", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text("1. Pick a write type.", style = MaterialTheme.typography.bodyMedium)
                Text("2. Fill content or import raw bytes.", style = MaterialTheme.typography.bodyMedium)
                Text("3. Prepare to write and scan the tag.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    if (showPendingDialog) {
        AlertDialog(
            onDismissRequest = { showPendingDialog = false },
            icon = { Icon(Icons.Default.Nfc, contentDescription = null) },
            title = { Text("Write Ready") },
            text = { Text("Hold an NFC tag against the back of your device to write the selected data.") },
            confirmButton = { TextButton(onClick = { showPendingDialog = false }) { Text("Got it") } }
        )
    }
}
