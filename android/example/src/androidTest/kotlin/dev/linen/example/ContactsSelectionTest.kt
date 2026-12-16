package dev.linen.example

import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.linen.ui.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class ContactsSelectionTest {
    @get:Rule val app = createAndroidComposeRule<Contacts>()

    private fun role(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
    private fun option(name: String) = app.onNode(role(Role.RadioButton) and hasText(name))
    private fun trigger() = app.onNode(role(Role.Button) and hasContentDescription("联系人分组"))
    private fun key(code: Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(code)
        app.waitForIdle()
    }
    private fun display(width: Int, font: Float, screen: @Composable () -> Unit) {
        app.runOnUiThread {
            app.activity.setContent {
                DeviceConfigurationOverride(
                    DeviceConfigurationOverride.ForcedSize(DpSize(width.dp, 760.dp)) then
                        DeviceConfigurationOverride.FontScale(font)
                ) {
                    LinenTheme(LightColors) { Box(Modifier.fillMaxSize()) { screen() } }
                }
            }
        }
    }

    @Test fun headingKeepsScopeFilterAndActionDistinct() {
        display(800, 1f) { Directory(false) {} }
        app.onNodeWithText("通讯录").assertIsDisplayed()
        app.onNodeWithText("深色").assertIsDisplayed()
        app.onNodeWithText("常用").performClick().assertIsSelected()
        app.onNodeWithText("陈舟").assertIsDisplayed()
        trigger().assertTextContains("所有人")
        app.onNodeWithText("默认分组").assertDoesNotExist()
        trigger().performClick()
        option("所有人").assertIsSelected().assertTextContains("默认分组")
        option("协作组").performClick()
        trigger().assertTextContains("协作组")
        app.onNodeWithText("陈舟").assertIsDisplayed()
        app.onNodeWithText("常用").assertIsSelected()
        app.onNodeWithText("全部").performClick()
        app.onNodeWithText("林溪").assertIsDisplayed()
        app.onNodeWithText("程遥").assertDoesNotExist()
        trigger().performClick()
        option("所有人").assertIsNotSelected().assertTextContains("默认分组")
        app.onAllNodes(role(Role.RadioButton) and isSelected()).assertCountEquals(1)
        option("所有人").performClick()
        trigger().assertTextContains("所有人")
        app.onNodeWithText("程遥").assertIsDisplayed()
    }

    @Test fun focusDoesNotSelectAndArrowsSkipDisabledChoices() {
        val calls = mutableListOf<String>()
        val options = listOf(
            ChoiceOption("team", "工作室", detail = "默认"),
            ChoiceOption("shared", "共享", disabledReason = "暂无权限"),
            ChoiceOption("private", "个人")
        )
        var entries by mutableStateOf(options)
        display(800, 1f) {
            var selected by remember { mutableStateOf("team") }
            Column {
                Choice("切换通讯录", entries, selected) {
                    calls += it
                    selected = it
                }
                Chip("完成", {})
            }
        }
        key(KeyEvent.KEYCODE_TAB)
        val team = option("工作室")
        val personal = option("个人")
        option("共享").assertIsNotEnabled().assertIsNotSelected().performTouchInput { click() }
        team.assertIsSelected()
        app.runOnIdle { assertEquals(emptyList<String>(), calls.toList()) }
        key(KeyEvent.KEYCODE_TAB)
        personal.performSemanticsAction(SemanticsActions.RequestFocus)
        personal.assertIsFocused().assertIsNotSelected()
        team.assertIsSelected()
        app.runOnIdle { assertEquals(emptyList<String>(), calls.toList()) }
        personal.performKeyInput { pressKey(Key.Spacebar) }
        personal.assertIsSelected().assertIsFocused()
        personal.performKeyInput { pressKey(Key.Enter) }
        personal.performKeyInput { pressKey(Key.DirectionLeft) }
        team.assertIsSelected().assertIsFocused()
        team.performKeyInput { pressKey(Key.DirectionRight) }
        personal.assertIsSelected().assertIsFocused()
        personal.performKeyInput { pressKey(Key.DirectionRight) }
        team.assertIsSelected().assertIsFocused()
        team.performKeyInput { pressKey(Key.MoveEnd) }
        personal.assertIsSelected().assertIsFocused()
        personal.performKeyInput { pressKey(Key.MoveHome) }
        team.assertIsSelected().assertIsFocused()
        app.runOnIdle { entries = options.reversed() }
        team.assertIsSelected().assertIsFocused()
        team.performClick()
        app.runOnIdle {
            assertEquals(listOf("private", "team", "private", "team", "private", "team"), calls.toList())
        }
    }

    @Test fun narrowHeadingAndBackPreserveSelectionAndReturnFocus() {
        display(320, 2f) { Directory(false) {} }
        for (text in listOf("通讯录", "深色", "所有人")) {
            val layouts = mutableListOf<TextLayoutResult>()
            app.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val result = layouts.single()
            // Compose can lay out a paragraph against a wider constraint than its text node.
            // Check the visible glyphs rather than unused space to the right of the last line.
            check(!result.didOverflowHeight && (0 until result.lineCount).all { line ->
                !result.isLineEllipsized(line) && result.getLineRight(line) <= result.size.width + 1 &&
                    result.getLineLeft(line) >= -1
            }) { "Clipped label: $text" }
        }
        key(KeyEvent.KEYCODE_TAB)
        trigger().performSemanticsAction(SemanticsActions.RequestFocus)
        trigger().performKeyInput { pressKey(Key.Enter) }
        option("所有人").assertIsSelected()

        option("协作组").assertIsDisplayed().assertIsNotSelected()
        key(KeyEvent.KEYCODE_BACK)
        option("协作组").assertDoesNotExist()
        trigger().assertIsFocused().assertTextContains("所有人")
        trigger().performKeyInput { pressKey(Key.Spacebar) }
        option("协作组").assertIsDisplayed()
        key(KeyEvent.KEYCODE_ESCAPE)
        option("协作组").assertDoesNotExist()
        trigger().assertIsFocused().assertTextContains("所有人")
        trigger().performClick()
        option("协作组").performClick()
        option("所有人").assertDoesNotExist()
        trigger().assertTextContains("协作组")
        app.onNodeWithText("全部").assertIsSelected()
    }

    @Test fun segmentedSelectionKeepsItsSoftBackgroundWhenPressedAndWhenThemeChanges() {
        display(420, 1f) {
            var dark by remember { mutableStateOf(false) }
            var selected by remember { mutableStateOf("all") }
            LinenTheme(if (dark) DarkColors else LightColors) {
                Column {
                    Choice("成员", listOf(ChoiceOption("all", "所有人"), ChoiceOption("team", "协作组")), selected) { selected = it }
                    TextAction(if (dark) "浅色" else "深色", { dark = !dark })
                }
            }
        }
        fun sample() = option("协作组").assertIsSelected().captureToImage().toPixelMap().let {
            it[it.width / 10, it.height / 2].toArgb()
        }
        option("协作组").performClick()
        assertEquals(LightColors.primaryContainer.toArgb(), sample())
        app.onNodeWithText("深色").performClick()
        assertEquals(DarkColors.primaryContainer.toArgb(), sample())
        option("协作组").performTouchInput { down(center) }
        assertEquals(DarkColors.primaryContainer.toArgb(), sample())
        option("协作组").performTouchInput { up() }
        app.onNodeWithText("浅色").performClick()
        assertEquals(LightColors.primaryContainer.toArgb(), sample())
    }

    @Test fun sharedHeaderKeepsScopeAboveNavigationWhenToolsAndCurrentSelectionChange() {
        val groups = listOf(ChoiceOption(1, "团队成员", detail = "默认组"), ChoiceOption(2, "所有成员"))
        display(320, 2f) {
            var group by remember { mutableIntStateOf(1) }
            var tab by remember { mutableStateOf("list") }
            PageHeader(if (tab == "list") "联系人" else "协作组", Modifier.padding(horizontal = 16.dp),
                detail = "编辑工作室",
                leading = { TextAction("返回", {}) },
                utilities = { Chip("我", {}) },
                scope = { TextPicker("联系人分组", group, groups) { group = it } },
                actions = { TextAction("管理分组", {}) },
                navigation = { TextTabs(listOf("list" to "列表", "groups" to "分组"), tab) { tab = it } },
                toolbar = if (tab == "list") { { TextAction("新增联系人", {}) } } else null,
            )
        }
        val scope = trigger().assertIsDisplayed()
        val action = app.onNodeWithText("管理分组").assertIsDisplayed()
        val tabs = app.onNodeWithText("分组").assertIsDisplayed()
        val before = tabs.getBoundsInRoot().top
        val first = scope.getBoundsInRoot()
        check(scope.getBoundsInRoot().right <= action.getBoundsInRoot().left)
        check(scope.getBoundsInRoot().bottom <= before)
        app.onNodeWithText("返回").assertIsDisplayed()
        app.onNodeWithText("我").assertIsDisplayed()
        app.onNodeWithText("新增联系人").assertIsDisplayed()
        scope.performClick()
        option("团队成员").assertTextContains("默认组").assertIsSelected()
        option("所有成员").performClick()
        trigger().assertTextContains("所有成员")
        val middle = scope.getBoundsInRoot()
        tabs.performClick()
        app.onNodeWithText("新增联系人").assertDoesNotExist()
        app.onAllNodesWithContentDescription("联系人分组").assertCountEquals(1)
        check(kotlin.math.abs((tabs.getBoundsInRoot().top - before).value) < 1f) { "$first / $middle / ${scope.getBoundsInRoot()} nav $before -> ${tabs.getBoundsInRoot().top}" }
    }

    @Test fun rtlAndDisabledGroupFollowPhysicalDirectionWithoutReplayingExternalValues() {
        var enabled by mutableStateOf(true)
        var choice by mutableIntStateOf(1)
        val changes = mutableListOf<Int>()
        display(540, 1f) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Choice("联系人分组", listOf(ChoiceOption(1, "甲"), ChoiceOption(2, "乙"), ChoiceOption(3, "丙")),
                    choice, enabled = enabled) { changes += it; choice = it }
            }
        }
        key(KeyEvent.KEYCODE_TAB)
        option("甲").performSemanticsAction(SemanticsActions.RequestFocus)
        option("甲").performKeyInput { pressKey(Key.DirectionLeft) }
        option("乙").assertIsSelected().assertIsFocused()
        app.runOnIdle { choice = 3 }
        option("丙").assertIsSelected()
        option("乙").assertIsFocused().assertIsNotSelected()
        app.runOnIdle { enabled = false }
        option("甲").assertIsNotEnabled().performTouchInput { click() }
        app.runOnIdle { assertEquals(3, choice); assertEquals(listOf(2), changes) }
    }

    @Test fun resizingAnOpenPickerKeepsItsSelectionAndKeyboardDestination() {
        var width by mutableStateOf(130.dp)
        display(600, 1f) {
            Choice("联系人分组", listOf(ChoiceOption(1, "团队成员"), ChoiceOption(2, "所有成员")),
                2, Modifier.width(width)) { error("Dismissal must not submit a value") }
        }
        key(KeyEvent.KEYCODE_TAB)
        trigger().performSemanticsAction(SemanticsActions.RequestFocus)
        trigger().performKeyInput { pressKey(Key.Enter) }
        option("所有成员").assertIsSelected()
        app.runOnIdle { width = 480.dp }
        app.onNodeWithText("联系人分组").assertIsDisplayed()
        key(KeyEvent.KEYCODE_BACK)
        trigger().assertDoesNotExist()
        option("所有成员").assertIsSelected().assertIsFocused()
    }


    @Test fun filtersScrollToTheSelectedItemAndIndependentOptionsDoNotDeselectEachOther() {
        val items = (1..8).map { it to "分组 $it" }
        var selected by mutableIntStateOf(8)
        val checked = mutableStateListOf(1)
        display(240, 2f) {
            Column {
                TextFilter("分组", items, selected) { selected = it }
                MultiChoice(listOf(1 to "收藏", 2 to "置顶"), { it in checked }) {
                    if (!checked.remove(it)) checked.add(it)
                }
            }
        }
        option("分组 8").assertIsDisplayed().assertIsSelected()
        app.runOnIdle { selected = 1 }
        option("分组 1").assertIsDisplayed().assertIsSelected()
        app.onNodeWithText("置顶").performClick().assertIsOn()
        app.onNodeWithText("收藏").assertIsOn()
    }

    @Test fun pickerSearchesTheHiddenNoteAndOffersManagementWithoutCommittingAValue() {
        var managed = 0
        display(240, 2f) {
            TextPicker("选择分组", 1, listOf(ChoiceOption(1, "团队成员", "编辑工作室"), ChoiceOption(2, "校友", "协会")),
                search = PickerSearch("搜索分组", "无匹配"), action = MenuCommand("管理分组") { managed++ }) {
                error("Opening management must not change the selected group")
            }
        }
        val button = app.onNodeWithContentDescription("选择分组")
        button.assertTextContains("团队成员").performClick()
        app.onNodeWithContentDescription("搜索分组").performTextInput("协会")
        option("校友").assertTextContains("协会").assertIsNotSelected()
        app.onNodeWithText("管理分组").performClick()
        button.assertTextContains("团队成员")
        app.onNodeWithText("编辑工作室").assertDoesNotExist()
        app.runOnIdle { assertEquals(1, managed) }
    }

    @Test fun generatedOutlinesRenderInsideRowsWithoutDuplicatingTheLabel() {
        display(420, 1f) {
            Column {
                KeyRow(null, "外观", leading = { LineIcon("SunMoon", Modifier.testTag("leading")) }) {}
                FlowRow {
                    LinenIcons.paths.keys.forEach { LineIcon(it, Modifier.testTag(it), size = 28.dp) }
                }
            }
        }
        val symbol = app.onNodeWithTag("leading", useUnmergedTree = true)
            .assertHeightIsEqualTo(18.dp).assertWidthIsEqualTo(18.dp)
        val semantics = symbol.fetchSemanticsNode().config
        check(SemanticsProperties.ContentDescription !in semantics && SemanticsProperties.Text !in semantics)
        app.onNodeWithText("外观").assertHasClickAction()
        val colour = LightColors.onSurfaceVariant.toArgb()
        for (id in LinenIcons.paths.keys + "leading") {
            val pixels = app.onNodeWithTag(id, useUnmergedTree = true).captureToImage().toPixelMap()
            check((0 until pixels.width).any { x ->
                (0 until pixels.height).any { y -> pixels[x, y].toArgb() == colour }
            }) { "No visible stroke for $id" }
        }
    }
}
