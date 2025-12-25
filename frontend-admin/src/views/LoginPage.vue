<template>
  <div class="wrap">
    <el-card class="card">
      <div class="brand">
        <img class="logo" :src="logoUrl" alt="At Hoyinl's" />
      </div>
      <PageTitle title="后台登录" subtitle="需要后台角色（ROLE_ADMIN / ROLE_ANALYST / ROLE_STAFF_*）。" />
      <el-form :model="form" :rules="rules" ref="refEl" label-width="80px" @submit.prevent>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" autocomplete="email" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password autocomplete="current-password" />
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
      <el-alert
        v-if="noAdmin"
        title="该账号没有后台权限（ROLE_ADMIN / ROLE_ANALYST / ROLE_STAFF_*）。"
        type="error"
        show-icon
        :closable="false"
      />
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
import logoUrl from "@/assets/brand/logo.png";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const form = reactive({ email: "", password: "" });
const loading = ref(false);
const noAdmin = ref(false);
const reason = computed(() => String(route.query.reason || ""));

const refEl = ref<FormInstance>();
const rules: FormRules = {
  email: [{ required: true, message: "请输入邮箱", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }]
};

async function doLogin() {
  if (!refEl.value) return;
  const ok = await refEl.value.validate().catch(() => false);
  if (!ok) return;
  loading.value = true;
  noAdmin.value = false;
  try {
    await auth.doLogin(form.email, form.password);
    if (!auth.isBackoffice) {
      noAdmin.value = true;
      auth.logout();
      return;
    }
    ElMessage.success("登录成功");
    const redirect = typeof route.query.redirect === "string" ? route.query.redirect : "/admin/products";
    await router.replace(redirect);
  } catch (e) {
    showApiError(e, "登录失败，请检查邮箱或密码");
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
  background: var(--color-bg);
  padding: 24px 12px;
}
.card {
  width: 520px;
  max-width: 100%;
}
.brand {
  display: flex;
  justify-content: center;
  margin-bottom: 10px;
}
.logo {
  height: 34px;
  width: auto;
  display: block;
}
</style>
