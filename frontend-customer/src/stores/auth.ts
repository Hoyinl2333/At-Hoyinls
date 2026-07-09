import { defineStore } from "pinia";
import type { LoginResponse, MeResponse } from "@/shared/types";
import { api } from "@/api";

type AuthState = {
  accessToken: string | null;
  me: MeResponse | null;
};

const STORAGE_KEY = "athoyinls.customer.auth";

export const useAuthStore = defineStore("auth", {
  state: (): AuthState => ({ accessToken: null, me: null }),
  getters: {
    isAuthed: (s) => Boolean(s.accessToken),
    roles: (s) => s.me?.roles ?? [],
    email: (s) => s.me?.email ?? null
  },
  actions: {
    async restore() {
      try {
        const raw = localStorage.getItem(STORAGE_KEY);
        if (!raw) return;
        const parsed = JSON.parse(raw) as { accessToken?: string | null };
        this.accessToken = parsed.accessToken ?? null;
      } catch {
        this.accessToken = null;
      }
      if (this.accessToken) {
        try {
          await this.refreshMe();
        } catch {
          // ignore
        }
      }
    },
    persist() {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({ accessToken: this.accessToken }));
    },
    async login(payload: LoginResponse) {
      this.accessToken = payload.accessToken;
      this.persist();
      await this.refreshMe();
    },
    async refreshMe() {
      try {
        this.me = await api.me();
      } catch {
        this.me = null;
      }
    },
    logout() {
      this.accessToken = null;
      this.me = null;
      localStorage.removeItem(STORAGE_KEY);
    },
    async doLogin(email: string, password: string) {
      const resp = await api.login({ email, password });
      await this.login(resp);
    },
    async doRegister(email: string, password: string, nickname?: string) {
      await api.register({ email, password, nickname: nickname || null });
    }
  }
});
