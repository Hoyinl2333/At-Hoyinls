<template>
  <main class="checkout-page" aria-labelledby="checkout-title">
    <header class="page-heading">
      <p class="eyebrow">安全结算</p>
      <h1 id="checkout-title">确认订单</h1>

      <ol class="checkout-steps" aria-label="结算进度">
        <li class="complete">
          <span aria-hidden="true">✓</span>
          <strong>地址</strong>
        </li>
        <li class="current" aria-current="step">
          <span aria-hidden="true">2</span>
          <strong>配送</strong>
        </li>
        <li>
          <span aria-hidden="true">3</span>
          <strong>确认</strong>
        </li>
      </ol>
      <p class="heading-copy">请确认收货与商品信息。</p>
    </header>

    <section v-if="loading" class="state-panel" aria-live="polite" aria-busy="true">
      <span class="spinner" aria-hidden="true"></span>
      <p>正在准备结算信息…</p>
    </section>

    <section v-else-if="cartError && !cart" class="state-panel" role="alert">
      <div class="state-mark" aria-hidden="true">!</div>
      <h2>暂时无法进入结算</h2>
      <p>{{ cartError }}</p>
      <button class="secondary-button" type="button" @click="loadCheckout">重新加载</button>
    </section>

    <section v-else-if="!cart || cart.items.length === 0" class="state-panel">
      <div class="empty-mark" aria-hidden="true">◇</div>
      <h2>购物袋是空的</h2>
      <p>先挑选商品，再回来完成结算。</p>
      <button class="primary-button state-cta" type="button" @click="goProducts">开始探索</button>
    </section>

    <div v-else class="checkout-layout">
      <div class="checkout-content">
        <section class="checkout-section" aria-labelledby="address-title">
          <div class="section-heading">
            <div>
              <p class="section-index">01</p>
              <h2 id="address-title">收货地址</h2>
            </div>
            <button class="text-button" type="button" @click="openAddressDialog">添加新地址</button>
          </div>

          <div v-if="addressError" class="inline-error" role="alert">
            <span>{{ addressError }}</span>
            <button type="button" @click="loadAddresses()">重试</button>
          </div>

          <div v-else-if="addresses.length" class="address-list">
            <article
              v-for="address in addresses"
              :key="address.id"
              class="address-card"
              :class="{ selected: selectedAddressId === address.id }"
            >
              <label class="address-select">
                <input
                  v-model="selectedAddressId"
                  type="radio"
                  name="shipping-address"
                  :value="address.id"
                  :disabled="addressPendingId === address.id || submitting"
                />
                <span class="radio-mark" aria-hidden="true"></span>
                <span class="address-copy">
                  <span class="address-person">
                    <strong>{{ address.receiverName }}</strong>
                    <span>{{ maskPhone(address.receiverPhone) }}</span>
                    <span v-if="address.isDefault" class="default-badge">默认</span>
                  </span>
                  <span class="address-detail">
                    {{ address.province }} {{ address.city }} {{ address.district }} {{ address.detail }}
                    <template v-if="address.postalCode"> · {{ address.postalCode }}</template>
                  </span>
                </span>
              </label>

              <div class="address-actions" :aria-label="`${address.receiverName} 的地址操作`">
                <button type="button" :disabled="addressPendingId === address.id" @click="editAddress(address)">
                  编辑
                </button>
                <button
                  v-if="!address.isDefault"
                  type="button"
                  :disabled="addressPendingId === address.id"
                  @click="makeDefault(address)"
                >
                  设为默认
                </button>
                <button
                  class="danger-action"
                  type="button"
                  :disabled="addressPendingId === address.id"
                  @click="removeAddress(address)"
                >
                  {{ addressPendingId === address.id ? "处理中…" : "删除" }}
                </button>
              </div>
            </article>
          </div>

          <div v-else class="address-empty">
            <p>还没有可用的收货地址。</p>
            <button class="secondary-button" type="button" @click="openAddressDialog">添加收货地址</button>
          </div>
        </section>

        <section class="checkout-section" aria-labelledby="delivery-title">
          <div class="section-heading">
            <div>
              <p class="section-index">02</p>
              <h2 id="delivery-title">配送方式</h2>
            </div>
          </div>
          <div class="delivery-option">
            <span class="radio-mark selected" aria-hidden="true"></span>
            <div>
              <strong>标准配送</strong>
              <p>具体送达时间将在订单提交后更新</p>
            </div>
            <span class="delivery-price"><MoneyText :value="0" /></span>
          </div>
        </section>

        <section class="checkout-section" aria-labelledby="remark-title">
          <div class="section-heading">
            <div>
              <p class="section-index">03</p>
              <h2 id="remark-title">订单备注</h2>
            </div>
          </div>
          <label class="remark-field">
            <span class="sr-only">订单备注，选填，最多 200 字</span>
            <textarea
              v-model="remark"
              maxlength="200"
              rows="4"
              placeholder="选填：给订单留一句话"
            ></textarea>
            <span class="remark-count" aria-live="polite">{{ remark.length }} / 200</span>
          </label>
        </section>
      </div>

      <aside class="summary-panel" aria-labelledby="summary-title">
        <h2 id="summary-title">订单摘要</h2>
        <ul class="summary-products">
          <li v-for="item in cart.items" :key="item.productId">
            <div class="summary-visual">
              <QuietProductThumbnail :product-id="item.productId" :alt="item.name" />
            </div>
            <div class="summary-product-copy">
              <strong>{{ item.name }}</strong>
              <span>× {{ item.quantity }}</span>
            </div>
            <MoneyText :value="item.lineAmount" />
          </li>
        </ul>

        <dl class="summary-list">
          <div>
            <dt>商品小计</dt>
            <dd><MoneyText :value="cart.totalAmount" /></dd>
          </div>
          <div>
            <dt>配送费用</dt>
            <dd><MoneyText :value="0" /></dd>
          </div>
          <div class="summary-total">
            <dt>应付总额</dt>
            <dd><MoneyText :value="cart.totalAmount" /></dd>
          </div>
        </dl>

        <p v-if="submitError" class="submit-error" role="alert">{{ submitError }}</p>
        <p v-else-if="!selectedAddressId" class="submit-hint">请先选择或添加收货地址。</p>

        <button
          class="primary-button submit-button"
          type="button"
          :disabled="!selectedAddressId || submitting"
          :aria-busy="submitting"
          @click="submitOrder"
        >
          <span v-if="submitting" class="button-spinner" aria-hidden="true"></span>
          {{ submitting ? "正在安全提交…" : "确认并提交订单" }}
        </button>

        <p class="security-line">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M7 10V7a5 5 0 0 1 10 0v3m-9 0h8a2 2 0 0 1 2 2v7H6v-7a2 2 0 0 1 2-2Z" />
          </svg>
          安全提交
        </p>
        <p class="summary-note">提交后可在订单详情中查看进度。</p>
        <button class="return-link" type="button" :disabled="submitting" @click="goCart">返回购物袋</button>
      </aside>
    </div>

    <el-dialog
      v-model="addressDialogOpen"
      class="quiet-address-dialog"
      :title="editingAddressId == null ? '添加收货地址' : '编辑收货地址'"
      width="min(560px, calc(100vw - 32px))"
      :close-on-click-modal="!addressSubmitting"
      :close-on-press-escape="!addressSubmitting"
      :show-close="!addressSubmitting"
    >
      <form class="address-form" @submit.prevent="submitAddress">
        <label>
          <span>收件人</span>
          <input v-model.trim="addressForm.receiverName" required maxlength="64" autocomplete="name" />
        </label>
        <label>
          <span>手机号</span>
          <input
            v-model.trim="addressForm.receiverPhone"
            required
            maxlength="32"
            inputmode="tel"
            autocomplete="tel"
          />
        </label>
        <div class="form-row">
          <label>
            <span>省份</span>
            <input v-model.trim="addressForm.province" required maxlength="64" autocomplete="address-level1" />
          </label>
          <label>
            <span>城市</span>
            <input v-model.trim="addressForm.city" required maxlength="64" autocomplete="address-level2" />
          </label>
        </div>
        <label>
          <span>区县</span>
          <input v-model.trim="addressForm.district" required maxlength="64" autocomplete="address-level3" />
        </label>
        <label>
          <span>详细地址</span>
          <input v-model.trim="addressForm.detail" required maxlength="255" autocomplete="street-address" />
        </label>
        <label>
          <span>邮编 <small>选填</small></span>
          <input v-model.trim="addressForm.postalCode" maxlength="32" inputmode="numeric" autocomplete="postal-code" />
        </label>

        <p v-if="addressFormError" class="form-error" role="alert">{{ addressFormError }}</p>

        <div class="dialog-actions">
          <button type="button" class="secondary-button" :disabled="addressSubmitting" @click="addressDialogOpen = false">
            取消
          </button>
          <button type="submit" class="primary-button" :disabled="addressSubmitting">
            {{ addressSubmitting ? "正在保存…" : "保存地址" }}
          </button>
        </div>
      </form>
    </el-dialog>
  </main>
