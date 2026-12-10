<template>
  <div v-if="visible">
    <transition name="ai-fade">
      <section v-if="open" class="ai-panel">
        <header class="ai-head">
          <div class="ai-title">
            实验室助手
            <span v-if="lastUsedLlm !== null" :class="['ai-badge', lastUsedLlm ? 'llm' : 'rule']">
              {{ lastUsedLlm ? '大模型' : '规则库' }}
            </span>
          </div>
          <button class="ai-close" @click="open = false">×</button>
        </header>

        <div ref="bodyRef" class="ai-body">
          <div v-for="(m, i) in messages" :key="i" :class="['ai-msg', m.role]">
            <div class="ai-bubble">
              <div class="ai-text">{{ m.text }}</div>

              <div v-if="m.sources && m.sources.length" class="ai-sources">
                <span v-for="s in m.sources" :key="s" class="ai-source">{{ s }}</span>
              </div>

              <el-button
                v-if="m.action && m.action.type === 'CONFIRM_BOOKING'"
                class="ai-confirm"
                type="primary"
                size="small"
                :loading="sending"
                @click="confirm(m)"
              >
                确认预约 {{ m.action.startTime }}-{{ m.action.endTime }}
              </el-button>
            </div>
          </div>

          <div v-if="sending" class="ai-msg assistant">
            <div class="ai-bubble"><span class="ai-typing">思考中…</span></div>
          </div>
        </div>

        <div v-if="messages.length <= 1" class="ai-suggest">
          <span v-for="s in suggestions" :key="s" @click="send(s)">{{ s }}</span>
        </div>

        <footer class="ai-foot">
          <input
            v-model="input"
            class="ai-input"
            placeholder="说：明天下午两点约 B201 两小时"
            @keyup.enter="send()"
          />
          <el-button type="primary" size="small" :loading="sending" @click="send()">发送</el-button>
        </footer>
      </section>
    </transition>

    <button class="ai-fab" :class="{ active: open }" @click="open = !open">
      <span class="ai-fab-icon">AI</span>
      <span class="ai-fab-text">助手</span>
    </button>
  </div>
</template>

