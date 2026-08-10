<template>
  <main class="bag-page" aria-labelledby="bag-title">
    <header class="page-heading">
      <p class="eyebrow">你的选择</p>
      <h1 id="bag-title">购物袋</h1>
      <p class="heading-copy">{{ bagSummary }}</p>
    </header>

    <section v-if="loading" class="state-panel" aria-live="polite" aria-busy="true">
      <span class="spinner" aria-hidden="true"></span>
      <p>正在整理你的购物袋…</p>
    </section>

    <section v-else-if="loadError" class="state-panel" role="alert">
      <div class="state-mark" aria-hidden="true">!</div>
      <h2>暂时无法打开购物袋</h2>
      <p>{{ loadError }}</p>
      <button class="secondary-button" type="button" @click="loadCart">重新加载</button>
    </section>

    <section v-else-if="!cart || cart.items.length === 0" class="state-panel empty-panel">
      <div class="empty-bag" aria-hidden="true">◇</div>
      <h2>购物袋还是空的</h2>
      <p>从精选设备中，找到适合日常的那一件。</p>
      <button class="primary-button state-cta" type="button" @click="goProducts">开始探索</button>
    </section>

    <div v-else class="bag-layout">
      <section class="bag-panel" aria-label="购物袋商品">
        <article
          v-for="item in cart.items"
          :key="item.productId"
          class="bag-item"
          :aria-busy="isPending(item.productId)"
        >
          <div class="item-visual">
            <QuietProductThumbnail :product-id="item.productId" :alt="item.name" />
          </div>

          <div class="item-info">
            <h2>{{ item.name }}</h2>
            <p class="unit-price">单价 <MoneyText :value="item.unitPrice" /></p>
            <p class="line-price"><span>小计</span> <MoneyText :value="item.lineAmount" /></p>
          </div>

          <div class="item-controls">
            <span class="control-label" :id="`quantity-label-${item.productId}`">数量</span>
            <div class="stepper" role="group" :aria-labelledby="`quantity-label-${item.productId}`">
              <button
                type="button"
                :aria-label="`减少 ${item.name} 的数量`"
                :disabled="item.quantity <= 1 || isPending(item.productId)"
                @click="updateQuantity(item.productId, item.quantity - 1)"
              >
                −
              </button>
              <output :aria-label="`${item.name} 当前数量`">{{ item.quantity }}</output>
              <button
                type="button"
                :aria-label="`增加 ${item.name} 的数量`"
                :disabled="isPending(item.productId)"
                @click="updateQuantity(item.productId, item.quantity + 1)"
              >
                ＋
              </button>
            </div>
            <button
              class="remove-button"
              type="button"
              :disabled="isPending(item.productId)"
              @click="removeItem(item.productId)"
            >
              {{ isPending(item.productId) ? "处理中…" : "移除" }}
            </button>
          </div>

          <p v-if="itemErrors[item.productId]" class="item-error" role="alert">
            {{ itemErrors[item.productId] }}
          </p>
        </article>

        <button class="explore-link" type="button" @click="goProducts">
          <span aria-hidden="true">←</span> 继续探索
        </button>
      </section>

      <aside class="summary-panel" aria-labelledby="summary-title">
        <h2 id="summary-title">订单摘要</h2>
        <dl class="summary-list">
          <div>
            <dt>商品小计</dt>
            <dd><MoneyText :value="cart.totalAmount" /></dd>
          </div>
          <div>
            <dt>配送</dt>
            <dd class="muted">结算时确认</dd>
          </div>
          <div class="summary-total">
            <dt>应付总额</dt>
            <dd><MoneyText :value="cart.totalAmount" /></dd>
          </div>
        </dl>

        <button class="primary-button checkout-button" type="button" :disabled="hasPending" @click="goCheckout">
          去结算
        </button>
        <p class="security-line">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M7 10V7a5 5 0 0 1 10 0v3m-9 0h8a2 2 0 0 1 2 2v7H6v-7a2 2 0 0 1 2-2Z" />
          </svg>
          安全结算
        </p>
        <p class="summary-note">提交订单前可再次确认商品与地址。</p>
      </aside>
    </div>
  </main>