</template>

<script setup lang="ts">
import axios from "axios";
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { api } from "@/api";
import type { AddressRequest, AddressResponse, CartResponse, CreateOrderRequest } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import QuietProductThumbnail from "@/views/components/QuietProductThumbnail.vue";

type ErrorEnvelope = { code?: string };

const router = useRouter();
const loading = ref(true);
const cart = ref<CartResponse | null>(null);
const cartError = ref("");
const addresses = ref<AddressResponse[]>([]);
const addressError = ref("");
const selectedAddressId = ref<number | null>(null);
const remark = ref("");
const submitting = ref(false);
const submitError = ref("");
const idempotencyKey = ref(generateIdempotencyKey());
const cartIntentSignature = ref("");

const addressDialogOpen = ref(false);
const addressSubmitting = ref(false);
const addressPendingId = ref<number | null>(null);
const editingAddressId = ref<number | null>(null);
const addressFormError = ref("");
const addressForm = ref<AddressRequest>(emptyAddressForm());

function emptyAddressForm(): AddressRequest {
  return {
    receiverName: "",
    receiverPhone: "",
    province: "",
    city: "",
    district: "",
    detail: "",
    postalCode: ""
  };
}

function generateIdempotencyKey() {
  return typeof crypto !== "undefined" && typeof crypto.randomUUID === "function"
    ? crypto.randomUUID()
    : `order_${Date.now()}_${Math.random().toString(16).slice(2)}`;
}

