<template>
  <div class="wrap">
    <div class="box">
      <img :src="iconUrl" class="icon" alt="At Hoyinl's" />
      <div class="title">无权限访问</div>
      <div class="sub">请确认账号权限，或切换账号后重试。</div>
      <div class="actions">
        <button class="athoyinls-btn-secondary" type="button" @click="goHome">返回商品列表</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from "vue-router";
import iconUrl from "@/assets/brand/icon.png";

const router = useRouter();
function goHome() {
  void router.replace({ name: "products" });
}
</script>

<style scoped>
.wrap {
  padding: 24px 12px;
}
.box {
  background: var(--color-surface);
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 6px;
  padding: 26px 16px;
  text-align: center;
}
.icon {
  width: 74px;
  height: 74px;
  object-fit: contain;
  filter: grayscale(100%);
  opacity: 0.35;
}
.title {
  margin-top: 10px;
  font-size: 16px;
  font-weight: 800;
  color: var(--color-text);
}
.sub {
  margin-top: 4px;
  font-size: 13px;
  color: var(--color-text-secondary);
}
.actions {
  margin-top: 14px;
  display: flex;
  justify-content: center;
}
</style>
