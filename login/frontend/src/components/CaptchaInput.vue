<script setup lang="ts">
import { ref } from 'vue';

interface Props {
  modelValue: string;
  captchaId: string;
  imageData: string;
  loading?: boolean;
  error?: string;
  disabled?: boolean;
  maxLength?: number;
}

const props = withDefaults(defineProps<Props>(), {
  loading: false,
  error: '',
  disabled: false,
  maxLength: 6,
});

const emit = defineEmits<{
  (event: 'update:modelValue', value: string): void;
  (event: 'refresh'): void;
  (event: 'blur', value: FocusEvent): void;
}>();

const inputRef = ref<{ focus: () => void } | null>(null);

function requestRefresh() {
  if (!props.loading && !props.disabled) {
    emit('refresh');
  }
}

function focus() {
  inputRef.value?.focus();
}

defineExpose({ focus });
</script>

<template>
  <div class="captcha-field">
    <label
      class="field-label"
      for="captcha-code"
    >图形验证码</label>
    <div class="captcha-row">
      <el-input
        id="captcha-code"
        ref="inputRef"
        class="captcha-input"
        :model-value="modelValue"
        :maxlength="maxLength"
        autocomplete="off"
        inputmode="text"
        aria-required="true"
        :aria-invalid="Boolean(error)"
        :aria-describedby="error ? 'captcha-error' : undefined"
        placeholder="请输入验证码"
        :disabled="disabled"
        @update:model-value="emit('update:modelValue', $event)"
        @blur="emit('blur', $event)"
      />

      <div
        class="captcha-preview"
        aria-live="polite"
      >
        <el-skeleton
          v-if="loading"
          animated
        >
          <template #template>
            <el-skeleton-item
              class="captcha-skeleton"
              variant="rect"
            />
          </template>
        </el-skeleton>

        <button
          v-else-if="imageData && !error"
          class="captcha-image-button"
          type="button"
          :disabled="disabled"
          aria-label="刷新图形验证码"
          @click="requestRefresh"
        >
          <img
            class="captcha-image"
            :src="imageData"
            alt="图形验证码，点击可更换"
            width="112"
            height="40"
            @error="requestRefresh"
          >
        </button>

        <button
          v-else
          class="captcha-retry"
          type="button"
          :disabled="disabled"
          @click="requestRefresh"
        >
          验证码加载失败，重试
        </button>
      </div>

      <button
        class="refresh-button"
        type="button"
        :disabled="loading || disabled"
        aria-label="换一张验证码"
        @click="requestRefresh"
      >
        换一张
      </button>
    </div>
    <p
      v-if="error"
      id="captcha-error"
      class="field-error"
      role="alert"
    >
      {{ error }}
    </p>
    <span class="sr-only">当前验证码标识：{{ captchaId ? '已加载' : '未加载' }}</span>
  </div>
</template>

<style scoped>
.captcha-field {
  width: 100%;
}

.field-label {
  display: block;
  margin-bottom: 8px;
  color: #1f2329;
  font-size: 14px;
  line-height: 20px;
}

.captcha-row {
  display: grid;
  grid-template-columns: minmax(120px, 1fr) 112px auto;
  align-items: center;
  gap: 8px;
}

.captcha-input,
.captcha-preview,
.captcha-image-button,
.captcha-image,
.captcha-skeleton {
  height: 40px;
}

.captcha-preview {
  width: 112px;
  overflow: hidden;
  border-radius: 6px;
}

.captcha-image-button {
  display: block;
  width: 112px;
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  background: #eef2f7;
  border: 1px solid #d0d5dd;
  border-radius: 6px;
}

.captcha-image {
  display: block;
  width: 112px;
  object-fit: cover;
}

.captcha-skeleton {
  width: 112px;
}

.captcha-retry {
  width: 112px;
  min-height: 40px;
  padding: 2px 6px;
  color: #d9363e;
  font-size: 12px;
  cursor: pointer;
  background: #fff2f0;
  border: 1px solid #d9363e;
  border-radius: 6px;
}

.refresh-button {
  min-width: 48px;
  min-height: 32px;
  padding: 4px;
  color: #1677ff;
  cursor: pointer;
  background: transparent;
  border: 0;
  border-radius: 4px;
}

.refresh-button:disabled,
.captcha-image-button:disabled,
.captcha-retry:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.field-error {
  margin: 6px 0 0;
  color: #d9363e;
  font-size: 12px;
  line-height: 18px;
}

.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

@media (max-width: 767px) {
  .captcha-row {
    grid-template-columns: minmax(100px, 1fr) 112px;
  }

  .refresh-button {
    grid-column: 1 / -1;
    justify-self: end;
  }
}
</style>
