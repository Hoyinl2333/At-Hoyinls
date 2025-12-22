<template>
  <div class="wrap">
    <el-result icon="warning" title="无权限访问" sub-title="请确认账号权限或切换账号后重试。">
      <template #extra>
        <el-button type="primary" @click="goHome">返回商品列表</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from "vue-router";

const router = useRouter();
function goHome() {
  void router.replace({ name: "products" });
}
</script>

<style scoped>
.wrap {
  padding: 48px 12px;
}
</style>

