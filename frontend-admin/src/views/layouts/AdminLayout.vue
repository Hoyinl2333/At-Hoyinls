<template>
  <div class="layout">
    <aside class="sider">
      <div class="brand" @click="goHome" role="button" tabindex="0">
        <div class="brandInner">
          <img class="logo" :src="logoUrl" alt="At Hoyinl's" />
          <div class="brandText">
            <div class="brandName">At Hoyinl's</div>
            <div class="brandSub">ADMIN CONSOLE</div>
          </div>
        </div>
      </div>
      <el-menu :default-active="active" @select="onSelect" router>
        <el-menu-item v-if="canCatalog" index="/admin/products">商品管理</el-menu-item>
        <el-menu-item v-if="canOrder" index="/admin/orders">订单列表</el-menu-item>
        <el-menu-item v-if="canAnalyst" index="/admin/customers">客户管理</el-menu-item>
        <el-menu-item v-if="canAnalyst" index="/admin/reports/sales">销售报表</el-menu-item>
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
import logoUrl from "@/assets/brand/logo.png";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const active = computed(() => route.path);

const canCatalog = computed(() => auth.roles.includes("ROLE_ADMIN") || auth.roles.includes("ROLE_STAFF_CATALOG"));
const canOrder = computed(() => auth.roles.includes("ROLE_ADMIN") || auth.roles.includes("ROLE_STAFF_ORDER"));
const canAnalyst = computed(() => auth.roles.includes("ROLE_ADMIN") || auth.roles.includes("ROLE_ANALYST"));

function onSelect(path: string) {
  void router.push(path);
}

function goHome() {
  void router.push({ name: "adminProducts" });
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
  background: var(--color-bg);
}
.sider {
  background: var(--color-primary);
  border-right: none;
  display: flex;
  flex-direction: column;
}
.brand {
  height: 56px;
  display: flex;
  align-items: center;
  padding: 0 16px;
  font-weight: 700;
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
  background: var(--color-primary);
  cursor: pointer;
}
.brandInner {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.logo {
  height: 32px;
  width: auto;
  display: block;
}
.brandText {
  line-height: 1.05;
  color: #fff;
  min-width: 0;
}
.brandName {
  font-family: "Playfair Display", Georgia, "Times New Roman", serif;
  font-size: 19px;
  font-weight: 800;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.brandSub {
  font-size: 10px;
  letter-spacing: 0.12em;
  opacity: 0.85;
  margin-top: 2px;
}
.sider :deep(.el-menu) {
  background: transparent;
  border-right: none;
}
.sider :deep(.el-menu-item) {
  color: rgba(255, 255, 255, 0.92);
}
.sider :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
}
.sider :deep(.el-menu-item.is-active) {
  background: rgba(255, 255, 255, 0.14);
  color: #fff;
  font-weight: 800;
}
.user {
  margin-top: auto;
  padding: 12px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.email {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.86);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.content {
  padding: 16px;
  max-width: 1160px;
}
</style>
