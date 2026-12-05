<template>
  <svg :width="size" :height="size" viewBox="0 0 32 32" fill="none" aria-hidden="true" class="brand-mark-svg">
    <defs>
      <linearGradient :id="gid" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0" stop-color="#3B4DF0" />
        <stop offset="1" stop-color="#1A239E" />
      </linearGradient>
    </defs>
    <rect width="32" height="32" rx="8" :fill="`url(#${gid})`" />
    <circle cx="25" cy="7" r="3" fill="#7FD3F7" />
    <g fill="#fff">
      <path d="M16 6.5 26 11.5H6Z" />
      <rect x="8" y="13" width="2.6" height="9" rx=".4" />
      <rect x="14.7" y="13" width="2.6" height="9" rx=".4" />
      <rect x="21.4" y="13" width="2.6" height="9" rx=".4" />
      <rect x="6" y="23.2" width="20" height="2.4" rx=".4" />
    </g>
  </svg>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ size?: number }>(), { size: 30 })
const gid = `brand-grad-${Math.random().toString(36).slice(2, 9)}`
</script>

<style scoped>
.brand-mark-svg {
  display: block;
  flex-shrink: 0;
}
</style>
