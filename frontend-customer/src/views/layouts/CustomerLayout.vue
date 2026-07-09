<template>
  <div class="layout">
    <header class="header">
      <div class="headerInner">
        <div class="left">
          <div class="brand" @click="goProducts" role="button" tabindex="0">
            <img class="logo" :src="logoUrl" alt="At Hoyinl's" />
            <div class="brandText">At Hoyinl's</div>
          </div>
          <div class="shipTo" role="button" tabindex="0" @click="goProducts">
            <div class="pin" aria-hidden="true">
              <svg viewBox="0 0 24 24" focusable="false">
                <path
                  fill="currentColor"
                  d="M12 2c-3.31 0-6 2.69-6 6 0 4.2 6 12 6 12s6-7.8 6-12c0-3.31-2.69-6-6-6zm0 8.5c-1.38 0-2.5-1.12-2.5-2.5S10.62 5.5 12 5.5s2.5 1.12 2.5 2.5S13.38 10.5 12 10.5z"
                />
              </svg>
            </div>
            <div class="shipText">
              <div class="shipLine1">Deliver to</div>
              <div class="shipLine2">{{ deliverTo }}</div>
            </div>
          </div>
        </div>

        <div class="search">
          <input
            v-model="searchText"
            class="searchInput"
            :placeholder="searchPlaceholder"
            @keydown.enter="doSearch"
          />
          <button class="searchBtn" type="button" @click="doSearch">搜索</button>
        </div>

        <div class="headerNav">
          <button class="navItem" type="button" @click="goAccount">
            <div class="navLine1">{{ auth.isAuthed ? "Hi, " + (auth.email ?? "Customer") : "Hi, Sign in" }}</div>
            <div class="navLine2">Account</div>
          </button>
          <button class="navItem cart" type="button" @click="goCart">
            <div class="cartIcon" aria-hidden="true">
              <svg viewBox="0 0 24 24" focusable="false">
                <path
                  fill="currentColor"
                  d="M7 18c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm10 0c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zM7.16 14h9.45c.75 0 1.41-.41 1.75-1.03l3.58-6.49A1 1 0 0 0 21.07 5H6.21L5.27 2H1v2h3l3.6 7.59-1.35 2.44C5.52 15.37 6.48 17 8 17h12v-2H8l1.16-2z"
                />
              </svg>
            </div>
            <div class="navLine2">Cart</div>
          </button>
          <button v-if="auth.isAuthed" class="navItem" type="button" @click="logout">
            <div class="navLine2">Sign out</div>
          </button>
        </div>
      </div>
    </header>
    <main class="content">
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessageBox } from "element-plus";
import { useAuthStore } from "@/stores/auth";
import logoUrl from "@/assets/brand/logo.png";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const deliverTo = ref<string>("—");

onMounted(async () => {
  try {
    const res = await fetch("http://ip-api.com/json/?fields=status,city");
    const data = await res.json();
    if (data.status === "success" && data.city) {
      deliverTo.value = data.city;
    } else if (typeof window !== "undefined") {
      deliverTo.value = window.location.hostname; // fallback: private IP / localhost
    }
  } catch {
    if (typeof window !== "undefined") deliverTo.value = window.location.hostname;
  }
});

const searchPlaceholder = "搜索 At Hoyinl's 精选商品...";
const searchText = ref("");

watch(
  () => route.query.q,
  (q) => {
    const text = typeof q === "string" ? q : "";
    if (searchText.value !== text) searchText.value = text;
  },
  { immediate: true }
);

function goProducts() {
  void router.push({ name: "products" });
}
function goCart() {
  void router.push({ name: "cart" });
}
function goOrders() {
  void router.push({ name: "orders" });
}
function goAccount() {
  if (auth.isAuthed) {
    void router.push({ name: "orders" });
    return;
  }
  void router.push({ name: "login", query: { redirect: route.fullPath } });
}

function doSearch() {
  const q = searchText.value.trim();
  void router.push({
    name: "products",
    query: {
      ...(q ? { q } : {}),
      sort: typeof route.query.sort === "string" ? route.query.sort : undefined
    }
  });
}

async function logout() {
  await ElMessageBox.confirm("Sign out of your account?", "Sign out", {
    confirmButtonText: "Sign out",
    cancelButtonText: "Cancel",
    type: "warning"
  });
  auth.logout();
  await router.push({ name: "products" });
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  background: var(--color-bg);
}
.header {
  background: var(--color-primary);
  color: #fff;
}
.headerInner {
  height: 60px;
  display: grid;
  grid-template-columns: 360px 1fr 320px;
  align-items: center;
  gap: 14px;
  padding: 0 14px;
  max-width: 1400px;
  margin: 0 auto;
  position: relative;
}
.left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.brand {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 6px 8px;
  border-radius: 2px;
  gap: 10px;
}
.brand:hover {
  outline: 1px solid rgba(255, 255, 255, 0.35);
}
.logo {
  height: 34px;
  width: auto;
  display: block;
}
.brandText {
  font-family: "Playfair Display", Georgia, "Times New Roman", serif;
  font-size: 20px;
  font-weight: 700;
  color: #fff;
  white-space: nowrap;
}
.shipTo {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border-radius: 999px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.18);
}
.shipTo:hover {
  background: rgba(255, 255, 255, 0.12);
}
.pin {
  width: 18px;
  height: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.95);
}
.pin svg {
  width: 18px;
  height: 18px;
  display: block;
}
.shipText {
  line-height: 1.05;
}
.shipLine1 {
  font-size: 11px;
  opacity: 0.9;
}
.shipLine2 {
  font-size: 13px;
  font-weight: 800;
}
.search {
  display: grid;
  grid-template-columns: 1fr 96px;
  height: 40px;
  border-radius: 4px;
  overflow: hidden;
  background: #fff;
  width: 100%;
  max-width: 720px;
  justify-self: center;
  min-width: 0; /* allow shrink inside CSS grid; prevents overlap blocking headerNav clicks */
  position: relative;
  z-index: 1;
}
.searchInput {
  border: none;
  outline: none;
  padding: 0 12px;
  font-size: 14px;
  color: var(--color-text);
  min-width: 0;
}
.searchBtn {
  border: none;
  cursor: pointer;
  background: var(--color-search-cta);
  color: #111;
  font-weight: 700;
}
.searchBtn:hover {
  filter: brightness(0.97);
}
.headerNav {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  min-width: 0;
  position: relative;
  z-index: 2;
}
.navItem {
  color: #fff;
  background: transparent;
  border: none;
  cursor: pointer;
  padding: 8px 8px;
  border-radius: 2px;
  text-align: left;
  line-height: 1.05;
}
.navItem:hover {
  outline: 1px solid rgba(255, 255, 255, 0.35);
}
.navLine1 {
  font-size: 12px;
  opacity: 0.92;
  max-width: 240px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.navLine2 {
  font-size: 13px;
  font-weight: 700;
}
.cart {
  display: flex;
  align-items: flex-end;
  gap: 6px;
}
.cartIcon {
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.cartIcon svg {
  width: 22px;
  height: 22px;
  display: block;
}
.content {
  max-width: 1400px;
  margin: 14px auto;
  padding: 0 14px;
}

@media (max-width: 980px) {
  .headerInner {
    grid-template-columns: 300px 1fr 220px;
  }
  .search {
    max-width: 520px;
  }
}
@media (max-width: 720px) {
  .headerInner {
    grid-template-columns: 240px 1fr 130px;
  }
  .navItem {
    padding: 8px;
  }
  .navLine1 {
    display: none;
  }
  .shipTo {
    display: none;
  }
}
</style>
