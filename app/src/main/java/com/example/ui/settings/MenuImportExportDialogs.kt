package com.example.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.i18n.UiStrings
import com.example.ui.components.DietaryTypeSelector
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.ImportMenuBatchItem
import com.example.util.MenuCatalogExporter
import com.example.util.MenuImportParser
import com.example.util.StagedMenuImportRow
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_IMPORT_FILE_BYTES = 512_000

@Composable
internal fun MenuImportDialog(
    existingItems: List<MenuItem>,
    strings: UiStrings,
    isImporting: Boolean,
    onShowMessage: (String) -> Unit,
    onInsertSingleItem: (ImportMenuBatchItem, (Result<Unit>) -> Unit) -> Unit = { _, cb ->
        cb(Result.success(Unit))
    },
    onImportConfirm: (List<ImportMenuBatchItem>) -> Unit,
    onDismiss: () -> Unit,
    showDietarySelector: Boolean = true
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var rawInput by remember { mutableStateOf("") }
    var stagedRows by remember { mutableStateOf<List<StagedMenuImportRow>>(emptyList()) }
    var inPreviewStep by remember { mutableStateOf(false) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var promptCopiedNotice by remember { mutableStateOf(false) }
    var insertingRowId by remember { mutableStateOf<String?>(null) }
    var optimisticInsertedNormNames by remember { mutableStateOf<Set<String>>(emptySet()) }

    val effectiveExistingItems = remember(existingItems, optimisticInsertedNormNames) {
        if (optimisticInsertedNormNames.isEmpty()) {
            existingItems
        } else {
            val synthetic = optimisticInsertedNormNames.mapIndexed { idx, norm ->
                MenuItem(id = "optimistic_$idx", categoryId = "", name = norm, pricePaise = 100L)
            }
            existingItems + synthetic
        }
    }

    val parseAndOpenPreview: (String) -> Unit = { input ->
        inputError = null
        val result = MenuImportParser.parseAndValidate(
            rawInput = input,
            existingItems = effectiveExistingItems
        )
        if (result.rows.isEmpty()) {
            inputError = strings.importEmptyError
        } else {
            focusManager.clearFocus()
            keyboardController?.hide()
            stagedRows = result.rows
            inPreviewStep = true
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            inputError = null
            val text = readTextFromUriSafely(context, uri)
            if (text == null) {
                inputError = strings.importFileReadError
            } else {
                rawInput = text
                val result = withContext(Dispatchers.Default) {
                    MenuImportParser.parseAndValidate(
                        rawInput = text,
                        existingItems = effectiveExistingItems
                    )
                }
                if (result.rows.isEmpty()) {
                    inputError = strings.importEmptyError
                } else {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    stagedRows = result.rows
                    inPreviewStep = true
                }
            }
        }
    }

    val revalidateAndSet: (List<StagedMenuImportRow>) -> Unit = { updated ->
        stagedRows = MenuImportParser.revalidateRows(
            rows = updated,
            existingItems = effectiveExistingItems
        )
    }

    LaunchedEffect(effectiveExistingItems, inPreviewStep) {
        if (inPreviewStep && stagedRows.isNotEmpty()) {
            stagedRows = MenuImportParser.revalidateRows(
                rows = stagedRows,
                existingItems = effectiveExistingItems
            )
        }
    }

    val liveDetectedCount by produceState(initialValue = 0, rawInput, effectiveExistingItems) {
        value = if (rawInput.isBlank()) {
            0
        } else {
            withContext(Dispatchers.Default) {
                MenuImportParser.parseAndValidate(rawInput, effectiveExistingItems).rows.size
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 600.dp)
                .then(
                    if (inPreviewStep) {
                        Modifier.fillMaxHeight(0.9f)
                    } else {
                        Modifier.heightIn(max = 720.dp)
                    }
                )
                .imePadding()
                .testTag("menu_import_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.importMenuTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isImporting,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("menu_import_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = KadaiTheme.colors.filterCoffeeMuted)
                    }
                }

                HorizontalDivider(color = KadaiTheme.colors.steel)

                if (!inPreviewStep) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = KadaiTheme.colors.turmericSoft.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.importPromptHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KadaiTheme.colors.filterCoffee
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(MenuImportParser.AI_MENU_EXTRACTION_PROMPT))
                                            promptCopiedNotice = true
                                            onShowMessage(strings.importPromptCopiedMsg)
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("menu_import_copy_prompt_button")
                                    ) {
                                        Text(
                                            text = if (promptCopiedNotice) strings.importPromptCopiedMsg else strings.importCopyPromptButton,
                                            color = KadaiTheme.colors.bananaLeaf,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val clipText = clipboard.getText()?.text.orEmpty()
                                            if (clipText.isNotBlank()) {
                                                rawInput = clipText
                                                parseAndOpenPreview(clipText)
                                            } else {
                                                inputError = strings.importEmptyError
                                            }
                                        },
                                        enabled = !isImporting,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("menu_import_paste_button")
                                    ) {
                                        Text(
                                            text = strings.importPasteClipboardButton,
                                            color = KadaiTheme.colors.bananaLeaf,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = rawInput,
                            onValueChange = {
                                rawInput = it
                                inputError = null
                            },
                            label = { Text(strings.importPasteLabel) },
                            singleLine = false,
                            minLines = 6,
                            maxLines = 12,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Default
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_import_raw_input")
                        )

                        if (liveDetectedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = KadaiTheme.colors.bananaLeafSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.importLiveDetectedCount.format(liveDetectedCount),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KadaiTheme.colors.bananaLeaf,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("menu_import_live_count_text")
                                )
                            }
                        }

                        if (!inputError.isNullOrBlank()) {
                            Text(
                                text = inputError.orEmpty(),
                                color = KadaiTheme.colors.chilli,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("menu_import_error_text")
                            )
                        }
                    }

                    HorizontalDivider(color = KadaiTheme.colors.steel)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                openDocumentLauncher.launch(
                                    arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain", "*/*")
                                )
                            },
                            enabled = !isImporting,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("menu_import_upload_file_button")
                        ) {
                            Text(
                                text = strings.importUploadFileButton,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { parseAndOpenPreview(rawInput) },
                            enabled = rawInput.isNotBlank() && !isImporting,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .heightIn(min = 48.dp)
                                .testTag("menu_import_parse_preview_button")
                        ) {
                            Text(
                                text = strings.importParsePreviewButton,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    val readyRows = remember(stagedRows) { stagedRows.filter { it.isReadyToImport } }
                    val dupCount = remember(stagedRows) {
                        stagedRows.count { it.selected && it.isValid && it.hasDuplicateFlag }
                    }
                    val needsFixCount = remember(stagedRows) {
                        stagedRows.count { it.selected && !it.isValid }
                    }
                    val anyDuplicatesInList = remember(stagedRows) {
                        stagedRows.any { it.hasDuplicateFlag }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (dupCount > 0 || needsFixCount > 0) KadaiTheme.colors.turmericSoft else KadaiTheme.colors.bananaLeafSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.importSummaryCounts.format(
                                    stagedRows.size,
                                    readyRows.size,
                                    dupCount,
                                    needsFixCount
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (dupCount > 0 || needsFixCount > 0) KadaiTheme.colors.filterCoffee else KadaiTheme.colors.bananaLeaf,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("menu_import_summary_text")
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = { inPreviewStep = false },
                                enabled = !isImporting,
                                modifier = Modifier.testTag("menu_import_back_button")
                            ) {
                                Text(strings.importBackToInput, color = KadaiTheme.colors.filterCoffee)
                            }
                            Spacer(Modifier.weight(1f))
                            if (anyDuplicatesInList) {
                                OutlinedButton(
                                    onClick = {
                                        revalidateAndSet(
                                            stagedRows.filterNot { it.hasDuplicateFlag }
                                        )
                                    },
                                    enabled = !isImporting,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.5f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("menu_import_skip_duplicates_button")
                                ) {
                                    Text(strings.importSkipDuplicates, color = KadaiTheme.colors.chilli)
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(
                            items = stagedRows,
                            key = { _, row -> row.localId }
                        ) { index, row ->
                            StagedImportRowCard(
                                index = index,
                                row = row,
                                strings = strings,
                                enabled = !isImporting && insertingRowId == null,
                                isInsertingThisRow = insertingRowId == row.localId,
                                showDietarySelector = showDietarySelector,
                                onUpdate = { updated ->
                                    revalidateAndSet(
                                        stagedRows.toMutableList().apply { set(index, updated) }
                                    )
                                },
                                onInsertOne = {
                                    val cleanName = row.sanitizedName
                                    val paise = row.parsedPricePaise
                                    if (cleanName.isNotEmpty() && paise != null && insertingRowId == null && !isImporting) {
                                        insertingRowId = row.localId
                                        val batchItem = ImportMenuBatchItem(
                                            name = cleanName,
                                            pricePaise = paise,
                                            dietaryType = row.dietaryType
                                        )
                                        onInsertSingleItem(batchItem) { res ->
                                            insertingRowId = null
                                            res.onSuccess {
                                                val norm = MenuImportParser.normalizeMenuName(cleanName)
                                                val nextOptimistic = if (norm.isNotEmpty()) {
                                                    optimisticInsertedNormNames + norm
                                                } else {
                                                    optimisticInsertedNormNames
                                                }
                                                optimisticInsertedNormNames = nextOptimistic
                                                val remaining = stagedRows.filterNot { it.localId == row.localId }
                                                if (remaining.isEmpty()) {
                                                    onDismiss()
                                                } else {
                                                    val nextExisting = if (nextOptimistic.isEmpty()) {
                                                        existingItems
                                                    } else {
                                                        existingItems + nextOptimistic.mapIndexed { idx, n ->
                                                            MenuItem(id = "optimistic_$idx", categoryId = "", name = n, pricePaise = 100L)
                                                        }
                                                    }
                                                    stagedRows = MenuImportParser.revalidateRows(remaining, nextExisting)
                                                }
                                            }
                                        }
                                    }
                                },
                                onRemove = {
                                    revalidateAndSet(
                                        stagedRows.toMutableList().apply { removeAt(index) }
                                    )
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = KadaiTheme.colors.steel)

                    val importButtonLabel = if (readyRows.size == 1) {
                        strings.importConfirmSingleButton
                    } else {
                        strings.importConfirmButton.format(readyRows.size)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isImporting,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = strings.cancel,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = {
                                val batch = readyRows.mapNotNull { row ->
                                    val cleanName = row.sanitizedName
                                    val paise = row.parsedPricePaise ?: return@mapNotNull null
                                    if (cleanName.isEmpty()) return@mapNotNull null
                                    ImportMenuBatchItem(
                                        name = cleanName,
                                        pricePaise = paise,
                                        dietaryType = row.dietaryType
                                    )
                                }
                                if (batch.isNotEmpty()) {
                                    onImportConfirm(batch)
                                }
                            },
                            enabled = readyRows.isNotEmpty() && !isImporting,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("menu_import_confirm_button")
                        ) {
                            Text(importButtonLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StagedImportRowCard(
    index: Int,
    row: StagedMenuImportRow,
    strings: UiStrings,
    enabled: Boolean,
    isInsertingThisRow: Boolean,
    showDietarySelector: Boolean = true,
    onUpdate: (StagedMenuImportRow) -> Unit,
    onInsertOne: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = when {
            !row.selected -> KadaiTheme.colors.surfaceMuted
            !row.isValid -> KadaiTheme.colors.chilliSoft.copy(alpha = 0.45f)
            row.hasDuplicateFlag -> KadaiTheme.colors.turmericSoft.copy(alpha = 0.55f)
            else -> KadaiTheme.colors.surfaceWhite
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                !row.isValid -> KadaiTheme.colors.chilli
                row.selected && row.hasDuplicateFlag -> KadaiTheme.colors.chilli.copy(alpha = 0.45f)
                row.selected -> KadaiTheme.colors.bananaLeaf.copy(alpha = 0.45f)
                else -> KadaiTheme.colors.steel
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("menu_import_row_$index")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = row.selected,
                    onCheckedChange = { checked -> onUpdate(row.copy(selected = checked)) },
                    enabled = enabled,
                    colors = CheckboxDefaults.colors(checkedColor = KadaiTheme.colors.bananaLeaf),
                    modifier = Modifier.testTag("menu_import_row_check_$index")
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        !row.selected -> StatusBadgePill(
                            text = strings.importSkippedBadge,
                            bg = KadaiTheme.colors.surfaceWhite,
                            fg = KadaiTheme.colors.filterCoffeeMuted
                        )
                        !row.isValidName && !row.isValidPrice -> StatusBadgePill(
                            text = strings.importInvalidBadge,
                            bg = KadaiTheme.colors.chilliSoft,
                            fg = KadaiTheme.colors.chilli
                        )
                        !row.isValidName -> StatusBadgePill(
                            text = strings.importInvalidNameBadge,
                            bg = KadaiTheme.colors.chilliSoft,
                            fg = KadaiTheme.colors.chilli
                        )
                        !row.isValidPrice -> StatusBadgePill(
                            text = strings.importInvalidPriceBadge,
                            bg = KadaiTheme.colors.chilliSoft,
                            fg = KadaiTheme.colors.chilli
                        )
                        row.isDuplicateExisting -> StatusBadgePill(
                            text = strings.importDuplicateBadge,
                            bg = KadaiTheme.colors.chilliSoft,
                            fg = KadaiTheme.colors.chilli
                        )
                        row.isDuplicateInBatch -> StatusBadgePill(
                            text = strings.importDuplicateBatchBadge,
                            bg = KadaiTheme.colors.turmericSoft,
                            fg = KadaiTheme.colors.filterCoffee
                        )
                        else -> StatusBadgePill(
                            text = strings.importReadyBadge,
                            bg = KadaiTheme.colors.bananaLeafSoft,
                            fg = KadaiTheme.colors.bananaLeaf
                        )
                    }
                }
                if (row.isReadyClean) {
                    OutlinedButton(
                        onClick = onInsertOne,
                        enabled = enabled && !isInsertingThisRow,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("menu_import_row_insert_$index")
                    ) {
                        Text(
                            text = strings.importInsertOneAction,
                            color = KadaiTheme.colors.bananaLeaf,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = onRemove,
                    enabled = enabled,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("menu_import_row_remove_$index")
                ) {
                    Icon(AppIcons.DeleteOutline, contentDescription = strings.remove, tint = KadaiTheme.colors.chilli)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = row.name,
                    onValueChange = { if (it.length <= 60) onUpdate(row.copy(name = it)) },
                    label = { Text(strings.itemNameLabel) },
                    isError = !row.isValidName,
                    singleLine = true,
                    enabled = enabled,
                    modifier = Modifier
                        .weight(1.45f)
                        .testTag("menu_import_row_name_$index")
                )
                OutlinedTextField(
                    value = row.priceText,
                    onValueChange = { if (it.length <= 14) onUpdate(row.copy(priceText = it)) },
                    label = { Text(strings.itemPriceLabel) },
                    isError = !row.isValidPrice,
                    singleLine = true,
                    enabled = enabled,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("menu_import_row_price_$index")
                )
            }

            if (showDietarySelector) {
                DietaryTypeSelector(
                    selected = row.dietaryType,
                    onSelect = { chosen -> onUpdate(row.copy(dietaryType = chosen)) },
                    strings = strings,
                    compact = true,
                    enabled = enabled,
                    testTagPrefix = "menu_import_row_dietary_$index"
                )
            }

            if (row.selected && row.hasDuplicateFlag) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (row.suggestedRename.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onUpdate(row.copy(name = row.suggestedRename)) },
                            enabled = enabled,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("menu_import_row_rename_$index")
                        ) {
                            Text(
                                text = strings.importRenameDuplicateAction.format(row.suggestedRename),
                                color = KadaiTheme.colors.bananaLeaf,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onUpdate(row.copy(selected = false)) },
                        enabled = enabled,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("menu_import_row_skip_$index")
                    ) {
                        Text(
                            text = strings.importSkipAction,
                            color = KadaiTheme.colors.chilli,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (!row.selected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { onUpdate(row.copy(selected = true)) },
                        enabled = enabled,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("menu_import_row_include_$index")
                    ) {
                        Text(strings.importIncludeAction, color = KadaiTheme.colors.bananaLeaf)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadgePill(
    text: String,
    bg: Color,
    fg: Color
) {
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun BulkMoveCategoryDialog(
    selectedCount: Int,
    categories: List<MenuCategory>,
    strings: UiStrings,
    isMoving: Boolean,
    onAddInlineCategory: (String, (String) -> Unit) -> Unit,
    onConfirmCategoryId: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCatId by remember(categories) {
        mutableStateOf(categories.firstOrNull()?.id)
    }
    var newCategoryName by remember { mutableStateOf("") }
    var inlineError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isMoving) onDismiss() },
        title = {
            Text(
                text = strings.bulkMoveToCategoryTitle.format(selectedCount),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { if (it.length <= 40) newCategoryName = it; inlineError = null },
                        label = { Text(strings.addNewCategoryInline) },
                        singleLine = true,
                        isError = inlineError != null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_bulk_new_cat_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val trimmed = newCategoryName.trim()
                            when {
                                trimmed.isEmpty() -> inlineError = strings.errCategoryEmpty
                                categories.any { it.name.equals(trimmed, ignoreCase = true) } ->
                                    inlineError = strings.errCategoryDuplicate
                                else -> onAddInlineCategory(trimmed) { createdId ->
                                    selectedCatId = createdId
                                    newCategoryName = ""
                                }
                            }
                        },
                        enabled = !isMoving,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("menu_bulk_new_cat_add")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.add)
                    }
                }

                if (!inlineError.isNullOrBlank()) {
                    Text(inlineError.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodySmall)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(categories, key = { _, c -> c.id }) { _, cat ->
                        val selected = selectedCatId == cat.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.surfaceWhite,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isMoving) { selectedCatId = cat.id }
                                .testTag("menu_bulk_cat_${cat.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { selectedCatId = cat.id },
                                    colors = RadioButtonDefaults.colors(selectedColor = KadaiTheme.colors.bananaLeaf)
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KadaiTheme.colors.filterCoffee,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isMoving) {
                Text(strings.cancel)
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedCatId?.let(onConfirmCategoryId) },
                enabled = selectedCatId != null && !isMoving,
                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                modifier = Modifier.testTag("menu_bulk_move_confirm_button")
            ) {
                Text(strings.confirm)
            }
        }
    )
}

@Composable
internal fun MenuExportDialog(
    restaurantName: String,
    categories: List<MenuCategory>,
    items: List<MenuItem>,
    strings: UiStrings,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isJsonFormat by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }

    val buildPayload: () -> String = {
        if (isJsonFormat) {
            MenuCatalogExporter.buildMenuJson(restaurantName, categories, items)
        } else {
            MenuCatalogExporter.buildMenuCsv(categories, items)
        }
    }

    val saveToUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                exportError = null
                val payload = withContext(Dispatchers.Default) { buildPayload() }
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        } ?: error("Output stream unavailable")
                    }
                }
                isBusy = false
                res.onSuccess {
                    onShowMessage(strings.exportMenuSuccessMsg)
                    onDismiss()
                }
                res.onFailure {
                    exportError = it.localizedMessage ?: strings.importFileReadError
                }
            }
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = saveToUri
    )
    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
        onResult = saveToUri
    )

    val safeFileBase = remember(restaurantName) {
        restaurantName.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "kadai_menu" }
    }
    val activeItemsCount = remember(items) { items.count { !it.archived } }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.exportMenuTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "$activeItemsCount ${strings.itemsTab} · ${categories.size} ${strings.categoriesTab}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadaiTheme.colors.filterCoffeeMuted
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isJsonFormat) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.surfaceWhite,
                    border = BorderStroke(if (isJsonFormat) 2.dp else 1.dp, if (isJsonFormat) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isBusy) { isJsonFormat = true }
                        .testTag("menu_export_json_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.exportJsonFormat, fontWeight = FontWeight.SemiBold, color = KadaiTheme.colors.filterCoffee)
                        if (isJsonFormat) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!isJsonFormat) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.surfaceWhite,
                    border = BorderStroke(if (!isJsonFormat) 2.dp else 1.dp, if (!isJsonFormat) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isBusy) { isJsonFormat = false }
                        .testTag("menu_export_csv_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.exportCsvFormat, fontWeight = FontWeight.SemiBold, color = KadaiTheme.colors.filterCoffee)
                        if (!isJsonFormat) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf)
                    }
                }

                if (!exportError.isNullOrBlank()) {
                    Text(exportError.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = !isBusy && activeItemsCount > 0,
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val payload = withContext(Dispatchers.Default) { buildPayload() }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = if (isJsonFormat) "application/json" else "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "${restaurantName.ifBlank { "KadaiOrder" }} Menu")
                                    putExtra(Intent.EXTRA_TEXT, payload)
                                }
                                isBusy = false
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, strings.exportMenuTitle))
                                    onDismiss()
                                }.onFailure {
                                    exportError = it.localizedMessage
                                }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("menu_export_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportShareAction, color = KadaiTheme.colors.bananaLeaf)
                    }
                    Button(
                        enabled = !isBusy && activeItemsCount > 0,
                        onClick = {
                            if (isJsonFormat) {
                                saveJsonLauncher.launch("${safeFileBase}_menu.json")
                            } else {
                                saveCsvLauncher.launch("${safeFileBase}_menu.csv")
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("menu_export_save_button")
                    ) {
                        Text(strings.exportSaveFileAction)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(strings.close)
            }
        },
        confirmButton = {}
    )
}

private suspend fun readTextFromUriSafely(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                val allowed = minOf(read, MAX_IMPORT_FILE_BYTES - total)
                if (allowed <= 0) break
                out.write(buffer, 0, allowed)
                total += allowed
                if (total >= MAX_IMPORT_FILE_BYTES) break
            }
            decodeImportBytes(out.toByteArray())
        }
    }.getOrNull()
}

internal fun decodeImportBytes(bytes: ByteArray): String {
    if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
        return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
    }
    if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
        return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
    }
    if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
        return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
    }
    return String(bytes, Charsets.UTF_8)
}
