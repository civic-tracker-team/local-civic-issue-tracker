/// <reference types="vite/client" />
interface ImportMetaEnv { readonly VITE_DATA_MODE?: 'live' | 'sample' }
interface ImportMeta { readonly env: ImportMetaEnv }