</template>

<script setup lang="ts">
import axios from "axios";
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { api } from "@/api";
import type { CartResponse } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import QuietProductThumbnail from "@/views/components/QuietProductThumbnail.vue";

type ErrorEnvelope = { code?: string };

const router = useRouter();
const loading = ref(true);
const cart = ref<CartResponse | null>(null);
const loadError = ref("");
const pendingProductIds = ref<Set<number>>(new Set());
const itemErrors = ref<Record<number, string>>({});
let cartMutationQueue: Promise<void> = Promise.resolve();

const hasPending = computed(() => pendingProductIds.value.size > 0);
const bagSummary = computed(() => {
  const count = cart.value?.items.reduce((sum, item) => sum + item.quantity, 0) ?? 0;
  return count > 0 ? `${count} 件商品，准备继续。` : "为下一次选择留一点空间。";
});

function errorCode(error: unknown): string {
  if (!axios.isAxiosError<ErrorEnvelope>(error)) return "";
  return error.response?.data?.code ?? "";
}

function friendlyError(error: unknown, fallback: string): string {
  const code = errorCode(error);
  if (code === "BIZ_STOCK_NOT_ENOUGH") return "库存不足，请减少数量后重试。";
  if (code === "AUTH_401_UNAUTHORIZED") return "登录已过期，请重新登录后继续。";
  if (axios.isAxiosError(error) && !error.response) return "网络连接不稳定，请稍后重试。";
  return fallback;
}

async function redirectAfterExpiredLogin(error: unknown) {
  if (errorCode(error) !== "AUTH_401_UNAUTHORIZED") return;
  await router.replace({ name: "login", query: { reason: "expired", redirect: "/cart" } });
}

async function loadCart() {
  loading.value = true;
  loadError.value = "";
  try {
    cart.value = await api.cart();
  } catch (error) {
    cart.value = null;
    loadError.value = friendlyError(error, "购物袋暂时无法加载，请稍后重试。");
    await redirectAfterExpiredLogin(error);
  } finally {
    loading.value = false;
  }
}

function isPending(productId: number) {
  return pendingProductIds.value.has(productId);
}

function setPending(productId: number, pending: boolean) {
  const next = new Set(pendingProductIds.value);
  if (pending) next.add(productId);
  else next.delete(productId);
  pendingProductIds.value = next;
}

function setItemError(productId: number, message: string) {
  itemErrors.value = { ...itemErrors.value, [productId]: message };
}

function notifyCartChanged() {
  window.dispatchEvent(new Event("athoyinls:cart-changed"));
}

function enqueueCartMutation(operation: () => Promise<void>) {
  const queuedOperation = cartMutationQueue.then(operation);
  cartMutationQueue = queuedOperation.catch(() => undefined);
  return queuedOperation;
}

async function updateQuantity(productId: number, quantity: number) {
  if (quantity < 1 || isPending(productId)) return;
  setPending(productId, true);
  setItemError(productId, "");
  try {
    await enqueueCartMutation(async () => {
      await api.updateCartItem(productId, { quantity });
      cart.value = await api.cart();
      notifyCartChanged();
      ElMessage.success("数量已更新");
    });
  } catch (error) {
    setItemError(productId, friendlyError(error, "数量未能更新，请重试。"));
    await redirectAfterExpiredLogin(error);
  } finally {
    setPending(productId, false);
  }
}

async function removeItem(productId: number) {
  if (isPending(productId)) return;
  setPending(productId, true);
  setItemError(productId, "");
  try {
    await enqueueCartMutation(async () => {
      await api.deleteCartItem(productId);
      cart.value = await api.cart();
      notifyCartChanged();
      ElMessage.success("已从购物袋移除");
    });
  } catch (error) {
    setItemError(productId, friendlyError(error, "暂时无法移除，请重试。"));
    await redirectAfterExpiredLogin(error);
  } finally {
    setPending(productId, false);
  }
}

