<template>
  <div>
    <PageTitle title="商品详情" />
    <el-card v-loading="loading">
      <template v-if="product">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="商品">{{ product.name }}</el-descriptions-item>
          <el-descriptions-item label="价格"><MoneyText :value="product.price" /></el-descriptions-item>
          <el-descriptions-item label="库存">{{ product.stock }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="product.status === 'ON_SALE' ? 'success' : 'info'">
              {{ product.status === "ON_SALE" ? "在售" : "下架" }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="描述" :span="2">
            <span v-if="product.description">{{ product.description }}</span>
            <span v-else class="muted">无</span>
          </el-descriptions-item>
        </el-descriptions>

        <div class="actions">
          <el-input-number v-model="qty" :min="1" :max="999" />
          <el-button type="primary" :disabled="!canBuy" :loading="adding" @click="addToCart">加入购物车</el-button>
          <el-button @click="back">返回列表</el-button>
        </div>
        <el-alert
          v-if="product.status !== 'ON_SALE'"
          title="该商品已下架，暂不可购买。"
          type="info"
          show-icon
          :closable="false"
        />
        <el-alert
          v-else-if="product.stock <= 0"
          title="该商品库存不足。"
          type="warning"
          show-icon
          :closable="false"
        />
      </template>
      <template v-else-if="!loading">
        <el-empty description="商品不存在或已删除" />
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import { useAuthStore } from "@/stores/auth";
import type { ProductDetail } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const loading = ref(false);
const adding = ref(false);
const product = ref<ProductDetail | null>(null);
const qty = ref(1);

const canBuy = computed(() => {
  if (!product.value) return false;
  return product.value.status === "ON_SALE" && product.value.stock > 0;
});

async function load() {
  const id = Number(route.params.id);
  if (!Number.isFinite(id)) return;
  loading.value = true;
  try {
    product.value = await api.productDetail(id);
  } catch (e) {
    product.value = null;
    showApiError(e, "商品加载失败");
  } finally {
    loading.value = false;
  }
}

async function addToCart() {
  if (!product.value) return;
  if (!auth.isAuthed) {
    await router.push({ name: "login", query: { redirect: route.fullPath } });
    return;
  }
  adding.value = true;
  try {
    await api.addCartItem({ productId: product.value.id, quantity: qty.value });
    ElMessage.success("已加入购物车");
  } catch (e) {
    showApiError(e, "加入购物车失败");
  } finally {
    adding.value = false;
  }
}

function back() {
  void router.push({ name: "products" });
}

onMounted(() => void load());
</script>

<style scoped>
.actions {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-top: 16px;
  flex-wrap: wrap;
}
.muted {
  color: #909399;
}
</style>

