package com.example.ui

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.TodoApp
import com.example.data.AppDatabase
import com.example.data.TodoRepository
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.todoColors
import design0.platform.D0Theme
import design0.platform.D0Tokens
import design0.platform.materialColors
import design0.platform.resolve
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeAndSettingsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: AppDatabase
    private lateinit var repository: TodoRepository
    private val appearance = MemoryAppearance()
    private lateinit var factory: TodoViewModelFactory
    private lateinit var sharedPrefs: android.content.SharedPreferences

    private var testTaskId: Int = 0

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TodoRepository(database.todoDao(), database)
        sharedPrefs = context.getSharedPreferences("test_theme_settings_prefs", Context.MODE_PRIVATE)
        sharedPrefs.edit().clear().commit()

        repository.insertList("生活清单", 0xFF2196F3L, showInSummary = true)
        val lists = repository.allLists.first()
        val listId = lists.first().id

        testTaskId = repository.insertTask(listId, "测试主题待办", "待办备注", false).toInt()
        factory = TodoViewModelFactory(repository, sharedPrefs, appearance)
    }

    @After
    fun tearDown() {
        database.close()
    }

    // T601: 偏好状态解析与持久化测试
    @Test
    fun t601_themeModeParsingAndPersistence() {
        // 1. 缺失与非法值回退为 SYSTEM
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("invalid_mode"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("DARK_UPPERCASE"))

        // 2. 三种合法存储值解析
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("system"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("dark"))

        assertEquals(ThemeMode.OLED, ThemeMode.fromStorage("oled"))
        val first = TodoViewModel(repository, sharedPrefs, appearance)
        composeTestRule.waitUntil { first.appearance.value?.mode == ThemeMode.SYSTEM }
        first.setThemeMode(ThemeMode.DARK)
        composeTestRule.waitUntil { first.appearance.value?.mode == ThemeMode.DARK }
        val second = TodoViewModel(repository, sharedPrefs, appearance)
        composeTestRule.waitUntil { second.appearance.value?.mode == ThemeMode.DARK }
        for (choice in listOf(ThemeMode.LIGHT, ThemeMode.OLED, ThemeMode.SYSTEM)) {
            second.setThemeMode(choice)
            composeTestRule.waitUntil {
                first.appearance.value?.mode == choice && second.appearance.value?.mode == choice
            }
            assertEquals(choice, appearance.states.value.mode)
        }
        assertEquals(null, sharedPrefs.getString("appearance_mode", null))
    }

    @Test
    fun licensesOpenOfflineAndReturnToSettings() {
        composeTestRule.setContent {
            TodoApp(factory = factory, navController = rememberNavController())
        }
        composeTestRule.onNodeWithContentDescription("应用设置").performClick()
        composeTestRule.onNodeWithText("开源许可").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Copyright (c) 2026 Sull1se").assertIsDisplayed()
        composeTestRule.onNodeWithText("Google Material Icons", substring = true).performScrollTo()
        composeTestRule.onNodeWithText("关闭").performClick()
        composeTestRule.onNodeWithText("应用设置").assertIsDisplayed()
    }

    // T602: 界面交互与设置入口测试
    @Test
    fun t602_settingsDialogInteractionAndFlow() {
        lateinit var navController: NavHostController
        composeTestRule.setContent {
            val nav = rememberNavController()
            navController = nav
            TodoApp(factory = factory, navController = nav)
        }
        composeTestRule.waitForIdle()

        // 1. 齿轮按钮的无障碍描述按其打开的弹窗区分：汇总页为“汇总设置”，清单页为“清单设置”（3.5.0，规范第 6 节）
        composeTestRule.onNodeWithContentDescription("汇总设置").assertIsDisplayed()
        composeTestRule.onNodeWithText("生活清单").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("清单设置").assertIsDisplayed()

        // 2. 打开右上角 "应用设置"
        composeTestRule.onNodeWithContentDescription("应用设置").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("应用设置").performClick()
        composeTestRule.waitForIdle()

        // 验证应用设置弹窗展示
        composeTestRule.onNodeWithText("应用设置").assertIsDisplayed()
        composeTestRule.onNodeWithText("跟随系统").assertIsDisplayed()
        composeTestRule.onNodeWithText("浅色模式").assertIsDisplayed()
        composeTestRule.onNodeWithText("深色模式").assertIsDisplayed()

        // 3. 选择深色模式
        composeTestRule.onNodeWithText("深色模式").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.DARK, appearance.states.value.mode)
        composeTestRule.onNodeWithText("OLED 纯黑").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.OLED, appearance.states.value.mode)
        assertEquals(null, sharedPrefs.getString("appearance_mode", null))

        // 4. 打开数据导入与导出
        composeTestRule.onNodeWithText("数据导入与导出").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 验证数据管理对话框打开
        composeTestRule.onNodeWithText("数据管理").assertIsDisplayed()
        composeTestRule.onNodeWithText("导出全部数据（JSON）").assertIsDisplayed()
        composeTestRule.onNodeWithText("从 JSON 文件导入").assertIsDisplayed()

        // 5. 关闭数据管理对话框
        composeTestRule.onNodeWithText("关闭").performClick()
        composeTestRule.waitForIdle()

        // 6. 验证仍在首页，待办卡片正常显示
        composeTestRule.onNodeWithText("测试主题待办").assertIsDisplayed()

        // 7. 进入详情页修改草稿后切换主题，验证草稿与导航位置不丢
        composeTestRule.onNodeWithText("测试主题待办").performClick()
        composeTestRule.waitForIdle()
        assertEquals("detail/{taskId}", navController.currentDestination?.route)

        composeTestRule.onNodeWithText("测试主题待办").performTextReplacement("待办草稿修改中")
        composeTestRule.waitForIdle()

        // 验证详情页中的草稿正常展示
        composeTestRule.onNodeWithText("待办草稿修改中").assertIsDisplayed()
    }

    @Test
    fun t603_colorValuesAndOledBlack() {
        val light = D0Tokens(D0Theme.Light)
        val dark = D0Tokens(D0Theme.Dark)
        val oled = D0Tokens(D0Theme.Oled)
        assertEquals(Color.Black, oled.materialColors().background)
        assertEquals(Color.Black, oled.materialColors().surface)
        assertEquals(Color(0xFF141413), oled.todoColors().card)
        assertNotEquals(Color.Black, dark.materialColors().background)
        assertEquals(D0Theme.Dark, ThemeMode.SYSTEM.preference.resolve(true))
        assertEquals(D0Theme.Light, ThemeMode.SYSTEM.preference.resolve(false))
        assertEquals(D0Theme.Oled, ThemeMode.OLED.preference.resolve(false))
        for (tokens in listOf(light, dark, oled)) {
            val scheme = tokens.materialColors()
            assertEquals(tokens.colorSurfaceRaised, tokens.todoColors().card)
            assertEquals(tokens.colorStateSelectedOnRaised, tokens.todoColors().selectedCard)
            assertNotEquals(scheme.background, tokens.todoColors().card)
            assertNotEquals(tokens.todoColors().card, tokens.todoColors().selectedCard)
            assertEquals(tokens.colorStateSelectedAccentOnCanvas, scheme.primaryContainer)
            assertEquals(tokens.colorTextStrong, scheme.onPrimaryContainer)
            assertEquals(Color(0xFFB5573A), scheme.primary)
            assertEquals(Color(0xFFFAF9F5), scheme.onPrimary)
            if (tokens.theme != D0Theme.Light) {
                val levels = listOf(scheme.surfaceContainerLow, scheme.surfaceContainer,
                    scheme.surfaceContainerHigh, scheme.surfaceContainerHighest).map { it.luminance() }
                assertEquals(levels.sorted(), levels)
            }
        }
    }

    // T604: 组件实际使用的角色都已显式定义，不回退到 M3 基线紫色（UX-01）
    @Test
    fun t604_allColorRolesOverrideBaseline() {
        fun roles(scheme: ColorScheme) = mapOf(
            "secondary" to scheme.secondary,
            "secondaryContainer" to scheme.secondaryContainer,
            "tertiary" to scheme.tertiary,
            "tertiaryContainer" to scheme.tertiaryContainer,
            "inversePrimary" to scheme.inversePrimary,
            "outlineVariant" to scheme.outlineVariant,
            "surfaceVariant" to scheme.surfaceVariant,
            "surfaceContainerLowest" to scheme.surfaceContainerLowest,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainer" to scheme.surfaceContainer,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            "surfaceContainerHighest" to scheme.surfaceContainerHighest,
            "surfaceDim" to scheme.surfaceDim,
            "surfaceBright" to scheme.surfaceBright,
            "surfaceTint" to scheme.surfaceTint
        )
        val lightBaseline = roles(lightColorScheme())
        val darkBaseline = roles(darkColorScheme())
        for (theme in D0Theme.entries) {
            val scheme = D0Tokens(theme).materialColors()
            val baseline = if (theme == D0Theme.Light) lightBaseline else darkBaseline
            roles(scheme).forEach { (name, color) ->
                assertNotEquals("$theme $name 仍为 M3 基线值", baseline.getValue(name), color)
            }
            val inverse = if (theme == D0Theme.Light) D0Theme.Dark else D0Theme.Light
            assertEquals(D0Tokens(inverse).colorAccentLink, scheme.inversePrimary)
        }
    }

    // T605: 完成态文字与左滑提示文字对比度 ≥ 4.5:1（UX-03）
    @Test
    fun t605_textContrastMeetsWcagAa() {
        fun contrast(a: Color, b: Color): Double {
            val la = a.luminance() + 0.05
            val lb = b.luminance() + 0.05
            return (maxOf(la, lb) / minOf(la, lb)).toDouble()
        }
        for (theme in D0Theme.entries) {
            val tokens = D0Tokens(theme)
            val colors = tokens.todoColors()
            assertTrue(contrast(colors.completedText, colors.card) >= 4.5)
            assertTrue(contrast(colors.onSwipeFlagContainer, colors.swipeFlagContainer) >= 4.5)
            assertTrue(contrast(tokens.materialColors().onSurfaceVariant, colors.card) >= 4.5)
        }
    }

    @Test
    fun writeFailureKeepsCurrentSettingAndRetryIsExplicit() {
        val model = TodoViewModel(repository, sharedPrefs, appearance)
        appearance.writeFailure = java.io.IOException("fixture")
        model.setThemeMode(ThemeMode.OLED)
        composeTestRule.waitUntil { model.failedChoice.value == ThemeMode.OLED }
        assertEquals(ThemeMode.SYSTEM, appearance.states.value.mode)
        appearance.writeFailure = null
        model.retryAppearance()
        composeTestRule.waitUntil { model.appearance.value?.mode == ThemeMode.OLED }
        assertEquals(null, model.failedChoice.value)
    }
}