function goCheckout() {
  if (hasPending.value) return;
  void router.push({ name: "checkout" });
}

function goProducts() {
  void router.push({ name: "products" });
}

onMounted(() => void loadCart());
</script>

<style scoped>
.bag-page {
  width: min(1240px, 100%);
  margin: 0 auto;
  padding: 64px 0 100px;
  color: var(--color-ink);
}

.page-heading {
  margin: 0 0 38px 4px;
}

.eyebrow {
  margin: 0 0 12px;
  color: var(--color-sage);
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.06em;
}

h1,
h2,
p {
  margin-top: 0;
}

h1 {
  margin-bottom: 10px;
  font-size: clamp(36px, 4.1vw, 54px);
  line-height: 1.08;
  letter-spacing: -0.04em;
}

.heading-copy {
  margin-bottom: 0;
  color: var(--color-muted);
  font-size: 17px;
}

.bag-layout {
  display: grid;
  grid-template-columns: minmax(0, 68fr) minmax(300px, 32fr);
  gap: 40px;
  align-items: start;
}

.bag-panel,
.summary-panel,
.state-panel {
  border: 1px solid var(--color-line);
  border-radius: 24px;
  background: var(--color-surface);
}

.bag-panel {
  padding: 8px 28px 24px;
}

.bag-item {
  position: relative;
  display: grid;
  grid-template-columns: 200px minmax(160px, 1fr) minmax(150px, auto);
  gap: 34px;
  align-items: center;
  min-height: 250px;
  padding: 28px 0;
}

.bag-item + .bag-item {
  border-top: 1px solid var(--color-line);
}

.item-visual {
  height: 196px;
}

.item-info h2 {
  margin-bottom: 9px;
  font-size: 21px;
  line-height: 1.25;
  letter-spacing: -0.02em;
}

.unit-price {
  margin-bottom: 16px;
  color: var(--color-muted);
  font-size: 13px;
}

.line-price {
  margin-bottom: 0;
  font-size: 19px;
  font-weight: 700;
}

.line-price span {
  margin-right: 6px;
  color: var(--color-muted);
  font-size: 12px;
  font-weight: 400;
}

.item-controls {
  display: grid;
  grid-template-columns: auto auto;
  gap: 8px 20px;
  align-items: center;
  justify-content: end;
}

.control-label {
  grid-column: 1 / -1;
  color: var(--color-muted);
  font-size: 13px;
}

.stepper {
  display: grid;
  grid-template-columns: 38px 44px 38px;
  height: 42px;
  overflow: hidden;
  border: 1px solid var(--color-line);
  border-radius: 12px;
  background: var(--color-surface);
}

.stepper button,
.stepper output {
  display: grid;
  place-items: center;
  min-width: 0;
  border: 0;
  background: transparent;
  color: var(--color-ink);
  font: inherit;
}

.stepper button {
  cursor: pointer;
  font-size: 18px;
}

.stepper button:hover:not(:disabled) {
  background: var(--color-sage-soft);
}

.stepper button:disabled {
  cursor: not-allowed;
  opacity: 0.35;
}

.remove-button,
.explore-link {
  border: 0;
  background: transparent;
  color: var(--color-sage);
  cursor: pointer;
  font: inherit;
}

.remove-button {
  padding: 8px 0;
}

.remove-button:hover:not(:disabled),
.explore-link:hover {
  text-decoration: underline;
  text-underline-offset: 4px;
}

.remove-button:disabled {
  cursor: wait;
  color: var(--color-muted);
}

.item-error {
  grid-column: 2 / -1;
  margin: -14px 0 0;
  color: var(--color-danger);
  font-size: 13px;
}

.explore-link {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  margin-top: 6px;
  padding: 10px 0;
  font-weight: 600;
}

.summary-panel {
  position: sticky;
  top: 88px;
  padding: 34px 34px 30px;
}

.summary-panel h2 {
  margin-bottom: 30px;
  font-size: 23px;
}

