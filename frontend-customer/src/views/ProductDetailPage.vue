<template>
  <article class="detailPage">
    <nav class="breadcrumb" aria-label="面包屑">
      <router-link :to="{ name: 'products' }">探索</router-link>
      <span aria-hidden="true">/</span>
      <span>{{ product?.name || "商品详情" }}</span>
    </nav>

    <div v-if="loading" class="detailSkeleton" aria-live="polite" aria-busy="true">
      <div class="skeletonVisual"></div>
      <div class="skeletonCopy">
        <span></span><span></span><span></span><span></span>
      </div>
      <span class="srOnly">正在加载商品详情</span>
    </div>

    <section v-else-if="loadError || !product" class="statePanel" role="alert">
      <img :src="iconUrl" alt="" />
      <h1>没有找到这件商品</h1>
      <p>{{ loadError || "它可能已被移除，请返回探索页继续浏览。" }}</p>
      <div class="stateActions">
        <button v-if="loadError" type="button" @click="load">重新加载</button>
        <router-link :to="{ name: 'products' }">返回探索</router-link>
      </div>
    </section>

    <template v-else>
      <section class="productHero" :aria-labelledby="`product-${product.id}-title`">
        <div class="gallery">
          <el-image v-if="product.imageUrl" :src="product.imageUrl" fit="contain" class="heroImage">
            <template #error>
              <img :src="iconUrl" alt="" class="heroFallback" />
            </template>
          </el-image>
          <img v-else :src="iconUrl" alt="" class="heroFallback" />
        </div>

        <div class="purchasePanel">
          <p class="eyebrow">At Hoyinl's 精选</p>
          <h1 :id="`product-${product.id}-title`">{{ product.name }}</h1>
          <p class="price">{{ formatPrice(product.price) }}</p>

          <div class="availability" :class="availabilityClass" role="status">
            <span class="statusDot" aria-hidden="true"></span>
            <span>{{ availabilityText }}</span>
          </div>
          <p v-if="canBuy" class="deliveryNote">配送信息将在结算时确认</p>

          <div class="divider"></div>

          <div class="quantityBlock">
            <label for="product-quantity">数量</label>
            <div class="stepper">
              <button type="button" aria-label="减少数量" :disabled="qty <= 1" @click="changeQty(-1)">−</button>
              <input
                id="product-quantity"
                v-model.number="qty"
                type="number"
                inputmode="numeric"
                min="1"
                :max="Math.max(product.stock, 1)"
                :disabled="!canBuy"
                @change="normalizeQty"
              />
              <button
                type="button"
                aria-label="增加数量"
                :disabled="!canBuy || qty >= product.stock"
                @click="changeQty(1)"
              >
                +
              </button>
            </div>
          </div>

          <div class="purchaseActions">
            <button class="primaryButton" type="button" :disabled="!canBuy || action !== null" @click="addToBag">
              {{ action === "bag" ? "正在加入…" : "加入购物袋" }}
            </button>
            <button class="secondaryButton" type="button" :disabled="!canBuy || action !== null" @click="buyNow">
              {{ action === "buy" ? "正在准备…" : "立即购买" }}
            </button>
          </div>

          <section v-if="product.description" class="description" aria-labelledby="description-title">
            <h2 id="description-title">商品介绍</h2>
            <p>{{ product.description }}</p>
          </section>
        </div>
      </section>
    </template>
  </article>
</template>

<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import { useAuthStore } from "@/stores/auth";
import type { ProductDetail } from "@/shared/types";
import iconUrl from "@/assets/brand/icon.png";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const loading = ref(true);
const loadError = ref("");
const product = ref<ProductDetail | null>(null);
const qty = ref(1);
const action = ref<"bag" | "buy" | null>(null);

const canBuy = computed(() => product.value?.status === "ON_SALE" && product.value.stock > 0);
const availabilityClass = computed(() => {
  if (!product.value || product.value.status !== "ON_SALE" || product.value.stock === 0) return "unavailable";
  if (product.value.stock <= 10) return "low";
  return "available";
});
const availabilityText = computed(() => {
  if (!product.value) return "";
  if (product.value.status !== "ON_SALE") return "该商品暂不可售";
  if (product.value.stock === 0) return "暂时无货";
  if (product.value.stock <= 10) return `仅余 ${product.value.stock} 件`;
  return "库存充足";
});

