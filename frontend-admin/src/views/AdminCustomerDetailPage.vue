<template>
  <div>
    <PageTitle title="客户详情" subtitle="事件流水按 createdAt desc / id desc 排序。" />

    <el-card v-loading="loadingDetail">
      <template v-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户ID">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ detail.email }}</el-descriptions-item>
          <el-descriptions-item label="角色" :span="2">
            <div class="roles">
              <el-tag v-for="r in detail.roles" :key="r" size="small" effect="plain">{{ r }}</el-tag>
            </div>
          </el-descriptions-item>
          <el-descriptions-item label="订单数">{{ detail.orderCount }}</el-descriptions-item>
          <el-descriptions-item label="最近活跃">{{ detail.lastActiveAt || "—" }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-card>

    <el-card style="margin-top: 12px" v-loading="loadingEvents">
      <template #header>
        <div class="eventsHeader">
          <div>事件流水</div>
          <el-button @click="goBack">返回列表</el-button>
        </div>
      </template>

      <div class="toolbar">
        <el-select v-model="type" placeholder="事件类型" clearable style="width: 220px">
          <el-option v-for="t in EVENT_TYPES" :key="t" :label="t" :value="t" />
        </el-select>
        <el-date-picker
          v-model="range"
          type="datetimerange"
          range-separator="至"
          start-placeholder="from"
          end-placeholder="to"
          style="width: 360px"
        />
        <el-button type="primary" :loading="loadingEvents" @click="reloadEvents">筛选</el-button>
      </div>

      <el-table :data="events" style="width: 100%">
        <el-table-column prop="createdAt" label="时间" min-width="200" />
        <el-table-column prop="eventType" label="类型" width="180" />
        <el-table-column prop="productId" label="商品ID" width="120" />
        <el-table-column prop="orderNo" label="订单号" min-width="220" />
        <el-table-column prop="paymentNo" label="支付单" min-width="200" />
        <el-table-column prop="quantity" label="数量" width="90" />
      </el-table>

      <div v-if="!loadingEvents && events.length === 0" class="empty">
        <el-empty description="暂无事件" />
      </div>

      <div class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next, sizes"
          :total="total"
          :page-size="size"
          :current-page="page"
          :page-sizes="[10, 20, 50]"
          @update:current-page="(p:number)=>{page=p; reloadEvents();}"
          @update:page-size="(s:number)=>{size=s; page=1; reloadEvents();}"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import type { CustomerDetail, CustomerEvent, CustomerEventType } from "@/shared/types";
import PageTitle from "@/views/components/PageTitle.vue";

const EVENT_TYPES: CustomerEventType[] = [
  "PRODUCT_VIEW",
  "ADD_TO_CART",
  "ORDER_CREATED",
  "PAYMENT_CONFIRMED",
  "ORDER_COMPLETED"
];

const route = useRoute();
const router = useRouter();

const userId = computed(() => Number(route.params.id));

const detail = ref<CustomerDetail | null>(null);
const loadingDetail = ref(false);

const type = ref<CustomerEventType | null>(null);
const range = ref<[Date, Date] | null>(null);
const page = ref(1);
const size = ref(20);
const total = ref(0);
const events = ref<CustomerEvent[]>([]);
const loadingEvents = ref(false);

async function loadDetail() {
  const id = userId.value;
  if (!Number.isFinite(id)) return;
  loadingDetail.value = true;
  try {
    detail.value = await api.adminCustomerDetail(id);
  } catch (e) {
    showApiError(e, "加载失败");
    detail.value = null;
  } finally {
    loadingDetail.value = false;
  }
}

async function reloadEvents() {
  const id = userId.value;
  if (!Number.isFinite(id)) return;
  loadingEvents.value = true;
  try {
    const from = range.value?.[0]?.toISOString();
    const to = range.value?.[1]?.toISOString();
    const data = await api.adminCustomerEvents(id, {
      page: page.value,
      size: size.value,
      type: type.value || undefined,
      from: from || undefined,
      to: to || undefined
    });
    events.value = data.items;
    total.value = data.total;
  } catch (e) {
    showApiError(e, "加载失败");
  } finally {
    loadingEvents.value = false;
  }
}

function goBack() {
  void router.push({ name: "adminCustomers" });
}

onMounted(async () => {
  await loadDetail();
  await reloadEvents();
});
</script>

<style scoped>
.roles {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.eventsHeader {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
.empty {
  padding: 24px 0;
}
</style>

