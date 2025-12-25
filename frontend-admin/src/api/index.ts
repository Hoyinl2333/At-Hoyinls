import { http } from "@/shared/http";
import type {
  ApiResponseBase,
  AdminShipRequest,
  CustomerDetail,
  CustomerEventType,
  LoginRequest,
  LoginResponse,
  MeResponse,
  PageCustomerEvent,
  PageCustomerSummary,
  PageOrderSummary,
  PageProductSummary,
  SalesReportResponse,
  ShipmentResponse,
  UpsertProductRequest
} from "@/shared/types";

async function unwrap<T>(promise: Promise<{ data: ApiResponseBase<T> }>): Promise<T> {
  const resp = await promise;
  return resp.data.data as T;
}

export const api = {
  login: (body: LoginRequest) => unwrap<LoginResponse>(http().post("/auth/login", body)),
  me: () => unwrap<MeResponse>(http().get("/me")),

  adminProducts: (params: { page?: number; size?: number; q?: string; status?: string }) =>
    unwrap<PageProductSummary>(http().get("/admin/products", { params })),
  createProduct: (body: UpsertProductRequest) => unwrap<void>(http().post("/admin/products", body)),
  updateProduct: (id: number, body: UpsertProductRequest) => unwrap<void>(http().put(`/admin/products/${id}`, body)),
  deleteProduct: (id: number) => unwrap<void>(http().delete(`/admin/products/${id}`)),

  adminCustomers: (params: { page?: number; size?: number; q?: string; sort?: string }) =>
    unwrap<PageCustomerSummary>(http().get("/admin/customers", { params })),
  adminCustomerDetail: (id: number) => unwrap<CustomerDetail>(http().get(`/admin/customers/${id}`)),
  adminCustomerEvents: (id: number, params: { page?: number; size?: number; type?: CustomerEventType; from?: string; to?: string }) =>
    unwrap<PageCustomerEvent>(http().get(`/admin/customers/${id}/events`, { params })),

  adminOrders: (params: { page?: number; size?: number; status?: string; orderNo?: string; userEmail?: string; from?: string; to?: string }) =>
    unwrap<PageOrderSummary>(http().get("/admin/orders", { params })),
  shipOrder: (orderNo: string, body?: AdminShipRequest) =>
    unwrap<ShipmentResponse>(http().post(`/admin/orders/${orderNo}/ship`, body ?? {})),

  salesReport: (params: { from: string; to: string; groupBy?: "day"; topN?: number }) =>
    unwrap<SalesReportResponse>(http().get("/admin/reports/sales", { params }))
};
