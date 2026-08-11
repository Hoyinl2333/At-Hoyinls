<template>
  <div class="homePage">
    <section class="hero" aria-labelledby="home-hero-title">
      <h1 id="home-hero-title" class="srOnly">At Hoyinl's</h1>
      <picture class="heroArtwork" aria-hidden="true">
        <source :srcset="heroAvif" type="image/avif" />
        <source :srcset="heroWebp" type="image/webp" />
        <img
          class="heroImage"
          :src="heroPng"
          alt=""
          width="1672"
          height="696"
          fetchpriority="high"
          decoding="async"
        />
      </picture>
      <div class="heroActionLayer">
        <router-link class="primaryAction" :to="{ name: 'products' }">探索商品</router-link>
      </div>
    </section>

    <section id="featured" class="featuredSection" aria-labelledby="featured-title">
      <div class="sectionHeading">
        <h2 id="featured-title">精选商品</h2>
        <router-link class="allProductsLink" :to="{ name: 'products' }">查看全部</router-link>
      </div>

      <div v-if="loading" class="statePanel" role="status" aria-live="polite">
        <span class="loader" aria-hidden="true"></span>
        正在准备精选商品
      </div>

      <div v-else-if="errorMessage" class="statePanel errorPanel" role="alert">
        <strong>暂时无法载入精选商品</strong>
        <span>{{ errorMessage }}</span>
        <button type="button" @click="loadFeatured">重新加载</button>
      </div>

      <div v-else-if="featured.length === 0" class="statePanel">
        <strong>精选正在准备中</strong>
        <span>稍后回来看看，或进入探索页查看最新商品。</span>
        <router-link :to="{ name: 'products' }">前往探索</router-link>
      </div>

      <div v-else class="featuredGrid">
        <router-link
          v-for="(product, index) in featured"
          :key="product.id"
          class="productCard"
          :class="`productCard${index + 1}`"
          :style="{ animationDelay: `${index * 70}ms` }"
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
            <div class="productTitleRow">
              <h3>{{ product.name }}</h3>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h14M14 7l5 5-5 5" /></svg>
            </div>
            <div class="productMeta">
              <span class="price">{{ formatPrice(product.price) }}</span>
              <span v-if="product.status !== 'ON_SALE'" class="unavailable">暂不可售</span>
              <span v-else-if="product.stock > 0 && product.stock <= 10" class="lowStock">
                仅余 {{ product.stock }} 件
              </span>
            </div>
          </div>
        </router-link>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { api } from "@/api";
import type { ProductSummary } from "@/shared/types";
import iconUrl from "@/assets/brand/icon.png";
import heroAvif from "@/assets/brand/hero-hoyi-v1.avif";
import heroPng from "@/assets/brand/hero-hoyi-v1.png";
import heroWebp from "@/assets/brand/hero-hoyi-v1.webp";

const featured = ref<ProductSummary[]>([]);
const loading = ref(true);
const errorMessage = ref("");

function formatPrice(value: number) {
  return new Intl.NumberFormat("zh-CN", {
    style: "currency",
    currency: "CNY",
    minimumFractionDigits: 0,
    maximumFractionDigits: 2
  }).format(Number(value));
}

async function loadFeatured() {
  loading.value = true;
  errorMessage.value = "";
  try {
    const data = await api.products({ page: 1, size: 3 });
    featured.value = data.items.slice(0, 3);
  } catch {
    featured.value = [];
    errorMessage.value = "请检查网络连接后重试。";
  } finally {
    loading.value = false;
  }
}

onMounted(() => void loadFeatured());
</script>

<style scoped>
.homePage {
  padding-bottom: 76px;
  background: var(--color-canvas);
}

.hero {
  position: relative;
  height: clamp(440px, calc(70svh - 45px), 630px);
  overflow: hidden;
  background: var(--color-brand-ivory);
  isolation: isolate;
}

.heroArtwork {
  position: absolute;
  inset: 0;
  display: block;
}

.heroImage {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: contain;
  object-position: center;
}

.srOnly {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

.heroActionLayer {
  position: relative;
  z-index: 2;
  width: min(1240px, calc(100% - 40px));
  height: 100%;
  margin: 0 auto;
  pointer-events: none;
}

.primaryAction {
  position: absolute;
  bottom: clamp(28px, 4vw, 52px);
  right: clamp(20px, 9.5vw, 138px);
  min-width: 154px;
  min-height: 50px;
  padding: 0 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(38, 39, 41, 0.24);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.94);
  color: var(--color-brand-charcoal);
  font-weight: 650;
  font-family: var(--font-label);
  font-size: 0.82rem;
  letter-spacing: 0.1em;
  pointer-events: auto;
  transition: background-color 160ms ease, color 160ms ease, transform 160ms ease;
}

