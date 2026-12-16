package dev.linen.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.linen.ui.*

class Contacts : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val system = isSystemInDarkTheme()
            var dark by rememberSaveable { mutableStateOf(system) }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            LinenTheme(if (dark) DarkColors else LightColors) {
                Surface(Modifier.fillMaxSize(), color = Ink.paper) {
                    Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                        Directory(dark) { dark = !dark }
                    }
                }
            }
        }
    }
}

private val people = listOf("林溪" to "插画与绘本", "陈舟" to "摄影", "程遥" to "编辑")

@Composable internal fun Directory(dark: Boolean, toggle: () -> Unit) {
    var group by rememberSaveable { mutableStateOf("everyone") }
    var scope by rememberSaveable { mutableStateOf("all") }
    var query by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var saved by rememberSaveable { mutableStateOf(listOf("陈舟")) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    val members = if (group == "team") people.filter { it.first == "林溪" || it.first == "陈舟" } else people
    val result = members.filter { (name, detail) ->
        (scope == "all" || name in saved) && (name + detail).contains(query.trim())
    }
    Column(
        Modifier.widthIn(max = Linen.Layout.reading.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(Linen.Space.xl.dp),
    ) {
        PageHeader("通讯录", detail = "编辑工作室",
            scope = {
                TextPicker("联系人分组", group, listOf(ChoiceOption("everyone", "所有人", "默认分组"), ChoiceOption("team", "协作组"))) {
                    group = it
                    status = null
                }
            },
            actions = { Chip(if (dark) "浅色" else "深色", toggle, leading = { LineIcon("SunMoon") }) },
            navigation = {
                TextTabs(listOf("all" to "全部", "saved" to "常用"), scope) { scope = it }
            },
        )
        Field(query, "查找联系人", { query = it }, hint = "姓名或分工")
        Column {
            result.forEach { (name, detail) ->
                KeyRow(null, name, note = detail, leading = {
                    Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        .clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                        Plain(name.take(1), 15.sp, MaterialTheme.colorScheme.onPrimaryContainer, FontWeight.SemiBold)
                    }
                }, trailing = {
                    Plain(if (name in saved) "移出常用" else "加入常用", 13.sp, Ink.brand)
                }) { picked = name }
            }
            if (result.isEmpty()) EmptyState(if (query.isBlank()) "还没有常用联系人" else "没有匹配的联系人") {
                if (query.isNotEmpty()) TextAction("清空搜索", { query = "" })
            }
        }
        Notice(status ?: "${members.size} 位联系人 · ${members.count { it.first in saved }} 位常用")
    }
    picked?.let { name ->
        val action = if (name in saved) "移出" else "加入"
        ConfirmDialog("${action}常用联系人？", "$name · " + people.first { it.first == name }.second,
            action, "取消", onCancel = { picked = null }) {
            saved = if (name in saved) saved - name else saved + name
            status = "已将${name}${action}常用联系人。"
            picked = null
        }
    }
}
