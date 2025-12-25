<template>
  <div class="title" v-if="title || subtitle">
    <div class="main">{{ title }}</div>
    <div v-if="subtitle" class="sub">{{ subtitle }}</div>
  </div>
</template>

<script setup lang="ts">
defineProps<{ title: string; subtitle?: string }>();
</script>

<style scoped>
.title {
  margin: 6px 0 12px;
}
.main {
  font-size: 18px;
  font-weight: 700;
  color: var(--color-text);
}
.sub {
  margin-top: 4px;
  font-size: 13px;
  color: var(--color-text-secondary);
}
</style>
