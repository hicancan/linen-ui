package dev.linen.example

import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import dev.linen.ui.Plain
import dev.linen.ui.Disclosure
import androidx.compose.runtime.*
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextLayoutResult
import dev.linen.ui.KeyRow
import androidx.compose.ui.input.key.Key
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class ContactsTest {
    @get:Rule val app = createAndroidComposeRule<Contacts>()

    @Test fun tabFocusFollowsSelection() = with(app) {
        val all = onNodeWithText("全部")
        val saved = onNodeWithText("常用")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_TAB)
        waitForIdle()
        all.performSemanticsAction(SemanticsActions.RequestFocus)
        all.assertIsFocused()
        all.performKeyInput { pressKey(Key.DirectionRight) }
        saved.assertIsSelected().assertIsFocused()
        onNodeWithText("林溪").assertDoesNotExist()
        saved.performKeyInput { pressKey(Key.DirectionLeft) }
        all.assertIsSelected().assertIsFocused()
        all.performKeyInput { pressKey(Key.MoveEnd) }
        saved.assertIsSelected().assertIsFocused()
        saved.performKeyInput { pressKey(Key.MoveHome) }
        all.assertIsSelected().assertIsFocused()
        Unit
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun longRowLabelsWrapAtLargeTextSizes() = with(app) {
        runOnUiThread {
            activity.setContent {
                DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.55f)) {
                    Column {
                        KeyRow("紧急联系人", "林溪")
                        KeyRow("联系电话") { Plain("未设置", 14.sp) }
                    }
                }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText("紧急联系人").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val label = layouts.single()
        check(!label.hasVisualOverflow && (0 until label.lineCount).none { label.isLineEllipsized(it) })
        onNodeWithText("林溪").assertIsDisplayed()
        layouts.clear()
        onNodeWithText("联系电话").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        check(layouts.single().lineCount == 1)
        onNodeWithText("未设置").assertIsDisplayed()
        Unit
    }

    @Test fun nestedRowsOwnOnlyTheirChildren() = with(app) {
        runOnUiThread {
            activity.setContent {
                var outer by remember { mutableStateOf(false) }
                var inner by remember { mutableStateOf(false) }
                Column {
                    Disclosure("分组", outer) { outer = it }
                    if (outer) {
                        Disclosure("常用", inner) { inner = it }
                        if (inner) Plain("林溪")
                    }
                }
            }
        }
        val group = onNodeWithText("分组")
        val saved = onNodeWithText("常用")
        group.performSemanticsAction(SemanticsActions.Expand)
        saved.assertIsDisplayed().performClick()
        onNodeWithText("林溪").assertIsDisplayed()
        saved.performSemanticsAction(SemanticsActions.Collapse)
        onNodeWithText("林溪").assertDoesNotExist()
        group.performClick()
        saved.assertDoesNotExist()
        Unit
    }

    @Test fun offlineDirectory() = with(app) {
        onNodeWithText("常用").performClick().assertIsSelected()
        onNodeWithText("林溪").assertDoesNotExist()
        onNodeWithText("全部").performClick()
        onNodeWithContentDescription("查找联系人").performTextInput("林")
        onNodeWithText("林溪").performClick()
        onNodeWithText("取消").performClick()
        onNodeWithText("加入常用").assertExists()
        onNodeWithText("林溪").performClick()
        onNodeWithText("加入").performClick()
        onNodeWithText("已将林溪加入常用联系人。").assertExists()
        onNodeWithContentDescription("查找联系人").performTextReplacement("无匹配")
        onNodeWithText("清空搜索").performClick()
        onNodeWithText("林溪").assertExists()
        onNodeWithText("常用").performClick()
        onNodeWithText("程遥").assertDoesNotExist()
        onNodeWithText("林溪").assertExists()
        Unit
    }
}
