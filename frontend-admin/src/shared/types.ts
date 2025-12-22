export type ErrorCode =
  | "OK"
  | "AUTH_401_UNAUTHORIZED"
  | "AUTH_403_FORBIDDEN"
  | "BIZ_VALIDATION_FAILED"
  | "BIZ_NOT_FOUND"
  | "BIZ_STOCK_NOT_ENOUGH"
  | "BIZ_ORDER_STATE_INVALID"
  | "BIZ_IDEMPOTENCY_CONFLICT"
  | "SYS_INTERNAL_ERROR";

export type ApiResponseBase<T> = {
  code: ErrorCode;
  message: string;
  traceId: string;
  data: T | null;
};

export type FieldError = { field: string; message: string };
export type ErrorData = { fieldErrors?: FieldError[] };

export type ProductStatus = "ON_SALE" | "OFF_SALE";
export type OrderStatus = "CREATED" | "PAID" | "SHIPPED" | "COMPLETED" | "CANCELED";

export type LoginRequest = { email: string; password: string };
export type LoginResponse = { accessToken: string; expiresIn: number; roles: string[] };
export type MeResponse = { id: number; email: string; roles: string[] };

export type ProductSummary = { id: number; name: string; price: number; stock: number; status: ProductStatus };
export type PageProductSummary = { items: ProductSummary[]; page: number; size: number; total: number };
export type UpsertProductRequest = {
  name: string;
  price: number;
  stock: number;
  status: ProductStatus;
  description?: string | null;
};

export type OrderSummary = { orderNo: string; status: OrderStatus; payAmount: number; createdAt: string };
export type PageOrderSummary = { items: OrderSummary[]; page: number; size: number; total: number };

export type AdminShipRequest = { carrier?: string | null; trackingNo?: string | null };
export type ShipmentResponse = { orderNo: string; status: "CREATED" | "SHIPPED"; carrier?: string | null; trackingNo?: string | null };

export type SalesReportItem = { date: string; orderCount: number; salesAmount: number };
export type SalesReportResponse = { items: SalesReportItem[] };