async function load() {
  const id = Number(route.params.id);
  if (!Number.isSafeInteger(id) || id <= 0) {
    product.value = null;
    loadError.value = "商品链接无效，请返回探索页重试。";
    loading.value = false;
    return;
  }

  loading.value = true;
  loadError.value = "";
  try {
    product.value = await api.productDetail(id);
    qty.value = 1;
  } catch {
    product.value = null;
    loadError.value = "商品暂时无法载入，请稍后重试。";
  } finally {
    loading.value = false;
  }
}

function normalizeQty() {
  const max = Math.max(product.value?.stock ?? 1, 1);
  const next = Number.isFinite(qty.value) ? Math.round(qty.value) : 1;
  qty.value = Math.min(max, Math.max(1, next));
}

function changeQty(delta: number) {
  qty.value += delta;
  normalizeQty();
}

async function requireLogin() {
  if (auth.isAuthed) return true;
  await router.push({ name: "login", query: { redirect: route.fullPath } });
  return false;
}

async function addItem(nextAction: "bag" | "buy") {
  if (!product.value || !canBuy.value || !(await requireLogin())) return false;
  normalizeQty();
  action.value = nextAction;
  try {
    await api.addCartItem({ productId: product.value.id, quantity: qty.value });
    window.dispatchEvent(new Event("athoyinls:cart-changed"));
    return true;
  } catch (error) {
    showApiError(error, "加入购物袋失败");
    return false;
  } finally {
    action.value = null;
  }
}

async function addToBag() {
  if (await addItem("bag")) ElMessage.success("已加入购物袋");
}

async function buyNow() {
  if (await addItem("buy")) await router.push({ name: "checkout" });
}

function formatPrice(value: number) {
  return new Intl.NumberFormat("zh-CN", {
    style: "currency",
    currency: "CNY",
    minimumFractionDigits: 0,
    maximumFractionDigits: 2
  }).format(Number(value));
}

watch(() => route.params.id, () => void load(), { immediate: true });
</script>

<style scoped>
.detailPage {
  padding: 26px 0 80px;
}

.srOnly {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
}

.breadcrumb {
  min-height: 48px;
  display: flex;
  align-items: center;
  gap: 12px;
  overflow: hidden;
  color: var(--color-muted);
  font-size: 0.82rem;
  white-space: nowrap;
}

.breadcrumb a {
  color: var(--color-muted);
}

.breadcrumb a:hover {
  color: var(--color-sage);
}

.breadcrumb span:last-child {
  overflow: hidden;
  text-overflow: ellipsis;
}

.productHero,
.detailSkeleton {
  display: grid;
  grid-template-columns: minmax(0, 1.38fr) minmax(340px, 1fr);
  gap: clamp(38px, 5vw, 68px);
  align-items: start;
}

.gallery,
.skeletonVisual {
  min-height: 620px;
  display: grid;
  place-items: center;
  overflow: hidden;
  border-radius: 24px;
  background: var(--color-sage-soft);
}

.heroImage,
.heroFallback {
  width: 90%;
  height: 560px;
  object-fit: contain;
}

.heroFallback {
  filter: grayscale(1);
  opacity: 0.2;
}

.purchasePanel {
  padding: clamp(20px, 4vw, 42px) 0 0;
}

.eyebrow {
  margin: 0 0 14px;
  color: var(--color-sage);
  font-family: var(--font-label);
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.2em;
}

h1 {
  margin: 0;
  overflow-wrap: anywhere;
  font-size: clamp(3rem, 5.6vw, 5.3rem);
  font-weight: 600;
  line-height: 0.98;
  letter-spacing: -0.06em;
  text-wrap: balance;
}

.price {
  margin: 28px 0 0;
  color: var(--color-ink);
  font-family: var(--font-label);
  font-size: clamp(1.3rem, 2vw, 1.7rem);
  font-weight: 550;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.025em;
}

.availability {
  margin-top: 20px;
  display: flex;
  align-items: center;
  gap: 9px;
  color: var(--color-success);
  font-size: 0.9rem;
}

.availability.low,
.availability.unavailable {
  color: var(--color-danger);
}

.statusDot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: currentColor;
}

.deliveryNote {
  margin: 10px 0 0;
  color: var(--color-muted);
  font-size: 0.82rem;
}

.divider {
  height: 1px;
  margin: 28px 0;
  background: var(--color-line);
}

.quantityBlock > label {
  display: block;
  margin-bottom: 10px;
  color: var(--color-ink);
  font-size: 0.86rem;
  font-weight: 620;
}

.stepper {
  width: 150px;
  height: 44px;
  display: grid;
  grid-template-columns: 44px 1fr 44px;
  overflow: hidden;
  border: 1px solid var(--color-line);
  border-radius: 10px;
  background: var(--color-surface);
}