function updateCartIntent(nextCart: CartResponse) {
  const nextSignature = JSON.stringify({
    items: nextCart.items.map((item) => [item.productId, item.quantity, item.unitPrice]),
    totalAmount: nextCart.totalAmount
  });
  if (cartIntentSignature.value && cartIntentSignature.value !== nextSignature) {
    idempotencyKey.value = generateIdempotencyKey();
  }
  cartIntentSignature.value = nextSignature;
  cart.value = nextCart;
}

function errorCode(error: unknown): string {
  if (!axios.isAxiosError<ErrorEnvelope>(error)) return "";
  return error.response?.data?.code ?? "";
}

function friendlyError(error: unknown, fallback: string): string {
  const code = errorCode(error);
  if (code === "AUTH_401_UNAUTHORIZED") return "登录已过期，请重新登录后继续。";
  if (code === "BIZ_STOCK_NOT_ENOUGH") return "部分商品库存不足，请返回购物袋调整后重试。";
  if (code === "BIZ_IDEMPOTENCY_CONFLICT") return "订单信息发生变化，请返回购物袋确认后重试。";
  if (axios.isAxiosError(error) && !error.response) return "网络连接不稳定，请稍后重试。";
  return fallback;
}

async function redirectAfterExpiredLogin(error: unknown) {
  if (errorCode(error) !== "AUTH_401_UNAUTHORIZED") return;
  await router.replace({ name: "login", query: { reason: "expired", redirect: "/checkout" } });
}

function chooseAddress(items: AddressResponse[], preferredId?: number) {
  const currentId = preferredId ?? selectedAddressId.value;
  if (currentId && items.some((address) => address.id === currentId)) {
    selectedAddressId.value = currentId;
    return;
  }
  selectedAddressId.value = items.find((address) => address.isDefault)?.id ?? items[0]?.id ?? null;
}

