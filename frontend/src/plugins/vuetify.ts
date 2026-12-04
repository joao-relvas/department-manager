import 'vuetify/styles'
import '@mdi/font/css/materialdesignicons.css'
import { createVuetify } from 'vuetify'
import { aliases, mdi } from 'vuetify/iconsets/mdi'
import { pt } from 'vuetify/locale'

/* Paleta em tons de azul: cobalto como cor principal, azul-petróleo como acento. */
export default createVuetify({
  locale: { locale: 'pt', messages: { pt } },
  icons: { defaultSet: 'mdi', aliases, sets: { mdi } },
  theme: {
    defaultTheme: 'light',
    themes: {
      light: {
        dark: false,
        colors: {
          primary: '#1F55C9',
          secondary: '#4B5D7A',
          accent: '#0F7C9A',
          error: '#C23A2B',
          info: '#2F6FB2',
          success: '#1E7F52',
          warning: '#B86E00',
          background: '#F2F5F9',
          surface: '#FFFFFF',
          'surface-variant': '#E8EDF4',
          'on-surface-variant': '#2B3A52',
          contrast: '#0E1A2E',
          muted: '#63728A',
          ink: '#0E1A2E',
          navy: '#0E1A2E'
        },
        variables: { 'border-color': '#0E1A2E', 'border-opacity': 0.11, 'hover-opacity': 0.04 }
      },
      dark: {
        dark: true,
        colors: {
          primary: '#6E9BFF',
          secondary: '#9AA8BF',
          accent: '#4CC0DE',
          error: '#F07A6B',
          info: '#7FB0E8',
          success: '#5BC796',
          warning: '#F0AE4C',
          background: '#0A1220',
          surface: '#111B2D',
          'surface-variant': '#1A2639',
          'on-surface-variant': '#CBD5E4',
          contrast: '#EEF3FA',
          muted: '#8B9AB2',
          ink: '#EEF3FA',
          navy: '#070D18'
        },
        variables: { 'border-color': '#DCE5F2', 'border-opacity': 0.1, 'hover-opacity': 0.06 }
      }
    }
  },
  defaults: {
    global: { ripple: false },
    VCard: { rounded: 'md', elevation: 0, border: true },
    VBtn: { rounded: 'md', class: 'text-none', style: 'letter-spacing: 0', elevation: 0 },
    VTextField: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VTextarea: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VSelect: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VAutocomplete: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VFileInput: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VCombobox: { variant: 'outlined', density: 'comfortable', color: 'primary' },
    VDataTable: { hover: true },
    VChip: { rounded: 'sm', variant: 'tonal' },
    VDialog: { scrim: 'rgba(10,18,32,0.5)' },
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
