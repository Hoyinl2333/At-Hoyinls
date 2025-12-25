import { createApp } from "vue";
import { createPinia } from "pinia";
import ElementPlus from "element-plus";
import "element-plus/dist/index.css";
import "./shared/theme.css";

import App from "./App.vue";
import router from "./router";
import { initHttpClient } from "./shared/http";
import { useAuthStore } from "./stores/auth";

const app = createApp(App);

app.use(createPinia());
app.use(ElementPlus);

initHttpClient({
  getAccessToken: () => useAuthStore().accessToken,
  onUnauthorized: async () => {
    const auth = useAuthStore();
    auth.logout();
    await router.replace({ name: "login", query: { reason: "expired" } });
  },
  onForbidden: async () => {
    await router.replace({ name: "forbidden" });
  }
});

void (async () => {
  await useAuthStore().restore();
  app.use(router);
  await router.isReady();
  app.mount("#app");
})();
