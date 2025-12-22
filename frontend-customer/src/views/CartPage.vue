<template>
  <div>
    <PageTitle title="购物车" />
    <el-card v-loading="loading">
      <template v-if="cart && cart.items.length > 0">
        <el-table :data="cart.items" style="width: 100%">
          <el-table-column prop="productId" label="商品ID" width="100" />
          <el-table-column prop="name" label="商品" min-width="220" />
          <el-table-column label="单价" width="120">
            <template #default="{ row }"><MoneyText :value="row.unitPrice" /></template>
          </el-table-column>
          <el-table-column label="数量" width="160">
            <template #default="{ row }">
              <el-input-number
                :model-value="row.quantity"
                :min="1"
                :max="999"
                @change="(val:number)=>updateQty(row.productId, val)"
              />
            </template>
          </el-table-column>
          <el-table-column label="小计" width="120">
            <template #default="{ row }"><MoneyText :value="row.lineAmount" /></template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-popconfirm title="确认移除该商品？" @confirm="remove(row.productId)">
                <template #reference>
                  <el-button type="danger" link>移除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
        <div class="footer">
          <div class="total">合计：<MoneyText :value="cart.totalAmount" /></div>
          <el-button type="primary" @click="goCheckout">去结算</el-button>
        </div>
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
const cart = ref<CartResponse | null>(null);

async function load() {
  loading.value = true;
  try {
    cart.value = await api.cart();
  } catch (e) {
    showApiError(e, "购物车加载失败");
  } finally {
    loading.value = false;
  }
}

async function updateQty(productId: number, quantity: number) {
  try {
    await api.updateCartItem(productId, { quantity });
    ElMessage.success("已更新数量");
    await load();
  } catch (e) {
    showApiError(e, "更新失败");
  }
}

async function remove(productId: number) {
  try {
    await api.deleteCartItem(productId);
    ElMessage.success("已移除");
    await load();
  } catch (e) {
    showApiError(e, "移除失败");
  }
}

function goCheckout() {
  void router.push({ name: "checkout" });
}
function goProducts() {
  void router.push({ name: "products" });
}

onMounted(() => void load());
</script>

<style scoped>
.footer {
  margin-top: 12px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
}
.total {
  color: #303133;
  font-weight: 600;
}
</style>

