package ru.yukischool.app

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile

private val Bg = Color(0xFF11131C)
private val Panel = Color(0xFF1D2130)
private val Ice = Color(0xFF8BC8FF)
private val Violet = Color(0xFFB7A0FF)
private val Muted = Color(0xFF9AA4BC)
private const val PREFS = "yuki_school_library"
private const val KEY_FILES = "files"

data class SchoolFile(val name: String, val uri: Uri, val mime: String?)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        receiveFiles(intent)
        setContent { YukiSchoolApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveFiles(intent)
    }

    private fun receiveFiles(source: Intent?) {
        val incoming = mutableListOf<Uri>()
        source?.data?.let { incoming.add(it) }
        @Suppress("DEPRECATION")
        (source?.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))?.let { incoming.add(it) }
        source?.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { incoming.add(it) }
        }
        incoming.distinct().forEach { uri ->
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            saveUri(uri)
        }
    }

    private fun saveUri(uri: Uri) {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_FILES, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(uri.toString())
        prefs.edit().putStringSet(KEY_FILES, current).apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YukiSchoolApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var files by remember { mutableStateOf(loadFiles(context)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val prefs = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            val current = prefs.getStringSet(KEY_FILES, emptySet())?.toMutableSet() ?: mutableSetOf()
            current.add(uri.toString())
            prefs.edit().putStringSet(KEY_FILES, current).apply()
        }
        files = loadFiles(context)
    }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, surfaceVariant = Color(0xFF272D40),
        primary = Ice, secondary = Violet, onBackground = Color.White,
        onSurface = Color.White, onSurfaceVariant = Muted
    )) {
        Scaffold(
            containerColor = Bg,
            topBar = {
                TopAppBar(
                    title = { Column {
                        Text("Yuki School", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        Text("ТВОЯ ШКОЛА. ТВОИ ПРАВИЛА.", color = Muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
                    } },
                    actions = { IconButton(onClick = { picker.launch(arrayOf("*/*")) }) { Icon(Icons.Rounded.Add, "Добавить файл", tint = Ice) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    listOf(Icons.Rounded.Home to "Главная", Icons.Rounded.Assignment to "Задания", Icons.Rounded.Folder to "Файлы", Icons.Rounded.School to "Оценки").forEachIndexed { i, item ->
                        NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(item.first, null) }, label = { Text(item.second) })
                    }
                }
            }
        ) { padding ->
            when (tab) {
                0 -> Dashboard(Modifier.padding(padding), files.size) { tab = 1 }
                1 -> HomeworkScreen(Modifier.padding(padding))
                2 -> FilesScreen(Modifier.padding(padding), files, { picker.launch(arrayOf("*/*")) }, { file ->
                    val view = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(file.uri, file.mime ?: context.contentResolver.getType(file.uri) ?: "*/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(view) }
                })
                else -> GradesScreen(Modifier.padding(padding))
            }
        }
    }
}

private fun loadFiles(context: android.content.Context): List<SchoolFile> {
    val prefs = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
    return prefs.getStringSet(KEY_FILES, emptySet()).orEmpty().mapNotNull { raw ->
        runCatching {
            val uri = Uri.parse(raw)
            val doc = DocumentFile.fromSingleUri(context, uri)
            SchoolFile(doc?.name ?: "Учебный материал", uri, doc?.type)
        }.getOrNull()
    }.sortedBy { it.name.lowercase() }
}

@Composable
fun Dashboard(modifier: Modifier, fileCount: Int, openTasks: () -> Unit) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 18.dp)) {
        item { Text("ТВОЁ ПРОСТРАНСТВО", color = Muted, fontSize = 12.sp, letterSpacing = 2.sp) }
        item { Text("Разберёмся с учёбой?", fontSize = 27.sp, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Задания", "Скоро", Icons.Rounded.Assignment, Ice, Modifier.weight(1f))
                StatCard("Мои файлы", fileCount.toString(), Icons.Rounded.Folder, Violet, Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().clickable { openTasks() }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Violet)
                    Text("Учебный помощник", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Собирай материалы из школьного приложения, храни их офлайн и открывай в одном месте.", color = Muted)
                    Text("ПЕРЕЙТИ К ЗАДАНИЯМ  →", color = Ice, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
        item { Text("Поделись документом из «Моей школы» с Yuki School — или импортируй его через вкладку «Файлы».", color = Muted) }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = tint)
            Text(value, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun HomeworkScreen(modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Задания", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Передавай прикреплённые материалы в Yuki School через меню «Поделиться».", color = Muted)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, null, tint = Ice)
                Spacer(Modifier.width(10.dp))
                Text("Прямую синхронизацию добавим только при наличии официального разрешённого интерфейса.", color = Muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun FilesScreen(modifier: Modifier, files: List<SchoolFile>, add: () -> Unit, open: (SchoolFile) -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Библиотека", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            FilledTonalButton(onClick = add) { Icon(Icons.Rounded.Add, null); Text("Импорт") }
        }
        Text("Учебные материалы · " + files.size, color = Muted)
        if (files.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CloudDownload, null, tint = Ice, modifier = Modifier.size(36.dp))
                    Text("Пока здесь пусто", fontWeight = FontWeight.Bold)
                    Text("Выбери документы или отправь их сюда из «Моей школы» через меню «Поделиться».", color = Muted)
                    Button(onClick = add) { Text("Выбрать файлы") }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(files, key = { it.uri.toString() }) { file ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { open(file) }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.InsertDriveFile, null, tint = Ice)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(file.name, fontWeight = FontWeight.Medium)
                                Text(file.mime ?: "Документ · нажми, чтобы открыть", color = Muted, fontSize = 11.sp)
                            }
                            Icon(Icons.Rounded.OpenInNew, null, tint = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GradesScreen(modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Успеваемость", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Оценки пока не синхронизированы.", color = Muted)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Text("Следующий этап — импорт оценок и организация их по предметам.", Modifier.padding(16.dp), color = Muted)
        }
    }
}