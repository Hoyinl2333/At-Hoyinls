<template>
  <div>
    <PageTitle title="下单" subtitle="从当前购物车创建订单；请求必须携带 Idempotency-Key（幂等键）。" />
    <el-card v-loading="loading">
      <div class="section-title">收货地址</div>

      <template v-if="addresses.length > 0">
        <div class="address-list">
          <!-- 地址卡片 -->
          <div
            v-for="addr in addresses"
            :key="addr.id"
            class="address-card"
            :class="{ active: selectedAddressId === addr.id }"
            @click="selectedAddressId = addr.id"
          >
            <div class="addr-main">
              <div class="addr-left">
                <span class="addr-name">{{ addr.receiverName }}</span>
                <span class="addr-phone">{{ addr.receiverPhone }}</span>
                <el-tag v-if="addr.isDefault" size="small" type="info">默认</el-tag>
              </div>

              <!-- 操作区 -->
              <div class="addr-actions" @click.stop>
                <el-icon class="icon" @click="editAddress(addr)">
                  <Edit />
                </el-icon>
                <el-icon class="icon danger" @click="removeAddress(addr)">
                  <Delete />
                </el-icon>
              </div>
            </div>

            <div class="addr-detail">
              {{ addr.province }} {{ addr.city }} {{ addr.district }} {{ addr.detail }}
              <span v-if="addr.postalCode">（{{ addr.postalCode }}）</span>
            </div>
          </div>

          <!-- 新增地址：虚线卡片 -->
          <div class="address-card address-add" @click="openAddressDialog">
            <span class="plus">＋</span>
            <span class="text">新增收货地址</span>
          </div>
        </div>
      </template>

      <template v-else-if="!loading">
        <div class="address-list">
          <div class="empty-hint">请先添加收货地址</div>
          <div class="address-card address-add" @click="openAddressDialog">
            <span class="plus">＋</span>
            <span class="text">新增收货地址</span>
          </div>
        </div>
      </template>


      <el-divider />

      <template v-if="cart && cart.items.length > 0">
        <el-table :data="cart.items" style="width: 100%">
          <el-table-column prop="name" label="商品" min-width="240" />
          <el-table-column label="单价" width="120">
            <template #default="{ row }">
              <MoneyText :value="row.unitPrice" />
            </template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="100" />
          <el-table-column label="小计" width="120">
            <template #default="{ row }">
              <MoneyText :value="row.lineAmount" />
            </template>
          </el-table-column>
        </el-table>

        <div class="remark">
          <el-input
            v-model="remark"
            type="textarea"
            maxlength="200"
            show-word-limit
            placeholder="订单备注（可选）"
          />
        </div>

        <div class="footer">
          <div class="total">
            应付：<MoneyText :value="cart.totalAmount" />
          </div>
          <el-button
            type="primary"
            :disabled="!selectedAddressId"
            :loading="submitting"
            @click="submitOrder"
          >
            提交订单
          </el-button>
          <el-button text @click="resetKey">重置幂等键</el-button>
        </div>

        <el-alert
          :title="`本次下单 Idempotency-Key：${idempotencyKey}`"
          type="info"
          show-icon
          :closable="false"
        />
      </template>

      <template v-else-if="!loading">
        <el-empty description="购物车为空">
          <el-button type="primary" @click="goProducts">
            去逛逛
          </el-button>
        </el-empty>
      </template>
    </el-card>

    <el-dialog v-model="addressDialogOpen" title="新增收货地址" width="520px">
      <el-form :model="addressForm" label-width="92px">
        <el-form-item label="收件人" required>
          <el-input v-model="addressForm.receiverName" maxlength="64" />
        </el-form-item>
        <el-form-item label="手机号" required>
          <el-input v-model="addressForm.receiverPhone" maxlength="32" />
        </el-form-item>
        <el-form-item label="省份" required>
          <el-input v-model="addressForm.province" maxlength="64" />
        </el-form-item>
        <el-form-item label="城市" required>
          <el-input v-model="addressForm.city" maxlength="64" />
        </el-form-item>
        <el-form-item label="区县" required>
          <el-input v-model="addressForm.district" maxlength="64" />
        </el-form-item>
        <el-form-item label="详细地址" required>
          <el-input v-model="addressForm.detail" maxlength="255" />
        </el-form-item>
        <el-form-item label="邮编">
          <el-input v-model="addressForm.postalCode" maxlength="32" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addressDialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="addressSubmitting" @click="submitAddress">保存</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { Delete, Edit } from "@element-plus/icons-vue";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import type { AddressRequest, AddressResponse, CartResponse, CreateOrderRequest } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

const router = useRouter();
const loading = ref(false);
const submitting = ref(false);
const cart = ref<CartResponse | null>(null);
const remark = ref("");
const idempotencyKey = ref(generateIdempotencyKey());

const addresses = ref<AddressResponse[]>([]);
const selectedAddressId = ref<number | null>(null);

const addressDialogOpen = ref(false);
const addressSubmitting = ref(false);
const editingAddressId = ref<number | null>(null);
const addressForm = ref<AddressRequest>({
  receiverName: "",
  receiverPhone: "",
  province: "",
  city: "",
  district: "",
  detail: "",
  postalCode: ""
});

function generateIdempotencyKey() {
  return (typeof crypto !== "undefined" && "randomUUID" in crypto && typeof crypto.randomUUID === "function")
    ? crypto.randomUUID()
    : `k_${Date.now()}_${Math.random().toString(16).slice(2)}`;
}

function openAddressDialog() {
  addressForm.value = {
    receiverName: "",
    receiverPhone: "",
    province: "",
    city: "",
    district: "",
    detail: "",
    postalCode: ""
  };
  editingAddressId.value = null;
  addressDialogOpen.value = true;
}

