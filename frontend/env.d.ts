/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_ROOT_API: string
  readonly VITE_DEMO?: string
  // more env variables...
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}