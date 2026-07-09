<template>
  <div>
    <div class="topbar">
      <div class="sortWrap">
        <span class="sortLabel">排序：</span>
        <el-select v-model="sort" class="sortSelect" placeholder="排序" :clearable="false">
          <el-option label="推荐" value="" />
          <el-option label="价格从低到高" value="price,asc" />
          <el-option label="价格从高到低" value="price,desc" />
          <el-option label="库存优先" value="stock,desc" />
        </el-select>
      </div>
    </div>

    <div v-loading="loading" class="grid">
      <div v-for="p in items" :key="p.id" class="card" @click="goDetail(p)" role="button" tabindex="0">
        <div class="media">
          <el-image v-if="p.imageUrl" :src="p.imageUrl" fit="contain" class="img">
            <template #error>
              <div class="imgFallback">
                <img :src="iconUrl" class="fallbackLogo" alt="At Hoyinl's" />
              </div>
            </template>
          </el-image>
          <div v-else class="imgFallback">
            <img :src="iconUrl" class="fallbackLogo" alt="At Hoyinl's" />
          </div>
        </div>

        <div class="body">
          <a class="name" href="#" @click.prevent.stop="goDetail(p)">{{ p.name }}</a>

          <div class="ratingRow">
            <span class="stars" :aria-label="`评分 ${mockRating(p).toFixed(1)} / 5`">
              {{ starText(mockRating(p)) }}
            </span>
            <span class="ratingCount">{{ mockRatingCount(p) }}</span>
          </div>

          <div class="priceRow">
            <span class="currency">¥</span>
            <span class="priceInt">{{ priceParts(p.price).int }}</span>
            <span class="priceFrac">.{{ priceParts(p.price).frac }}</span>
          </div>
          <div class="refPrice">
            参考价 <del>¥{{ mockReferencePrice(p.price) }}</del>
          </div>

          <div class="deliveryRow" v-if="p.status === 'ON_SALE'">
            <template v-if="p.stock > 10">
              <span class="ok">✓ 次日达</span>
            </template>
            <template v-else-if="p.stock > 0">
              <span class="low">仅剩 {{ p.stock }} 件 - 欲购从速</span>
            </template>
            <template v-else>
              <span class="low">暂时无货</span>
            </template>
          </div>
          <div class="deliveryRow" v-else>
            <span class="muted">已下架</span>
          </div>

          <div class="tags" v-if="visibleTags(p).length > 0">
            <span v-for="t in visibleTags(p)" :key="t" class="tagChip">{{ t }}</span>
          </div>

          <div class="actions">
            <button
              class="cta"
              type="button"
              :disabled="p.status !== 'ON_SALE' || p.stock <= 0 || addingId === p.id"
              @click.stop="quickAdd(p)"
            >
              {{ addingId === p.id ? "加入中..." : "加入购物车" }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <div v-if="!loading && items.length === 0" class="empty">
      <div class="emptyBox">
        <img :src="iconUrl" class="emptyIcon" alt="At Hoyinl's" />
        <div class="emptyTitle">没有找到相关商品</div>
        <div class="emptySub">换个关键词试试，或返回继续浏览热卖商品。</div>
        <div class="emptyActions">
          <button class="athoyinls-btn-secondary" type="button" @click="clearSearch">清空搜索</button>
          <button class="linkBtn" type="button" @click="goHome">返回商品列表</button>
        </div>
      </div>
    </div>

    <div class="pager">
      <el-pagination
        background
        layout="total, prev, pager, next, sizes"
        :total="total"
        :page-size="size"
        :current-page="page"
        :page-sizes="[12, 24, 48]"
        @update:current-page="(p:number)=>{page=p; pushQuery();}"
        @update:page-size="(s:number)=>{size=s; page=1; pushQuery();}"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import { useAuthStore } from "@/stores/auth";
import type { ProductSummary } from "@/shared/types";
import iconUrl from "@/assets/brand/icon.png";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const q = ref("");
const sort = ref<string>("");
const page = ref(1);
const size = ref(24);
const total = ref(0);
const items = ref<ProductSummary[]>([]);
const loading = ref(false);
const addingId = ref<number | null>(null);
const syncingFromRoute = ref(false);

const queryKey = computed(() => JSON.stringify({
  q: typeof route.query.q === "string" ? route.query.q : "",
  sort: typeof route.query.sort === "string" ? route.query.sort : "",
  page: typeof route.query.page === "string" ? route.query.page : "",
  size: typeof route.query.size === "string" ? route.query.size : ""
}));

function syncFromRoute() {
  syncingFromRoute.value = true;
  q.value = typeof route.query.q === "string" ? route.query.q : "";
  sort.value = typeof route.query.sort === "string" ? route.query.sort : "";
  page.value = Number(route.query.page ?? 1) || 1;
  size.value = Number(route.query.size ?? 24) || 24;
  syncingFromRoute.value = false;
}

async function reload() {
  loading.value = true;
  try {
    const data = await api.products({
      page: page.value,
      size: size.value,
      q: q.value || undefined,
      sort: sort.value || undefined
    });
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

async function quickAdd(p: ProductSummary) {
  if (!auth.isAuthed) {
    await router.push({ name: "login", query: { redirect: route.fullPath } });
    return;
  }
  addingId.value = p.id;
  try {
    await api.addCartItem({ productId: p.id, quantity: 1 });
    ElMessage.success("已加入购物车");
  } catch (e) {
    showApiError(e, "加入购物车失败");
  } finally {
    addingId.value = null;
  }
}

function pushQuery() {
  void router.push({
    name: "products",
    query: {
      ...(q.value ? { q: q.value } : {}),
      ...(sort.value ? { sort: sort.value } : {}),
      ...(page.value !== 1 ? { page: String(page.value) } : {}),
      ...(size.value !== 24 ? { size: String(size.value) } : {})
    }
  });
}

function clearSearch() {
  q.value = "";
  page.value = 1;
  pushQuery();
}

function goHome() {
  q.value = "";
  sort.value = "";
  page.value = 1;
  size.value = 24;
  pushQuery();
}

function mockRating(p: ProductSummary) {
  // deterministic mock rating: 3.5~4.9
  const v = (p.id * 9301 + 49297) % 14; // 0..13
  return 3.6 + v * 0.1;
}
function mockRatingCount(p: ProductSummary) {
  const v = (p.id * 233 + 97) % 900;
  return `(${100 + v})`;
}
function starText(rating: number) {
  const full = Math.max(0, Math.min(5, Math.round(rating)));
  return "★".repeat(full) + "☆".repeat(5 - full);
}
function priceParts(price: number) {
  const fixed = Number(price).toFixed(2);
  const [int, frac] = fixed.split(".");
  return { int, frac };
}
function mockReferencePrice(price: number) {
  const ref = Math.max(price + 1, price * 1.18);
  return Number(ref).toFixed(2);
}

function visibleTags(p: ProductSummary) {
  const raw = Array.isArray(p.tags) ? p.tags : [];
  return raw
    .map((t) => (typeof t === "string" ? t.trim() : ""))
    .filter((t) => t.length > 0)
    .filter((t) => t.toLowerCase() !== "prime")
    .slice(0, 4);
}

watch(queryKey, async () => {
  syncFromRoute();
  await reload();
});

watch(sort, () => {
  if (syncingFromRoute.value) return;
  page.value = 1;
  pushQuery();
});

onMounted(() => {
  syncFromRoute();
  void reload();
});
</script>

<style scoped>
.topbar {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  margin-bottom: 8px;
}
.sortWrap {
  display: flex;
  align-items: center;
  gap: 8px;
}
.sortLabel {
  color: var(--color-text-secondary);
  font-size: 13px;
}
.sortSelect :deep(.el-input__wrapper) {
  border-radius: 2px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}
.card {
  cursor: pointer;
  background: var(--color-surface);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 6px;
  overflow: hidden;
  transition: box-shadow 0.12s ease, border-color 0.12s ease;
  display: flex;
  flex-direction: column;
}
.card:hover {
  box-shadow: 0 2px 10px rgba(15, 17, 17, 0.12);
  border-color: rgba(0, 0, 0, 0.14);
}
.media {
  width: 100%;
  height: 190px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}
.img {
  width: 100%;
  height: 190px;
}
.imgFallback {
  width: 100%;
  height: 190px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
}
.fallbackLogo {
  width: 64px;
  height: 64px;
  object-fit: contain;
  filter: grayscale(100%);
  opacity: 0.35;
}
.body {
  padding: 12px;
  display: flex;
  flex-direction: column;
  flex: 1;
}
.name {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 14px;
  font-weight: 700;
  color: var(--color-link);
  line-height: 1.25;
  min-height: 34px;
}
.name:hover {
  text-decoration: underline;
}
.ratingRow {
  margin-top: 6px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.stars {
  color: var(--color-search-cta);
  font-size: 13px;
  letter-spacing: 0.5px;
}
.ratingCount {
  color: var(--color-text-secondary);
  font-size: 12px;
}
.priceRow {
  margin-top: 6px;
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
  font-size: 22px;
  line-height: 1;
}
.priceFrac {
  font-size: 12px;
  font-weight: 700;
}
.refPrice {
  margin-top: 2px;
  font-size: 12px;
  color: var(--color-text-secondary);
}
.muted {
  color: var(--color-text-secondary);
}
.deliveryRow {
  margin-top: 6px;
  font-size: 12px;
  color: var(--color-text-secondary);
  min-height: 16px;
}
.ok {
  font-weight: 700;
}
.low {
  color: var(--color-price);
  font-weight: 700;
}
.tags {
  margin-top: 8px;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.tagChip {
  font-size: 11px;
  color: var(--color-text-secondary);
  border: 1px solid rgba(0, 0, 0, 0.12);
  padding: 1px 6px;
  border-radius: 999px;
  background: #fff;
}
.actions {
  margin-top: auto;
  display: flex;
}
.cta {
  width: 100%;
  border: 1px solid rgba(0, 0, 0, 0.22);
  background: var(--color-cta);
  color: var(--color-cta-text);
  border-radius: 999px;
  padding: 8px 10px;
  font-weight: 700;
  cursor: pointer;
}
.cta:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.cta:hover:not(:disabled) {
  filter: brightness(0.98);
}
.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
.empty {
  padding: 12px 0 0;
}
.emptyBox {
  background: var(--color-surface);
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 6px;
  padding: 22px 16px;
  text-align: center;
}
.emptyIcon {
  width: 64px;
  height: 64px;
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
  gap: 10px;
  justify-content: center;
  flex-wrap: wrap;
}
.linkBtn {
  background: transparent;
  border: none;
  color: var(--color-link);
  font-weight: 700;
  cursor: pointer;
}
.linkBtn:hover {
  text-decoration: underline;
}
@media (max-width: 1100px) {
  .grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 860px) {
  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 520px) {
  .grid {
    grid-template-columns: repeat(1, minmax(0, 1fr));
  }
}
</style>
