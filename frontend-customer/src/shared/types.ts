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
export type PaymentStatus = "INIT" | "SUCCESS" | "FAILED";
export type ShipmentStatus = "CREATED" | "SHIPPED";

export type RegisterRequest = { email: string; password: string; nickname?: string | null };
export type RegisterResponse = { id: number; email: string; nickname?: string | null };
export type LoginRequest = { email: string; password: string };
export type LoginResponse = { accessToken: string; expiresIn: number; roles: string[] };
export type MeResponse = { id: number; email: string; roles: string[] };

export type ProductSummary = {
  id: number;
  name: string;
  price: number;
  stock: number;
  status: ProductStatus;
  imageUrl?: string | null;
  tags: string[];
};
export type ProductDetail = ProductSummary & { description?: string | null };
export type PageProductSummary = { items: ProductSummary[]; page: number; size: number; total: number };

export type AddCartItemRequest = { productId: number; quantity: number };
export type UpdateCartItemRequest = { quantity: number };
export type CartItem = { productId: number; name: string; unitPrice: number; quantity: number; lineAmount: number };
export type CartResponse = { items: CartItem[]; totalAmount: number };

export type AddressRequest = {
  receiverName: string;
  receiverPhone: string;
  province: string;
  city: string;
  district: string;
  detail: string;
  postalCode?: string | null;
};
export type AddressResponse = AddressRequest & { id: number; isDefault: boolean };
export type AddressListResponse = { items: AddressResponse[] };

export type CreateOrderRequest = { addressId: number; remark?: string | null };
export type OrderSummary = { orderNo: string; status: OrderStatus; payAmount: number; createdAt: string };
export type OrderItemSnapshot = {
  productId: number;
  productName: string;
  unitPrice: number;
  quantity: number;
  lineAmount: number;
};
export type OrderDetail = OrderSummary & { items: OrderItemSnapshot[] };
export type PageOrderSummary = { items: OrderSummary[]; page: number; size: number; total: number };

export type CreatePaymentRequest = { orderNo: string };
export type PaymentSummary = { paymentNo: string; status: PaymentStatus };

export type ShipmentResponse = {
  orderNo: string;
  status: ShipmentStatus;
  carrier?: string | null;
  trackingNo?: string | null;
};
