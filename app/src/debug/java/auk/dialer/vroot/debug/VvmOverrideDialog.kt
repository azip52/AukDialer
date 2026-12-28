package auk.dialer.vroot.debug

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import auk.dialer.vroot.R
import auk.dialer.vroot.controller.util.activeSims
import auk.dialer.vroot.controller.vvm.VvmConfigOverride

/**
 * Lets a tester supply the voicemail settings a device does not carry.
 *
 * Android's carrier database is not open: AOSP ships a handful of carriers and
 * a single visual voicemail entry, the useful one comes from the vendor. On a
 * phone whose vendor left a carrier out, the only way to find out whether the
 * service answers is to enter where to reach it and try.
 *
 * The override applies to every active SIM, which is safe because a SIM the
 * platform already describes ignores it.
 */
@Composable
fun VvmOverrideDialog(
    onDismiss: () -> Unit,
    onApplied: (String) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val existing = remember { firstStoredOverride(context) }
    var destination by remember { mutableStateOf(existing?.destinationNumber ?: "") }
    var port by remember { mutableStateOf(existing?.portNumber?.takeIf { it > 0 }?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debug_vvm_config)) },
        text = {
            Column {
                Text(stringResource(R.string.debug_vvm_config_hint))
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text(stringResource(R.string.debug_vvm_number)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = port,
                    onValueChange = { input -> port = input.filter { it.isDigit() } },
                    label = { Text(stringResource(R.string.debug_vvm_port)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = destination.isNotBlank(),
                onClick = {
                    val subs = activeSubscriptionIds(context)
                    subs.forEach {
                        VvmConfigOverride.save(context, it, destination, port.toIntOrNull() ?: 0)
                    }
                    onDismiss()
                    onApplied(
                        if (subs.isEmpty()) {
                            resources.getString(R.string.debug_vvm_no_sim)
                        } else {
                            resources.getString(R.string.debug_vvm_saved, subs.size)
                        }
                    )
                }
            ) { Text(stringResource(R.string.debug_vvm_save)) }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    activeSubscriptionIds(context).forEach { VvmConfigOverride.clear(context, it) }
                    onDismiss()
                    onApplied(resources.getString(R.string.debug_vvm_cleared))
                }
            ) { Text(stringResource(R.string.action_clear)) }
        }
    )
}

private fun activeSubscriptionIds(context: Context): List<Int> = activeSims(context).map { it.subscriptionId }

private fun firstStoredOverride(context: Context): VvmConfigOverride.Settings? =
    activeSubscriptionIds(context).firstNotNullOfOrNull { VvmConfigOverride.load(context, it) }
