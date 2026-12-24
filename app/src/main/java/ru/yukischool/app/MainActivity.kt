package ru.yukischool.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider\nimport ru.yukischool.app.integration.MySchoolInspector
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF11131C)
private val Panel = Color(0xFF1D2130)
private val Ice = Color(0xFF8BC8FF)
private val Violet = Color(0xFFB7A0FF)
private val Muted = Color(0xFF9AA4BC)
private const val PREFS = "yuki_school_v1"

data class SchoolFile(val name: String, val path: String, val mime: String)
data class Homework(val id: Long, val title: String, val subject: String, val due: String, val note: String, val done: Boolean)
data class SchoolGrade(val id: Long, val subject: String, val value: String, val date: String, val note: String)
data class StudentProfile(val firstName: String, val lastName: String, val schoolClass: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); receiveFiles(intent); setContent { YukiSchoolApp() } }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); receiveFiles(intent) }
    private fun receiveFiles(source: Intent?) {
        val uris = linkedSetOf<Uri>()
        source?.data?.let(uris::add)
        source?.clipData?.let { clip -> for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let(uris::add) }
        if (source?.action == Intent.ACTION_SEND_MULTIPLE) {
            @Suppress("DEPRECATION")
            (source.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM) ?: arrayListOf()).forEach(uris::add)
        } else {
            @Suppress("DEPRECATION")
            source?.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let(uris::add)
        }
        uris.forEach { uri -> runCatching { importFile(this, uri) } }
    }
}

private fun importFile(context: Context, uri: Uri) {
    val name = queryName(context, uri)
    val ext = name.substringAfterLast('.', "bin").take(8).replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "bin" }
    val dest = File(context.filesDir, "library/${System.currentTimeMillis()}.$ext")
    dest.parentFile?.mkdirs()
    context.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use { output -> input.copyTo(output) } } ?: return
    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val arr = JSONArray(prefs.getString("files", "[]"))
    arr.put(JSONObject().put("name", name).put("path", dest.absolutePath).put("mime", mime))
    prefs.edit().putString("files", arr.toString()).apply()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YukiSchoolApp() {
    val context = LocalContext.current
    var profile by remember { mutableStateOf(loadProfile(context)) }
    var tab by remember { mutableIntStateOf(0) }
    var files by remember { mutableStateOf(loadFiles(context)) }
    var tasks by remember { mutableStateOf(loadTasks(context)) }
    var grades by remember { mutableStateOf(loadGrades(context)) }
    var showTask by remember { mutableStateOf(false) }
    var showGrade by remember { mutableStateOf(false) }\n    var showSyncDiagnostics by remember { mutableStateOf(false) }
    var syncReport by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri -> runCatching { importFile(context, uri) } }
        files = loadFiles(context)
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Ice, secondary = Violet, background = Bg, surface = Panel, surfaceVariant = Color(0xFF272D40), onSurface = Color.White, onBackground = Color.White, onSurfaceVariant = Muted)) {
        if (profile == null) {
            RegistrationScreen { first, last, schoolClass ->
                val created = StudentProfile(first, last, schoolClass)
                saveProfile(context, created)
                profile = created
            }
        } else {
        Scaffold(containerColor = Bg, topBar = {
            TopAppBar(title = { Column {
                Text("Yuki School", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text("ТВОЯ ШКОЛА. ТВОИ ПРАВИЛА.", color = Muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
            } }, actions = { IconButton(onClick = { picker.launch(arrayOf("*/*")) }) { Icon(Icons.Rounded.Add, "Импорт", tint = Ice) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg))
        }, bottomBar = {
            NavigationBar(containerColor = Panel) {
                val entries = listOf(Icons.Rounded.Home to "Главная", Icons.Rounded.Assignment to "Задания", Icons.Rounded.Folder to "Файлы", Icons.Rounded.School to "Оценки", Icons.Rounded.AutoAwesome to "Помощник")
                entries.forEachIndexed { i, e -> NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(e.first, null) }, label = { Text(e.second, fontSize = 10.sp) }) }
            }
        }) { padding ->
            when (tab) {
                0 -> HomeScreen(Modifier.padding(padding), tasks, grades, files.size, { tab = 1 }) {
                    syncReport = MySchoolInspector.buildReport(context)\n                    showSyncDiagnostics = true\n                }
                1 -> HomeworkScreen(Modifier.padding(padding), tasks, { showTask = true }) { item ->
                    tasks = tasks.map { if (it.id == item.id) it.copy(done = !it.done) else it }; saveTasks(context, tasks)
                }
                2 -> FilesScreen(Modifier.padding(padding), files, { picker.launch(arrayOf("*/*")) }) { file ->
                    runCatching {
                        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", File(file.path))
                        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, file.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    }
                }
                3 -> GradesScreen(Modifier.padding(padding), grades) { showGrade = true }
                else -> HelperScreen(Modifier.padding(padding))
            }
        }
        if (showTask) TaskDialog({ showTask = false }) { title, subject, due, note ->
            tasks = tasks + Homework(System.currentTimeMillis(), title, subject, due, note, false); saveTasks(context, tasks); showTask = false
        }
        if (showGrade) GradeDialog({ showGrade = false }) { subject, value, date, note ->
            grades = grades + SchoolGrade(System.currentTimeMillis(), subject, value, date, note); saveGrades(context, grades); showGrade = false
        }
        if (showSyncDiagnostics) AlertDialog(
            onDismissRequest = { showSyncDiagnostics = false },
            title = { Text("Подключение к «Моей школе»") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Проверка читает только публичные сведения Android о приложении.")
                    Text(syncReport, fontSize = 11.sp, color = Muted)
                }
            },
            confirmButton = { TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Yuki School diagnostics", syncReport))
                showSyncDiagnostics = false
            }) { Text("Скопировать отчёт") } },
            dismissButton = { TextButton(onClick = { showSyncDiagnostics = false }) { Text("Закрыть") } },
            containerColor = Panel
        )
        }
    }
}

