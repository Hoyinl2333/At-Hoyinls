<template>
  <div class="layout">
    <header class="header">
      <div class="brand" @click="goProducts">HoECommerce</div>
      <div class="nav">
        <el-button text @click="goProducts">商品</el-button>
        <el-button text @click="goCart">购物车</el-button>
        <el-button text @click="goOrders">订单</el-button>
      </div>
      <div class="user">
        <template v-if="auth.isAuthed">
          <span class="email">{{ auth.email }}</span>
          <el-button size="small" @click="logout">退出</el-button>
        </template>
        <template v-else>
          <el-button size="small" type="primary" @click="login">登录</el-button>
        </template>
      </div>
    </header>
    <main class="content">
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from "vue-router";
import { ElMessageBox } from "element-plus";
import { useAuthStore } from "@/stores/auth";

const router = useRouter();
const auth = useAuthStore();

function goProducts() {
  void router.push({ name: "products" });
}
function goCart() {
  void router.push({ name: "cart" });
}
function goOrders() {
  void router.push({ name: "orders" });
}
function login() {
  void router.push({ name: "login" });
}

async function logout() {
  await ElMessageBox.confirm("确认退出登录？", "退出登录", { confirmButtonText: "退出", cancelButtonText: "取消", type: "warning" });
  auth.logout();
  await router.push({ name: "products" });
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  background: #f5f7fa;
}
.header {
  height: 56px;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 0 16px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
}
.brand {
  font-weight: 700;
  cursor: pointer;
}
.nav {
  display: flex;
  gap: 4px;
}
.user {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 12px;
}
.email {
  color: #606266;
  font-size: 13px;
}
.content {
  max-width: 1080px;
  margin: 16px auto;
  padding: 0 16px;
}
</style>

