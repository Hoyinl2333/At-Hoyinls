<template>
  <div class="productTheme">
    <PageTitle title="商品管理" subtitle="列表支持搜索/分页；新增/编辑使用同一表单。" />
    <el-card>
      <div class="toolbar">
        <el-input v-model="q" placeholder="搜索商品" clearable @keyup.enter="reload" style="max-width: 320px" />
        <el-select v-model="status" placeholder="状态" clearable style="width: 160px">
          <el-option label="在售" value="ON_SALE" />
          <el-option label="下架" value="OFF_SALE" />
        </el-select>
        <el-button type="primary" :loading="loading" @click="reload">查询</el-button>
        <el-button type="primary" @click="openCreate">新增商品</el-button>
      </div>

      <el-table v-loading="loading" :data="items" style="width: 100%">
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column label="图片" width="90">
          <template #default="{ row }">
            <el-image v-if="row.imageUrl" :src="row.imageUrl" fit="cover" style="width: 48px; height: 48px; border-radius: 8px">
              <template #error>
                <div class="imgFallback">—</div>
              </template>
            </el-image>
            <div v-else class="imgFallback">—</div>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="商品" min-width="240" />
        <el-table-column label="标签" min-width="180">
          <template #default="{ row }">
            <div class="tags" v-if="row.tags && row.tags.length > 0">
              <el-tag v-for="t in row.tags.slice(0, 4)" :key="t" size="small" effect="plain">{{ t }}</el-tag>
            </div>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="120">
          <template #default="{ row }"><MoneyText :value="row.price" /></template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="100" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ON_SALE' ? 'success' : 'info'">
              {{ row.status === "ON_SALE" ? "在售" : "下架" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-popconfirm title="确认删除该商品？（物理删除）" @confirm="del(row.id)">
              <template #reference>
                <el-button link type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="!loading && items.length === 0" class="empty">
        <el-empty description="暂无数据" />
      </div>

      <div class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next, sizes"
          :total="total"
          :page-size="size"
          :current-page="page"
          :page-sizes="[10, 20, 50]"
          @update:current-page="(p:number)=>{page=p; reload();}"
          @update:page-size="(s:number)=>{size=s; page=1; reload();}"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogOpen" :title="dialogTitle" width="560px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="商品名称" prop="name">
          <el-input v-model="form.name" maxlength="200" />
        </el-form-item>
        <el-form-item label="图片URL" prop="imageUrl">
          <el-input v-model="form.imageUrl" placeholder="https://..." maxlength="500" />
        </el-form-item>
        <el-form-item label="标签" prop="tags">
          <el-select
            v-model="form.tags"
            multiple
            filterable
            allow-create
            default-first-option
            :multiple-limit="10"
            placeholder="最多 10 个；回车创建"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="价格" prop="price">
          <el-input-number v-model="form.price" :min="0" :precision="2" :step="1" />
        </el-form-item>
        <el-form-item label="库存" prop="stock">
          <el-input-number v-model="form.stock" :min="0" :max="999999" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 200px">
            <el-option label="在售" value="ON_SALE" />
            <el-option label="下架" value="OFF_SALE" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import type { FormInstance, FormRules } from "element-plus";
import { api } from "@/api";
import { showApiError } from "@/shared/http";
import type { ProductStatus, ProductSummary, UpsertProductRequest } from "@/shared/types";
import MoneyText from "@/views/components/MoneyText.vue";
import PageTitle from "@/views/components/PageTitle.vue";

const q = ref("");
const status = ref<ProductStatus | null>(null);
const page = ref(1);
const size = ref(20);
const total = ref(0);
const items = ref<ProductSummary[]>([]);
const loading = ref(false);

const dialogOpen = ref(false);
const dialogTitle = ref("新增商品");
const editingId = ref<number | null>(null);
const saving = ref(false);

const form = reactive<UpsertProductRequest>({
  name: "",
  price: 0,
  stock: 0,
  status: "ON_SALE",
  imageUrl: null,
  tags: [],
  description: null
});
const formRef = ref<FormInstance>();

const rules: FormRules = {
  name: [{ required: true, message: "请输入商品名称", trigger: "blur" }],
  imageUrl: [{ max: 500, message: "图片 URL 最多 500 字", trigger: "blur" }],
  tags: [
    {
      validator: (_rule, value: unknown, cb) => {
        const tags = Array.isArray(value) ? (value as string[]) : [];
        if (tags.length > 10) return cb(new Error("标签最多 10 个"));
        for (const t of tags) {
          const s = String(t ?? "").trim();
          if (!s) return cb(new Error("标签不能为空"));
          if (s.length > 20) return cb(new Error("标签最多 20 字符"));
        }
        return cb();
      },
      trigger: "change"
    }
  ],
  price: [{ required: true, message: "请输入价格", trigger: "change" }],
  stock: [{ required: true, message: "请输入库存", trigger: "change" }],
  status: [{ required: true, message: "请选择状态", trigger: "change" }]
};

async function reload() {
  loading.value = true;
  try {
    const data = await api.adminProducts({
      page: page.value,
      size: size.value,
      q: q.value || undefined,
      status: status.value || undefined
    });
    items.value = data.items;
    total.value = data.total;
  } catch (e) {
    showApiError(e, "加载失败");
  } finally {
    loading.value = false;
  }
}

function resetForm() {
  form.name = "";
  form.price = 0;
  form.stock = 0;
  form.status = "ON_SALE";
  form.imageUrl = null;
  form.tags = [];
  form.description = null;
}

function openCreate() {
  editingId.value = null;
  resetForm();
  dialogTitle.value = "新增商品";
  dialogOpen.value = true;
}

function openEdit(row: ProductSummary) {
  editingId.value = row.id;
  form.name = row.name;
  form.price = row.price;
  form.stock = row.stock;
  form.status = row.status;
  form.imageUrl = row.imageUrl ?? null;
  form.tags = row.tags ?? [];
  form.description = null;
  dialogTitle.value = `编辑商品 #${row.id}`;
  dialogOpen.value = true;
}

async function save() {
  if (!formRef.value) return;
  const ok = await formRef.value.validate().catch(() => false);
  if (!ok) return;
  saving.value = true;
  try {
    if (editingId.value) {
      await api.updateProduct(editingId.value, form);
    } else {
      await api.createProduct(form);
    }
    ElMessage.success("保存成功");
    dialogOpen.value = false;
    await reload();
  } catch (e) {
    showApiError(e, "保存失败");
  } finally {
    saving.value = false;
  }
}

async function del(id: number) {
  try {
    await api.deleteProduct(id);
    ElMessage.success("已删除");
    await reload();
  } catch (e) {
    showApiError(e, "删除失败");
  }
}

onMounted(() => void reload());
</script>

<style scoped>
.productTheme {
  --el-color-primary: var(--color-primary);
}
.toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
.empty {
  padding: 24px 0;
}
.imgFallback {
  width: 48px;
  height: 48px;
  border-radius: 8px;
  background: #f3f4f6;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 12px;
}
.tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.muted {
  color: #9ca3af;
}
</style>