.summary-list {
  margin: 0;
}

.summary-list > div {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 20px;
}

.summary-list dt,
.summary-list dd {
  margin: 0;
}

.summary-list dd {
  text-align: right;
  font-weight: 600;
}

.summary-list .muted {
  color: var(--color-muted);
  font-weight: 400;
}

.summary-list .summary-total {
  margin: 28px 0 26px;
  padding-top: 28px;
  border-top: 1px solid var(--color-line);
  font-size: 21px;
  font-weight: 700;
}

.summary-total dd {
  font-size: 24px;
}

.primary-button,
.secondary-button {
  min-height: 48px;
  border-radius: 12px;
  padding: 0 24px;
  cursor: pointer;
  font: inherit;
  font-weight: 700;
}

.primary-button {
  border: 1px solid var(--color-sage);
  background: var(--color-sage);
  color: #fff;
}

.primary-button:hover:not(:disabled) {
  filter: brightness(0.94);
}

.primary-button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.secondary-button {
  border: 1px solid var(--color-line);
  background: var(--color-surface);
  color: var(--color-ink);
}

.checkout-button {
  width: 100%;
}

.security-line {
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: center;
  margin: 20px 0 16px;
  color: var(--color-muted);
  font-size: 14px;
}

.security-line svg {
  width: 17px;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.8;
}

.summary-note {
  margin-bottom: 0;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.6;
  text-align: center;
}

.state-panel {
  min-height: 360px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  text-align: center;
}

.state-panel h2 {
  margin-bottom: 10px;
  font-size: 24px;
}

.state-panel p {
  max-width: 440px;
  margin-bottom: 24px;
  color: var(--color-muted);
}

.state-mark,
.empty-bag {
  width: 56px;
  height: 56px;
  display: grid;
  place-items: center;
  margin-bottom: 20px;
  border-radius: 50%;
  background: var(--color-sage-soft);
  color: var(--color-sage);
  font-size: 26px;
}

.spinner {
  width: 30px;
  height: 30px;
  margin-bottom: 18px;
  border: 2px solid var(--color-line);
  border-top-color: var(--color-sage);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.state-cta {
  min-width: 150px;
}

button:focus-visible {
  outline: 3px solid color-mix(in srgb, var(--color-sage) 36%, transparent);
  outline-offset: 3px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 1024px) {
  .bag-page {
    padding: 48px 0 80px;
  }

  .bag-layout {
    grid-template-columns: minmax(0, 1fr) minmax(280px, 0.44fr);
    gap: 24px;
  }

  .bag-panel {
    padding-inline: 22px;
  }

  .bag-item {
    grid-template-columns: 150px 1fr;
    gap: 22px;
  }

  .item-visual {
    height: 150px;
  }

  .item-controls {
    grid-column: 2;
    justify-content: start;
  }

  .item-error {
    grid-column: 2;
    margin-top: -6px;
  }

  .summary-panel {
    padding-inline: 24px;
  }
}

@media (max-width: 768px) {
  .bag-page {
    padding-top: 36px;
  }

  .page-heading {
    margin-bottom: 26px;
  }

  .bag-layout {
    grid-template-columns: 1fr;
  }

  .summary-panel {
    position: static;
  }
}

@media (max-width: 520px) {
  .bag-page {
    padding: 28px 0 64px;
  }

  .bag-panel {
    padding: 0 18px 18px;
    border-radius: 20px;
  }

  .bag-item {
    grid-template-columns: 112px minmax(0, 1fr);
    gap: 16px;
    min-height: 0;
    padding: 22px 0;
  }

  .item-visual {
    height: 112px;
  }

  .item-info h2 {
    font-size: 18px;
  }

  .unit-price {
    margin-bottom: 8px;
  }

  .item-controls,
  .item-error {
    grid-column: 1 / -1;
  }

  .summary-panel {
    padding: 28px 22px 26px;
    border-radius: 20px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .spinner {
    animation: none;
  }
}
</style>
