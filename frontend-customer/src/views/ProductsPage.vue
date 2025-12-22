<template>
  <div>
    <PageTitle title="商品" subtitle="支持搜索与分页；匿名可浏览。" />
    <el-card>
      <div class="toolbar">
        <el-input v-model="q" placeholder="搜索商品" clearable @keyup.enter="reload" style="max-width: 320px" />
        <el-select v-model="sort" placeholder="排序" clearable style="width: 180px">
          <el-option label="价格升序" value="price,asc" />
          <el-option label="价格降序" value="price,desc" />
          <el-option label="库存降序" value="stock,desc" />
        </el-select>
        <el-button type="primary" :loading="loading" @click="reload">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="items" style="width: 100%" @row-click="goDetail">
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="name" label="商品" min-width="240" />
        <el-table-column label="价格" width="120">
          <template #default="{ row }"><MoneyText :value="row.price" /></template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="100" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ON_SALE' ? 'success' : 'info'">
              {{ row.status === "ON_SALE" ? "在售" : "下架" }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="!loading && items.length === 0" class="empty">
        <el-empty description="暂无商品" />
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
import type { ProductSummary } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

const router = useRouter();

const q = ref("");
const sort = ref<string | null>(null);
const page = ref(1);
const size = ref(20);
const total = ref(0);
const items = ref<ProductSummary[]>([]);
const loading = ref(false);

async function reload() {
  loading.value = true;
  try {
    const data = await api.products({ page: page.value, size: size.value, q: q.value || undefined, sort: sort.value || undefined });
    items.value = data.items;
    total.value = data.total;
  } catch (e) {
    showApiError(e, "商品加载失败");
  } finally {
    loading.value = false;
  }
}

function goDetail(row: ProductSummary) {
  void router.push({ name: "productDetail", params: { id: String(row.id) } });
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

