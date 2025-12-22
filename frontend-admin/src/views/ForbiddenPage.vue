<template>
  <div class="wrap">
    <el-result icon="warning" title="无权限访问" sub-title="请确认账号具备 ROLE_ADMIN。">
      <template #extra>
        <el-button type="primary" @click="goLogin">返回登录</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from "vue-router";

const router = useRouter();
function goLogin() {
  void router.replace({ name: "login" });
}
</script>

<style scoped>
.wrap {
  padding: 48px 12px;
}
</style>

