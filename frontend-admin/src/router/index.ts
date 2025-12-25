import { createRouter, createWebHistory, type RouteRecordRaw } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const routes: RouteRecordRaw[] = [
  { path: "/", redirect: "/admin/products" },
  { path: "/login", name: "login", component: () => import("@/views/LoginPage.vue") },
  { path: "/403", name: "forbidden", component: () => import("@/views/ForbiddenPage.vue") },
  {
    path: "/admin",
    component: () => import("@/views/layouts/AdminLayout.vue"),
    meta: { requiresAuth: true },
    children: [
      { path: "", redirect: { name: "adminProducts" } },
      {
        path: "products",
        name: "adminProducts",
        meta: { requiredRoles: ["ROLE_ADMIN", "ROLE_STAFF_CATALOG"] },
        component: () => import("@/views/AdminProductsPage.vue")
      },
      {
        path: "orders",
        name: "adminOrders",
        meta: { requiredRoles: ["ROLE_ADMIN", "ROLE_STAFF_ORDER"] },
        component: () => import("@/views/AdminOrdersPage.vue")
      },
      {
        path: "customers",
        name: "adminCustomers",
        meta: { requiredRoles: ["ROLE_ADMIN", "ROLE_ANALYST"] },
        component: () => import("@/views/AdminCustomersPage.vue")
      },
      {
        path: "customers/:id",
        name: "adminCustomerDetail",
        meta: { requiredRoles: ["ROLE_ADMIN", "ROLE_ANALYST"] },
        component: () => import("@/views/AdminCustomerDetailPage.vue")
      },
      {
        path: "reports/sales",
        name: "adminSalesReport",
        meta: { requiredRoles: ["ROLE_ADMIN", "ROLE_ANALYST"] },
        component: () => import("@/views/AdminSalesReportPage.vue")
      }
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
  const requiresAuth = Boolean(to.meta.requiresAuth) || Boolean(to.meta.requiredRoles);
  if (requiresAuth && !auth.isAuthed) {
    return { name: "login", query: { redirect: to.fullPath } };
  }

  const requiredRoles = (to.meta.requiredRoles as string[] | undefined) ?? null;
  if (requiredRoles && requiredRoles.length > 0) {
    const hasAny = auth.roles.some((r) => requiredRoles.includes(r));
    if (!hasAny) {
      if (auth.roles.includes("ROLE_ANALYST") || auth.roles.includes("ROLE_ADMIN")) {
        return { name: "adminCustomers" };
      }
      if (auth.roles.includes("ROLE_STAFF_ORDER")) {
        return { name: "adminOrders" };
      }
      if (auth.roles.includes("ROLE_STAFF_CATALOG")) {
        return { name: "adminProducts" };
      }
      return { name: "forbidden" };
    }
  }
  return true;
});

export default router;
