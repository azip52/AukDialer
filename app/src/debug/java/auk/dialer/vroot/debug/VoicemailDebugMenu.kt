package auk.dialer.vroot.debug

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import auk.dialer.vroot.R
import auk.dialer.vroot.modal.`interface`.IContactsRepository
import auk.dialer.vroot.modal.`interface`.IVoicemailRepository
import auk.dialer.vroot.view.components.AukSmallProgressIndicator
import auk.dialer.vroot.view.components.rememberVoicemailDiagnosticsCopy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/**
 * Debug-build menu for populating the voicemail list without a carrier.
 * The release source set provides an empty implementation of this function, so
 * none of it reaches a published build.
 */
@Composable
fun VoicemailDebugMenu(onChanged: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val contactsRepo = koinInject<IContactsRepository>()
    val voicemailRepo = koinInject<IVoicemailRepository>()
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    // Also emitted to logcat, so the report can be grabbed from the IDE without going through the clipboard.
    val diagnostics = rememberVoicemailDiagnosticsCopy(onReport = ::logDiagnostics)
    var showOverrideDialog by remember { mutableStateOf(false) }

    fun run(action: suspend () -> Unit) {
        expanded = false
        scope.launch {
            withContext(Dispatchers.IO) { action() }
            onChanged()
        }
    }

    // Filled, as it floats over the voicemail list rather than sitting in a toolbar.
    FilledTonalIconButton(onClick = { expanded = true }) {
        // The report takes a while, as it tries the mailbox connection several ways.
        if (diagnostics.inProgress) {
            // In the icon's colour: the button can be filled with the accent itself.
            AukSmallProgressIndicator(color = LocalContentColor.current)
        } else {
            Icon(Icons.Outlined.BugReport, contentDescription = stringResource(R.string.debug_vvm_tools))
        }
    }

    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_one)) },
            onClick = { run { VoicemailInjector.insertOne(context) } }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_notify)) },
            onClick = { run { auk.dialer.vroot.controller.vvm.VvmNotifier(context).notifyNewVoicemails(1) } }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_five)) },
            onClick = { run { VoicemailInjector.insertBatch(context) } }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_random)) },
            onClick = {
                run {
                    // Random rather than the first match: names, photos and
                    // number formats vary wildly, and always picking the same
                    // contact would only ever exercise one layout.
                    val number = contactsRepo.getContacts()
                        .filter { it.phoneNumbers.isNotEmpty() }
                        .randomOrNull()
                        ?.phoneNumbers
                        ?.random()
                    if (number != null) {
                        VoicemailInjector.insertFromNumber(context, number)
                    } else {
                        VoicemailInjector.insertOne(context)
                    }
                }
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_silent)) },
            onClick = { run { VoicemailInjector.insertWithoutAudio(context) } }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_long)) },
            onClick = { run { VoicemailInjector.insertLong(context) } }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_restore)) },
            onClick = {
                expanded = false
                scope.launch {
                    val restored = withContext(Dispatchers.IO) {
                        VoicemailInjector.restoreDeleted(context)
                    }
                    val message = if (restored > 0) {
                        resources.getString(R.string.debug_vvm_restored, restored)
                    } else {
                        resources.getString(R.string.debug_vvm_nothing)
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    onChanged()
                }
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_delete)) },
            onClick = { run { VoicemailInjector.deleteAllOwned(context) } }
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(R.string.debug_vvm_config)) },
            onClick = {
                expanded = false
                showOverrideDialog = true
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.voicemail_copy_diagnostics)) },
            onClick = {
                expanded = false
                diagnostics.copy()
            }
        )
    }

    if (showOverrideDialog) {
        VvmOverrideDialog(
            onDismiss = { showOverrideDialog = false },
            onApplied = { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                scope.launch {
                    // The filter has to be re-registered before asking: it is
                    // what routes the carrier's reply back to us.
                    val outcome = withContext(Dispatchers.IO) {
                        voicemailRepo.registerSmsFilter()
                        voicemailRepo.requestProvisioning()
                    }
                    val summary = outcome.joinToString("\n") {
                        "${it.carrierName.ifBlank { resources.getString(R.string.debug_vvm_sub, it.subscriptionId) }}: ${it.message}"
                    }
                    if (summary.isNotBlank()) {
                        Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
                    }
                    onChanged()
                }
            }
        )
    }
}

/** Split by line because logcat truncates long messages, which would cut the report short. */
private fun logDiagnostics(report: String) {
    report.lineSequence().forEach { android.util.Log.i("VvmDiagnostics", it) }
}
