<template>
  <div class="login">
    <button
      type="button"
      class="theme-toggle"
      :title="appearance.isDarkTheme ? 'Tema claro' : 'Tema escuro'"
      @click="appearance.toggleTheme()"
    >
      <v-icon :icon="appearance.isDarkTheme ? 'mdi-white-balance-sunny' : 'mdi-weather-night'" size="18" />
    </button>

    <!-- Painel de marca (à esquerda em ecrãs largos, faixa no topo em telemóvel) -->
    <aside class="hero">
      <svg class="hero__art" viewBox="0 0 600 800" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
        <defs>
          <pattern id="login-dots" width="22" height="22" patternUnits="userSpaceOnUse">
            <circle cx="1.5" cy="1.5" r="1.2" fill="rgba(255,255,255,0.13)" />
          </pattern>
          <radialGradient id="login-glow" cx="0.5" cy="0.5" r="0.5">
            <stop offset="0" stop-color="#7FD3F7" stop-opacity="0.55" />
            <stop offset="1" stop-color="#7FD3F7" stop-opacity="0" />
          </radialGradient>
        </defs>
        <rect width="600" height="800" fill="url(#login-dots)" />
        <circle cx="520" cy="660" r="260" fill="url(#login-glow)" />
        <g fill="none" stroke="rgba(255,255,255,0.14)">
          <circle cx="520" cy="660" r="120" />
          <circle cx="520" cy="660" r="200" />
          <circle cx="520" cy="660" r="290" stroke-dasharray="2 8" />
          <circle cx="520" cy="660" r="390" />
          <circle cx="520" cy="660" r="500" stroke-dasharray="2 8" />
        </g>
        <circle cx="358" cy="590" r="7" fill="#7FD3F7" />
        <circle cx="190" cy="760" r="5" fill="#A9B6FF" />
      </svg>

      <div class="hero__inner">
        <div class="hero__brand">
          <BrandMark :size="36" />
          <div>
            <div class="hero__name">{{ BRAND.name }}</div>
            <div class="hero__dept">{{ BRAND.department }}</div>
          </div>
        </div>

        <div class="hero__copy">
          <h2 class="hero__headline">O semestre inteiro,<br><span>num só lugar.</span></h2>
          <ul class="hero__features">
            <li><span class="hero__ficon"><v-icon icon="mdi-book-open-page-variant-outline" size="18" /></span>Unidades curriculares, recursos e grupos</li>
            <li><span class="hero__ficon"><v-icon icon="mdi-clipboard-check-outline" size="18" /></span>Avaliações, entregas e notas</li>
            <li><span class="hero__ficon"><v-icon icon="mdi-calendar-blank-outline" size="18" /></span>Calendário e notificações</li>
          </ul>
        </div>

        <div class="hero__foot">© {{ year }} {{ BRAND.department }}</div>
      </div>
    </aside>

    <!-- Formulário -->
    <main class="panel">
      <div class="panel__inner">
        <h1 class="panel__title">Bem-vindo de volta</h1>
        <p class="panel__lead">Entre com as credenciais do departamento.</p>

        <v-alert v-if="error" type="error" density="compact" class="mb-5">{{ error }}</v-alert>

        <v-form @submit.prevent="submit">
          <label class="field-label" for="login-id">{{ BRAND.idLabel }}</label>
          <v-text-field
            id="login-id"
            v-model="username"
            prepend-inner-icon="mdi-account-outline"
            autocomplete="username"
            autofocus
            class="mb-1"
          />
          <label class="field-label" for="login-pw">Password</label>
          <v-text-field
            id="login-pw"
            v-model="password"
            prepend-inner-icon="mdi-lock-outline"
            :type="showPassword ? 'text' : 'password'"
            :append-inner-icon="showPassword ? 'mdi-eye-off-outline' : 'mdi-eye-outline'"
            autocomplete="current-password"
            class="mb-3"
            @click:append-inner="showPassword = !showPassword"
          />
          <v-btn
            type="submit"
            color="primary"
            block
            variant="flat"
            height="48"
            rounded="lg"
            class="submit-btn"
            :loading="loading"
            :disabled="!username || !password"
          >
            Entrar
            <v-icon icon="mdi-arrow-right" size="18" class="ml-2" />
          </v-btn>
        </v-form>

        <p class="panel__help">
          <v-icon icon="mdi-help-circle-outline" size="15" />
          Esqueceu-se da password? Contacte a secretaria do departamento.
        </p>

        <section v-if="showDemo" class="demo">
          <div class="demo__divider"><span>Contas de demonstração</span></div>
          <p v-if="isDemo" class="demo__note">
            Os dados são simulados no browser e voltam ao início num separador novo.
          </p>
          <div class="demo__grid">
            <button
              v-for="d in demo"
              :key="d.id"
              type="button"
              class="demo__item"
              :class="{ 'demo__item--active': username === d.id }"
              @click="fillDemo(d.id, d.pw)"
            >
              <span class="demo__icon"><v-icon :icon="d.icon" size="18" /></span>
              <span class="demo__text">
                <span class="demo__label">{{ d.label }}</span>
                <code>{{ d.id }}</code>
              </span>
            </button>
          </div>
          <p class="demo__pw">
            Password: <code>password123</code> · admin: <code>admin</code>
          </p>
        </section>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import { useUserStore } from '@/stores/user'
