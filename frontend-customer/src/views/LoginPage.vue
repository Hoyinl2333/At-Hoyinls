<template>
  <div class="wrap">
    <el-card class="card">
      <PageTitle title="登录 / 注册" subtitle="使用邮箱注册并登录后即可下单与查看订单。" />
      <el-tabs v-model="active">
        <el-tab-pane label="登录" name="login">
          <el-form :model="loginForm" :rules="loginRules" ref="loginRef" label-width="80px" @submit.prevent="doLogin">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="loginForm.email" autocomplete="email" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="loginForm.password" type="password" show-password autocomplete="current-password" />
            </el-form-item>
            <el-form-item class="formActions">
              <el-button native-type="submit" type="primary" :loading="loading">登录并继续</el-button>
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
          <el-form :model="regForm" :rules="regRules" ref="regRef" label-width="80px" @submit.prevent="doRegister">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="regForm.email" autocomplete="email" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="regForm.password" type="password" show-password autocomplete="new-password" />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="regForm.nickname" maxlength="64" />
            </el-form-item>
            <el-form-item class="formActions">
              <el-button native-type="submit" type="primary" :loading="loading">注册</el-button>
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
const redirectTarget = computed(() => {
  const redirect = typeof route.query.redirect === "string" ? route.query.redirect : "";
  return redirect.startsWith("/") && !redirect.startsWith("//") ? redirect : "/products";
});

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
  if (loading.value) return;
  if (!loginRef.value) return;
  const ok = await loginRef.value.validate().catch(() => false);
  if (!ok) return;
  loading.value = true;
  try {
    await auth.doLogin(loginForm.email, loginForm.password);
    ElMessage.success("登录成功");
    await router.replace(redirectTarget.value);
  } catch (e) {
    showApiError(e, "登录失败，请检查邮箱或密码");
  } finally {
    loading.value = false;
  }
}

async function doRegister() {
  if (loading.value) return;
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
  background: var(--color-canvas);
  padding: 24px 12px;
}
.card {
  width: 520px;
  max-width: 100%;
  border: 1px solid var(--color-line);
  border-radius: 24px;
  box-shadow: none;
}

.card :deep(.el-card__body) {
  padding: 32px;
}

.card :deep(.el-button--primary) {
  min-width: 132px;
  min-height: 44px;
  border-color: var(--color-sage);
  border-radius: 12px;
  background: var(--color-sage);
  font-weight: 700;
  box-shadow: 0 8px 18px rgba(85, 124, 116, 0.16);
  transition: transform 180ms cubic-bezier(0.22, 1, 0.36, 1), box-shadow 180ms ease,
    background-color 180ms ease, border-color 180ms ease;
}

.card :deep(.formActions .el-form-item__content) {
  justify-content: flex-end;
}

.card :deep(.el-button--primary:hover:not(.is-disabled)) {
  border-color: #486c65;
  background: #486c65;
  box-shadow: 0 11px 24px rgba(85, 124, 116, 0.24);
  transform: translateY(-2px);
}

.card :deep(.el-button--primary:active:not(.is-disabled)) {
  box-shadow: 0 4px 10px rgba(85, 124, 116, 0.18);
  transform: translateY(1px) scale(0.98);
}

.card :deep(.el-button--primary.is-loading) {
  box-shadow: 0 5px 12px rgba(85, 124, 116, 0.14);
  transform: none;
}

.card :deep(.el-tabs__active-bar) {
  background: var(--color-sage);
}

.card :deep(.el-tabs__item.is-active),
.card :deep(.el-tabs__item:hover) {
  color: var(--color-sage);
}

.card :deep(.el-input__wrapper) {
  border-radius: 12px;
  box-shadow: 0 0 0 1px var(--color-line) inset;
}

.card :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--color-sage) inset;
}

@media (max-width: 520px) {
  .card :deep(.el-card__body) {
    padding: 24px 18px;
  }
}
</style>
