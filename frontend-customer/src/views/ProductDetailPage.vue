<template>
  <div>
    <PageTitle title="商品详情" />
    <el-card v-loading="loading" class="card">
      <template v-if="product">
        <div class="wrap">
          <div class="left">
            <el-image v-if="product.imageUrl" :src="product.imageUrl" fit="contain" class="hero">
              <template #error>
                <div class="heroFallback">
                  <img :src="iconUrl" class="fallbackLogo" alt="At Hoyinl's" />
                </div>
              </template>
            </el-image>
            <div v-else class="heroFallback">
              <img :src="iconUrl" class="fallbackLogo" alt="At Hoyinl's" />
            </div>
          </div>

          <div class="right">
            <div class="title">{{ product.name }}</div>

            <div class="ratingRow">
              <span class="stars" :aria-label="`评分 ${rating.toFixed(1)} / 5`">{{ starText(rating) }}</span>
              <span class="ratingCount">{{ ratingCount }}</span>
            </div>

            <div class="priceRow">
              <span class="currency">¥</span>
              <span class="priceInt">{{ priceParts(product.price).int }}</span>
              <span class="priceFrac">.{{ priceParts(product.price).frac }}</span>
            </div>
            <div class="refPrice">参考价 <del>¥{{ referencePrice }}</del></div>

            <div class="tags" v-if="visibleTags.length > 0">
              <span v-for="t in visibleTags" :key="t" class="tagChip">{{ t }}</span>
            </div>

            <div class="meta">
              <div class="metaLine" v-if="product.status === 'ON_SALE' && product.stock > 10">
                <span class="ok">✓ 次日达</span>
                <span class="muted"> | 库存充足</span>
              </div>
              <div class="metaLine" v-else-if="product.status === 'ON_SALE' && product.stock > 0">
                <span class="low">仅剩 {{ product.stock }} 件 - 欲购从速</span>
              </div>
              <div class="metaLine" v-else-if="product.status === 'ON_SALE'">
                <span class="low">暂时无货</span>
              </div>
              <div class="metaLine" v-else>
                <span class="muted">该商品已下架</span>
              </div>
            </div>

            <div class="actions">
              <el-input-number v-model="qty" :min="1" :max="999" />
              <button class="cta" type="button" :disabled="!canBuy || adding" @click="addToCart">
                {{ adding ? "加入中..." : "加入购物车" }}
              </button>
              <button class="linkBtn" type="button" @click="back">返回列表</button>
            </div>

            <div class="desc">
              <div class="descTitle">商品描述</div>
              <div v-if="product.description" class="descBody">{{ product.description }}</div>
              <div v-else class="descMuted">暂无描述</div>
            </div>
          </div>
        </div>

      </template>
      <template v-else-if="!loading">
        <div class="empty">
          <img :src="iconUrl" class="emptyIcon" alt="At Hoyinl's" />
          <div class="emptyTitle">商品不存在或已下架</div>
          <div class="emptySub">返回商品列表继续浏览。</div>
          <div class="emptyActions">
            <button class="athoyinls-btn-secondary" type="button" @click="back">返回商品列表</button>
          </div>
        </div>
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
import PageTitle from "@/views/components/PageTitle.vue";
import iconUrl from "@/assets/brand/icon.png";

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

const rating = computed(() => {
  const p = product.value;
  if (!p) return 4.2;
  const v = (p.id * 9301 + 49297) % 14;
  return 3.6 + v * 0.1;
});
const ratingCount = computed(() => {
  const p = product.value;
  if (!p) return "(—)";
  const v = (p.id * 233 + 97) % 900;
  return `(${100 + v})`;
});
const referencePrice = computed(() => {
  const p = product.value;
  if (!p) return "0.00";
  const ref = Math.max(p.price + 1, p.price * 1.18);
  return Number(ref).toFixed(2);
});

