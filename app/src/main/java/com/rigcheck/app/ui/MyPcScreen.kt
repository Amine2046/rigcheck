package com.rigcheck.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rigcheck.app.data.AppVm
import com.rigcheck.app.data.Catalog
import com.rigcheck.app.data.PcConfig
import com.rigcheck.app.data.Res

private val RAM_OPTIONS = listOf(2, 4, 8, 12, 16, 24, 32, 48, 64, 128)

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = C.Red,
    unfocusedBorderColor = C.Line,
    focusedContainerColor = C.Surface,
    unfocusedContainerColor = C.Surface,
    cursorColor = C.Red,
    focusedTextColor = C.Text,
    unfocusedTextColor = C.Text,
    focusedLabelColor = C.Red,
    unfocusedLabelColor = C.Muted
)

@Composable
fun MyPcScreen(vm: AppVm) {
    var editing by remember { mutableStateOf<PcConfig?>(null) }
    val e = editing
    if (e != null) {
        PcEditor(
            initial = e,
            onSave = { vm.savePc(it, makeActive = true); editing = null },
            onCancel = { editing = null }
        )
        return
    }

    var confirmDelete by remember { mutableStateOf<PcConfig?>(null) }
    confirmDelete?.let { pc ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = C.Surface,
            title = { Text("Delete ${pc.name}?", color = C.Text) },
            text = { Text("This removes the saved configuration.", color = C.Muted) },
            confirmButton = { TextButton(onClick = { vm.deletePc(pc.id); confirmDelete = null }) { Text("Delete", color = C.Red) } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel", color = C.Muted) } }
        )
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("My PC", "Save several setups and switch between them.") }
        items(vm.state.pcs, key = { it.id }) { pc ->
            val active = pc.id == vm.state.activePcId
            RigCard(onClick = { vm.setActive(pc.id) }) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(pc.name, style = MaterialTheme.typography.titleLarge, color = C.Text, modifier = Modifier.weight(1f))
                        if (active) {
                            Icon(Icons.Filled.Check, contentDescription = "Active", tint = C.Red)
                            Spacer(Modifier.width(4.dp))
                            Text("Active", color = C.Red, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(pc.cpuName, color = C.Text, style = MaterialTheme.typography.bodyMedium)
                    Text(pc.gpuName, color = C.Text, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${pc.ramGb} GB ${if (pc.dualChannel) "dual" else "single"}-channel · ${if (pc.ssd) "SSD" else "HDD"} · ${pc.resolution.label}",
                        color = C.Muted, style = MaterialTheme.typography.bodySmall
                    )
                    if (pc.manual) {
                        Spacer(Modifier.height(6.dp))
                        Pill("Includes manual entry")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { editing = pc }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = C.Muted)
                        }
                        if (vm.state.pcs.size > 1) {
                            IconButton(onClick = { confirmDelete = pc }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = C.Muted)
                            }
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = {
                    val base = vm.activePc
                    editing = base.copy(id = "pc_" + System.currentTimeMillis(), name = "New PC")
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = C.Red, contentColor = androidx.compose.ui.graphics.Color.White)
            ) { Text("Add a PC configuration") }
        }
        item {
            Text(
                "The Example PC is only a starting point for testing. Edit it or add your own.",
                color = C.Muted, style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun PcEditor(initial: PcConfig, onSave: (PcConfig) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var cpuId by remember { mutableStateOf(initial.cpuId) }
    var cpuName by remember { mutableStateOf(initial.cpuName) }
    var cpuScore by remember { mutableStateOf(initial.cpuScore) }
    var cpuManual by remember { mutableStateOf(initial.cpuId == null) }
    var gpuId by remember { mutableStateOf(initial.gpuId) }
    var gpuName by remember { mutableStateOf(initial.gpuName) }
    var gpuScore by remember { mutableStateOf(initial.gpuScore) }
    var gpuIntegrated by remember { mutableStateOf(initial.gpuIntegrated) }
    var gpuManual by remember { mutableStateOf(initial.gpuId == null) }
    var ram by remember { mutableStateOf(initial.ramGb) }
    var dual by remember { mutableStateOf(initial.dualChannel) }
    var ssd by remember { mutableStateOf(initial.ssd) }
    var res by remember { mutableStateOf(initial.resolution) }

    var pickCpu by remember { mutableStateOf(false) }
    var pickGpu by remember { mutableStateOf(false) }
    var pickCpuClass by remember { mutableStateOf(false) }
    var pickGpuClass by remember { mutableStateOf(false) }

    if (pickCpu) {
        PickerDialog(
            title = "Processor",
            options = Catalog.cpus.map { it.id to it.name },
            onPick = { id ->
                val c = Catalog.cpu(id)
                if (c != null) { cpuId = c.id; cpuName = c.name; cpuScore = c.score; cpuManual = false }
                pickCpu = false
            },
            onDismiss = { pickCpu = false }
        )
    }
    if (pickGpu) {
        PickerDialog(
            title = "Graphics card",
            options = Catalog.gpus.map { it.id to it.name },
            onPick = { id ->
                val g = Catalog.gpu(id)
                if (g != null) { gpuId = g.id; gpuName = g.name; gpuScore = g.score; gpuIntegrated = g.integrated; gpuManual = false }
                pickGpu = false
            },
            onDismiss = { pickGpu = false }
        )
    }
    if (pickCpuClass) {
        PickerDialog(
            title = "Performs similar to…",
            options = Catalog.cpus.map { it.id to it.name },
            onPick = { id -> Catalog.cpu(id)?.let { cpuScore = it.score }; pickCpuClass = false },
            onDismiss = { pickCpuClass = false }
        )
    }
    if (pickGpuClass) {
        PickerDialog(
            title = "Performs similar to…",
            options = Catalog.gpus.map { it.id to it.name },
            onPick = { id -> Catalog.gpu(id)?.let { gpuScore = it.score }; pickGpuClass = false },
            onDismiss = { pickGpuClass = false }
        )
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = C.Text) }
            Text("Edit PC", style = MaterialTheme.typography.headlineMedium, color = C.Text)
        }
        OutlinedTextField(
            value = name, onValueChange = { name = it }, label = { Text("Name") },
            singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = fieldColors()
        )

        SectionTitle("Processor")
        if (cpuManual) {
            OutlinedTextField(
                value = cpuName, onValueChange = { cpuName = it }, label = { Text("CPU name (manual)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = fieldColors()
            )
            OutlinedButton(onClick = { pickCpuClass = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Performs similar to a known CPU", color = C.Text)
            }
            Text("Unknown parts can't be measured. Pick the closest known CPU so RigCheck has a performance class to use.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
        } else {
            OutlinedButton(onClick = { pickCpu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(cpuName, color = C.Text)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Not in the list? Enter manually", color = C.Muted, modifier = Modifier.weight(1f))
            Switch(
                checked = cpuManual,
                onCheckedChange = { cpuManual = it; if (it) cpuId = null else { if (cpuId == null) pickCpu = true } },
                colors = SwitchDefaults.colors(checkedTrackColor = C.Red)
            )
        }

        SectionTitle("Graphics card")
        if (gpuManual) {
            OutlinedTextField(
                value = gpuName, onValueChange = { gpuName = it }, label = { Text("GPU name (manual)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = fieldColors()
            )
            OutlinedButton(onClick = { pickGpuClass = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Performs similar to a known GPU", color = C.Text)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("This is integrated graphics", color = C.Muted, modifier = Modifier.weight(1f))
                Switch(checked = gpuIntegrated, onCheckedChange = { gpuIntegrated = it }, colors = SwitchDefaults.colors(checkedTrackColor = C.Red))
            }
        } else {
            OutlinedButton(onClick = { pickGpu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(gpuName, color = C.Text)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Not in the list? Enter manually", color = C.Muted, modifier = Modifier.weight(1f))
            Switch(
                checked = gpuManual,
                onCheckedChange = { gpuManual = it; if (it) gpuId = null else { if (gpuId == null) pickGpu = true } },
                colors = SwitchDefaults.colors(checkedTrackColor = C.Red)
            )
        }

        SectionTitle("Memory")
        ChipRow(RAM_OPTIONS, if (ram in RAM_OPTIONS) ram else null, { "$it GB" }, { ram = it })
        ChipRow(listOf(false, true), dual, { if (it) "Dual-channel" else "Single-channel" }, { dual = it }, scroll = false)

        SectionTitle("Storage")
        ChipRow(listOf(false, true), ssd, { if (it) "SSD" else "HDD" }, { ssd = it }, scroll = false)

        SectionTitle("Screen resolution")
        ChipRow(Res.values().toList(), res, { it.label }, { res = it })

        Spacer(Modifier.height(8.dp))
        val valid = name.isNotBlank() && cpuName.isNotBlank() && gpuName.isNotBlank()
        Button(
            enabled = valid,
            onClick = {
                onSave(
                    initial.copy(
                        name = name.trim(),
                        cpuId = if (cpuManual) null else cpuId,
                        cpuName = cpuName.trim(),
                        cpuScore = cpuScore,
                        gpuId = if (gpuManual) null else gpuId,
                        gpuName = gpuName.trim(),
                        gpuScore = gpuScore,
                        gpuIntegrated = gpuIntegrated,
                        ramGb = ram,
                        dualChannel = dual,
                        ssd = ssd,
                        resolution = res,
                        manual = cpuManual || gpuManual
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = C.Red, contentColor = androidx.compose.ui.graphics.Color.White)
        ) { Text("Save and use this PC") }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel", color = C.Muted) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun PickerDialog(
    title: String,
    options: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var q by remember { mutableStateOf("") }
    val shown = remember(q, options) {
        val words = q.trim().lowercase().split(" ").filter { it.isNotEmpty() }
        options.filter { (_, n) -> words.all { n.lowercase().contains(it) } }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text(title, color = C.Text) },
        text = {
            Column {
                SearchField(q, { q = it }, "Search")
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(shown, key = { it.first }) { (id, n) ->
                        Text(
                            n,
                            color = C.Text,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .androidxClickable { onPick(id) }
                                .padding(vertical = 12.dp)
                        )
                    }
                    if (shown.isEmpty()) {
                        item { Text("No match. Close this and use manual entry.", color = C.Muted) }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = C.Muted) } }
    )
}

private fun Modifier.androidxClickable(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable { onClick() })