async function loadCheckout() {
  loading.value = true;
  cartError.value = "";
  addressError.value = "";

  const [cartResult, addressResult] = await Promise.allSettled([api.cart(), api.addresses()]);

  if (cartResult.status === "fulfilled") {
    updateCartIntent(cartResult.value);
  } else {
    cart.value = null;
    cartError.value = friendlyError(cartResult.reason, "结算信息暂时无法加载，请稍后重试。");
  }

  if (addressResult.status === "fulfilled") {
    addresses.value = addressResult.value.items;
    chooseAddress(addresses.value);
  } else {
    addresses.value = [];
    selectedAddressId.value = null;
    addressError.value = friendlyError(addressResult.reason, "收货地址暂时无法加载，请稍后重试。");
  }

  const authFailure = [cartResult, addressResult].find(
    (result) => result.status === "rejected" && errorCode(result.reason) === "AUTH_401_UNAUTHORIZED"
  );
  if (authFailure?.status === "rejected") await redirectAfterExpiredLogin(authFailure.reason);
  loading.value = false;
}

async function loadAddresses(preferredId?: number) {
  addressError.value = "";
  try {
    const response = await api.addresses();
    addresses.value = response.items;
    chooseAddress(response.items, preferredId);
  } catch (error) {
    addressError.value = friendlyError(error, "收货地址暂时无法加载，请稍后重试。");
    await redirectAfterExpiredLogin(error);
  }
}

function openAddressDialog() {
  editingAddressId.value = null;
  addressForm.value = emptyAddressForm();
  addressFormError.value = "";
  addressDialogOpen.value = true;
}

function editAddress(address: AddressResponse) {
  editingAddressId.value = address.id;
  addressForm.value = {
    receiverName: address.receiverName,
    receiverPhone: address.receiverPhone,
    province: address.province,
    city: address.city,
    district: address.district,
    detail: address.detail,
    postalCode: address.postalCode ?? ""
  };
  addressFormError.value = "";
  addressDialogOpen.value = true;
}

async function submitAddress() {
  if (addressSubmitting.value) return;
  addressSubmitting.value = true;
  addressFormError.value = "";
  try {
    const address = editingAddressId.value == null
      ? await api.createAddress(addressForm.value)
      : await api.updateAddress(editingAddressId.value, addressForm.value);
    addressDialogOpen.value = false;
    await loadAddresses(address.id);
    ElMessage.success(editingAddressId.value == null ? "地址已添加" : "地址已更新");
  } catch (error) {
    addressFormError.value = friendlyError(error, "地址未能保存，请检查后重试。");
    await redirectAfterExpiredLogin(error);
  } finally {
    addressSubmitting.value = false;
  }
}

async function makeDefault(address: AddressResponse) {
  if (addressPendingId.value != null) return;
  addressPendingId.value = address.id;
  try {
    await api.setDefaultAddress(address.id);
    await loadAddresses(address.id);
    ElMessage.success("已设为默认地址");
  } catch (error) {
    ElMessage.error(friendlyError(error, "默认地址未能更新，请重试。"));
    await redirectAfterExpiredLogin(error);
  } finally {
    addressPendingId.value = null;
  }
}

async function removeAddress(address: AddressResponse) {
  if (addressPendingId.value != null) return;
  try {
    await ElMessageBox.confirm("删除后将无法在本次结算中使用该地址。", "删除收货地址", {
      confirmButtonText: "删除",
      cancelButtonText: "取消",
      type: "warning"
    });
  } catch {
    return;
  }

  addressPendingId.value = address.id;
  try {
    await api.deleteAddress(address.id);
    await loadAddresses();
    ElMessage.success("地址已删除");
  } catch (error) {
    ElMessage.error(friendlyError(error, "地址未能删除，请重试。"));
    await redirectAfterExpiredLogin(error);
  } finally {
    addressPendingId.value = null;
  }
}

async function submitOrder() {
  if (submitting.value) return;
  submitError.value = "";
  if (!selectedAddressId.value) {
    submitError.value = "请先选择或添加收货地址。";
    return;
  }
  if (!cart.value?.items.length) {
    submitError.value = "购物袋是空的，请先选择商品。";
    return;
  }

  submitting.value = true;
  try {
    const trimmedRemark = remark.value.trim();
    const body: CreateOrderRequest = {
      addressId: selectedAddressId.value,
      ...(trimmedRemark ? { remark: trimmedRemark } : {})
    };
    const order = await api.createOrder(idempotencyKey.value, body);
    idempotencyKey.value = generateIdempotencyKey();
    window.dispatchEvent(new Event("athoyinls:cart-changed"));
    ElMessage.success("订单提交成功");
    await router.replace({ name: "orderDetail", params: { orderNo: order.orderNo } });
  } catch (error) {
    submitError.value = friendlyError(error, "订单暂时未能提交，请稍后重试。已为你保留本次提交信息。");
    await redirectAfterExpiredLogin(error);
  } finally {
    submitting.value = false;
  }
}

