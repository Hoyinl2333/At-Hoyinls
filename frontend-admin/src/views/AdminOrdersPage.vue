<template>
  <div>
    <PageTitle title="订单列表" subtitle="支持筛选/分页；发货操作具备幂等与状态机校验（未支付发货应 409）。" />
    <el-card>
      <div class="toolbar">
        <el-select v-model="status" placeholder="状态" clearable style="width: 160px">
          <el-option label="CREATED" value="CREATED" />
          <el-option label="PAID" value="PAID" />
          <el-option label="SHIPPED" value="SHIPPED" />
          <el-option label="COMPLETED" value="COMPLETED" />
          <el-option label="CANCELED" value="CANCELED" />
        </el-select>
        <el-input v-model="orderNo" placeholder="订单号" clearable style="max-width: 240px" />
        <el-input v-model="userEmail" placeholder="用户邮箱" clearable style="max-width: 240px" />
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
        />
        <el-button type="primary" :loading="loading" @click="reload">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="items" style="width: 100%">
        <el-table-column prop="orderNo" label="订单号" min-width="240" />
        <el-table-column prop="status" label="状态" width="140" />
        <el-table-column label="金额" width="120">
          <template #default="{ row }"><MoneyText :value="row.payAmount" /></template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="180" />
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.status !== 'PAID'" @click="openShip(row.orderNo)">
              发货
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="!loading && items.length === 0" class="empty">
        <el-empty description="暂无订单" />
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

    <el-dialog v-model="shipDialogOpen" title="发货" width="520px" :close-on-click-modal="false">
      <el-form :model="shipForm" label-width="90px">
        <el-form-item label="订单号">
          <el-input :model-value="shipOrderNo" disabled />
        </el-form-item>
        <el-form-item label="承运商">
          <el-input v-model="shipForm.carrier" placeholder="可选" />
        </el-form-item>
        <el-form-item label="运单号">
          <el-input v-model="shipForm.trackingNo" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipDialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="shipping" @click="ship">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import type { OrderSummary } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

const status = ref<string | null>(null);
const orderNo = ref("");
const userEmail = ref("");
const dateRange = ref<[string, string] | null>(null);

const page = ref(1);
const size = ref(20);
const total = ref(0);
const items = ref<OrderSummary[]>([]);
const loading = ref(false);

const shipDialogOpen = ref(false);
const shipOrderNo = ref("");
const shipForm = reactive({ carrier: "", trackingNo: "" });
const shipping = ref(false);

function normalizeDateRange() {
  if (!dateRange.value) return { from: undefined, to: undefined };
  const [from, to] = dateRange.value;
  return { from, to };
}

async function reload() {
  loading.value = true;
  try {
    const { from, to } = normalizeDateRange();
    const data = await api.adminOrders({
      page: page.value,
      size: size.value,
      status: status.value || undefined,
      orderNo: orderNo.value || undefined,
      userEmail: userEmail.value || undefined,
      from,
      to
    });
    items.value = data.items;
    total.value = data.total;
  } catch (e) {
    showApiError(e, "加载失败");
  } finally {
    loading.value = false;
  }
}

function openShip(no: string) {
  shipOrderNo.value = no;
  shipForm.carrier = "";
  shipForm.trackingNo = "";
  shipDialogOpen.value = true;
}

async function ship() {
  if (!shipOrderNo.value) return;
  shipping.value = true;
  try {
    await api.shipOrder(shipOrderNo.value, {
      carrier: shipForm.carrier || null,
      trackingNo: shipForm.trackingNo || null
    });
    ElMessage.success("发货成功");
    shipDialogOpen.value = false;
    await reload();
  } catch (e) {
    showApiError(e, "发货失败");
  } finally {
    shipping.value = false;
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
.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
.empty {
  padding: 24px 0;
}
</style>
