<template>
  <div>
    <PageTitle title="客户管理" subtitle="按邮箱搜索；查看用户浏览/购买关键事件。" />
    <el-card>
      <div class="toolbar">
        <el-input v-model="q" placeholder="搜索邮箱" clearable @keyup.enter="reload" style="max-width: 360px" />
        <el-button type="primary" :loading="loading" @click="reload">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="items" style="width: 100%" @row-click="goDetail">
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="email" label="邮箱" min-width="260" />
        <el-table-column label="角色" min-width="220">
          <template #default="{ row }">
            <div class="roles">
              <el-tag v-for="r in row.roles" :key="r" size="small" effect="plain">{{ r }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="lastActiveAt" label="最近活跃" min-width="200" />
      </el-table>

      <div v-if="!loading && items.length === 0" class="empty">
        <el-empty description="暂无数据" />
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
import type { CustomerSummary } from "@/shared/types";
import PageTitle from "@/views/components/PageTitle.vue";

const router = useRouter();

const q = ref("");
const page = ref(1);
const size = ref(20);
const total = ref(0);
const items = ref<CustomerSummary[]>([]);
const loading = ref(false);

async function reload() {
  loading.value = true;
  try {
    const data = await api.adminCustomers({ page: page.value, size: size.value, q: q.value || undefined });
    items.value = data.items;
    total.value = data.total;
  } catch (e) {
    showApiError(e, "加载失败");
  } finally {
    loading.value = false;
  }
}

function goDetail(row: CustomerSummary) {
  void router.push({ name: "adminCustomerDetail", params: { id: String(row.id) } });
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
.roles {
  display: flex;
  gap: 6px;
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

