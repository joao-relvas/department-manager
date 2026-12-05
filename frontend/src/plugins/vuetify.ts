import 'vuetify/styles'
import '@mdi/font/css/materialdesignicons.css'
import { createVuetify } from 'vuetify'
import { aliases, mdi } from 'vuetify/iconsets/mdi'
import { pt } from 'vuetify/locale'

/*
 * Paleta "ultramarino": um azul-pigmento vivo como cor principal, cerúleo como acento
 * e fundos gelo com uma ponta de violeta. A barra lateral usa um índigo profundo.
 */
export default createVuetify({
  locale: { locale: 'pt', messages: { pt } },
  icons: { defaultSet: 'mdi', aliases, sets: { mdi } },
  theme: {
    defaultTheme: 'light',
    themes: {
      light: {
        dark: false,
        colors: {
          primary: '#2D3FE0',
          secondary: '#4A5689',
          accent: '#0891C9',
          error: '#C8323F',
          info: '#1F74D1',
          success: '#0F8A68',
          warning: '#B46A00',
          background: '#EFF2FC',
          surface: '#FFFFFF',
          'surface-variant': '#E4E9FA',
          'on-surface-variant': '#1F2A66',
          contrast: '#0B1140',
          muted: '#5A6491',
          ink: '#0B1140',
          navy: '#121A78',
          sky: '#7FD3F7'
        },
        variables: { 'border-color': '#1A237E', 'border-opacity': 0.1, 'hover-opacity': 0.04 }
      },
      dark: {
        dark: true,
        colors: {
          primary: '#8394FF',
          secondary: '#A3ADD6',
          accent: '#4CCBF5',
          error: '#FF8088',
          info: '#7DB4F5',
          success: '#4FD1A5',
          warning: '#F5B451',
          background: '#070A22',
          surface: '#0E1334',
          'surface-variant': '#182050',
          'on-surface-variant': '#CDD4F5',
          contrast: '#EEF1FF',
          muted: '#8F98C6',
          ink: '#EEF1FF',
          navy: '#0A0F47',
          sky: '#7FD3F7'
        },
        variables: { 'border-color': '#C9D2FF', 'border-opacity': 0.1, 'hover-opacity': 0.06 }
      }
    }
  },
  defaults: {
    global: { ripple: false },
    VCard: { rounded: 'lg', elevation: 0, border: true },
    VBtn: { rounded: 'md', class: 'text-none', style: 'letter-spacing: 0', elevation: 0 },
    VTextField: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VTextarea: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VSelect: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VAutocomplete: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VFileInput: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VCombobox: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VDataTable: { hover: true },
    VChip: { rounded: 'sm', variant: 'tonal' },
    VDialog: { scrim: 'rgba(8,12,48,0.55)' },
    VCardTitle: { class: 'card-title' },
    VAlert: { variant: 'tonal', rounded: 'lg' },
    VTabs: { color: 'primary', sliderColor: 'primary' },
    VList: { rounded: 'lg' },
    VMenu: { offset: 6 },
    VTooltip: { contentClass: 'app-tooltip' },
    VProgressLinear: { rounded: true },
    VSkeletonLoader: { color: 'transparent' }
  }
})
