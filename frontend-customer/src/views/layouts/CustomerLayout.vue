<template>
  <div class="layout" :class="{ homeLayout: route.name === 'home' }">
    <header class="siteHeader">
      <div class="headerInner">
        <router-link class="wordmark" :to="{ name: 'home' }" aria-label="At Hoyinl's 首页">
          At Hoyinl's
        </router-link>

        <nav class="primaryNav" aria-label="主导航">
          <router-link
            :class="{ isActive: route.name === 'products' || route.name === 'productDetail' }"
            :to="{ name: 'products' }"
          >
            探索
          </router-link>
          <router-link
            :class="{ isActive: route.name === 'home' && route.hash === '#featured' }"
            :to="{ name: 'home', hash: '#featured' }"
          >
            精选
          </router-link>
          <button
            type="button"
            :class="{ isActive: route.name === 'orders' || route.name === 'orderDetail' }"
            @click="goService"
          >
            服务
          </button>
        </nav>

        <nav class="utilityNav" aria-label="账户与购物袋">
          <router-link
            v-if="route.name !== 'products'"
            class="iconButton"
            :to="{ name: 'products' }"
            aria-label="搜索商品"
            title="搜索商品"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="6.8" />
              <path d="m16.1 16.1 4 4" />
            </svg>
          </router-link>

          <button class="iconButton" type="button" aria-label="账户与订单" title="账户与订单" @click="goAccount">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="12" cy="8" r="3.5" />
              <path d="M5 21c.4-4.2 3-6.5 7-6.5s6.6 2.3 7 6.5" />
            </svg>
          </button>

          <button class="iconButton bagButton" type="button" aria-label="购物袋" title="购物袋" @click="goCart">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M5.5 8.5h13l.8 12h-14.6l.8-12Z" />
              <path d="M9 9V6.8a3 3 0 0 1 6 0V9" />
            </svg>
            <span v-if="cartCount > 0" class="bagCount" :aria-label="`购物袋中有 ${cartCount} 件商品`">
              {{ cartCount > 99 ? "99+" : cartCount }}
            </span>
          </button>

          <button
            v-if="auth.isAuthed"
            class="iconButton logoutButton"
            type="button"
            aria-label="退出登录"
            title="退出登录"
            @click="logout"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M10 4H5v16h5" />
              <path d="M13 8l4 4-4 4M8 12h9" />
            </svg>
          </button>
        </nav>
      </div>
    </header>

    <main class="content" :class="{ contentHome: route.name === 'home' }">
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessageBox } from "element-plus";
import { api } from "@/api";
import { useAuthStore } from "@/stores/auth";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const cartCount = ref(0);

async function refreshCartCount() {
  if (!auth.isAuthed) {
    cartCount.value = 0;
    return;
  }
  try {
    const cart = await api.cart();
    cartCount.value = cart.items.reduce((sum, item) => sum + item.quantity, 0);
  } catch {
    cartCount.value = 0;
  }
}

function goCart() {
  void router.push({ name: "cart" });
}

function goAccount() {
  if (auth.isAuthed) {
    void router.push({ name: "orders" });
    return;
  }
  void router.push({ name: "login", query: { redirect: route.fullPath } });
}

function goService() {
  if (auth.isAuthed) {
    void router.push({ name: "orders" });
    return;
  }
  void router.push({ name: "login", query: { redirect: "/orders" } });
}

async function logout() {
  await ElMessageBox.confirm("退出后仍可继续浏览商品。", "确认退出登录？", {
    confirmButtonText: "退出登录",
    cancelButtonText: "取消"
  });
  auth.logout();
  cartCount.value = 0;
  await router.push({ name: "home" });
}

const handleCartChanged = () => void refreshCartCount();

watch(
  () => [auth.isAuthed, route.fullPath],
  () => void refreshCartCount()
);

onMounted(() => {
  window.addEventListener("athoyinls:cart-changed", handleCartChanged);
  void refreshCartCount();
});

onBeforeUnmount(() => window.removeEventListener("athoyinls:cart-changed", handleCartChanged));
</script>

<style scoped>
.layout {
  min-height: 100vh;
  background: var(--color-canvas);
}

.homeLayout {
  background: var(--color-brand-ivory);
}

.siteHeader {
  position: sticky;
  top: 0;
  z-index: 30;
  height: 64px;
  border-bottom: 1px solid rgba(217, 217, 212, 0.82);
  background: rgba(245, 245, 242, 0.94);
  backdrop-filter: blur(14px);
}

.homeLayout .siteHeader {
  background: rgba(244, 241, 231, 0.95);
}

.headerInner {
  width: min(1240px, calc(100% - 40px));
  height: 100%;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 28px;
}

.wordmark {
  width: max-content;
  color: var(--color-ink);
  font-family: var(--font-display);
  font-size: clamp(1.45rem, 2.2vw, 1.95rem);
  font-weight: 600;
  line-height: 1;
  letter-spacing: -0.035em;
}

.primaryNav,
.utilityNav {
  display: flex;
  align-items: center;
}

.primaryNav {
  height: 100%;
  gap: clamp(24px, 4vw, 52px);
}

.primaryNav a,
.primaryNav button {
  position: relative;
  height: 100%;
  padding: 0;
  display: inline-flex;
  align-items: center;
  border: 0;
  background: transparent;
  color: var(--color-ink);
  font-family: var(--font-label);
  font-size: 0.78rem;
  font-weight: 650;
  letter-spacing: 0.12em;
  cursor: pointer;
}

.primaryNav a::after,
.primaryNav button::after {
  content: "";
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  background: var(--color-sage);
  transform: scaleX(0);
  transition: transform 160ms ease;
}

.primaryNav a:hover::after,
.primaryNav button:hover::after,
.primaryNav .isActive::after {
  transform: scaleX(1);
}

.utilityNav {
  justify-content: flex-end;
  gap: 4px;
}

.iconButton {
  position: relative;
  width: 42px;
  height: 42px;
  padding: 9px;
  display: inline-grid;
  place-items: center;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: var(--color-ink);
  cursor: pointer;
  transition: background-color 160ms ease;
}

.iconButton:hover {
  background: var(--color-sage-soft);
}

.iconButton svg {
  width: 23px;
  height: 23px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.55;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.bagCount {
  position: absolute;
  top: 1px;
  right: -1px;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: var(--color-sage);
  color: #fff;
  font-size: 0.66rem;
  font-weight: 700;
  line-height: 1;
}

.content {
  width: min(1240px, calc(100% - 40px));
  margin: 0 auto;
}

.content.contentHome {
  width: 100%;
  max-width: none;
}

@media (max-width: 760px) {
  .headerInner {
    width: min(100% - 24px, 1240px);
    grid-template-columns: 1fr auto;
    gap: 8px;
  }

  .primaryNav {
    display: none;
  }

  .content {
    width: min(100% - 24px, 1240px);
  }

  .content.contentHome {
    width: 100%;
  }
}

@media (max-width: 420px) {
  .siteHeader {
    height: 60px;
  }

  .headerInner {
    width: calc(100% - 16px);
  }

  .wordmark {
    font-size: 1.25rem;
  }

  .utilityNav {
    gap: 0;
  }

  .iconButton {
    width: 38px;
    height: 38px;
    padding: 8px;
  }

  .logoutButton {
    display: none;
  }

  .content {
    width: calc(100% - 24px);
  }

  .content.contentHome {
    width: 100%;
  }
}
</style>
