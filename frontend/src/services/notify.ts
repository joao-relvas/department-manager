import { useAppearanceStore } from '@/stores/appearance'

/** Mensagens rápidas (substituem alert()). */
export const notify = {
  success: (text: string) => useAppearanceStore().notify(text, 'success'),
  error: (text: string) => useAppearanceStore().notify(text, 'error'),
  info: (text: string) => useAppearanceStore().notify(text, 'info'),
  warning: (text: string) => useAppearanceStore().notify(text, 'warning')
}

/** Classifica um texto antigo de alert() como erro/aviso/sucesso. */
export function legacyAlert(message: unknown) {
  const text = String(message ?? '').replace(/^[^\p{L}\p{N}]+/u, '').trim()
  const lower = text.toLowerCase()
  const type = /erro|falh|inválid|invalid|não foi possível|nao foi possivel|não é possível/.test(lower)
    ? 'error'
    : /por favor|selecione|preencha|aviso|atenção|precisa/.test(lower)
      ? 'warning'
      : 'success'
  useAppearanceStore().notify(text, type)
}
