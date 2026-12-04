<template>
  <div class="login">
    <div class="login__band" />

    <header class="login__header">
      <div class="d-flex align-center ga-3">
        <BrandMark :size="32" />
        <div>
          <div class="login__name">{{ BRAND.name }}</div>
          <div class="login__dept">{{ BRAND.department }}</div>
        </div>
      </div>
      <button type="button" class="theme-toggle" :title="appearance.isDarkTheme ? 'Tema claro' : 'Tema escuro'" @click="appearance.toggleTheme()">
        <v-icon :icon="appearance.isDarkTheme ? 'mdi-white-balance-sunny' : 'mdi-weather-night'" size="18" />
      </button>
    </header>

    <main class="login__main">
      <v-card class="login__card">
        <h1 class="login__title">Iniciar sessão</h1>

        <v-alert v-if="error" type="error" density="compact" class="mb-4">{{ error }}</v-alert>

        <v-form @submit.prevent="submit">
          <label class="field-label" for="login-id">{{ BRAND.idLabel }}</label>
          <v-text-field id="login-id" v-model="username" autocomplete="username" autofocus density="compact" class="mb-1" />
          <label class="field-label" for="login-pw">Password</label>
          <v-text-field
            id="login-pw"
            v-model="password"
            :type="showPassword ? 'text' : 'password'"
            :append-inner-icon="showPassword ? 'mdi-eye-off-outline' : 'mdi-eye-outline'"
            autocomplete="current-password"
            density="compact"
            class="mb-2"
            @click:append-inner="showPassword = !showPassword"
          />
          <v-btn type="submit" color="primary" block variant="flat" height="42" :loading="loading" :disabled="!username || !password">
            Entrar
          </v-btn>
        </v-form>

        <p class="login__help">Esqueceu-se da password? Contacte a secretaria do departamento.</p>
      </v-card>

      <div v-if="showDemo" class="demo">
        <div class="demo__title">
          <template v-if="isDemo">Demonstração: os dados são simulados no browser e voltam ao início num separador novo.<br></template>
          Contas de teste <span class="text-medium-emphasis">(password: <code>password123</code>; admin: <code>admin</code>)</span>
        </div>
        <div class="demo__row">
          <button v-for="d in demo" :key="d.id" type="button" class="demo__item" @click="fillDemo(d.id, d.pw)">
            {{ d.label }} <code>{{ d.id }}</code>
          </button>
        </div>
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
const isDemo = import.meta.env.VITE_DEMO === 'true'
const showDemo = isDemo || import.meta.env.VITE_SHOW_DEMO_CREDENTIALS === 'true'


const demo = [
  { label: 'Aluno', id: 'u100001' },
  { label: 'Regente', id: 'u200001' },
  { label: 'Assistente', id: 'u300001' },
  { label: 'Admin', id: 'admin', pw: 'admin' }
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
  background: rgb(var(--v-theme-background));
  display: flex;
  flex-direction: column;
}
.login__band {
  position: absolute;
  inset: 0 0 auto 0;
  height: 300px;
  background:
    linear-gradient(rgba(255, 255, 255, 0.04) 1px, transparent 1px) 0 0 / 32px 32px,
    linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1px, transparent 1px) 0 0 / 32px 32px,
    rgb(var(--v-theme-navy));
}
.login__header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 28px;
  color: #fff;
}
.login__name {
  font-weight: 600;
  font-size: 1rem;
  line-height: 1.2;
}
.login__dept {
  font-size: 0.78rem;
  color: rgba(255, 255, 255, 0.6);
}
.theme-toggle {
  width: 36px;
  height: 36px;
  border-radius: 6px;
  display: grid;
  place-items: center;
  color: rgba(255, 255, 255, 0.75);
}
.theme-toggle:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}
.login__main {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 48px 20px 40px;
}
.login__card {
  width: 100%;
  max-width: 380px;
  padding: 28px 28px 22px;
  box-shadow: 0 10px 30px -12px rgba(10, 18, 32, 0.35) !important;
}
.login__title {
  font-size: 1.25rem;
  font-weight: 600;
  margin: 0 0 20px;
}
.field-label {
  display: block;
  font-size: 0.84rem;
  font-weight: 500;
  margin-bottom: 4px;
}
.login__help {
  margin: 16px 0 0;
  font-size: 0.8rem;
  color: rgb(var(--v-theme-muted));
}
.demo {
  width: 100%;
  max-width: 380px;
  margin-top: 20px;
  font-size: 0.82rem;
}
.demo__title {
  margin-bottom: 8px;
}
.demo__row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.demo__item {
  padding: 5px 10px;
  border-radius: 6px;
  border: var(--hairline);
  background: rgb(var(--v-theme-surface));
  font-size: 0.8rem;
}
.demo__item:hover {
  border-color: rgba(var(--v-theme-primary), 0.6);
  color: rgb(var(--v-theme-primary));
}
.demo__item code {
  color: rgb(var(--v-theme-muted));
  margin-left: 4px;
}
</style>
