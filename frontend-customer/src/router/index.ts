import { createRouter, createWebHistory, type RouteRecordRaw } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const routes: RouteRecordRaw[] = [
  { path: "/login", name: "login", component: () => import("@/views/LoginPage.vue") },
  {
    path: "",
    component: () => import("@/views/layouts/CustomerLayout.vue"),
    children: [
      { path: "", name: "home", component: () => import("@/views/HomePage.vue") },
      { path: "/products", name: "products", component: () => import("@/views/ProductsPage.vue") },
      {
        path: "/products/:id",
        name: "productDetail",
        component: () => import("@/views/ProductDetailPage.vue")
      },
      { path: "/cart", name: "cart", meta: { requiresAuth: true }, component: () => import("@/views/CartPage.vue") },
      {
        path: "/checkout",
        name: "checkout",
        meta: { requiresAuth: true },
        component: () => import("@/views/CheckoutPage.vue")
      },
      { path: "/orders", name: "orders", meta: { requiresAuth: true }, component: () => import("@/views/OrdersPage.vue") },
      {
        path: "/orders/:orderNo",
        name: "orderDetail",
        meta: { requiresAuth: true },
        component: () => import("@/views/OrderDetailPage.vue")
      },
      { path: "/403", name: "forbidden", component: () => import("@/views/ForbiddenPage.vue") }
    ]
  },
  { path: "/:pathMatch(.*)*", name: "notFound", component: () => import("@/views/NotFoundPage.vue") }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.beforeEach((to) => {
  const auth = useAuthStore();
  const requiresAuth = Boolean(to.meta.requiresAuth);
  if (requiresAuth && !auth.isAuthed) {
    return { name: "login", query: { redirect: to.fullPath } };
  }
  return true;
});

export default router;
