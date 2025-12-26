import { http } from "@/shared/http";
import type {
  AddressListResponse,
  AddressRequest,
  AddressResponse,
  ApiResponseBase,
  CartResponse,
  CreateOrderRequest,
  CreatePaymentRequest,
  LoginRequest,
  LoginResponse,
  MeResponse,
  OrderSummary,
  OrderDetail,
  PageOrderSummary,
  PageProductSummary,
  PaymentSummary,
  ProductDetail,
  RegisterRequest,
  RegisterResponse,
  ShipmentResponse,
  UpdateCartItemRequest
} from "@/shared/types";

async function unwrap<T>(promise: Promise<{ data: ApiResponseBase<T> }>): Promise<T> {
  const resp = await promise;
  return resp.data.data as T;
}

export const api = {
  register: (body: RegisterRequest) => unwrap<RegisterResponse>(http().post("/auth/register", body)),
  login: (body: LoginRequest) => unwrap<LoginResponse>(http().post("/auth/login", body)),
  me: () => unwrap<MeResponse>(http().get("/me")),

  products: (params: { page?: number; size?: number; q?: string; sort?: string }) =>
    unwrap<PageProductSummary>(http().get("/products", { params })),
  productDetail: (id: number) => unwrap<ProductDetail>(http().get(`/products/${id}`)),

  cart: () => unwrap<CartResponse>(http().get("/cart")),
  addCartItem: (body: { productId: number; quantity: number }) => unwrap<void>(http().post("/cart/items", body)),
  updateCartItem: (productId: number, body: UpdateCartItemRequest) =>
    unwrap<void>(http().put(`/cart/items/${productId}`, body)),
  deleteCartItem: (productId: number) => unwrap<void>(http().delete(`/cart/items/${productId}`)),

  addresses: () => unwrap<AddressListResponse>(http().get("/addresses")),
  createAddress: (body: AddressRequest) => unwrap<AddressResponse>(http().post("/addresses", body)),
  updateAddress: (id: number, body: AddressRequest) => unwrap<AddressResponse>(http().put(`/addresses/${id}`, body)),
  deleteAddress: (id: number) => unwrap<void>(http().delete(`/addresses/${id}`)),
  setDefaultAddress: (id: number) => unwrap<void>(http().post(`/addresses/${id}/default`)),

  createOrder: (idempotencyKey: string, body: CreateOrderRequest) =>
    unwrap<OrderSummary>(http().post("/orders", body, { headers: { "Idempotency-Key": idempotencyKey } })),
  myOrders: (params: { page?: number; size?: number; status?: string }) =>
    unwrap<PageOrderSummary>(http().get("/orders", { params })),
  orderDetail: (orderNo: string) => unwrap<OrderDetail>(http().get(`/orders/${orderNo}`)),
  cancelOrder: (orderNo: string) => unwrap<void>(http().post(`/orders/${orderNo}/cancel`)),
  confirmReceipt: (orderNo: string, idempotencyKey: string) =>
    unwrap<void>(http().post(`/orders/${orderNo}/confirm-receipt`, {}, { headers: { "Idempotency-Key": idempotencyKey } })),

  createPayment: (body: CreatePaymentRequest) => unwrap<PaymentSummary>(http().post("/payments", body)),
  paymentDetail: (paymentNo: string) => unwrap<PaymentSummary>(http().get(`/payments/${paymentNo}`)),
  mockConfirmPayment: (paymentNo: string) => unwrap<PaymentSummary>(http().post(`/payments/${paymentNo}/mock-confirm`)),

  shipment: (orderNo: string) => unwrap<ShipmentResponse>(http().get(`/shipments/${orderNo}`))
};