const visibleTags = computed(() => {
  const raw = Array.isArray(product.value?.tags) ? (product.value?.tags ?? []) : [];
  return raw
    .map((t) => (typeof t === "string" ? t.trim() : ""))
    .filter((t) => t.length > 0)
    .filter((t) => t.toLowerCase() !== "prime");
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

function starText(r: number) {
  const full = Math.max(0, Math.min(5, Math.round(r)));
  return "★".repeat(full) + "☆".repeat(5 - full);
}
function priceParts(price: number) {
  const fixed = Number(price).toFixed(2);
  const [int, frac] = fixed.split(".");
  return { int, frac };
}

onMounted(() => void load());
</script>

<style scoped>
.card {
  border-radius: 6px;
}
.wrap {
  display: grid;
  grid-template-columns: 360px 1fr;
  gap: 18px;
  align-items: start;
}
.left {
  position: sticky;
  top: 12px;
}
.hero {
  width: 100%;
  height: 360px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: #fff;
}
.heroFallback {
  width: 100%;
  height: 360px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: #fff;
}
.fallbackLogo {
  width: 84px;
  height: 84px;
  object-fit: contain;
  filter: grayscale(100%);
  opacity: 0.35;
}
.title {
  font-weight: 800;
  color: var(--color-text);
  font-size: 20px;
  line-height: 1.25;
}
.ratingRow {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.stars {
  color: var(--color-search-cta);
  font-size: 14px;
  letter-spacing: 0.6px;
}
.ratingCount {
  color: var(--color-text-secondary);
  font-size: 12px;
}
.priceRow {
  margin-top: 10px;
  color: var(--color-price);
  font-weight: 800;
  display: flex;
  align-items: baseline;
  gap: 1px;
}
.currency {
  font-size: 12px;
  font-weight: 700;
}
.priceInt {
  font-size: 28px;
  line-height: 1;
}
.priceFrac {
  font-size: 13px;
  font-weight: 700;
}
.refPrice {
  margin-top: 2px;
  font-size: 12px;
  color: var(--color-text-secondary);
}
.tags {
  margin-top: 10px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.tagChip {
  font-size: 12px;
  color: var(--color-text-secondary);
  border: 1px solid rgba(0, 0, 0, 0.12);
  padding: 2px 8px;
  border-radius: 999px;
  background: #fff;
}
.meta {
  margin-top: 12px;
  color: var(--color-text-secondary);
  font-size: 13px;
}
.metaLine {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.ok {
  font-weight: 700;
}
.low {
  color: var(--color-price);
  font-weight: 800;
}
.muted {
  color: var(--color-text-secondary);
}
.actions {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-top: 16px;
  flex-wrap: wrap;
}
.cta {
  border: 1px solid rgba(0, 0, 0, 0.22);
  background: var(--color-cta);
  color: var(--color-cta-text);
  border-radius: 999px;
  padding: 10px 14px;
  font-weight: 800;
  cursor: pointer;
}
.cta:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.cta:hover:not(:disabled) {
  filter: brightness(0.98);
}
.linkBtn {
  background: transparent;
  border: none;
  color: var(--color-link);
  font-weight: 800;
  cursor: pointer;
}
.linkBtn:hover {
  text-decoration: underline;
}
.desc {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid rgba(0, 0, 0, 0.08);
}
.descTitle {
  font-weight: 800;
  color: var(--color-text);
  margin-bottom: 6px;
}
.descBody {
  color: var(--color-text);
  line-height: 1.7;
  white-space: pre-wrap;
}
.descMuted {
  color: var(--color-text-secondary);
}
.empty {
  padding: 22px 12px;
  text-align: center;
}
.emptyIcon {
  width: 74px;
  height: 74px;
  object-fit: contain;
  filter: grayscale(100%);
  opacity: 0.35;
}
.emptyTitle {
  margin-top: 10px;
  font-size: 16px;
  font-weight: 800;
  color: var(--color-text);
}
.emptySub {
  margin-top: 4px;
  font-size: 13px;
  color: var(--color-text-secondary);
}
.emptyActions {
  margin-top: 14px;
  display: flex;
  justify-content: center;
}
@media (max-width: 860px) {
  .wrap {
    grid-template-columns: 1fr;
  }
  .left {
    position: static;
  }
  .hero,
  .heroFallback {
    height: 260px;
  }
}
</style>
