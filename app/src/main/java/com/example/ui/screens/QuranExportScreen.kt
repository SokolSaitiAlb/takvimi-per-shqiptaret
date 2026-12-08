package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.Shapes
import com.example.ui.viewmodels.QuranExportViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranExportScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuranExportViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Eksporti i të Dhënave", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("export_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mbrapa")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("QuranDataExport", uiState.exportContent)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "U kopjua në mezonin e kopjimit!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_export_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Kopjo")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Eksportoni të gjitha të dhënat tuaja lokale (Faqerojësit, Shënimet, Reflektimet, Koleksionet, Progresin e Hifdhit dhe Analitikën) për ruanje ose sinkronizim në të ardhmen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Format Selection Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("JSON", "TXT", "MARKDOWN").forEach { fmt ->
                    FilterChip(
                        selected = uiState.selectedFormat == fmt,
                        onClick = { viewModel.setFormat(fmt) },
                        label = { Text(fmt, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("export_format_$fmt")
                    )
                }
            }

            // Export Output Container
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = Shapes.medium
            ) {
                if (uiState.isExporting) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        item {
                            Text(
                                text = uiState.exportContent,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Copy & Share buttons
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("QuranDataExport", uiState.exportContent)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "U kopjua në clipboard!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("copy_all_export_button")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Kopjo Të Gjitha të Dhënat")
            }
        }
    }
}