function maskPhone(phone: string) {
  const value = phone.trim();
  if (value.length < 8) return value;
  return `${value.slice(0, 3)} **** ${value.slice(-4)}`;
}

function goProducts() {
  void router.push({ name: "products" });
}

function goCart() {
  if (submitting.value) return;
  void router.push({ name: "cart" });
}

onMounted(() => void loadCheckout());
</script>

<style scoped>
.checkout-page {
  width: min(1240px, 100%);
  margin: 0 auto;
  padding: 54px 0 100px;
  color: var(--color-ink);
}

.page-heading {
  margin: 0 0 34px 4px;
}

.eyebrow,
.section-index {
  margin: 0;
  color: var(--color-sage);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

h1,
h2,
p {
  margin-top: 0;
}

h1 {
  margin: 12px 0 24px;
  font-size: clamp(36px, 4vw, 52px);
  line-height: 1.08;
  letter-spacing: -0.04em;
}

.heading-copy {
  margin: 18px 0 0;
  color: var(--color-muted);
  font-size: 16px;
}

.checkout-steps {
  width: min(560px, 100%);
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  margin: 0;
  padding: 0;
  list-style: none;
}

.checkout-steps li {
  position: relative;
  display: grid;
  grid-template-columns: 30px 1fr;
  gap: 8px;
  align-items: center;
  color: var(--color-muted);
  font-size: 13px;
}

.checkout-steps li:not(:last-child)::after {
  position: absolute;
  top: 15px;
  left: 38px;
  right: 8px;
  height: 1px;
  background: var(--color-line);
  content: "";
}

.checkout-steps li > span {
  position: relative;
  z-index: 1;
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border: 1px solid var(--color-line);
  border-radius: 50%;
  background: var(--color-surface);
}

.checkout-steps li.complete,
.checkout-steps li.current {
  color: var(--color-sage);
}

.checkout-steps li.complete > span,
.checkout-steps li.current > span {
  border-color: var(--color-sage);
  background: var(--color-sage);
  color: #fff;
}

.checkout-steps li.complete::after {
  background: var(--color-sage);
}

.checkout-layout {
  display: grid;
  grid-template-columns: minmax(0, 67fr) minmax(320px, 33fr);
  gap: 40px;
  align-items: start;
}

.checkout-content {
  display: grid;
  gap: 18px;
}

.checkout-section,
.summary-panel,
.state-panel {
  border: 1px solid var(--color-line);
  border-radius: 24px;
  background: var(--color-surface);
}

.checkout-section {
  padding: 26px 28px 28px;
}

.section-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}

.section-heading h2 {
  margin: 5px 0 0;
  font-size: 21px;
}

.text-button,
.address-actions button,
.inline-error button,
.return-link {
  border: 0;
  background: transparent;
  color: var(--color-sage);
  cursor: pointer;
  font: inherit;
}

.text-button,
.return-link {
  font-weight: 600;
}

.text-button:hover,
.address-actions button:hover:not(:disabled),
.inline-error button:hover,
.return-link:hover:not(:disabled) {
  text-decoration: underline;
  text-underline-offset: 4px;
}

.address-list {
  display: grid;
  gap: 12px;
}

.address-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 18px;
  align-items: center;
  padding: 18px;
  border: 1px solid var(--color-line);
  border-radius: 16px;
  transition: border-color 0.16s ease, background-color 0.16s ease;
}

.address-card.selected {
  border-color: var(--color-sage);
  background: var(--color-sage-soft);
}

.address-select {
  min-width: 0;
  display: grid;
  grid-template-columns: 22px minmax(0, 1fr);
  gap: 14px;
  align-items: start;
  cursor: pointer;
}

.address-select input {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  opacity: 0;
}

.radio-mark {
  width: 20px;
  height: 20px;
  display: block;
  border: 1px solid var(--color-line);
  border-radius: 50%;
  background: var(--color-surface);
  box-shadow: inset 0 0 0 5px var(--color-surface);
}

