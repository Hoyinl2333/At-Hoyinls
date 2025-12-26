<template>
  <div>
    <PageTitle title="下单" subtitle="从当前购物车创建订单；请求必须携带 Idempotency-Key（幂等键）。" />
    <el-card v-loading="loading">
      <template v-if="cart && cart.items.length > 0">
        <el-table :data="cart.items" style="width: 100%">
          <el-table-column prop="name" label="商品" min-width="240" />
          <el-table-column label="单价" width="120">
            <template #default="{ row }"><MoneyText :value="row.unitPrice" /></template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="100" />
          <el-table-column label="小计" width="120">
            <template #default="{ row }"><MoneyText :value="row.lineAmount" /></template>
          </el-table-column>
        </el-table>
        <div class="remark">
          <el-input v-model="remark" type="textarea" maxlength="200" show-word-limit placeholder="订单备注（可选）" />
        </div>
        <div class="footer">
          <div class="total">应付：<MoneyText :value="cart.totalAmount" /></div>
          <el-button type="primary" :loading="submitting" @click="submitOrder">提交订单</el-button>
          <el-button text @click="resetKey">重置幂等键</el-button>
        </div>
        <el-alert :title="`本次下单 Idempotency-Key：${idempotencyKey}`" type="info" show-icon :closable="false" />
      </template>
      <template v-else-if="!loading">
        <el-empty description="购物车为空">
          <el-button type="primary" @click="goProducts">去逛逛</el-button>
        </el-empty>
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import type { CartResponse } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

const router = useRouter();
const loading = ref(false);
const submitting = ref(false);
const cart = ref<CartResponse | null>(null);
const remark = ref("");
const idempotencyKey = ref(generateIdempotencyKey());

function generateIdempotencyKey() {
  return (typeof crypto !== "undefined" && "randomUUID" in crypto && typeof crypto.randomUUID === "function")
    ? crypto.randomUUID()
    : `k_${Date.now()}_${Math.random().toString(16).slice(2)}`;
}

async function loadCart() {
  loading.value = true;
  try {
    cart.value = await api.cart();
  } catch (e) {
    showApiError(e, "购物车加载失败");
  } finally {
    loading.value = false;
  }
}

function resetKey() {
  idempotencyKey.value = generateIdempotencyKey();
  ElMessage.success("已生成新的幂等键");
}

async function submitOrder() {
  submitting.value = true;
  try {
    const order = await api.createOrder(idempotencyKey.value, remark.value ? { remark: remark.value } : undefined);
    ElMessage.success(`下单成功：${order.orderNo}`);
    await router.replace({ name: "orderDetail", params: { orderNo: order.orderNo } });
  } catch (e) {
    showApiError(e, "下单失败");
  } finally {
    submitting.value = false;
  }
}

function goProducts() {
  void router.push({ name: "products" });
}

onMounted(() => void loadCart());
</script>

<style scoped>
.remark {
  margin: 12px 0;
}
.footer {
  margin: 8px 0 12px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  flex-wrap: wrap;
}
.total {
  color: #303133;
  font-weight: 600;
}
</style>