function editAddress(addr: AddressResponse) {
  editingAddressId.value = addr.id;
  addressForm.value = {
    receiverName: addr.receiverName,
    receiverPhone: addr.receiverPhone,
    province: addr.province,
    city: addr.city,
    district: addr.district,
    detail: addr.detail,
    postalCode: addr.postalCode ?? ""
  };
  addressDialogOpen.value = true;
}

async function removeAddress(addr: AddressResponse) {
  await ElMessageBox.confirm("确认删除该地址？", "删除地址", {
    confirmButtonText: "删除",
    cancelButtonText: "取消",
    type: "warning"
  });
  try {
    await api.deleteAddress(addr.id);
    ElMessage.success("已删除");
    await loadAddresses();
    if (selectedAddressId.value === addr.id) {
      selectedAddressId.value = addresses.value[0]?.id ?? null;
    }
  } catch (e) {
    showApiError(e, "删除失败");
  }
}

async function makeDefault(addr: AddressResponse) {
  try {
    await api.setDefaultAddress(addr.id);
    ElMessage.success("已设为默认");
    await loadAddresses();
    selectedAddressId.value = addr.id;
  } catch (e) {
    showApiError(e, "设置默认失败");
  }
}

async function loadCart() {
  loading.value = true;
  try {
    cart.value = await api.cart();
  } catch (e) {
    showApiError(e, "购物车加载失败");
  } finally {
    loading.value = false;
  }
}

async function loadAddresses() {
  try {
    const res = await api.addresses();
    addresses.value = res.items;
    const defaultAddr = res.items.find((a) => a.isDefault);
    selectedAddressId.value = defaultAddr?.id ?? res.items[0]?.id ?? null;
  } catch (e) {
    addresses.value = [];
    selectedAddressId.value = null;
    showApiError(e, "地址加载失败");
  }
}

async function submitAddress() {
  addressSubmitting.value = true;
  try {
    const isEdit = editingAddressId.value != null;
    const saved = isEdit
      ? await api.updateAddress(editingAddressId.value as number, addressForm.value)
      : await api.createAddress(addressForm.value);

    if (!addresses.value.some((a) => a.isDefault)) {
      try {
        await api.setDefaultAddress(saved.id);
      } catch (e) {
        showApiError(e, "设置默认地址失败");
      }
    }
    addressDialogOpen.value = false;
    await loadAddresses();
    selectedAddressId.value = saved.id;
    ElMessage.success(isEdit ? "地址已更新" : "地址已保存");
  } catch (e) {
    showApiError(e, "保存地址失败");
  } finally {
    addressSubmitting.value = false;
  }
}

function resetKey() {
  idempotencyKey.value = generateIdempotencyKey();
  ElMessage.success("已生成新的幂等键");
}

async function submitOrder() {
  if (!selectedAddressId.value) {
    ElMessage.error("请选择收货地址");
    return;
  }
  submitting.value = true;
  try {
    const body: CreateOrderRequest = {
      addressId: selectedAddressId.value,
      ...(remark.value ? { remark: remark.value } : {})
    };
    const order = await api.createOrder(idempotencyKey.value, body);
    ElMessage.success(`下单成功：${order.orderNo}`);
    await router.replace({ name: "orderDetail", params: { orderNo: order.orderNo } });
  } catch (e) {
    showApiError(e, "下单失败");
  } finally {
    submitting.value = false;
  }
}

function goProducts() {
  void router.push({ name: "products" });
}

onMounted(() => {
  void loadCart();
  void loadAddresses();
});
</script>

<style scoped>
.section-title {
  font-weight: 700;
  margin-bottom: 8px;
}

.address-list {
  max-height: 360px;
  overflow-y: auto;
}

.empty-hint {
  color: var(--color-text-secondary);
  font-size: 13px;
  margin: 6px 0 10px;
}

.address-card {
  background: var(--color-surface);
  border: 2px solid transparent;
  border-radius: 10px;
  padding: 12px 14px;
  cursor: pointer;
  transition: border-color 0.15s ease, background 0.15s ease;
  user-select: none;
}

.address-card + .address-card {
  margin-top: 10px;
}

.address-card:hover {
  border-color: rgba(0, 113, 133, 0.35);
}

.address-card.active {
  border-color: var(--color-link);
  background: rgba(0, 113, 133, 0.08);
}

.addr-main {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 6px;
}

.addr-left {
  display: flex;
  align-items: center;
  gap: 10px;
}
.addr-name {
  font-weight: 600;
}
.addr-phone {
  color: var(--color-text-secondary);
  font-size: 13px;
}
.addr-detail {
  color: var(--color-text-secondary);
  font-size: 13px;
}

.addr-actions {
  display: flex;
  gap: 10px;
  opacity: 0.55;
}

.address-card:hover .addr-actions {
  opacity: 1;
}

.addr-actions .icon {
  font-size: 16px;
  color: var(--color-text-secondary);
}

.addr-actions .icon:hover {
  color: var(--color-link);
}

.addr-actions .icon.danger:hover {
  color: var(--color-price);
}

.address-add {
  background: transparent;
  border: 2px dashed var(--color-border);
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 14px 14px;
}

.address-add:hover {
  border-color: var(--color-link);
  background: rgba(0, 113, 133, 0.04);
  color: var(--color-link);
}

.address-add .plus {
  font-size: 20px;
  font-weight: 700;
}

.address-add .text {
  font-weight: 600;
}
.remark {
  margin: 12px 0;
}
.footer {
  margin: 8px 0 12px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  flex-wrap: wrap;
}
.total {
  color: #303133;
  font-weight: 600;
}
</style>
