<template>
  <div>
    <PageTitle title="销售报表" subtitle="统计口径与参数约束以 docs/openapi.yaml 为准（PAID/SHIPPED/COMPLETED，按 paid_at 分组）。" />
    <el-card>
      <div class="toolbar">
        <el-date-picker
          v-model="range"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
        />
        <el-input-number v-model="topN" :min="1" :max="100" />
        <el-button type="primary" :loading="loading" @click="reload">查询</el-button>
      </div>

      <el-alert
        v-if="summary"
        :title="`订单数：${summary.orderCountSum}，销售额：¥${summary.salesAmountSum.toFixed(2)}`"
        type="info"
        show-icon
        :closable="false"
      />

      <el-table v-loading="loading" :data="items" style="width: 100%; margin-top: 12px">
        <el-table-column prop="date" label="日期" width="140" />
        <el-table-column prop="orderCount" label="订单数" width="120" />
        <el-table-column label="销售额" width="160">
          <template #default="{ row }"><MoneyText :value="row.salesAmount" /></template>
        </el-table-column>
      </el-table>

      <div v-if="!loading && items.length === 0" class="empty">
        <el-empty description="暂无数据" />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import type { SalesReportItem } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

function todayStr(offsetDays: number) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

const range = ref<[string, string] | null>([todayStr(-6), todayStr(0)]);
const topN = ref(10);

const items = ref<SalesReportItem[]>([]);
const loading = ref(false);

const summary = computed(() => {
  if (items.value.length === 0) return null;
  const orderCountSum = items.value.reduce((acc, it) => acc + it.orderCount, 0);
  const salesAmountSum = items.value.reduce((acc, it) => acc + it.salesAmount, 0);
  return { orderCountSum, salesAmountSum };
});

async function reload() {
  if (!range.value) return;
  const [from, to] = range.value;
  loading.value = true;
  try {
    const data = await api.salesReport({ from, to, groupBy: "day", topN: topN.value });
    items.value = data.items;
  } catch (e) {
    showApiError(e, "加载失败");
  } finally {
    loading.value = false;
  }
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
.empty {
  padding: 24px 0;
}
</style>

