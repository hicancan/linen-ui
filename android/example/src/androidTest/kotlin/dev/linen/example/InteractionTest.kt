package dev.linen.example

import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import dev.linen.ui.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class InteractionTest {
    @get:Rule val app = createAndroidComposeRule<Contacts>()

    private fun show(content: @Composable () -> Unit) {
        app.runOnUiThread { app.activity.setContent { LinenTheme { Column { content() } } } }
    }
    private fun back() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        app.waitForIdle()
    }

    @Test fun constrainedHeaderSelectsCompleteControlsAndRestoresThemAfterResize() {
        var height by mutableStateOf(352.dp)
        show {
            Box(Modifier.height(height)) {
                PageControls(compact = { Box(Modifier.fillMaxWidth().height(96.dp).testTag("small")) }) {
                    Box(Modifier.fillMaxWidth().height(172.dp).testTag("full"))
                }
            }
        }
        app.onNodeWithTag("full").assertIsDisplayed().assertHeightIsEqualTo(172.dp)
        app.runOnIdle { height = 180.dp }
        app.onNodeWithTag("small").assertIsDisplayed().assertHeightIsEqualTo(96.dp)
        app.onNodeWithTag("full").assertIsNotDisplayed()
        app.runOnIdle { height = 352.dp }
        app.onNodeWithTag("full").assertIsDisplayed().assertHeightIsEqualTo(172.dp)
        app.onNodeWithTag("small").assertDoesNotExist()
    }


    @Test fun searchablePickerStartsAtCurrentValueAndDoesNotSubmitOnCancel() {
        val options = (1..80).map { ChoiceOption(it, "第 $it 组") }
        var value by mutableIntStateOf(72)
        var calls = 0
        show {
            SelectionField("切换分组", value, options, search = PickerSearch("查找分组", "没有这个分组")) {
                calls++
                value = it
            }
        }
        val trigger = app.onNodeWithContentDescription("切换分组")
        trigger.performClick()
        val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        app.onNode(radio and hasText("第 72 组")).assertIsDisplayed().assertIsSelected()
        back()
        trigger.assertTextContains("第 72 组").performClick()
        val search = app.onNodeWithContentDescription("查找分组")
        search.performTextInput("90")
        app.onNodeWithText("没有这个分组").assertIsDisplayed()
        search.performTextReplacement("12")
        app.onNode(radio and hasText("第 12 组")).assertIsDisplayed().performClick()
        trigger.assertTextContains("第 12 组")
        app.runOnIdle { assertEquals(1, calls) }
    }

    @Test fun menuIsIndependentOfPrimaryActionAndOpensOneConfirmation() {
        var opened = 0
        var removed = 0
        var confirm by mutableStateOf(false)
        var busy by mutableStateOf(false)
        show {
            KeyRow(null, "林溪", trailing = {
                CommandMenu("更多操作", listOf(
                    MenuCommand("转交", disabledReason = "暂无权限") { error("Disabled") },
                    MenuCommand("移除", destructive = true) { confirm = true },
                ))
            }) { opened++ }
            if (confirm) ConfirmDialog("移除联系人？", "林溪", "确认移除", "取消",
                { confirm = false }, busy = busy, destructive = true) {
                removed++
                confirm = false
            }
        }
        val menu = app.onNodeWithContentDescription("更多操作")
        menu.performClick()
        app.onNodeWithText("转交").assertIsNotEnabled()
        back()
        app.onNodeWithText("移除").assertDoesNotExist()
        menu.performClick()
        app.onNodeWithText("移除").performClick()
        app.onNodeWithText("确认移除").assertIsDisplayed()
        app.runOnIdle { busy = true }
        app.onNodeWithText("取消").assertIsNotEnabled()
        back()
        app.onNodeWithText("移除联系人？").assertIsDisplayed()
        app.runOnIdle { busy = false }
        app.onNodeWithText("确认移除").performClick()
        app.runOnIdle { assertEquals(0, opened); assertEquals(1, removed) }
        app.onNodeWithText("林溪").performClick()
        app.runOnIdle { assertEquals(1, opened) }
    }

    @Test fun backPopsOneLevelInNestedSheet() {
        var depth by mutableIntStateOf(2)
        show {
            if (depth > 0) PlainSheet(if (depth == 2) "编辑联系人" else "联系人", { depth = 0 },
                back = if (depth == 2) { { depth = 1 } } else null, backLabel = "返回") {
                Plain("林溪")
            }
        }
        app.onNodeWithText("编辑联系人").assertIsDisplayed()
        back()
        app.onNodeWithText("联系人").assertIsDisplayed()
        app.runOnIdle { depth = 2 }
        app.onNodeWithContentDescription("返回").performClick()
        app.onNodeWithText("联系人").assertIsDisplayed()
        back()
        app.onNodeWithText("联系人").assertDoesNotExist()
        app.runOnIdle { assertEquals(0, depth) }
    }

    @Test fun fieldsAnnounceProblemsAndRetryWithoutLosingInput() {
        var secret by mutableStateOf("")
        var note by mutableStateOf("")
        var error by mutableStateOf<String?>(null)
        var checked by mutableStateOf(false)
        var loading by mutableStateOf(false)
        show {
            Field(secret, "口令", { secret = it }, reveal = PasswordLabels("显示口令", "隐藏口令"))
            Field(note, "备注", { note = it }, minLines = 2, maxLines = 4, help = "可以换行", problem = error)
            ToggleRow("公开备注", checked) { checked = it }
            if (loading) ProgressLine("正在保存", fraction = 0f)
            else ErrorNotice("保存失败", "重试") { loading = true }
        }
        val password = app.onNodeWithContentDescription("口令")
        password.performTextInput("example")
        password.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        app.onNodeWithContentDescription("显示口令").performClick()
        app.onNodeWithContentDescription("隐藏口令").performClick()
        val notes = app.onNodeWithContentDescription("备注")
        notes.performTextInput("一行\n二行")
        app.onNodeWithText("可以换行").assertExists()
        app.runOnIdle { error = "请缩短备注" }
        notes.assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "请缩短备注"))
        app.onNodeWithText("可以换行").assertDoesNotExist()
        app.onNodeWithText("公开备注").assertIsOff().performClick().assertIsOn()
        app.onNodeWithText("重试").performClick()
        app.onNodeWithText("正在保存").assertExists()
        app.runOnIdle { assertEquals("一行\n二行", note); assertEquals("example", secret) }
    }
}