.stepper button,
.stepper input {
  min-width: 0;
  border: 0;
  background: transparent;
  color: var(--color-ink);
  text-align: center;
}

.stepper button {
  font-size: 1.2rem;
  cursor: pointer;
}

.stepper button:hover:not(:disabled) {
  background: var(--color-sage-soft);
}

.stepper button:disabled {
  color: #b9b9b5;
  cursor: not-allowed;
}

.stepper input {
  appearance: textfield;
  outline: 0;
  font-variant-numeric: tabular-nums;
}

.stepper input::-webkit-inner-spin-button,
.stepper input::-webkit-outer-spin-button {
  appearance: none;
  margin: 0;
}

.purchaseActions {
  margin-top: 22px;
  display: grid;
  gap: 12px;
}

.primaryButton,
.secondaryButton {
  min-height: 52px;
  padding: 0 22px;
  border-radius: 12px;
  font-weight: 650;
  cursor: pointer;
  transition: background-color 160ms ease, border-color 160ms ease;
}

.primaryButton {
  border: 1px solid var(--color-sage);
  background: var(--color-sage);
  color: #fff;
}

.primaryButton:hover:not(:disabled) {
  border-color: #42675f;
  background: #42675f;
}

.secondaryButton {
  border: 1px solid var(--color-ink);
  background: transparent;
  color: var(--color-ink);
}

.secondaryButton:hover:not(:disabled) {
  border-color: var(--color-sage);
  background: var(--color-sage-soft);
}

.primaryButton:disabled,
.secondaryButton:disabled {
  opacity: 0.42;
  cursor: not-allowed;
}

.description {
  margin-top: 34px;
  padding-top: 28px;
  border-top: 1px solid var(--color-line);
}

.description h2 {
  margin: 0;
  color: var(--color-ink);
  font-size: 1.45rem;
  font-weight: 600;
}

.description p {
  margin: 12px 0 0;
  color: var(--color-muted);
  line-height: 1.8;
  white-space: pre-wrap;
}

.statePanel {
  min-height: 620px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
}

.statePanel img {
  width: 82px;
  height: 82px;
  filter: grayscale(1);
  opacity: 0.18;
}

.statePanel h1 {
  margin-top: 22px;
  font-size: clamp(1.8rem, 4vw, 2.6rem);
}

.statePanel p {
  max-width: 480px;
  margin: 14px 0 0;
  color: var(--color-muted);
  line-height: 1.7;
}

.stateActions {
  margin-top: 24px;
  display: flex;
  align-items: center;
  gap: 18px;
}

.stateActions button,
.stateActions a {
  padding: 10px 16px;
  border: 1px solid var(--color-sage);
  border-radius: 10px;
  background: transparent;
  color: var(--color-sage);
  cursor: pointer;
}

.skeletonVisual,
.skeletonCopy span {
  background: linear-gradient(90deg, #e9e9e5 25%, #f7f7f5 45%, #e9e9e5 65%);
  background-size: 220% 100%;
  animation: shimmer 1.4s ease-in-out infinite;
}

.skeletonCopy {
  padding-top: 52px;
}

.skeletonCopy span {
  width: 100%;
  height: 18px;
  margin-bottom: 24px;
  display: block;
  border-radius: 9px;
}

.skeletonCopy span:first-child {
  width: 38%;
  height: 12px;
}

.skeletonCopy span:nth-child(2) {
  width: 74%;
  height: 52px;
}

.skeletonCopy span:nth-child(3) {
  width: 34%;
  height: 30px;
  margin-top: 42px;
}

@keyframes shimmer {
  to {
    background-position: -220% 0;
  }
}

@media (max-width: 900px) {
  .productHero,
  .detailSkeleton {
    grid-template-columns: 1fr;
  }

  .gallery,
  .skeletonVisual {
    min-height: 520px;
  }

  .heroImage,
  .heroFallback {
    height: 470px;
  }

  .purchasePanel {
    padding-top: 0;
  }

  .purchaseActions {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 560px) {
  .detailPage {
    padding-top: 12px;
  }

  .gallery,
  .skeletonVisual {
    min-height: 360px;
    border-radius: 20px;
  }

  .heroImage,
  .heroFallback {
    height: 330px;
  }

  .productHero,
  .detailSkeleton {
    gap: 30px;
  }

  h1 {
    font-size: 2.45rem;
  }

  .purchaseActions {
    grid-template-columns: 1fr;
  }

  .statePanel {
    min-height: 520px;
  }
}
</style>
