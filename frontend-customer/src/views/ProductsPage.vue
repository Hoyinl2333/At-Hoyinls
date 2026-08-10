<template>
  <section class="productsPage" aria-labelledby="search-label">
    <form class="searchForm" role="search" @submit.prevent="submitSearch">
      <label id="search-label" class="srOnly" for="product-search">搜索商品</label>
      <input
        id="product-search"
        v-model="draftQ"
        type="search"
        name="q"
        autocomplete="off"
        placeholder="搜索商品"
      />
      <button class="searchButton" type="submit" aria-label="搜索">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="11" cy="11" r="6.8" />
          <path d="m16.1 16.1 4 4" />
        </svg>
      </button>
    </form>

    <div class="utilityRow">
      <p class="resultSummary" aria-live="polite">
        <template v-if="!loading && !loadError">
          {{ q ? `“${q}”的搜索结果` : "全部商品" }}<span>{{ total }} 件</span>
        </template>
      </p>
      <label class="sortControl">
        <span>排序</span>
        <select v-model="sort" @change="changeSort">
          <option value="">推荐</option>
          <option value="price,asc">价格从低到高</option>
          <option value="price,desc">价格从高到低</option>
        </select>
      </label>
    </div>

    <div v-if="loading" class="productGrid" aria-live="polite" aria-busy="true">
      <div v-for="index in 6" :key="index" class="skeletonCard">
        <div class="skeletonMedia"></div>
        <div class="skeletonLine skeletonName"></div>
        <div class="skeletonLine skeletonPrice"></div>
      </div>
      <span class="srOnly">正在加载商品</span>
    </div>

    <div v-else-if="loadError" class="statePanel" role="alert">
      <strong>商品暂时无法载入</strong>
      <p>{{ loadError }}</p>
      <button type="button" @click="reload">重新加载</button>
    </div>

    <div v-else-if="items.length === 0" class="statePanel">
      <strong>没有找到相关商品</strong>
      <p>试试更简短的关键词，或清除搜索查看全部商品。</p>
      <button v-if="q" type="button" @click="clearSearch">清除搜索</button>
    </div>

    <div v-else class="productGrid">
      <router-link
        v-for="(product, index) in items"
        :key="product.id"
        class="productCard"
        :class="`tone${(index % 3) + 1}`"
        :style="{ animationDelay: `${Math.min(index, 8) * 55}ms` }"
        :to="{ name: 'productDetail', params: { id: product.id } }"
      >
        <div class="productMedia">
          <el-image v-if="product.imageUrl" :src="product.imageUrl" fit="contain" class="productImage">
            <template #error>
              <img :src="iconUrl" alt="" class="productFallback" />
            </template>
          </el-image>
          <img v-else :src="iconUrl" alt="" class="productFallback" />
        </div>
        <div class="productInfo">
          <h2>{{ product.name }}</h2>
          <div class="productBottom">
            <span class="price">{{ formatPrice(product.price) }}</span>
            <span v-if="product.status !== 'ON_SALE'" class="unavailable">暂不可售</span>
            <span v-else-if="product.stock === 0" class="unavailable">暂时无货</span>
            <span v-else-if="product.stock <= 10" class="lowStock">仅余 {{ product.stock }} 件</span>
          </div>
        </div>
      </router-link>
    </div>

    <nav v-if="!loading && !loadError && totalPages > 1" class="pagination" aria-label="商品分页">
      <button type="button" :disabled="page <= 1" aria-label="上一页" @click="goPage(page - 1)">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m15 6-6 6 6 6" /></svg>
      </button>
      <span>第 {{ page }} / {{ totalPages }} 页</span>
      <button type="button" :disabled="page >= totalPages" aria-label="下一页" @click="goPage(page + 1)">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m9 6 6 6-6 6" /></svg>
      </button>
    </nav>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { api } from "@/api";
import type { ProductSummary } from "@/shared/types";
import iconUrl from "@/assets/brand/icon.png";

const PAGE_SIZE = 12;
const allowedSorts = new Set(["", "price,asc", "price,desc"]);
const route = useRoute();
const router = useRouter();

const draftQ = ref("");
const q = ref("");
const sort = ref("");
const page = ref(1);
const total = ref(0);
const items = ref<ProductSummary[]>([]);
const loading = ref(true);
const loadError = ref("");

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)));
const routeQueryKey = computed(() =>
  JSON.stringify({
    q: typeof route.query.q === "string" ? route.query.q : "",
    sort: typeof route.query.sort === "string" ? route.query.sort : "",
    page: typeof route.query.page === "string" ? route.query.page : ""
  })
);

