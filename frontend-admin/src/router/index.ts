import { createRouter, createWebHistory, type RouteRecordRaw } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const routes: RouteRecordRaw[] = [
  { path: "/", redirect: "/admin/products" },
  { path: "/login", name: "login", component: () => import("@/views/LoginPage.vue") },
  { path: "/403", name: "forbidden", component: () => import("@/views/ForbiddenPage.vue") },
  {
    path: "/admin",
    component: () => import("@/views/layouts/AdminLayout.vue"),
    meta: { requiresAdmin: true },
    children: [
      { path: "", redirect: { name: "adminProducts" } },
      { path: "products", name: "adminProducts", component: () => import("@/views/AdminProductsPage.vue") },
      { path: "orders", name: "adminOrders", component: () => import("@/views/AdminOrdersPage.vue") },
      { path: "reports/sales", name: "adminSalesReport", component: () => import("@/views/AdminSalesReportPage.vue") }
    ]
  },
  { path: "/:pathMatch(.*)*", name: "notFound", component: () => import("@/views/NotFoundPage.vue") }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.beforeEach(async (to) => {
  const auth = useAuthStore();
  const requiresAdmin = Boolean(to.meta.requiresAdmin);
  if (requiresAdmin && !auth.isAuthed) {
    return { name: "login", query: { redirect: to.fullPath } };
  }
  if (requiresAdmin && auth.isAuthed && !auth.isAdmin) {
    return { name: "forbidden" };
  }
  return true;
});

export default router;
