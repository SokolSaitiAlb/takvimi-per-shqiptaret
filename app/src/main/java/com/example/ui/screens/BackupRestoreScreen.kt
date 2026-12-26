package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.viewmodels.BackupRestoreViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    onNavigateBack: () -> Unit,
    viewModel: BackupRestoreViewModel = viewModel()
) {
    val backupStatus by viewModel.backupStatus.collectAsState()
    val exportContent by viewModel.exportContent.collectAsState()

    var inputJsonToRestore by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kopja Rezervë & Eksporti", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Ruajtja e Sigurt e të Dhënave", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Eksporti JSON përfshin: bookmarks, të preferuarat, shënimet e Kur'anit, sesionet aktive të dhikrit, evidencën e namazeve dhe agjërimet. Markdown eksporton bookmarks dhe shënimet; CSV eksporton evidencën e namazeve.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            backupStatus?.let { status ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(status, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                            IconButton(onClick = { viewModel.clearStatus() }) {
                                Icon(Icons.Default.Close, contentDescription = "Mbyll")
                            }
                        }
                    }
                }
            }

            item {
                Text("Opsionet e Eksportit", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.generateJsonBackup() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_json_button")
                    ) {
                        Text("JSON Backup")
                    }
                    OutlinedButton(
                        onClick = { viewModel.generateMarkdownExport() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_md_button")
                    ) {
                        Text("Markdown")
                    }
                    OutlinedButton(
                        onClick = { viewModel.generateCsvExport() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_button")
                    ) {
                        Text("CSV")
                    }
                }
            }

            exportContent?.let { content ->
                item {
                    OutlinedTextField(
                        value = content,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Përmbajtja e Eksportuar") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        maxLines = 10
                    )
                }
            }

            item {
                HorizontalDivider()
            }

            item {
                Text("Importimi i Kopjes Rezervë (Restore)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            }

            item {
                Column {
                    Text(
                        "Importi i bashkon regjistrimet me të dhënat ekzistuese. Kur një regjistrim ka të njëjtin ID ose datë, ai zëvendësohet; regjistrimet e tjera lokale ruhen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inputJsonToRestore,
                        onValueChange = { inputJsonToRestore = it },
                        label = { Text("Ngjit tekstin JSON të Kopjes Rezervë") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        maxLines = 6
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.restoreBackup(inputJsonToRestore) },
                        enabled = inputJsonToRestore.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Importo / Rikthe të Dhënat")
                    }
                }
            }
        }
    }
}
