package com.capy.android

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val apiKey: String? = null,
    val email: String = "",
    val loginBusy: Boolean = false,
    val loginError: String? = null,
    val codeSent: Boolean = false,
    val projects: List<Project> = emptyList(),
    val selectedProjectId: String? = null,
    val threads: List<ThreadItem> = emptyList(),
    val homeLoading: Boolean = false,
    val homeError: String? = null,
    val models: List<ModelItem> = emptyList(),
    val openThreadId: String? = null,
    val thread: ThreadItem? = null,
    val messages: List<MessageItem> = emptyList(),
    val threadLoading: Boolean = false,
    val threadError: String? = null,
    val sending: Boolean = false,
    val createBusy: Boolean = false,
    val createError: String? = null
)

interface UiActions {
    fun sendCode(email: String)
    fun verifyCode(code: String)
    fun loginWithKey(key: String)
    fun logout()
    fun refreshAll()
    fun refreshThreads()
    fun selectProject(id: String)
    fun openThread(id: String)
    fun closeThread()
    fun refreshThread()
    fun sendMessage(text: String)
    fun interrupt()
    fun rename(title: String)
    fun createThread(projectId: String, modelId: String?, text: String, onCreated: (String) -> Unit)
    fun clearCreateError()
}

class AppViewModel(app: Application) : AndroidViewModel(app), UiActions {
    private val prefs = Prefs(app)
    private val _state = MutableStateFlow(UiState(apiKey = prefs.apiKey, email = prefs.email))
    val state = _state.asStateFlow()

    private var refreshingThreads = false
    private var refreshingThread = false
    private var messageInitialized = false
    private var messageBoundary: String? = null

    init {
        if (prefs.apiKey != null) {
            refreshAll()
        }
    }

    // ---------- Login ----------

    override fun sendCode(email: String) {
        if (email.isBlank()) {
            _state.update { it.copy(loginError = "请输入邮箱地址") }
            return
        }
        if (_state.value.loginBusy) return
        _state.update { it.copy(loginBusy = true, loginError = null, codeSent = false) }
        viewModelScope.launch {
            try {
                Api.sendEmailCode(email)
                prefs.email = email.trim()
                _state.update { it.copy(loginBusy = false, codeSent = true, email = email.trim()) }
            } catch (e: Exception) {
                _state.update { it.copy(loginBusy = false, loginError = e.message ?: "发送验证码失败") }
            }
        }
    }

    override fun verifyCode(code: String) {
        if (code.isBlank()) {
            _state.update { it.copy(loginError = "请输入验证码") }
            return
        }
        if (_state.value.loginBusy) return
        _state.update { it.copy(loginBusy = true, loginError = null) }
        viewModelScope.launch {
            try {
                val key = Api.verifyEmailCode(code)
                prefs.apiKey = key
                _state.update {
                    it.copy(
                        apiKey = key,
                        loginBusy = false,
                        loginError = null,
                        codeSent = false
                    )
                }
                refreshAll()
            } catch (e: Exception) {
                _state.update { it.copy(loginBusy = false, loginError = e.message ?: "验证失败") }
            }
        }
    }

    override fun loginWithKey(key: String) {
        val k = key.trim()
        if (k.isEmpty()) {
            _state.update { it.copy(loginError = "请输入 API Key") }
            return
        }
        if (_state.value.loginBusy) return
        _state.update { it.copy(loginBusy = true, loginError = null) }
        viewModelScope.launch {
            try {
                val projects = Api.getProjects(k)
                prefs.apiKey = k
                _state.update {
                    it.copy(
                        apiKey = k,
                        loginBusy = false,
                        loginError = null,
                        projects = projects,
                        selectedProjectId = pickProject(prefs.selectedProjectId, projects)
                    )
                }
                loadModels()
                loadThreads()
            } catch (e: Exception) {
                _state.update { it.copy(loginBusy = false, loginError = e.message ?: "API Key 无效") }
            }
        }
    }

    override fun logout() {
        prefs.apiKey = null
        _state.value = UiState(apiKey = null, email = prefs.email)
    }

    // ---------- Home ----------

    private fun pickProject(current: String?, projects: List<Project>): String? {
        if (projects.isEmpty()) return null
        return if (projects.any { it.id == current }) current else projects.first().id
    }

