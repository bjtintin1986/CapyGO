package com.capy.android

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private val noop = object : UiActions {
        override fun sendCode(email: String) {}
        override fun verifyCode(code: String) {}
        override fun loginWithKey(key: String) {}
        override fun logout() {}
        override fun refreshAll() {}
        override fun refreshThreads() {}
        override fun selectProject(id: String) {}
        override fun openThread(id: String) {}
        override fun closeThread() {}
        override fun refreshThread() {}
        override fun sendMessage(text: String) {}
        override fun interrupt() {}
        override fun rename(title: String) {}
        override fun createThread(projectId: String, modelId: String?, text: String, onCreated: (String) -> Unit) {}
        override fun clearCreateError() {}
    }

    @Test
    fun loginScreen() {
        val state = UiState(email = "18401888876@163.com", codeSent = true)
        paparazzi.snapshot {
            CapyTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LoginScreen(state, noop)
                }
            }
        }
    }

    @Test
    fun homeScreen() {
        val state = UiState(
            apiKey = "capy_demo",
            projects = listOf(
                Project("project_1", "POJI", "POJI"),
                Project("project_2", "CAPY", "capy.ai")
            ),
            selectedProjectId = "project_1",
            threads = listOf(
                ThreadItem(
                    id = "jam_01MB47TKSAZE0FQSW5N0VV5EZM",
                    title = "开发 Capy 安卓应用（续）",
                    status = "idle",
                    updatedAt = "2026-12-30T20:10:00Z",
                    createdAt = "2026-12-30T19:46:00Z",
                    archived = false,
                    projectId = "project_1"
                ),
                ThreadItem(
                    id = "jam_01MB47TKZBTR1V3ZYXB5P8S9Q7",
                    title = "PVE 服务器（续）",
                    status = "working",
                    updatedAt = "2026-12-30T20:18:00Z",
                    createdAt = "2026-12-30T19:46:00Z",
                    archived = false,
                    projectId = "project_1"
                ),
                ThreadItem(
                    id = "jam_01MB3YK6EPDZ9JH8DQY7EYYZGQ",
                    title = "启渊 pojia · 天翼云电脑189 迁移交接",
                    status = "waiting",
                    updatedAt = "2026-12-30T18:30:00Z",
                    createdAt = "2026-12-30T17:00:00Z",
                    archived = false,
                    projectId = "project_1"
                )
            )
        )
        paparazzi.snapshot {
            CapyTheme { HomeScreen(state, noop, autoRefresh = false) }
        }
    }

    @Test
    fun threadScreen() {
        val thread = ThreadItem(
            id = "jam_01MB47TKSAZE0FQSW5N0VV5EZM",
            title = "开发 Capy 安卓应用（续）",
            status = "working",
            updatedAt = "2026-12-30T20:18:00Z",
            createdAt = "2026-12-30T19:46:00Z",
            archived = false,
            projectId = "project_1"
        )
        val state = UiState(
            apiKey = "capy_demo",
            openThreadId = thread.id,
            thread = thread,
            messages = listOf(
                MessageItem("m1", "user", "帮我美化一下安卓 App 的界面", null, null, "2026-12-30T20:10:00Z"),
                MessageItem("m2", "assistant", "好的，我已经更新了配色、卡片和消息气泡样式。", "Capy", null, "2026-12-30T20:10:05Z"),
                MessageItem("m3", "tool", "正在编译 CapyAndroid…", null, "bash", "2026-12-30T20:10:12Z"),
                MessageItem("m4", "assistant", "构建完成，新版 APK 已生成。", "Capy", null, "2026-12-30T20:11:00Z")
            )
        )
        paparazzi.snapshot {
            CapyTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ThreadScreen(state, noop, autoRefresh = false)
                }
            }
        }
    }
}
