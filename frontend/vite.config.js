import { fileURLToPath, URL } from 'node:url';
import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
import vueJsx from '@vitejs/plugin-vue-jsx';
import vuetify from 'vite-plugin-vuetify';
// https://vitejs.dev/config/
export default defineConfig(({ mode }) => ({
    plugins: [vue(), vueJsx(), vuetify({ autoImport: true })],
    resolve: {
        alias: {
            '@': fileURLToPath(new URL('./src', import.meta.url))
        }
    },
    // Pré-agrupa logo no arranque todos os componentes Vuetify usados pelas páginas.
    // Sem isto o Vite descobre-os aos poucos e recarrega a página a meio (ecrã em branco).
    optimizeDeps: {
        entries: ['index.html', 'src/**/*.vue'],
        include: [
            'vuetify',
            'vuetify/directives',
            'vuetify/components/transitions',
            'vuetify/components/VAlert', 'vuetify/components/VApp', 'vuetify/components/VAppBar', 'vuetify/components/VAutocomplete', 'vuetify/components/VAvatar', 'vuetify/components/VBadge', 'vuetify/components/VBtn', 'vuetify/components/VBtnToggle', 'vuetify/components/VCard', 'vuetify/components/VChip', 'vuetify/components/VDataTable', 'vuetify/components/VDialog', 'vuetify/components/VDivider', 'vuetify/components/VExpansionPanel', 'vuetify/components/VFileInput', 'vuetify/components/VForm', 'vuetify/components/VGrid', 'vuetify/components/VIcon', 'vuetify/components/VList', 'vuetify/components/VMain', 'vuetify/components/VMenu', 'vuetify/components/VNavigationDrawer', 'vuetify/components/VOverlay', 'vuetify/components/VProgressCircular', 'vuetify/components/VProgressLinear', 'vuetify/components/VSelect', 'vuetify/components/VSkeletonLoader', 'vuetify/components/VSlider', 'vuetify/components/VTable', 'vuetify/components/VTabs', 'vuetify/components/VTextField', 'vuetify/components/VTextarea', 'vuetify/components/VTimeline', 'vuetify/components/VTooltip', 'vuetify/components/transitions',
            'axios',
            'fuse.js'
        ]
    },
    // Logs de depuração não chegam à build de produção
    esbuild: mode === 'production' ? { drop: ['console', 'debugger'] } : {},
    build: {
        rollupOptions: {
            output: {
                manualChunks: { vuetify: ['vuetify'], vendor: ['vue', 'vue-router', 'pinia', 'axios'] }
            }
        }
    }
}));
