<template>
  <div class="layout">
    <aside class="sider">
      <div class="brand">HoECommerce Admin</div>
      <el-menu :default-active="active" @select="onSelect" router>
        <el-menu-item index="/admin/products">商品管理</el-menu-item>
        <el-menu-item index="/admin/orders">订单列表</el-menu-item>
        <el-menu-item index="/admin/reports/sales">销售报表</el-menu-item>
      </el-menu>
      <div class="user">
        <div class="email">{{ auth.email }}</div>
        <el-button size="small" @click="logout">退出</el-button>
      </div>
    </aside>
    <main class="content">
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessageBox } from "element-plus";
import { useAuthStore } from "@/stores/auth";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const active = computed(() => route.path);

function onSelect(path: string) {
  void router.push(path);
}

async function logout() {
  await ElMessageBox.confirm("确认退出管理端？", "退出登录", { confirmButtonText: "退出", cancelButtonText: "取消", type: "warning" });
  auth.logout();
  await router.replace({ name: "login" });
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 240px 1fr;
  background: #f5f7fa;
}
.sider {
  background: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
}
.brand {
  height: 56px;
  display: flex;
  align-items: center;
  padding: 0 16px;
  font-weight: 700;
  border-bottom: 1px solid #e4e7ed;
}
.user {
  margin-top: auto;
  padding: 12px 16px;
  border-top: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.email {
  font-size: 12px;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.content {
  padding: 16px;
  max-width: 1160px;
}
</style>