.address-select input:checked + .radio-mark,
.radio-mark.selected {
  border-color: var(--color-sage);
  background: var(--color-sage);
}

.address-select input:focus-visible + .radio-mark {
  outline: 3px solid color-mix(in srgb, var(--color-sage) 34%, transparent);
  outline-offset: 3px;
}

.address-copy,
.address-person {
  display: flex;
}

.address-copy {
  min-width: 0;
  flex-direction: column;
  gap: 7px;
}

.address-person {
  flex-wrap: wrap;
  gap: 8px 14px;
  align-items: center;
}

.address-person > span:not(.default-badge),
.address-detail {
  color: var(--color-muted);
  font-size: 13px;
}

.address-detail {
  line-height: 1.6;
}

.default-badge {
  border-radius: 999px;
  padding: 3px 8px;
  background: var(--color-surface);
  color: var(--color-sage);
  font-size: 11px;
  font-weight: 700;
}

.address-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 10px;
  justify-content: flex-end;
}

.address-actions button {
  padding: 5px 0;
  font-size: 12px;
}

.address-actions button:disabled {
  cursor: wait;
  opacity: 0.45;
}

.address-actions .danger-action {
  color: var(--color-danger);
}

.inline-error,
.address-empty {
  border-radius: 16px;
  padding: 18px;
  background: color-mix(in srgb, var(--color-danger) 7%, var(--color-surface));
  color: var(--color-danger);
}

.inline-error {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.inline-error button {
  color: inherit;
  font-weight: 700;
}

.address-empty {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  background: var(--color-sage-soft);
  color: var(--color-ink);
}

.address-empty p {
  margin-bottom: 0;
}

.delivery-option {
  display: grid;
  grid-template-columns: 20px 1fr auto;
  gap: 14px;
  align-items: start;
  padding: 18px;
  border: 1px solid var(--color-sage);
  border-radius: 16px;
  background: var(--color-sage-soft);
}

.delivery-option p {
  margin: 6px 0 0;
  color: var(--color-muted);
  font-size: 13px;
}

.delivery-price {
  font-weight: 600;
}

.remark-field {
  position: relative;
  display: block;
}

.remark-field textarea {
  width: 100%;
  min-height: 112px;
  resize: vertical;
  border: 1px solid var(--color-line);
  border-radius: 16px;
  outline: 0;
  background: var(--color-surface);
  color: var(--color-ink);
  padding: 16px 18px 34px;
  font: inherit;
  line-height: 1.6;
}

.remark-field textarea:focus {
  border-color: var(--color-sage);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-sage) 16%, transparent);
}

.remark-field textarea::placeholder {
  color: var(--color-muted);
}

.remark-count {
  position: absolute;
  right: 16px;
  bottom: 13px;
  color: var(--color-muted);
  font-size: 12px;
}

.summary-panel {
  position: sticky;
  top: 88px;
  padding: 32px;
}

.summary-panel > h2 {
  margin-bottom: 26px;
  font-size: 23px;
}

.summary-products {
  display: grid;
  gap: 18px;
  margin: 0;
  padding: 0 0 26px;
  border-bottom: 1px solid var(--color-line);
  list-style: none;
}

.summary-products li {
  display: grid;
  grid-template-columns: 72px minmax(0, 1fr) auto;
  gap: 14px;
  align-items: center;
}

.summary-visual {
  width: 72px;
  height: 72px;
}

