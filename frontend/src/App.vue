<script setup>
import { computed, onMounted, ref } from 'vue'
import ModelSettings from './ModelSettings.vue'
import { BookOpen, BrainCircuit, Check, ChevronDown, CircleHelp, Clock3, CloudUpload, FileText, GraduationCap, Layers3, LoaderCircle, MessageSquareText, Plus, RefreshCw, Send, Settings, Sparkles, Trash2, WifiOff, X } from 'lucide-vue-next'

const page = ref('practice')
const documents = ref([])
const conversations = ref([])
const messages = ref([])
const dashboard = ref({})
const health = ref(null)
const currentId = ref(null)
const question = ref('')
const answer = ref('')
const busy = ref(false)
const uploading = ref(false)
const loading = ref(true)
const notice = ref('')
const error = ref('')
const fileInput = ref(null)
const mcpOpen = ref(false)
const mcpLoading = ref(false)
const mcpKeyword = ref('')
const mcpQuestions = ref([])
const mcpMessage = ref('')
const examples = ['说说 HashMap 的底层原理。', 'Spring Boot 的自动配置是如何实现的？', '如何解决缓存与数据库的数据一致性问题？']

async function api(path, options = {}) {
  const response = await fetch(`/api${path}`, options)
  const text = await response.text()
  let body
  try { body = text ? JSON.parse(text) : null } catch { throw new Error('服务返回了无法识别的数据，请检查后端服务。') }
  if (!response.ok) throw new Error(body?.message || `请求失败（${response.status}）`)
  return body
}
function showError(e) { error.value = e?.message === 'Failed to fetch' ? '无法连接后端，请确认服务已启动。' : (e?.message || '操作失败，请稍后重试。'); notice.value = '' }
function clearMessages() { error.value = ''; notice.value = '' }
async function refresh() {
  try {
    const [docs, sessions, stats, status] = await Promise.all([api('/documents'), api('/conversations'), api('/dashboard'), api('/health')])
    documents.value = Array.isArray(docs) ? docs : []
    conversations.value = Array.isArray(sessions) ? sessions : []
    dashboard.value = stats || {}
    health.value = status
  } catch (e) { showError(e); health.value = null } finally { loading.value = false }
}
async function selectConversation(id) {
  clearMessages()
  try { messages.value = await api(`/conversations/${id}/messages`); currentId.value = id; page.value = 'practice' } catch (e) { showError(e) }
}
function newPractice() { currentId.value = null; messages.value = []; question.value = ''; answer.value = ''; page.value = 'practice'; clearMessages() }
async function submitPractice() {
  if (!question.value.trim() || !answer.value.trim() || busy.value || promptLength.value > 4000) return
  clearMessages(); busy.value = true
  try {
    if (!currentId.value) {
      const session = await api('/conversations', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: '{}' })
      currentId.value = session.id
    }
    const prompt = `面试官问题：${question.value.trim()}\n我的回答：${answer.value.trim()}\n请结合知识库资料点评我的回答，指出正确之处、不足并给出可操作的改进建议。资料不足时请明确说明。`
    await api('/chat', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ conversationId: currentId.value, question: prompt, searchQuery: question.value.trim() }) })
    messages.value = await api(`/conversations/${currentId.value}/messages`)
    answer.value = ''
    await refresh()
  } catch (e) { showError(e) } finally { busy.value = false }
}
async function fetchMcpQuestions() {
  mcpOpen.value = true; mcpLoading.value = true; mcpMessage.value = ''; mcpQuestions.value = []
  try {
    const result = await api(`/mcp/questions?keyword=${encodeURIComponent(mcpKeyword.value.trim())}`)
    mcpQuestions.value = Array.isArray(result?.questions) ? result.questions : []
    mcpMessage.value = result?.message || (mcpQuestions.value.length ? '' : '没有找到符合条件的题目。')
  } catch (e) { mcpMessage.value = e?.message || '无法获取 MCP 题目，请检查服务配置。' } finally { mcpLoading.value = false }
}
function chooseMcpQuestion(item) { question.value = item.question; mcpOpen.value = false }
async function upload(event) {
  const file = event.target.files?.[0]
  if (!file) return
  clearMessages(); uploading.value = true
  try {
    const data = new FormData(); data.append('file', file)
    await api('/documents', { method: 'POST', body: data })
    notice.value = `“${file.name}”已加入资料库。`; await refresh()
  } catch (e) { showError(e) } finally { uploading.value = false; event.target.value = '' }
}
async function removeDocument(doc) {
  if (!window.confirm(`确定删除资料“${doc.name}”吗？`)) return
  clearMessages()
  try { await api(`/documents/${doc.id}`, { method: 'DELETE' }); notice.value = '资料已删除。'; await refresh() } catch (e) { showError(e) }
}
function formatTime(value) { if (!value) return '—'; const date = new Date(value); return Number.isNaN(date.getTime()) ? String(value).replace('T', ' ').slice(0, 16) : date.toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) }
function formatSize(value) { const n = Number(value || 0); return n < 1024 ? `${n} B` : n < 1024 * 1024 ? `${(n / 1024).toFixed(1)} KB` : `${(n / 1024 / 1024).toFixed(1)} MB` }
function roleName(role) { return ['user', 'USER'].includes(role) ? '我的回答' : '练习反馈' }
function isUser(role) { return ['user', 'USER'].includes(role) }
const modeLabel = computed(() => health.value?.mode || dashboard.value?.mode || '未知')
const redisLabel = computed(() => health.value?.redis ?? dashboard.value?.redis ?? '未知')
const recent = computed(() => conversations.value.slice(0, 6))
const promptLength = computed(() => ('面试官问题：' + question.value.trim() + '\n我的回答：' + answer.value.trim() + '\n请结合知识库资料点评我的回答，指出正确之处、不足并给出可操作的改进建议。资料不足时请明确说明。').length)
onMounted(refresh)
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand"><div class="brand-icon"><GraduationCap :size="22" /></div><div><strong>面试研习室</strong><span>INTERVIEW LAB</span></div></div>
      <div class="side-label">工作台</div>
      <nav class="nav-list" aria-label="主导航">
        <button :class="{ active: page === 'practice' }" @click="page = 'practice'"><MessageSquareText :size="19" />模拟面试</button>
        <button :class="{ active: page === 'library' }" @click="page = 'library'"><BookOpen :size="19" />面试资料<span class="nav-count">{{ documents.length }}</span></button>
        <button :class="{ active: page === 'history' }" @click="page = 'history'"><Clock3 :size="19" />练习记录</button>
        <button :class="{ active: page === 'settings' }" @click="page = 'settings'"><Settings :size="19" />模型设置</button>
      </nav>
      <div class="side-label recent-heading">最近练习 <button title="新建练习" @click="newPractice"><Plus :size="17" /></button></div>
      <div class="recent-list"><button v-for="item in recent" :key="item.id" :class="{ selected: currentId === item.id }" @click="selectConversation(item.id)"><MessageSquareText :size="15" /><span>{{ item.title || '未命名练习' }}</span></button><p v-if="!recent.length">还没有练习记录</p></div>
      <div class="side-bottom"><div class="side-note-icon"><Sparkles :size="17" /></div><div><strong>让每次练习都有收获</strong><p>基于资料，复盘回答。</p></div></div>
    </aside>
    <main class="main-area">
      <header class="topbar"><div class="breadcrumb">工作台 <span>/</span> <strong>{{ page === 'practice' ? '模拟面试' : page === 'library' ? '面试资料' : page === 'settings' ? '模型设置' : '练习记录' }}</strong></div><div class="top-actions"><span class="connection" :class="{ offline: !health }"><i></i>{{ health ? '服务已连接' : '服务未连接' }}</span><button class="icon-button" title="刷新数据" @click="refresh"><RefreshCw :size="17" /></button></div></header>
      <div class="mobile-nav"><button @click="page = 'practice'" :class="{active:page==='practice'}">模拟面试</button><button @click="page = 'library'" :class="{active:page==='library'}">面试资料</button><button @click="page = 'history'" :class="{active:page==='history'}">练习记录</button><button @click="page = 'settings'" :class="{active:page==='settings'}">模型设置</button></div>
      <div class="content">
        <div v-if="error" class="alert error"><WifiOff :size="18" /><span>{{ error }}</span><button aria-label="关闭" @click="error = ''"><X :size="16" /></button></div>
        <div v-if="notice" class="alert success"><Check :size="18" /><span>{{ notice }}</span><button aria-label="关闭" @click="notice = ''"><X :size="16" /></button></div>
        <template v-if="page === 'practice'">
          <section class="page-heading"><div><div class="eyebrow"><Sparkles :size="15" /> YOUR PRACTICE SPACE</div><h1>把每一次回答，变成进步</h1><p>输入一道面试题和你的回答，结合自己的资料复盘知识。</p></div><button class="button secondary" @click="newPractice"><Plus :size="17" />新建练习</button></section>
          <div class="stats-grid"><div class="stat-card"><span class="stat-icon blue"><BookOpen :size="20" /></span><div><span>已收录资料</span><strong>{{ dashboard.documents ?? '—' }} <small>份</small></strong></div></div><div class="stat-card"><span class="stat-icon violet"><Layers3 :size="20" /></span><div><span>知识片段</span><strong>{{ dashboard.chunks ?? '—' }} <small>条</small></strong></div></div><div class="stat-card"><span class="stat-icon mint"><MessageSquareText :size="20" /></span><div><span>练习会话</span><strong>{{ dashboard.conversations ?? '—' }} <small>次</small></strong></div></div></div>
          <div class="practice-grid"><div class="practice-main">
            <div class="card exercise-card"><div class="card-heading"><div><div class="section-kicker">PRACTICE</div><h2>开始你的练习</h2><p>先写下问题，再用自己的语言作答。</p></div><span class="step-badge"><BrainCircuit :size="16" /> 自主练习</span></div>
              <form @submit.prevent="submitPractice"><label for="question">面试问题</label><input id="question" v-model="question" maxlength="2000" placeholder="例如：说说你对 Spring 事务的理解" /><div class="suggestions"><span>试试这些：</span><button v-for="example in examples" :key="example" type="button" @click="question = example">{{ example }}</button></div><div class="mcp-area"><button type="button" class="mcp-toggle" @click="mcpOpen = !mcpOpen"><Sparkles :size="15" />从 MCP 题库选题</button><div v-if="mcpOpen" class="mcp-panel"><p>按关键词查询已连接的 MCP 题库，选中题目后可直接作答。</p><div class="mcp-search"><input v-model="mcpKeyword" placeholder="关键词，例如 Redis（可留空）" maxlength="100" @keydown.enter.prevent="fetchMcpQuestions" /><button type="button" class="button secondary" :disabled="mcpLoading" @click="fetchMcpQuestions">{{ mcpLoading ? '查询中' : '查询题目' }}</button></div><p v-if="mcpMessage" class="mcp-message">{{ mcpMessage }}</p><button v-for="item in mcpQuestions" :key="item.id" type="button" class="mcp-question" @click="chooseMcpQuestion(item)"><span>{{ item.question }}</span><small>{{ item.topic }}</small></button></div></div><label for="answer">你的回答</label><textarea id="answer" v-model="answer" rows="6" maxlength="12000" placeholder="像真实面试一样，写下你的思路和答案……"></textarea><p v-if="promptLength > 4000" class="length-error">问题和回答合计过长，请精简后再提交（含提示文字最多 4000 字符）。</p><div class="form-bottom"><span>先思考，再回答。表达不完美也没关系。</span><button class="button primary" :disabled="!question.trim() || !answer.trim() || busy || promptLength > 4000"><LoaderCircle v-if="busy" class="spin" :size="17" /><Send v-else :size="17" />{{ busy ? '正在处理' : '提交练习' }}</button></div></form>
            </div>
            <section v-if="currentId" class="card response-card"><div class="response-heading"><div><div class="section-kicker">REVIEW</div><h2>本次练习记录</h2></div><span class="subtle">{{ messages.length }} 条消息</span></div><div v-if="!messages.length" class="empty-small">提交回答后，结果会显示在这里。</div><div v-for="message in messages" :key="message.id" class="message" :class="{ user: isUser(message.role) }"><div class="message-avatar"><component :is="isUser(message.role) ? GraduationCap : Sparkles" :size="17" /></div><div class="message-content"><div class="message-meta"><strong>{{ roleName(message.role) }}</strong><span>{{ formatTime(message.createdAt) }}</span></div><p class="message-text">{{ message.content }}</p><div v-if="message.sources?.length" class="sources"><div class="sources-title"><BookOpen :size="15" /> 参考资料</div><details v-for="(source, index) in message.sources" :key="index"><summary><span>{{ source.documentName || '知识库资料' }} · 片段 {{ source.chunk ?? index + 1 }}</span><ChevronDown :size="15" /></summary><p>{{ source.content }}</p></details></div></div></div></section>
          </div><aside class="practice-aside"><div class="card tips-card"><div class="small-icon"><Sparkles :size="20" /></div><h3>练习小贴士</h3><p>让回答更有条理，也让复盘更有价值。</p><div class="tip"><span>01</span><div><strong>先讲核心概念</strong><p>用一两句话交代是什么。</p></div></div><div class="tip"><span>02</span><div><strong>再解释原理</strong><p>说清关键流程与适用场景。</p></div></div><div class="tip"><span>03</span><div><strong>结合实际例子</strong><p>用你熟悉的项目说明理解。</p></div></div></div><div class="card status-card"><div class="status-title"><span>运行状态</span><CircleHelp :size="17" /></div><div><span>回答模式</span><strong>{{ modeLabel }}</strong></div><div><span>Redis</span><strong>{{ redisLabel }}</strong></div><p>未配置模型时为资料检索演示，不能视为 AI 点评。请以服务端实际配置为准。</p><button @click="page = 'settings'">配置 AI 模型 <span>›</span></button></div></aside></div>
        </template>
        <template v-else-if="page === 'library'"><section class="page-heading"><div><div class="eyebrow"><BookOpen :size="15" /> YOUR KNOWLEDGE</div><h1>面试资料库</h1><p>上传你的学习笔记，让练习反馈有据可依。</p></div><button class="button primary" :disabled="uploading" @click="fileInput?.click()"><LoaderCircle v-if="uploading" class="spin" :size="17" /><CloudUpload v-else :size="17" />{{ uploading ? '上传中' : '上传资料' }}</button><input ref="fileInput" type="file" accept=".txt,.md,text/plain,text/markdown" class="hidden" @change="upload" /></section><div class="card library-card"><div class="list-heading"><div><h2>全部资料</h2><p>支持 UTF-8 编码的 TXT 和 Markdown 文件。</p></div><span class="pill">{{ documents.length }} 份资料</span></div><div v-if="!documents.length" class="empty-state"><div class="empty-icon"><BookOpen :size="26" /></div><h3>你的资料库还是空的</h3><p>上传学习笔记，开始建立自己的面试知识库。</p><button class="button secondary" @click="fileInput?.click()"><Plus :size="16" />上传第一份资料</button></div><div v-else class="document-list"><div v-for="doc in documents" :key="doc.id" class="document-row"><div class="file-icon"><FileText :size="21" /></div><div class="doc-name"><strong>{{ doc.name }}</strong><span>{{ formatSize(doc.size) }} · {{ doc.chunks }} 个片段 · {{ formatTime(doc.createdAt) }}</span></div><button class="delete-button" :aria-label="`删除 ${doc.name}`" title="删除资料" @click="removeDocument(doc)"><Trash2 :size="18" /></button></div></div></div></template>
        <template v-else-if="page === 'history'"><section class="page-heading"><div><div class="eyebrow"><Clock3 :size="15" /> YOUR PROGRESS</div><h1>练习记录</h1><p>回顾每一次思考，发现自己的进步。</p></div><button class="button primary" @click="newPractice"><Plus :size="17" />开始新练习</button></section><div class="card library-card"><div class="list-heading"><div><h2>全部练习</h2><p>选择一条记录查看完整内容和参考资料。</p></div><span class="pill">{{ conversations.length }} 次会话</span></div><div v-if="!conversations.length" class="empty-state"><div class="empty-icon"><MessageSquareText :size="26" /></div><h3>还没有练习记录</h3><p>从一道熟悉的题目开始吧。</p><button class="button secondary" @click="newPractice">开始练习</button></div><div v-else class="document-list"><button v-for="session in conversations" :key="session.id" class="document-row history-row" @click="selectConversation(session.id)"><div class="file-icon"><MessageSquareText :size="20" /></div><div class="doc-name"><strong>{{ session.title || '未命名练习' }}</strong><span>{{ formatTime(session.createdAt) }}</span></div><span class="view-label">查看记录 ›</span></button></div></div></template>
        <ModelSettings v-else-if="page === 'settings'" @updated="refresh" />
      </div><footer>面试研习室 <span>·</span> 为认真准备的你而设计</footer>
    </main>
  </div>
</template>