@Composable
private fun RegistrationScreen(onRegister: (String, String, String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    var schoolClass by remember { mutableStateOf("") }
    val valid = first.isNotBlank() && last.isNotBlank() && schoolClass.isNotBlank()
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(Icons.Rounded.School, null, tint = Violet, modifier = Modifier.size(42.dp))
            Text("Добро пожаловать", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Создай профиль ученика в Yuki School", color = Muted)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(first, { first = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Имя") }, singleLine = true)
            OutlinedTextField(last, { last = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Фамилия") }, singleLine = true)
            OutlinedTextField(schoolClass, { schoolClass = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Класс (например, 9А)") }, singleLine = true)
            Button(onClick = { onRegister(first.trim(), last.trim(), schoolClass.trim()) }, enabled = valid, modifier = Modifier.fillMaxWidth()) { Text("Создать профиль") }
            Text("Профиль хранится только на этом устройстве. Пароль и данные Госуслуг не нужны.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier, tasks: List<Homework>, grades: List<SchoolGrade>, fileCount: Int, openTasks: () -> Unit, inspectSchool: () -> Unit) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 18.dp)) {
        item { Text("ТВОЁ ПРОСТРАНСТВО", color = Muted, fontSize = 12.sp, letterSpacing = 2.sp) }
        item { Text("Разберёмся с учёбой?", fontSize = 27.sp, fontWeight = FontWeight.Bold) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Задания", tasks.count { !it.done }.toString(), Icons.Rounded.Assignment, Ice, Modifier.weight(1f))
            StatCard("Средний балл", average(grades), Icons.Rounded.School, Violet, Modifier.weight(1f))
            StatCard("Файлы", fileCount.toString(), Icons.Rounded.Folder, Ice, Modifier.weight(1f))
        } }
        item { Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().clickable { openTasks() }) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Violet)
                Text("Твой учебный центр", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Планируй домашние задания, записывай оценки и собирай материалы в одном месте.", color = Muted)
                Text("ОТКРЫТЬ ЗАДАНИЯ  →", color = Ice, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        } }
        item {\n            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { inspectSchool() }) {\n                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {\n                    Icon(Icons.Rounded.Sync, null, tint = Ice)\n                    Column(Modifier.weight(1f)) {\n                        Text("Подключить «Мою школу»", fontWeight = FontWeight.SemiBold)\n                        Text("Проверить доступные интерфейсы приложения", color = Muted, fontSize = 11.sp)\n                    }\n                    Icon(Icons.Rounded.ChevronRight, null, tint = Muted)\n                }\n            }\n        }\n        item { Text("Ближайшие дела", color = Muted, fontWeight = FontWeight.SemiBold) }
        if (tasks.none { !it.done }) item { Text("Пока всё свободно. Добавь первое задание.", color = Muted) }
        items(tasks.filter { !it.done }.take(3)) { Text("• ${it.subject}: ${it.title} · ${it.due.ifBlank { "без срока" }}", color = Color.White) }
    }
}

