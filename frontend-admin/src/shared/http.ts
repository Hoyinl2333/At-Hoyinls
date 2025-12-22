import axios, { type AxiosError, type AxiosInstance } from "axios";
import { ElMessage } from "element-plus";
import type { ApiResponseBase, ErrorData } from "@/shared/types";

type HttpInit = {
  getAccessToken: () => string | null;
  onUnauthorized: () => void | Promise<void>;
  onForbidden: () => void | Promise<void>;
};

let client: AxiosInstance | null = null;
let init: HttpInit | null = null;

function normalizeBaseUrl(raw: string): string {
  const trimmed = raw.trim();
  if (!trimmed) return "";
  return trimmed.endsWith("/") ? trimmed.slice(0, -1) : trimmed;
}

export function initHttpClient(options: HttpInit) {
  init = options;
  const base = normalizeBaseUrl(import.meta.env.VITE_API_BASE_URL || "");

  client = axios.create({
    baseURL: `${base}/api/v1`,
    timeout: 15000
  });

  client.interceptors.request.use((config) => {
    const token = init?.getAccessToken();
    if (token) {
      config.headers = config.headers ?? {};
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  });

  client.interceptors.response.use(
    (resp) => resp,
    async (err: AxiosError<ApiResponseBase<ErrorData>>) => {
      const status = err.response?.status;
      if (status === 401) await init?.onUnauthorized();
      if (status === 403) await init?.onForbidden();
      return Promise.reject(err);
    }
  );
}

export function http(): AxiosInstance {
  if (!client) throw new Error("HTTP client not initialized");
  return client;
}

export function showApiError(err: unknown, fallback: string) {
  const msg = extractApiErrorMessage(err) ?? fallback;
  ElMessage.error(msg);
}

export function extractApiErrorMessage(err: unknown): string | null {
  if (!axios.isAxiosError(err)) return null;
  const resp = err.response;
  const envelope = resp?.data;
  if (envelope?.message) return envelope.message;
  return null;
}