<script setup>
import { nextTick, ref, watch, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import axios from 'axios'

const route = useRoute()

const open = ref(false)
const visible = ref(false)
const sending = ref(false)
const input = ref('')
const bodyRef = ref(null)
const lastUsedLlm = ref(null)
const messages = ref([
  {
    role: 'assistant',
    text: '我是实验室助手。可以说「明天下午两点约 B201 两小时」，也可以问「预约要提前多久」。',
    sources: [],
    action: null
  }
])

const suggestions = [
  '明天下午两点约 B201 两小时',
  '预约要提前多久',
  '签到能提前几分钟'
]

// 登录页不显示；登录后（localStorage 有 token）自动出现
watchEffect(() => {
  visible.value = !!localStorage.getItem('token') && route.path !== '/'
})

// 演示用：带 ?ai=1 直接展开面板（方便截图/答辩演示），带 ?ask=xxx 自动发问
watch(
  () => route.query.ai,
  (value) => {
    if (value === '1') {
      open.value = true
    }
  },
  { immediate: true }
)

let askedOnLoad = false
watch(
  () => route.query.ask,
  (value) => {
    if (value && !askedOnLoad) {
      askedOnLoad = true
      open.value = true
      send(decodeURIComponent(String(value)))
    }
  },
  { immediate: true }
)

function scrollToBottom() {
  nextTick(() => {
    if (bodyRef.value) {
      bodyRef.value.scrollTop = bodyRef.value.scrollHeight
    }
  })
}

watch(messages, scrollToBottom, { deep: true })

async function send(text, confirm = false) {
  const message = (text ?? input.value).trim()
  if (!message || sending.value) {
    return
  }
  if (!confirm) {
    messages.value.push({ role: 'user', text: message, sources: [], action: null })
    input.value = ''
  }
  sending.value = true
  scrollToBottom()

  try {
    const token = localStorage.getItem('token')
    const response = await axios.post(
      '/api/ai/chat',
      { message, confirm },
      { headers: token ? { Authorization: 'Bearer ' + token } : {} }
    )
    const body = response.data
    if (body.code !== 200) {
      throw new Error(body.message || '请求失败')
    }
    const data = body.data
    lastUsedLlm.value = !!data.usedLlm
    messages.value.push({
      role: 'assistant',
      text: data.answer,
      sources: data.sources || [],
      action: data.action && Object.keys(data.action).length ? data.action : null,
      pendingMessage: message
    })
  } catch (error) {
    const status = error.response?.status
    if (status === 401) {
      // 令牌缺失或过期：清掉本地 token 并回登录页，而不是抛出原始 axios 文案
      localStorage.removeItem('token')
      messages.value.push({
        role: 'assistant',
        text: '登录状态已失效，正在返回登录页，请重新登录后再试。',
        sources: [],
        action: null
      })
      setTimeout(() => {
        window.location.href = '/'
      }, 1200)
    } else {
      messages.value.push({
        role: 'assistant',
        text: '调用失败：' + (error.response?.data?.message || error.message),
        sources: [],
        action: null
      })
    }
  } finally {
    sending.value = false
    scrollToBottom()
  }
}

function confirm(message) {
  const content = message.pendingMessage || input.value
  send(content, true)
}
</script>

<style scoped>
.ai-fab {
  position: fixed;
  right: 28px;
  bottom: 32px;
  width: 56px;
  height: 56px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, #2f5597, #4a7ad1);
  color: #fff;
  cursor: pointer;
  box-shadow: 0 6px 18px rgba(47, 85, 151, 0.35);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  z-index: 2000;
  transition: transform 0.18s ease;
}

.ai-fab:hover {
  transform: translateY(-2px);
}

.ai-fab.active {
  background: #24406f;
}

.ai-fab-icon {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 1px;
}

.ai-fab-text {
  font-size: 10px;
  opacity: 0.85;
}

.ai-panel {
  position: fixed;
  right: 28px;
  bottom: 100px;
  width: 360px;
  height: 480px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 12px 36px rgba(20, 40, 70, 0.18);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  z-index: 2001;
}

.ai-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  background: linear-gradient(135deg, #2f5597, #4a7ad1);
  color: #fff;
}

.ai-title {
  font-size: 14px;
  font-weight: 600;
}

.ai-badge {
  margin-left: 6px;
  padding: 1px 6px;
  font-size: 10px;
  font-weight: 400;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.22);
}

.ai-badge.llm {
  background: #67c23a;
}

.ai-close {
  border: none;
  background: transparent;
  color: #fff;
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
}

.ai-body {
  flex: 1;
  padding: 12px;
  overflow-y: auto;
  background: #f7f9fc;
}

.ai-msg {
  display: flex;
  margin-bottom: 10px;
}

.ai-msg.user {
  justify-content: flex-end;
}

.ai-bubble {
  max-width: 86%;
  padding: 9px 11px;
  border-radius: 10px;
  background: #fff;
  font-size: 13px;
  line-height: 1.65;
  color: #262626;
  box-shadow: 0 1px 3px rgba(20, 40, 70, 0.08);
}

.ai-msg.user .ai-bubble {
  background: #2f5597;
  color: #fff;
}

.ai-text {
  white-space: pre-wrap;
  word-break: break-word;
}

.ai-sources {
  margin-top: 6px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.ai-source {
  font-size: 10px;
  color: #6b7a90;
  background: #eef2f8;
  padding: 1px 6px;
  border-radius: 8px;
}

.ai-confirm {
  margin-top: 8px;
}

.ai-typing {
  color: #8a97a8;
  font-size: 12px;
}

.ai-suggest {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 0 12px 8px;
  background: #f7f9fc;
}

.ai-suggest span {
  font-size: 11px;
  color: #2f5597;
  background: #e8eefb;
  border-radius: 10px;
  padding: 3px 8px;
  cursor: pointer;
}

.ai-suggest span:hover {
  background: #d7e2f7;
}

.ai-foot {
  display: flex;
  gap: 8px;
  padding: 10px 12px;
  border-top: 1px solid #edf0f5;
}

.ai-input {
  flex: 1;
  height: 32px;
  padding: 0 10px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
}

.ai-input:focus {
  border-color: #2f5597;
}

.ai-fade-enter-active,
.ai-fade-leave-active {
  transition: all 0.16s ease;
}

.ai-fade-enter-from,
.ai-fade-leave-to {
  opacity: 0;
  transform: translateY(8px);
}
</style>