.primaryAction:hover {
  background: var(--color-brand-charcoal);
  color: #fff;
  transform: translateY(-1px);
}

.allProductsLink {
  color: var(--color-sage);
  font-family: var(--font-label);
  font-size: 0.8rem;
  font-weight: 650;
  letter-spacing: 0.08em;
  border-bottom: 1px solid currentColor;
}

.featuredSection {
  width: min(1240px, calc(100% - 40px));
  margin: 0 auto;
  scroll-margin-top: 84px;
  padding-top: clamp(64px, 7vw, 92px);
}

.sectionHeading {
  margin-bottom: 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

h2 {
  margin: 0;
  font-size: clamp(1.8rem, 2.8vw, 2.5rem);
  font-weight: 600;
  line-height: 1.1;
  letter-spacing: -0.04em;
  text-wrap: balance;
}

.featuredGrid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}

.productCard {
  overflow: hidden;
  display: flex;
  min-width: 0;
  flex-direction: column;
  border: 1px solid rgba(217, 217, 212, 0.74);
  border-radius: 22px;
  background: var(--color-surface);
  color: var(--color-ink);
  animation: productCardEnter 460ms cubic-bezier(0.22, 1, 0.36, 1) backwards;
  transition: border-color 180ms ease, transform 180ms ease;
}

@keyframes productCardEnter {
  from {
    opacity: 0;
    transform: translateY(14px);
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

.productMedia {
  aspect-ratio: 4 / 3;
  display: grid;
  place-items: center;
  overflow: hidden;
  background: var(--color-sage-soft);
}

.productCard2 .productMedia {
  background: var(--color-sky-mist);
}

.productCard3 .productMedia {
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
  padding: 20px 22px 22px;
}

.productTitleRow {
  display: flex;
  align-items: start;
  justify-content: space-between;
  gap: 18px;
}

.productTitleRow h3 {
  min-width: 0;
  margin: 0;
  overflow: hidden;
  color: var(--color-ink);
  font-size: clamp(1.32rem, 1.9vw, 1.62rem);
  font-weight: 600;
  line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.productTitleRow svg {
  width: 22px;
  flex: 0 0 22px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.5;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.productMeta {
  min-height: 24px;
  margin-top: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.price {
  font-family: var(--font-label);
  font-size: 0.96rem;
  letter-spacing: 0.035em;
  font-variant-numeric: tabular-nums;
}

.lowStock,
.unavailable {
  color: var(--color-danger);
  font-size: 0.78rem;
}

.statePanel {
  min-height: 260px;
  padding: 44px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  border: 1px solid var(--color-line);
  border-radius: 22px;
  background: var(--color-surface);
  color: var(--color-muted);
  text-align: center;
}

.statePanel strong {
  color: var(--color-ink);
  font-size: 1.15rem;
}

.statePanel button {
  margin-top: 6px;
  padding: 10px 16px;
  border: 1px solid var(--color-sage);
  border-radius: 10px;
  background: transparent;
  color: var(--color-sage);
  cursor: pointer;
}

.errorPanel {
  border-color: rgba(163, 60, 50, 0.28);
}

.loader {
  width: 24px;
  height: 24px;
  border: 2px solid var(--color-sage-soft);
  border-top-color: var(--color-sage);
  border-radius: 50%;
  animation: spin 800ms linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 820px) {
  .hero {
    height: clamp(300px, 42svh, 364px);
  }

  .heroActionLayer {
    width: calc(100% - 24px);
  }

  .primaryAction {
    bottom: 16px;
  }

  .featuredGrid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .productCard:last-child:nth-child(odd) {
    grid-column: 1 / -1;
  }
}

@media (max-width: 560px) {
  .homePage {
    padding-bottom: 52px;
  }

  .hero {
    height: clamp(280px, 42svh, 336px);
  }

  .primaryAction {
    bottom: 14px;
    right: 0;
    min-width: 142px;
    min-height: 48px;
    padding: 0 22px;
  }

  .featuredSection {
    width: calc(100% - 24px);
    padding-top: 64px;
  }

  .sectionHeading {
    align-items: start;
  }

  .featuredGrid {
    grid-template-columns: 1fr;
  }

  .productCard:last-child:nth-child(odd) {
    grid-column: auto;
  }

  .productInfo {
    padding: 18px;
  }

  .statePanel {
    min-height: 220px;
    padding: 28px 18px;
  }
}
</style>
