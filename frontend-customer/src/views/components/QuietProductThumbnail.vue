<template>
  <div class="product-thumbnail" :class="{ loading }" aria-hidden="true">
    <img
      v-if="imageUrl && !imageFailed"
      class="product-image"
      :src="imageUrl"
      :alt="alt"
      @error="imageFailed = true"
    />
    <img v-else class="fallback-image" :src="iconUrl" alt="" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { api } from "@/api";
import iconUrl from "@/assets/brand/icon.png";

const props = defineProps<{
  productId: number;
  alt: string;
}>();

const loading = ref(true);
const imageUrl = ref<string | null>(null);
const imageFailed = ref(false);

onMounted(async () => {
  try {
    const product = await api.productDetail(props.productId);
    imageUrl.value = product.imageUrl?.trim() || null;
  } catch {
    imageUrl.value = null;
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.product-thumbnail {
  width: 100%;
  height: 100%;
  min-height: 96px;
  display: grid;
  place-items: center;
  overflow: hidden;
  border-radius: 18px;
  background: var(--color-sage-soft);
}

.product-thumbnail.loading {
  animation: quiet-pulse 1.4s ease-in-out infinite;
}

.product-image {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: contain;
}

.fallback-image {
  width: 54px;
  height: 54px;
  object-fit: contain;
  filter: grayscale(1);
  opacity: 0.28;
}

@keyframes quiet-pulse {
  0%,
  100% {
    opacity: 0.72;
  }
  50% {
    opacity: 1;
  }
}

@media (prefers-reduced-motion: reduce) {
  .product-thumbnail.loading {
    animation: none;
  }
}
</style>