    override fun refreshAll() {
        val key = _state.value.apiKey ?: return
        _state.update { it.copy(homeLoading = true, homeError = null) }
        viewModelScope.launch {
            try {
                val projects = Api.getProjects(key)
                val selected = pickProject(prefs.selectedProjectId, projects)
                _state.update {
                    it.copy(
                        projects = projects,
                        selectedProjectId = selected,
                        homeLoading = false,
                        homeError = null
                    )
                }
                loadModels()
                if (selected != null) {
                    loadThreads()
                } else {
                    _state.update { it.copy(threads = emptyList()) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(homeLoading = false, homeError = e.message ?: "加载失败") }
            }
        }
    }

    private fun loadModels() {
        val key = _state.value.apiKey ?: return
        viewModelScope.launch {
            try {
                val models = Api.getModels(key)
                _state.update { it.copy(models = models) }
            } catch (_: Exception) {
            }
        }
    }

    override fun selectProject(id: String) {
        if (id == _state.value.selectedProjectId) return
        prefs.selectedProjectId = id
        _state.update { it.copy(selectedProjectId = id, threads = emptyList(), homeError = null) }
        loadThreads()
    }

    fun loadThreads() {
        val key = _state.value.apiKey ?: return
        val projectId = _state.value.selectedProjectId ?: return
        if (refreshingThreads) return
        refreshingThreads = true
        _state.update { it.copy(homeLoading = it.threads.isEmpty()) }
        viewModelScope.launch {
            try {
                val list = Api.getThreads(key, projectId)
                if (_state.value.selectedProjectId == projectId) {
                    _state.update { it.copy(threads = list, homeError = null, homeLoading = false) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(homeError = e.message ?: "加载会话失败", homeLoading = false) }
            } finally {
                refreshingThreads = false
            }
        }
    }

    override fun refreshThreads() {
        loadThreads()
    }

    // ---------- Thread ----------

    override fun openThread(id: String) {
        messageInitialized = false
        messageBoundary = null
        _state.update {
            it.copy(
                openThreadId = id,
                thread = it.threads.firstOrNull { t -> t.id == id },
                messages = emptyList(),
                threadLoading = true,
                threadError = null,
                sending = false
            )
        }
        refreshThread()
    }

    override fun closeThread() {
        messageInitialized = false
        messageBoundary = null
        _state.update {
            it.copy(
                openThreadId = null,
                thread = null,
                messages = emptyList(),
                threadLoading = false,
                threadError = null,
                sending = false
            )
        }
    }

    override fun refreshThread() {
        val key = _state.value.apiKey ?: return
        val id = _state.value.openThreadId ?: return
        if (refreshingThread) return
        refreshingThread = true
        viewModelScope.launch {
            try {
                val thread = try {
                    Api.getThread(key, id)
                } catch (_: Exception) {
                    _state.value.thread
                }
                var after = if (messageInitialized) messageBoundary else null
                var boundary: String? = null
                val newMessages = ArrayList<MessageItem>()
                var guard = 0
                while (guard < 200) {
                    guard++
                    val page = Api.getMessagePage(key, id, after)
                    newMessages.addAll(page.items)
                    if (page.cursor.isNullOrEmpty() || page.cursor == after) {
                        boundary = after
                        break
                    }
                    after = page.cursor
                    boundary = after
                }
                messageBoundary = boundary
                messageInitialized = true
                if (_state.value.openThreadId == id) {
                    val merged = LinkedHashMap<String, MessageItem>()
                    for (m in _state.value.messages) merged[m.id] = m
                    for (m in newMessages) merged[m.id] = m
                    val list = merged.values.toList().takeLast(400)
                    _state.update {
                        it.copy(
                            thread = thread,
                            messages = list,
                            threadLoading = false,
                            threadError = null
                        )
                    }
                }
            } catch (e: Exception) {
                if (_state.value.openThreadId == id && _state.value.messages.isEmpty()) {
                    _state.update {
                        it.copy(
                            threadLoading = false,
                            threadError = e.message ?: "加载会话失败"
                        )
                    }
                }
            } finally {
                refreshingThread = false
            }
        }
    }

    override fun sendMessage(text: String) {
        val key = _state.value.apiKey ?: return
        val id = _state.value.openThreadId ?: return
        if (text.isBlank() || _state.value.sending) return
        _state.update { it.copy(sending = true, threadError = null) }
        viewModelScope.launch {
            try {
                Api.sendMessage(key, id, text.trim())
                _state.update { it.copy(sending = false) }
                refreshThread()
            } catch (e: Exception) {
                _state.update { it.copy(sending = false, threadError = e.message ?: "发送失败") }
            }
        }
    }

    override fun interrupt() {
        val key = _state.value.apiKey ?: return
        val id = _state.value.openThreadId ?: return
        viewModelScope.launch {
            try {
                Api.interruptThread(key, id)
                refreshThread()
            } catch (e: Exception) {
                _state.update { it.copy(threadError = e.message ?: "打断失败") }
            }
        }
    }

    override fun rename(title: String) {
        val key = _state.value.apiKey ?: return
        val id = _state.value.openThreadId ?: return
        val t = title.trim()
        if (t.isEmpty()) return
        viewModelScope.launch {
            try {
                Api.renameThread(key, id, t)
                refreshThread()
            } catch (e: Exception) {
                _state.update { it.copy(threadError = e.message ?: "重命名失败") }
            }
        }
    }

    override fun createThread(projectId: String, modelId: String?, text: String, onCreated: (String) -> Unit) {
        val key = _state.value.apiKey ?: return
        if (text.isBlank() || _state.value.createBusy) return
        _state.update { it.copy(createBusy = true, createError = null) }
        viewModelScope.launch {
            try {
                val created = Api.createThread(key, projectId, text.trim(), modelId)
                _state.update { it.copy(createBusy = false, createError = null) }
                onCreated(created.id)
                openThread(created.id)
                loadThreads()
            } catch (e: Exception) {
                _state.update { it.copy(createBusy = false, createError = e.message ?: "创建失败") }
            }
        }
    }

    override fun clearCreateError() {
        _state.update { it.copy(createError = null) }
    }
}
