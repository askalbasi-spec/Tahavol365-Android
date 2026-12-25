package ir.enginplus.tahavol365

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EditAreaDialog(area: GrowthArea, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember(area.name) { mutableStateOf(area.name) }
    var description by remember(area.description) { mutableStateOf(area.description) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("ویرایش اسلوب") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("عنوان اسلوب") }, singleLine = true)
            OutlinedTextField(description, { description = it }, label = { Text("توضیحات") }, minLines = 3)
        } },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), description.trim()) }) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
internal fun EditProgramDialog(program: DailyProgram, onDismiss: () -> Unit, onSave: (DailyProgram) -> Unit) {
    var title by remember(program) { mutableStateOf(program.title) }
    var purpose by remember(program) { mutableStateOf(program.purpose) }
    var practice by remember(program) { mutableStateOf(program.practice) }
    var method by remember(program) { mutableStateOf(program.method) }
    var measure by remember(program) { mutableStateOf(program.measure) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("ویرایش برنامه") },
        text = { Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("عنوان برنامه") }, singleLine = true)
            OutlinedTextField(purpose, { purpose = it }, label = { Text("هدف") }, minLines = 2)
            OutlinedTextField(practice, { practice = it }, label = { Text("تمرین اجرایی") }, minLines = 2)
            OutlinedTextField(method, { method = it }, label = { Text("روش اجرا") }, minLines = 2)
            OutlinedTextField(measure, { measure = it }, label = { Text("شاخص سنجش") }, minLines = 2)
        } },
        confirmButton = { TextButton(enabled = title.isNotBlank(), onClick = {
            onSave(DailyProgram(title.trim(), purpose.trim(), practice.trim(), method.trim(), measure.trim()))
        }) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
internal fun ConfirmDeleteDialog(title: String, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("حذف شود") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}