function readRoute() {
  q.value = typeof route.query.q === "string" ? route.query.q.trim() : "";
  draftQ.value = q.value;
  const nextSort = typeof route.query.sort === "string" ? route.query.sort : "";
  sort.value = allowedSorts.has(nextSort) ? nextSort : "";
  const nextPage = Number(route.query.page ?? 1);
  page.value = Number.isInteger(nextPage) && nextPage > 0 ? nextPage : 1;
}

function queryFor(nextPage = page.value) {
  return {
    ...(q.value ? { q: q.value } : {}),
    ...(sort.value ? { sort: sort.value } : {}),
    ...(nextPage > 1 ? { page: String(nextPage) } : {})
  };
}

async function reload() {
  loading.value = true;
  loadError.value = "";
  try {
    const data = await api.products({
      page: page.value,
      size: PAGE_SIZE,
      q: q.value || undefined,
      sort: sort.value || undefined
    });
    items.value = data.items;
    total.value = data.total;
  } catch {
    items.value = [];
    total.value = 0;
    loadError.value = "请检查网络连接后重试。";
  } finally {
    loading.value = false;
  }
}

function submitSearch() {
  q.value = draftQ.value.trim();
  page.value = 1;
  void router.push({ name: "products", query: queryFor(1) });
}

function clearSearch() {
  draftQ.value = "";
  q.value = "";
  page.value = 1;
  void router.push({ name: "products", query: queryFor(1) });
}

function changeSort() {
  page.value = 1;
  void router.push({ name: "products", query: queryFor(1) });
}

function goPage(nextPage: number) {
  if (nextPage < 1 || nextPage > totalPages.value || nextPage === page.value) return;
  page.value = nextPage;
  void router.push({ name: "products", query: queryFor(nextPage) });
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function formatPrice(value: number) {
  return new Intl.NumberFormat("zh-CN", {
    style: "currency",
    currency: "CNY",
    minimumFractionDigits: 0,
    maximumFractionDigits: 2
  }).format(Number(value));
}

watch(routeQueryKey, () => {
  readRoute();
  void reload();
});

onMounted(() => {
  readRoute();
  void reload();
});
</script>

<style scoped>
.productsPage {
  padding: clamp(56px, 7vw, 96px) 0 76px;
}

.srOnly {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

.searchForm {
  width: min(760px, 100%);
  height: 64px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1fr 64px;
  overflow: hidden;
  border: 1px solid var(--color-line);
  border-radius: 16px;
  background: var(--color-surface);
  transition: border-color 160ms ease, box-shadow 160ms ease;
}

.searchForm:focus-within {
  border-color: var(--color-sage);
  box-shadow: 0 0 0 4px rgba(85, 124, 116, 0.1);
}

.searchForm input {
  min-width: 0;
  padding: 0 24px;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--color-ink);
  font-family: var(--font-display);
  font-size: 1.18rem;
  letter-spacing: -0.015em;
}

.searchForm input::placeholder {
  color: #8a8a8e;
}

.searchButton {
  display: grid;
  place-items: center;
  border: 0;
  background: transparent;
  color: var(--color-ink);
  cursor: pointer;
}

.searchButton:hover {
  background: var(--color-sage-soft);
}

.searchButton svg {
  width: 25px;
  height: 25px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.5;
  stroke-linecap: round;
}

.utilityRow {
  min-height: 86px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.resultSummary {
  margin: 0;
  color: var(--color-ink);
  font-family: var(--font-label);
  font-size: 0.78rem;
  font-weight: 650;
  letter-spacing: 0.1em;
}

.resultSummary span {
  margin-left: 10px;
  color: var(--color-muted);
  font-size: 0.8rem;
}

.sortControl {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--color-muted);
  font-family: var(--font-label);
  font-size: 0.76rem;
  letter-spacing: 0.08em;
}

.sortControl select {
  height: 42px;
  padding: 0 34px 0 14px;
  border: 1px solid var(--color-line);
  border-radius: 10px;
  outline: 0;
  background: var(--color-surface);
  color: var(--color-ink);
  cursor: pointer;
}

.sortControl select:focus-visible {
  border-color: var(--color-sage);
}

.productGrid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}