.summary-product-copy {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.summary-product-copy strong {
  overflow: hidden;
  font-size: 14px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.summary-product-copy span {
  color: var(--color-muted);
  font-size: 12px;
}

.summary-list {
  margin: 26px 0 0;
}

.summary-list > div {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 18px;
}

.summary-list dt,
.summary-list dd {
  margin: 0;
}

.summary-list dd {
  font-weight: 600;
}

.summary-list .summary-total {
  margin: 24px 0;
  padding-top: 24px;
  border-top: 1px solid var(--color-line);
  font-size: 20px;
  font-weight: 700;
}

.summary-total dd {
  font-size: 23px;
}

.primary-button,
.secondary-button {
  min-height: 46px;
  border-radius: 12px;
  padding: 0 22px;
  cursor: pointer;
  font: inherit;
  font-weight: 700;
}

.primary-button {
  border: 1px solid var(--color-sage);
  background: var(--color-sage);
  color: #fff;
}

.secondary-button {
  border: 1px solid var(--color-line);
  background: var(--color-surface);
  color: var(--color-ink);
}

.primary-button:hover:not(:disabled),
.secondary-button:hover:not(:disabled) {
  filter: brightness(0.95);
}

.primary-button:disabled,
.secondary-button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.submit-button {
  width: 100%;
  display: inline-flex;
  gap: 9px;
  align-items: center;
  justify-content: center;
}

.button-spinner {
  width: 15px;
  height: 15px;
  border: 2px solid rgba(255, 255, 255, 0.5);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.submit-error,
.submit-hint {
  margin: -4px 0 14px;
  font-size: 13px;
  line-height: 1.5;
}

.submit-error {
  color: var(--color-danger);
}

.submit-hint {
  color: var(--color-muted);
}

.security-line {
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: center;
  margin: 18px 0 14px;
  color: var(--color-muted);
  font-size: 13px;
}

.security-line svg {
  width: 16px;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.8;
}

.summary-note {
  margin-bottom: 18px;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.6;
  text-align: center;
}

.return-link {
  width: 100%;
  padding: 5px;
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
.empty-mark {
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

.address-form {
  display: grid;
  gap: 16px;
}

:global(.quiet-address-dialog) {
  border: 1px solid var(--color-line);
  border-radius: 24px;
  box-shadow: 0 18px 50px rgba(29, 29, 31, 0.08);
}

:global(.quiet-address-dialog .el-dialog__title) {
  color: var(--color-ink);
  font-size: 21px;
  font-weight: 700;
}

.address-form label {
  display: grid;
  gap: 8px;
  color: var(--color-ink);
  font-size: 13px;
  font-weight: 600;
}

.address-form small {
  color: var(--color-muted);
  font-weight: 400;
}

.address-form input {
  width: 100%;
  min-height: 44px;
  border: 1px solid var(--color-line);
  border-radius: 12px;
  outline: 0;
  background: var(--color-surface);
  color: var(--color-ink);
  padding: 0 13px;
  font: inherit;
  font-weight: 400;
}

.address-form input:focus {
  border-color: var(--color-sage);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-sage) 16%, transparent);
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.form-error {
  margin-bottom: 0;
  color: var(--color-danger);
  font-size: 13px;
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 8px;
}

.sr-only {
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

button:focus-visible,
.return-link:focus-visible {
  outline: 3px solid color-mix(in srgb, var(--color-sage) 36%, transparent);
  outline-offset: 3px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 1024px) {
  .checkout-page {
    padding-top: 46px;
  }

  .checkout-layout {
    grid-template-columns: minmax(0, 1fr) minmax(300px, 0.48fr);
    gap: 24px;
  }

  .address-card {
    grid-template-columns: 1fr;
  }

  .address-actions {
    justify-content: flex-start;
    padding-left: 36px;
  }

  .summary-panel {
    padding: 26px 22px;
  }
}

@media (max-width: 768px) {
  .checkout-page {
    padding: 34px 0 80px;
  }

  .checkout-layout {
    grid-template-columns: 1fr;
  }

  .summary-panel {
    position: static;
  }
}

@media (max-width: 520px) {
  .checkout-section,
  .summary-panel {
    padding: 22px 18px;
    border-radius: 20px;
  }

  .checkout-steps li {
    grid-template-columns: 28px 1fr;
    gap: 6px;
  }

  .checkout-steps li > span {
    width: 28px;
    height: 28px;
  }

  .checkout-steps li:not(:last-child)::after {
    top: 14px;
    left: 34px;
  }

  .section-heading {
    align-items: center;
  }

  .address-empty,
  .inline-error {
    align-items: flex-start;
    flex-direction: column;
  }

  .delivery-option {
    grid-template-columns: 20px 1fr;
  }

  .delivery-price {
    grid-column: 2;
  }

  .summary-products li {
    grid-template-columns: 60px minmax(0, 1fr) auto;
    gap: 10px;
  }

  .summary-visual {
    width: 60px;
    height: 60px;
  }

  .form-row {
    grid-template-columns: 1fr;
  }
}

@media (prefers-reduced-motion: reduce) {
  .spinner,
  .button-spinner {
    animation: none;
  }

  .address-card {
    transition: none;
  }
}
</style>
