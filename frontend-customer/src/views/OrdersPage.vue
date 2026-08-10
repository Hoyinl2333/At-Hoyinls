<template>
  <div>
    <PageTitle title="我的订单" />
    <el-card class="ordersCard">
      <div class="toolbar">
        <el-select v-model="status" class="statusSelect" placeholder="全部状态" clearable>
          <el-option v-for="option in statusOptions" :key="option.value" :label="option.label" :value="option.value" />
        </el-select>
        <el-button type="primary" :loading="loading" @click="reload">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="items" style="width: 100%" @row-click="goDetail">
        <el-table-column prop="orderNo" label="订单号" min-width="220" />
        <el-table-column label="状态" width="140">
          <template #default="{ row }">{{ orderStatusLabel(row.status) }}</template>
        </el-table-column>
        <el-table-column label="金额" width="120">
          <template #default="{ row }"><MoneyText :value="row.payAmount" /></template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="180" />
      </el-table>

      <div v-if="!loading && loadFailed" class="empty">
        <el-empty description="订单加载失败">
          <el-button type="primary" @click="reload">重新加载</el-button>
        </el-empty>
      </div>

      <div v-else-if="!loading && items.length === 0" class="empty">
        <el-empty description="暂无订单">
          <el-button type="primary" @click="goProducts">去逛逛</el-button>
        </el-empty>
      </div>

      <div class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next, sizes"
          :total="total"
          :page-size="size"
          :current-page="page"
          :page-sizes="[10, 20, 50]"
          @update:current-page="(p:number)=>{page=p; reload();}"
          @update:page-size="(s:number)=>{size=s; page=1; reload();}"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import type { OrderStatus, OrderSummary } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

const router = useRouter();

const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  CREATED: "待支付",
  PAID: "待发货",
  SHIPPED: "运输中",
  COMPLETED: "已完成",
  CANCELED: "已取消"
};

const statusOptions = (Object.entries(ORDER_STATUS_LABELS) as Array<[OrderStatus, string]>).map(([value, label]) => ({
  value,
  label
}));

const status = ref<OrderStatus | null>(null);
const page = ref(1);
const size = ref(20);
const total = ref(0);
const items = ref<OrderSummary[]>([]);
const loading = ref(false);
const loadFailed = ref(false);

function orderStatusLabel(value: OrderStatus) {
  return ORDER_STATUS_LABELS[value];
}

async function reload() {
  loading.value = true;
  loadFailed.value = false;
  try {
    const data = await api.myOrders({ page: page.value, size: size.value, status: status.value || undefined });
    items.value = data.items;
    total.value = data.total;
  } catch (e) {
    items.value = [];
    total.value = 0;
    loadFailed.value = true;
    showApiError(e, "订单加载失败");
  } finally {
    loading.value = false;
  }
}

function goDetail(row: OrderSummary) {
  void router.push({ name: "orderDetail", params: { orderNo: row.orderNo } });
}
function goProducts() {
  void router.push({ name: "products" });
}

onMounted(() => void reload());
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
.statusSelect {
  width: 160px;
}
.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
.empty {
  padding: 24px 0;
}

@media (max-width: 600px) {
  .statusSelect {
    width: 100%;
  }

  .toolbar :deep(.el-button) {
    width: 100%;
    margin-left: 0;
  }

  .pager {
    overflow-x: auto;
    justify-content: flex-start;
    padding-bottom: 4px;
  }
}
</style>
