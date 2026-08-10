<template>
  <div>
    <PageTitle title="订单详情" />

    <el-card v-loading="loading">
      <template v-if="order">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单号">{{ order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ orderStatusLabel(order.status) }}</el-descriptions-item>
          <el-descriptions-item label="金额"><MoneyText :value="order.payAmount" /></el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ order.createdAt }}</el-descriptions-item>
        </el-descriptions>

        <el-table :data="order.items" style="width: 100%; margin-top: 12px">
          <el-table-column prop="productName" label="商品" min-width="240" />
          <el-table-column label="单价" width="120">
            <template #default="{ row }"><MoneyText :value="row.unitPrice" /></template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="100" />
          <el-table-column label="小计" width="120">
            <template #default="{ row }"><MoneyText :value="row.lineAmount" /></template>
          </el-table-column>
        </el-table>

        <div class="actions">
          <el-button v-if="order.status === 'CREATED'" type="primary" :loading="payCreating" @click="createPayment">
            去支付
          </el-button>
          <el-button
            v-if="payment && payment.status !== 'SUCCESS'"
            type="success"
            :loading="confirming"
            @click="mockConfirm"
          >
            确认支付
          </el-button>

          <el-popconfirm v-if="order.status === 'CREATED'" title="确认取消该订单？" @confirm="cancel">
            <template #reference>
              <el-button type="danger" plain :loading="canceling">取消订单</el-button>
            </template>
          </el-popconfirm>

          <el-popconfirm v-if="order.status === 'SHIPPED'" title="确认已收到商品？" @confirm="confirmReceipt">
            <template #reference>
              <el-button type="primary" plain :loading="receiptConfirming">确认收货</el-button>
            </template>
          </el-popconfirm>

          <el-button :loading="shipLoading" @click="loadShipment">查询发货</el-button>
          <el-button @click="goOrders">返回订单列表</el-button>
        </div>

        <el-alert
          v-if="payment"
          :title="paymentMessage"
          type="info"
          show-icon
          :closable="false"
        />

        <div style="margin-top: 12px">
          <el-card v-if="shipment" shadow="never">
            <template #header>发货信息</template>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="订单号">{{ shipment.orderNo }}</el-descriptions-item>
              <el-descriptions-item label="状态">{{ shipmentStatusLabel(shipment.status) }}</el-descriptions-item>
              <el-descriptions-item label="承运商">{{ shipment.carrier || "—" }}</el-descriptions-item>
              <el-descriptions-item label="运单号">{{ shipment.trackingNo || "—" }}</el-descriptions-item>
            </el-descriptions>
          </el-card>
          <el-alert v-else-if="shipmentEmptyHint" title="暂无发货信息" type="info" show-icon :closable="false" />
        </div>
      </template>
      <template v-else-if="!loading">
        <el-empty v-if="errorState === 'not_found'" description="订单未找到">
          <el-button type="primary" @click="goProducts">去逛逛商品</el-button>
        </el-empty>
        <el-empty v-else-if="errorState === 'forbidden'" description="无权限访问该订单">
          <el-button type="primary" @click="goOrders">返回订单列表</el-button>
        </el-empty>
        <el-empty v-else description="订单加载失败">
          <el-button type="primary" @click="load">重试</el-button>
        </el-empty>
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import axios from "axios";
import { ElMessage } from "element-plus";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import type {
  OrderDetail,
  OrderStatus,
  PaymentSummary,
  ShipmentResponse,
  ShipmentStatus
} from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

const route = useRoute();
const router = useRouter();

const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  CREATED: "待支付",
  PAID: "待发货",
  SHIPPED: "运输中",
  COMPLETED: "已完成",
  CANCELED: "已取消"
};

const SHIPMENT_STATUS_LABELS: Record<ShipmentStatus, string> = {
  CREATED: "等待发货",
  SHIPPED: "运输中"
};

