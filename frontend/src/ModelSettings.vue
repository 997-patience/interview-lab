<script setup>
import { onMounted, ref } from 'vue'
import { Check, KeyRound, LoaderCircle, Save, ShieldCheck, Trash2 } from 'lucide-vue-next'

const emit = defineEmits(['updated'])
const loading = ref(true)
const loaded = ref(false)
const busy = ref(false)
const error = ref('')
const notice = ref('')
const hasApiKey = ref(false)
const originalBaseUrl = ref('')
const form = ref({ baseUrl: '', model: '', apiKey: '', enabled: false })

async function request(options = {}) {
  const response = await fetch('/api/settings/model', options)
  let result
  try {
    result = await response.json()
  } catch {
    throw new Error('服务返回的数据无法识别，请检查后端版本。')
  }
  if (!response.ok) throw new Error(result?.message || `请求失败（${response.status}）`)
  return result
}

function applySettings(settings) {
  form.value = {
    baseUrl: settings.baseUrl || '',
    model: settings.model || '',
    apiKey: '',
    enabled: Boolean(settings.enabled),
  }
  hasApiKey.value = Boolean(settings.hasApiKey)
  originalBaseUrl.value = settings.baseUrl || ''
}

async function loadSettings() {
  error.value = ''
  loading.value = true
  try {
    applySettings(await request())
    loaded.value = true
  } catch (e) {
    loaded.value = false
    error.value = e?.message === 'Failed to fetch' ? '无法连接后端，请确认服务已启动。' : e.message
  } finally {
    loading.value = false
  }
}

async function saveSettings() {
  if (busy.value) return
  error.value = ''
  notice.value = ''
  if (!form.value.baseUrl.trim() || !form.value.model.trim()) {
    error.value = '请填写服务地址和模型名称。'
    return
  }
  if (form.value.enabled && !hasApiKey.value && !form.value.apiKey.trim()) {
    error.value = '启用模型前，请填写 API Key。'
    return
  }
  if (hasApiKey.value && form.value.baseUrl.trim() !== originalBaseUrl.value && !form.value.apiKey.trim()) {
    error.value = '更改服务地址时，请重新输入对应服务商的 API Key。'
    return
  }
  busy.value = true
  try {
    const settings = await request({
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        baseUrl: form.value.baseUrl.trim(),
        model: form.value.model.trim(),
        apiKey: form.value.apiKey.trim(),
        enabled: form.value.enabled,
      }),
    })
    applySettings(settings)
    notice.value = '模型配置已保存。配置是否有效，需要提交练习时验证。'
    emit('updated')
  } catch (e) {
    error.value = e?.message === 'Failed to fetch' ? '无法连接后端，请确认服务已启动。' : e.message
  } finally {
    busy.value = false
  }
}

async function resetSettings() {
  if (busy.value || !window.confirm('确定清除页面保存的模型设置和 API Key 吗？清除后将回退到环境变量配置。')) return
  error.value = ''
  notice.value = ''
  busy.value = true
  try {
    applySettings(await request({ method: 'DELETE' }))
    notice.value = '页面保存的配置已清除，当前状态以环境变量配置为准。'
    emit('updated')
  } catch (e) {
    error.value = e?.message === 'Failed to fetch' ? '无法连接后端，请确认服务已启动。' : e.message
  } finally {
    busy.value = false
  }
}

onMounted(loadSettings)
</script>

<template>
  <section class="page-heading">
    <div>
      <div class="eyebrow"><KeyRound :size="15" /> MODEL SETTINGS</div>
      <h1>模型设置</h1>
      <p>在这里配置模型服务，保存后即可用于面试反馈。</p>
    </div>
  </section>

  <div class="settings-grid">
    <section class="card settings-card">
      <div class="settings-heading">
        <div><div class="section-kicker">MODEL CONNECTION</div><h2>连接模型</h2><p>支持兼容 OpenAI Chat Completions 接口的服务。</p></div>
        <span class="pill">{{ hasApiKey ? '已配置密钥' : '未配置密钥' }}</span>
      </div>
      <div v-if="error" class="alert error" role="alert">{{ error }}</div>
      <div v-if="notice" class="alert success" role="status"><Check :size="17" />{{ notice }}</div>
      <div v-if="loading" class="settings-loading"><LoaderCircle :size="18" class="spin" />正在读取配置…</div>
      <div v-else-if="!loaded" class="settings-loading"><button class="button secondary" type="button" @click="loadSettings">重新读取配置</button></div>
      <form v-else class="settings-form" @submit.prevent="saveSettings">
        <label for="model-base-url">服务地址 <span>Base URL</span></label>
        <input id="model-base-url" v-model="form.baseUrl" type="url" autocomplete="url" placeholder="https://api.openai.com" required />
        <p class="field-help">按服务商文档填写根地址（可包含服务商要求的路径前缀）；本项目会追加 <code>/v1/chat/completions</code>，请勿重复填写该路径。更换服务地址时请重新输入 API Key。</p>

        <label for="model-name">模型名称 <span>Model</span></label>
        <input id="model-name" v-model="form.model" autocomplete="off" placeholder="例如 gpt-4o-mini" required />
        <p class="field-help">请填写该服务商实际支持的模型名称。</p>

        <label for="model-key">API Key <span>{{ hasApiKey ? '已配置' : '尚未配置' }}</span></label>
        <input id="model-key" v-model="form.apiKey" type="password" autocomplete="new-password" spellcheck="false" :placeholder="hasApiKey ? '留空保留已有密钥，输入新密钥可替换' : '输入你的 API Key'" />
        <p class="field-help">已保存的密钥不会再次显示；留空保存时保留现有密钥。</p>

        <label class="settings-enable" for="model-enabled"><input id="model-enabled" v-model="form.enabled" type="checkbox" /><span><strong>启用 AI 模型</strong><small>关闭后使用资料摘录模式。</small></span></label>
        <div class="settings-actions">
          <button class="button primary" type="submit" :disabled="busy"><LoaderCircle v-if="busy" :size="16" class="spin" /><Save v-else :size="16" />保存配置</button>
          <button class="button secondary" type="button" :disabled="busy" @click="resetSettings"><Trash2 :size="16" />清除页面配置</button>
        </div>
      </form>
    </section>

    <aside class="card settings-note">
      <div class="small-icon"><ShieldCheck :size="20" /></div>
      <h3>使用前请了解</h3>
      <p>API Key 保存在本机：Windows 下使用系统加密；其他系统依靠文件权限保护，未加密。请不要共享配置文件。</p>
      <p>使用模型时，你的题目、回答、部分历史记录和检索到的资料会发送给所配置的服务商。</p>
      <p>保存配置不会验证密钥；请上传相关资料并提交练习，确认模型能够正常回答。</p>
    </aside>
  </div>
</template>