.productCard,
.skeletonCard {
  min-width: 0;
  overflow: hidden;
  border: 1px solid rgba(217, 217, 212, 0.76);
  border-radius: 20px;
  background: var(--color-surface);
}

.productCard {
  display: flex;
  flex-direction: column;
  color: var(--color-ink);
  animation: productCardEnter 440ms cubic-bezier(0.22, 1, 0.36, 1) backwards;
  transition: transform 180ms ease, border-color 180ms ease;
}

@keyframes productCardEnter {
  from {
    opacity: 0;
    transform: translateY(12px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.productCard:hover {
  border-color: rgba(85, 124, 116, 0.55);
  transform: translateY(-3px);
}

.productMedia,
.skeletonMedia {
  aspect-ratio: 4 / 3;
  display: grid;
  place-items: center;
  overflow: hidden;
  background: var(--color-sage-soft);
}

.tone2 .productMedia {
  background: var(--color-sky-mist);
}

.tone3 .productMedia {
  background: #eee9df;
}

.productImage,
.productFallback {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 220ms ease;
}

.productFallback {
  filter: grayscale(1);
  opacity: 0.2;
}

.productCard:hover .productImage {
  transform: scale(1.025);
}

.productInfo {
  min-height: 150px;
  padding: 24px;
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: space-between;
  gap: 30px;
}

.productInfo h2 {
  display: -webkit-box;
  margin: 0;
  overflow: hidden;
  color: var(--color-ink);
  font-size: clamp(1.42rem, 2vw, 1.72rem);
  font-weight: 600;
  line-height: 1.25;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.productBottom {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 14px;
}

.price {
  font-family: var(--font-label);
  font-size: 0.98rem;
  letter-spacing: 0.035em;
  font-variant-numeric: tabular-nums;
}

.lowStock,
.unavailable {
  color: var(--color-danger);
  font-size: 0.78rem;
  text-align: right;
}

.skeletonCard {
  padding-bottom: 26px;
}

.skeletonMedia,
.skeletonLine {
  background: linear-gradient(90deg, #ecece8 25%, #f7f7f5 45%, #ecece8 65%);
  background-size: 220% 100%;
  animation: shimmer 1.4s ease-in-out infinite;
}

.skeletonLine {
  height: 14px;
  margin: 24px 24px 0;
  border-radius: 7px;
}

.skeletonName {
  width: 56%;
}

.skeletonPrice {
  width: 28%;
  margin-top: 34px;
}

@keyframes shimmer {
  to {
    background-position: -220% 0;
  }
}

.statePanel {
  min-height: 390px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--color-muted);
  text-align: center;
}

.statePanel strong {
  color: var(--color-ink);
  font-size: 1.3rem;
  font-weight: 620;
}

.statePanel p {
  margin: 10px 0 0;
  line-height: 1.65;
}

.statePanel button {
  margin-top: 22px;
  padding: 10px 18px;
  border: 1px solid var(--color-sage);
  border-radius: 10px;
  background: transparent;
  color: var(--color-sage);
  cursor: pointer;
}

.pagination {
  margin-top: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 22px;
  color: var(--color-muted);
  font-size: 0.83rem;
}

.pagination button {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border: 1px solid var(--color-line);
  border-radius: 11px;
  background: var(--color-surface);
  color: var(--color-ink);
  cursor: pointer;
}

.pagination button:hover:not(:disabled) {
  border-color: var(--color-sage);
  background: var(--color-sage-soft);
}

.pagination button:disabled {
  opacity: 0.38;
  cursor: not-allowed;
}

.pagination svg {
  width: 20px;
  height: 20px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.5;
  stroke-linecap: round;
  stroke-linejoin: round;
}

@media (max-width: 900px) {
  .productGrid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 600px) {
  .productsPage {
    padding-top: 38px;
  }

  .searchForm {
    height: 58px;
    grid-template-columns: 1fr 56px;
  }

  .searchForm input {
    padding-left: 18px;
  }

  .utilityRow {
    min-height: 98px;
    align-items: center;
  }

  .resultSummary {
    max-width: 52%;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .resultSummary span {
    display: none;
  }

  .sortControl > span {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
  }

  .sortControl select {
    max-width: 158px;
  }

  .productGrid {
    grid-template-columns: 1fr;
  }

  .productInfo {
    min-height: 130px;
    padding: 20px;
  }
}
</style>