@Composable
private fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = tint); Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text(title, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun HomeworkScreen(modifier: Modifier, tasks: List<Homework>, add: () -> Unit, toggle: (Homework) -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Задания", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            FilledTonalButton(onClick = add) { Icon(Icons.Rounded.Add, null); Text("Добавить") }
        }
        Text("Личный список домашних заданий", color = Muted)
        if (tasks.isEmpty()) EmptyCard("Пока нет заданий", "Добавь домашнюю работу вручную или перенеси её из школьного приложения.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tasks.sortedBy { it.done }) { task ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { toggle(task) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = task.done, onCheckedChange = { toggle(task) })
                        Column(Modifier.weight(1f)) {
                            Text(task.title, fontWeight = FontWeight.SemiBold)
                            Text("${task.subject} · ${task.due.ifBlank { "срок не указан" }}", color = Muted, fontSize = 12.sp)
                            if (task.note.isNotBlank()) Text(task.note, color = Muted, fontSize = 12.sp)
                        }
                        if (task.done) Icon(Icons.Rounded.CheckCircle, null, tint = Ice)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesScreen(modifier: Modifier, files: List<SchoolFile>, add: () -> Unit, open: (SchoolFile) -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Библиотека", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            FilledTonalButton(onClick = add) { Icon(Icons.Rounded.Add, null); Text("Импорт") }
        }
        Text("Файлы хранятся локально на устройстве · ${files.size}", color = Muted)
        if (files.isEmpty()) EmptyCard("Пока здесь пусто", "Выбери документы или отправь их сюда из «Моей школы» через меню «Поделиться».")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(files) { file ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { open(file) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.InsertDriveFile, null, tint = Ice); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(file.name, fontWeight = FontWeight.Medium); Text(file.mime, color = Muted, fontSize = 11.sp) }
                        Icon(Icons.Rounded.OpenInNew, null, tint = Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun GradesScreen(modifier: Modifier, grades: List<SchoolGrade>, add: () -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Успеваемость", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            FilledTonalButton(onClick = add) { Icon(Icons.Rounded.Add, null); Text("Оценка") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp)) { Text("Средний балл", color = Muted); Text(average(grades), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Ice); Text("По оценкам, которые ты добавил вручную", color = Muted, fontSize = 11.sp) }
        }
        if (grades.isEmpty()) EmptyCard("Оценок пока нет", "Добавляй оценки — приложение посчитает средний балл.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(grades.sortedByDescending { it.id }) { g ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(g.value, color = Ice, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
                        Column(Modifier.weight(1f)) { Text(g.subject, fontWeight = FontWeight.SemiBold); Text("${g.date} ${if (g.note.isNotBlank()) "· ${g.note}" else ""}", color = Muted, fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HelperScreen(modifier: Modifier) {
    val context = LocalContext.current
    var question by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Учебный помощник", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Сформулируй задачу или вопрос. Yuki School подготовит запрос для выбранного AI-помощника и передаст его через меню Android.", color = Muted)
        OutlinedTextField(value = question, onValueChange = { question = it }, modifier = Modifier.fillMaxWidth(), minLines = 5, label = { Text("Условие задачи или вопрос") }, placeholder = { Text("Например: объясни решение квадратного уравнения…") }, shape = RoundedCornerShape(16.dp))
        Button(onClick = {
            val prompt = "Помоги разобраться с учебной задачей. Объясни решение пошагово, покажи ход рассуждений и проверь ответ. Не просто дай готовый результат.\n\n${question.trim()}"
            val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, prompt)
            context.startActivity(Intent.createChooser(intent, "Открыть учебного помощника"))
        }, enabled = question.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.AutoAwesome, null); Spacer(Modifier.width(8.dp)); Text("Разобрать задачу") }
        Text("Для AI-разбора нужен установленный совместимый помощник и подключение к интернету. Встроенный автономный AI в этой версии не заявляется.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun EmptyCard(title: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = Violet, modifier = Modifier.size(30.dp))
            Text(title, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted)
        }
    }
}

@Composable
private fun TaskDialog(close: () -> Unit, save: (String, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }; var subject by remember { mutableStateOf("") }; var due by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, title = { Text("Новое задание") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text("Что задать?") }, singleLine = true)
        OutlinedTextField(subject, { subject = it }, label = { Text("Предмет") }, singleLine = true)
        OutlinedTextField(due, { due = it }, label = { Text("Срок (например, 25.12)") }, singleLine = true)
        OutlinedTextField(note, { note = it }, label = { Text("Подробности") }, minLines = 2)
    } }, confirmButton = { TextButton(onClick = { save(title.trim(), subject.ifBlank { "Без предмета" }.trim(), due.trim(), note.trim()) }, enabled = title.isNotBlank()) { Text("Сохранить") } }, dismissButton = { TextButton(onClick = close) { Text("Отмена") } })
}

