import '@fontsource/ibm-plex-sans/400.css'
import '@fontsource/ibm-plex-sans/500.css'
import '@fontsource/ibm-plex-sans/600.css'
import '@fontsource/ibm-plex-mono/400.css'
import '@fontsource-variable/bricolage-grotesque'
import './assets/main.css'

import { createApp } from 'vue'
import { createPinia } from 'pinia'
import piniaPluginPersistedstate from 'pinia-plugin-persistedstate'
import VCalendar from 'v-calendar'
import 'v-calendar/style.css'

import App from './App.vue'
import router from './router'
import vuetify from './plugins/vuetify'
import { legacyAlert } from './services/notify'
import axios from 'axios'
import { demoAdapter, isDemo } from './demo/server'

// Demonstração estática: o login (que usa o axios global) também vai para o backend simulado.
if (isDemo) axios.defaults.adapter = demoAdapter

const app = createApp(App)

const pinia = createPinia()
pinia.use(piniaPluginPersistedstate)
app.use(pinia)
app.use(router)
app.use(vuetify)
app.use(VCalendar, {})

// Os alert() antigos passam a aparecer como notificações discretas.
window.alert = legacyAlert

app.mount('#app')
