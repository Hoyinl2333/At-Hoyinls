<template>
  <div class="title">
    <div class="main">{{ title }}</div>
    <div v-if="subtitle" class="sub">{{ subtitle }}</div>
  </div>
</template>

<script setup lang="ts">
defineProps<{ title: string; subtitle?: string }>();
</script>

<style scoped>
.title {
  margin: 6px 0 16px;
}
.main {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.sub {
  margin-top: 6px;
  font-size: 13px;
  color: #909399;
}
</style>