const loading = ref(false);
const order = ref<OrderDetail | null>(null);

const payCreating = ref(false);
const confirming = ref(false);
const canceling = ref(false);
const receiptConfirming = ref(false);
const payment = ref<PaymentSummary | null>(null);

const shipLoading = ref(false);
const shipment = ref<ShipmentResponse | null>(null);
const shipmentEmptyHint = ref(false);
const errorState = ref<"none" | "not_found" | "forbidden" | "unknown">("none");
const paymentMessage = computed(() => {
  if (!payment.value) return "";
  if (payment.value.status === "SUCCESS") return "支付已完成";
  if (payment.value.status === "FAILED") return "支付未完成，请重试";
  return "支付已准备，请继续完成支付";
});

function orderStatusLabel(value: OrderStatus) {
  return ORDER_STATUS_LABELS[value];
}

function shipmentStatusLabel(value: ShipmentStatus) {
  return SHIPMENT_STATUS_LABELS[value];
}

async function load() {
  loading.value = true;
  errorState.value = "none";
  try {
    const no = String(route.params.orderNo || "");
    if (!no) {
      await router.replace({ name: "orders" });
      return;
    }
    order.value = await api.orderDetail(no);
    shipment.value = null;
    shipmentEmptyHint.value = false;
  } catch (e) {
    order.value = null;
    if (axios.isAxiosError(e) && e.response?.status === 404) {
      errorState.value = "not_found";
      return;
    }
    if (axios.isAxiosError(e) && e.response?.status === 403) {
      errorState.value = "forbidden";
      return;
    }
    errorState.value = "unknown";
    showApiError(e, "订单加载失败");
  } finally {
    loading.value = false;
  }
}

async function createPayment() {
  if (!order.value) return;
  payCreating.value = true;
  try {
    payment.value = await api.createPayment({ orderNo: order.value.orderNo });
    ElMessage.success("支付已准备");
  } catch (e) {
    showApiError(e, "暂时无法开始支付");
  } finally {
    payCreating.value = false;
  }
}

async function mockConfirm() {
  if (!payment.value) return;
  confirming.value = true;
  try {
    payment.value = await api.mockConfirmPayment(payment.value.paymentNo);
    ElMessage.success("支付已确认");
    await load();
  } catch (e) {
    showApiError(e, "支付确认失败");
  } finally {
    confirming.value = false;
  }
}

async function cancel() {
  if (!order.value) return;
  canceling.value = true;
  try {
    await api.cancelOrder(order.value.orderNo);
    ElMessage.success("订单已取消");
    await load();
  } catch (e) {
    showApiError(e, "取消失败");
  } finally {
    canceling.value = false;
  }
}

async function confirmReceipt() {
  if (!order.value) return;
  receiptConfirming.value = true;
  try {
    const key =
      (typeof crypto !== "undefined" && "randomUUID" in crypto && typeof crypto.randomUUID === "function")
        ? crypto.randomUUID()
        : `k_${Date.now()}_${Math.random().toString(16).slice(2)}`;
    await api.confirmReceipt(order.value.orderNo, key);
    ElMessage.success("已确认收货");
    await load();
  } catch (e) {
    showApiError(e, "确认收货失败");
  } finally {
    receiptConfirming.value = false;
  }
}

async function loadShipment() {
  if (!order.value) return;
  shipLoading.value = true;
  shipment.value = null;
  shipmentEmptyHint.value = false;
  try {
    shipment.value = await api.shipment(order.value.orderNo);
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.status === 404) {
      shipmentEmptyHint.value = true;
      return;
    }
    showApiError(e, "查询发货失败");
  } finally {
    shipLoading.value = false;
  }
}

function goOrders() {
  void router.push({ name: "orders" });
}

function goProducts() {
  void router.push({ name: "products" });
}

onMounted(() => void load());
</script>

<style scoped>
.actions {
  margin: 12px 0;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
}
</style>