@Composable
private fun GradeDialog(close: () -> Unit, save: (String, String, String, String) -> Unit) {
    var subject by remember { mutableStateOf("") }; var value by remember { mutableStateOf("") }; var date by remember { mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())) }; var note by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, title = { Text("Новая оценка") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(subject, { subject = it }, label = { Text("Предмет") }, singleLine = true)
        OutlinedTextField(value, { value = it }, label = { Text("Оценка (2–5)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        OutlinedTextField(date, { date = it }, label = { Text("Дата") }, singleLine = true)
        OutlinedTextField(note, { note = it }, label = { Text("Комментарий") }, singleLine = true)
    } }, confirmButton = { TextButton(onClick = { save(subject.trim(), value.trim(), date.trim(), note.trim()) }, enabled = subject.isNotBlank() && (value.toIntOrNull()?.let { it in 2..5 } == true)) { Text("Сохранить") } }, dismissButton = { TextButton(onClick = close) { Text("Отмена") } })
}

private fun loadProfile(c: Context): StudentProfile? = runCatching {
    val raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("profile", null) ?: return null
    val obj = JSONObject(raw)
    StudentProfile(obj.getString("firstName"), obj.getString("lastName"), obj.getString("schoolClass"))
}.getOrNull()
private fun saveProfile(c: Context, profile: StudentProfile) {
    val obj = JSONObject().put("firstName", profile.firstName).put("lastName", profile.lastName).put("schoolClass", profile.schoolClass)
    c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("profile", obj.toString()).apply()
}

private fun average(grades: List<SchoolGrade>): String {
    val nums = grades.mapNotNull { it.value.toIntOrNull() }
    return if (nums.isEmpty()) "—" else String.format(Locale.getDefault(), "%.2f", nums.average())
}
private fun queryName(context: Context, uri: Uri): String {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "Учебный материал"
    runCatching { context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) name = it.getString(0) ?: name } }
    return name
}
private fun loadFiles(c: Context): List<SchoolFile> = runCatching {
    val a = JSONArray(c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("files", "[]"))
    (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { SchoolFile(it.optString("name"), it.optString("path"), it.optString("mime")) } }.filter { File(it.path).exists() }
}.getOrDefault(emptyList())
private fun loadTasks(c: Context): List<Homework> = runCatching {
    val a = JSONArray(c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("tasks", "[]"))
    (0 until a.length()).map { i -> a.getJSONObject(i).let { Homework(it.getLong("id"), it.getString("title"), it.getString("subject"), it.optString("due"), it.optString("note"), it.optBoolean("done")) } }
}.getOrDefault(emptyList())
private fun saveTasks(c: Context, list: List<Homework>) {
    val a = JSONArray(); list.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("subject", it.subject).put("due", it.due).put("note", it.note).put("done", it.done)) }
    c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("tasks", a.toString()).apply()
}
private fun loadGrades(c: Context): List<SchoolGrade> = runCatching {
    val a = JSONArray(c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("grades", "[]"))
    (0 until a.length()).map { i -> a.getJSONObject(i).let { SchoolGrade(it.getLong("id"), it.getString("subject"), it.getString("value"), it.getString("date"), it.optString("note")) } }
}.getOrDefault(emptyList())
private fun saveGrades(c: Context, list: List<SchoolGrade>) {
    val a = JSONArray(); list.forEach { a.put(JSONObject().put("id", it.id).put("subject", it.subject).put("value", it.value).put("date", it.date).put("note", it.note)) }
    c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("grades", a.toString()).apply()
}
