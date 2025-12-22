<template>
  <div class="wrap">
    <el-card class="card">
      <PageTitle title="登录 / 注册" subtitle="使用邮箱注册并登录后即可下单与查看订单。" />
      <el-tabs v-model="active">
        <el-tab-pane label="登录" name="login">
          <el-form :model="loginForm" :rules="loginRules" ref="loginRef" label-width="80px" @submit.prevent>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="loginForm.email" autocomplete="email" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="loginForm.password" type="password" show-password autocomplete="current-password" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" @click="doLogin">登录</el-button>
            </el-form-item>
          </el-form>
          <el-alert
            v-if="reason === 'expired'"
            title="登录已过期，请重新登录。"
            type="warning"
            show-icon
            :closable="false"
          />
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <el-form :model="regForm" :rules="regRules" ref="regRef" label-width="80px" @submit.prevent>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="regForm.email" autocomplete="email" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="regForm.password" type="password" show-password autocomplete="new-password" />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="regForm.nickname" maxlength="64" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" @click="doRegister">注册</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import type { FormInstance, FormRules } from "element-plus";
import { showApiError } from "@/shared/http";
import { useAuthStore } from "@/stores/auth";
import PageTitle from "@/views/components/PageTitle.vue";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const active = ref<"login" | "register">("login");
const loading = ref(false);
const reason = computed(() => String(route.query.reason || ""));

const loginForm = reactive({ email: "", password: "" });
const regForm = reactive({ email: "", password: "", nickname: "" });

const loginRef = ref<FormInstance>();
const regRef = ref<FormInstance>();

const loginRules: FormRules = {
  email: [{ required: true, message: "请输入邮箱", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }]
};
const regRules: FormRules = {
  email: [{ required: true, message: "请输入邮箱", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码（至少 8 位）", trigger: "blur", min: 8 }],
  nickname: [{ max: 64, message: "昵称最多 64 字", trigger: "blur" }]
};

async function doLogin() {
  if (!loginRef.value) return;
  const ok = await loginRef.value.validate().catch(() => false);
  if (!ok) return;
  loading.value = true;
  try {
    await auth.doLogin(loginForm.email, loginForm.password);
    ElMessage.success("登录成功");
    const redirect = typeof route.query.redirect === "string" ? route.query.redirect : "/products";
    await router.replace(redirect);
  } catch (e) {
    showApiError(e, "登录失败，请检查邮箱或密码");
  } finally {
    loading.value = false;
  }
}

async function doRegister() {
  if (!regRef.value) return;
  const ok = await regRef.value.validate().catch(() => false);
  if (!ok) return;
  loading.value = true;
  try {
    await auth.doRegister(regForm.email, regForm.password, regForm.nickname);
    ElMessage.success("注册成功，请登录");
    loginForm.email = regForm.email;
    loginForm.password = "";
    active.value = "login";
  } catch (e) {
    showApiError(e, "注册失败，请稍后重试");
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.wrap {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  padding: 24px 12px;
}
.card {
  width: 520px;
  max-width: 100%;
}
</style>