import { useAppearanceStore } from '@/stores/appearance'
import BrandMark from '@/components/BrandMark.vue'
import { BRAND } from '@/brand'

const userStore = useUserStore()
const appearance = useAppearanceStore()
const router = useRouter()
const route = useRoute()

const username = ref('')
const password = ref('')
const showPassword = ref(false)
const loading = ref(false)
const error = ref('')
const year = new Date().getFullYear()
const isDemo = import.meta.env.VITE_DEMO === 'true'
const showDemo = isDemo || import.meta.env.VITE_SHOW_DEMO_CREDENTIALS === 'true'

const demo = [
  { label: 'Aluno', id: 'u100001', icon: 'mdi-school-outline' },
  { label: 'Regente', id: 'u200001', icon: 'mdi-account-tie-outline' },
  { label: 'Assistente', id: 'u300001', icon: 'mdi-account-supervisor-outline' },
  { label: 'Admin', id: 'admin', pw: 'admin', icon: 'mdi-shield-account-outline' }
]
function fillDemo(id: string, pw = 'password123') {
  username.value = id
  password.value = pw
}

async function submit() {
  if (!username.value || !password.value) return
  loading.value = true
  error.value = ''
  try {
    // Pedido direto (sem o interceptor global) para mostrar o erro no formulário.
    const { data } = await axios.post(`${import.meta.env.VITE_ROOT_API}/auth/login`, {
      username: username.value.trim(),
      password: password.value
    })
    userStore.setSession(data.token, data.expiresAt, data.user)
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') ? route.query.redirect : '/'
    router.replace(redirect)
  } catch (e: any) {
    error.value = e?.response?.data?.message ?? 'Não foi possível contactar o servidor.'
    password.value = ''
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login {
  position: relative;
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(420px, 1.1fr) minmax(440px, 1fr);
  background: rgb(var(--v-theme-surface));
}

/* ---- Painel de marca ---- */
.hero {
  position: relative;
  overflow: hidden;
  color: #fff;
  background: linear-gradient(155deg, #3445EC 0%, #1F2BC0 38%, #121A78 72%, #0A0F4F 100%);
}
.v-theme--dark .hero {
  background: linear-gradient(155deg, #1E2AB0 0%, #121A78 45%, #070B34 100%);
}
.hero__art {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}
.hero__inner {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  padding: 36px 48px;
}
.hero__brand {
  display: flex;
  align-items: center;
  gap: 12px;
}
.hero__brand :deep(rect:first-of-type) {
  fill: rgba(255, 255, 255, 0.14);
}
.hero__name {
  font-family: var(--font-display);
  font-weight: 650;
  font-size: 1.05rem;
  line-height: 1.2;
}
.hero__dept {
  font-size: 0.8rem;
  color: rgba(214, 222, 255, 0.7);
}
.hero__copy {
  margin: auto 0;
  padding: 48px 0;
  max-width: 480px;
}
.hero__headline {
  font-family: var(--font-display);
  font-size: clamp(2.2rem, 3.6vw, 3.4rem);
  font-weight: 700;
  line-height: 1.04;
  letter-spacing: -0.035em;
  margin: 0 0 28px;
}
.hero__headline span {
  background: linear-gradient(90deg, #7FD3F7, #B8C3FF);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.hero__features {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 12px;
}
.hero__features li {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 0.95rem;
  color: rgba(232, 236, 255, 0.88);
}
.hero__ficon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.1);
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.12);
  color: #7fd3f7;
}
.hero__foot {
  font-size: 0.75rem;
  color: rgba(214, 222, 255, 0.5);
}

/* ---- Formulário ---- */
.panel {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 56px 32px;
}
.theme-toggle {
  position: absolute;
  top: 20px;
  right: 20px;
  width: 38px;
  height: 38px;
  border-radius: 999px;
  display: grid;
  place-items: center;
  color: rgb(var(--v-theme-muted));
  border: var(--hairline);
  z-index: 1;
  transition: color 0.15s ease, border-color 0.15s ease;
}
.theme-toggle:hover {
  color: rgb(var(--v-theme-primary));
  border-color: rgba(var(--v-theme-primary), 0.5);
}
.panel__inner {
  width: 100%;
  max-width: 400px;
}
.panel__title {
  font-family: var(--font-display);
  font-size: 2rem;
  font-weight: 700;
  letter-spacing: -0.03em;
  line-height: 1.1;
  margin: 0;
}
.panel__lead {
  margin: 8px 0 28px;
  color: rgb(var(--v-theme-muted));
  font-size: 0.95rem;
}
.field-label {
  display: block;
  font-size: 0.84rem;
  font-weight: 500;
  margin-bottom: 6px;
}
.panel :deep(.v-field__prepend-inner > .v-icon) {
  opacity: 0.5;
}
.submit-btn {
  font-size: 0.95rem;
  font-weight: 600;
}
.panel__help {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 18px 0 0;
  font-size: 0.8rem;
  color: rgb(var(--v-theme-muted));
}

/* ---- Contas de demonstração ---- */
.demo {
  margin-top: 32px;
}
.demo__divider {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 0.72rem;
  font-weight: 600;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: rgb(var(--v-theme-muted));
}
.demo__divider::before,
.demo__divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: rgba(var(--v-border-color), var(--v-border-opacity));
}
.demo__note {
  margin: 12px 0 0;
  font-size: 0.8rem;
  color: rgb(var(--v-theme-muted));
  text-align: center;
}
.demo__grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-top: 14px;
}
.demo__item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  border: var(--hairline);
  background: rgb(var(--v-theme-surface));
  text-align: left;
  transition: border-color 0.15s ease, background-color 0.15s ease, transform 0.15s ease;
}
.v-theme--dark .demo__item {
  background: rgba(var(--v-theme-surface-variant), 0.55);
}
.demo__item:hover {
  border-color: rgba(var(--v-theme-primary), 0.5);
  transform: translateY(-1px);
}
.demo__item--active {
  border-color: rgb(var(--v-theme-primary));
  background: rgba(var(--v-theme-primary), 0.06);
}
.demo__icon {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: rgb(var(--v-theme-primary));
  background: rgba(var(--v-theme-primary), 0.1);
}
.demo__item--active .demo__icon {
  color: #fff;
  background: var(--grad-primary);
}
.demo__text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.demo__label {
  font-size: 0.86rem;
  font-weight: 600;
  line-height: 1.2;
}
.demo__text code {
  font-size: 0.74rem;
  color: rgb(var(--v-theme-muted));
}
.demo__pw {
  margin: 12px 0 0;
  font-size: 0.78rem;
  color: rgb(var(--v-theme-muted));
  text-align: center;
}

/* ---- Ecrãs estreitos: o painel de marca passa a faixa no topo ---- */
@media (max-width: 960px) {
  .login {
    grid-template-columns: 1fr;
    grid-template-rows: auto 1fr;
  }
  .hero__inner {
    padding: 22px 24px 26px;
  }
  .hero__copy {
    margin: 0;
    padding: 22px 0 0;
  }
  .hero__headline {
    font-size: 1.75rem;
    margin: 0;
  }
  .hero__features,
  .hero__foot {
    display: none;
  }
  .panel {
    align-items: flex-start;
    padding: 32px 20px 40px;
  }
  .theme-toggle {
    top: 18px;
    right: 16px;
    color: rgba(255, 255, 255, 0.85);
    border-color: rgba(255, 255, 255, 0.25);
  }
}
@media (max-width: 340px) {
  .demo__grid {
    grid-template-columns: 1fr;
  }
}
</style>
