<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import CaptchaInput from '@/components/CaptchaInput.vue';
import LoginFeedback from '@/components/LoginFeedback.vue';
import {
  AuthApiError,
  createCaptcha,
  login,
  refreshCaptcha as requestCaptchaRefresh,
} from '@/api/auth';
import type { CaptchaChallenge } from '@/api/auth.types';
import { createRequestId } from '@/utils/requestId';
import { getSafeRedirect } from '@/utils/redirect';

type FieldName = 'account' | 'password' | 'captchaCode';

interface FeedbackState {
  type: 'error' | 'warning';
  message: string;
  remainingSeconds?: number;
}

const form = reactive({
  account: '',
  password: '',
  captchaCode: '',
});

const errors = reactive<Record<FieldName, string>>({
  account: '',
  password: '',
  captchaCode: '',
});

const challenge = ref<CaptchaChallenge | null>(null);
const captchaLoading = ref(true);
const captchaLoadError = ref('');
const captchaExpired = ref(false);
const submitting = ref(false);
const feedback = ref<FeedbackState | null>(null);
const cooldownSeconds = ref(0);
const retryRequestId = ref<string | null>(null);
const captchaInputRef = ref<{ focus: () => void } | null>(null);
let captchaExpiryTimer: number | undefined;

const captchaFieldError = computed(
  () => errors.captchaCode || captchaLoadError.value || (captchaExpired.value ? '验证码已过期，请换一张' : ''),
);

const isFormValid = computed(
  () =>
    form.account.trim().length >= 4 &&
    form.account.trim().length <= 64 &&
    form.password.length >= 8 &&
    form.password.length <= 128 &&
    form.captchaCode.length >= 4 &&
    form.captchaCode.length <= 6 &&
    Boolean(challenge.value) &&
    !captchaLoading.value &&
    !captchaLoadError.value &&
    !captchaExpired.value,
);

const formDisabled = computed(() => submitting.value || cooldownSeconds.value > 0);
const submitDisabled = computed(
  () => !isFormValid.value || formDisabled.value || captchaLoading.value,
);

function validateField(field: FieldName): boolean {
  if (field === 'account') {
    const length = form.account.trim().length;
    errors.account =
      length === 0 ? '请输入账号' : length < 4 || length > 64 ? '账号长度应为 4–64 个字符' : '';
  } else if (field === 'password') {
    const length = form.password.length;
    errors.password =
      length === 0 ? '请输入密码' : length < 8 || length > 128 ? '密码长度应为 8–128 个字符' : '';
  } else {
    const length = form.captchaCode.length;
    errors.captchaCode =
      length === 0 ? '请输入验证码' : length < 4 || length > 6 ? '验证码长度应为 4–6 个字符' : '';
  }
  return !errors[field];
}

function validateForm(): boolean {
  const valid = (['account', 'password', 'captchaCode'] as const).map(validateField).every(Boolean);
  if (!valid) {
    void nextTick(() => {
      const firstInvalid = document.querySelector<HTMLElement>('[aria-invalid="true"]');
      firstInvalid?.focus();
    });
  }
  return valid;
}

function clearCaptchaTimer() {
  if (captchaExpiryTimer !== undefined) {
    window.clearTimeout(captchaExpiryTimer);
    captchaExpiryTimer = undefined;
  }
}

function scheduleCaptchaExpiry(expiresInSeconds: number) {
  clearCaptchaTimer();
  captchaExpiryTimer = window.setTimeout(() => {
    captchaExpired.value = true;
    errors.captchaCode = '验证码已过期，请换一张';
  }, Math.max(1, expiresInSeconds) * 1_000);
}

async function loadCaptcha(options: { focus: boolean; forceCreate?: boolean; allowWhileSubmitting?: boolean }) {
  if (captchaLoading.value || (submitting.value && !options.allowWhileSubmitting)) {
    return;
  }

  captchaLoading.value = true;
  captchaLoadError.value = '';
  captchaExpired.value = false;
  errors.captchaCode = '';

  try {
    const nextChallenge =
      challenge.value && !options.forceCreate
        ? await requestCaptchaRefresh(challenge.value.captchaId)
        : await createCaptcha();
    challenge.value = nextChallenge;
    form.captchaCode = '';
    scheduleCaptchaExpiry(nextChallenge.expiresInSeconds);
    if (options.focus) {
      await nextTick();
      captchaInputRef.value?.focus();
    }
  } catch {
    challenge.value = null;
    captchaLoadError.value = '验证码加载失败，请重试';
    clearCaptchaTimer();
  } finally {
    captchaLoading.value = false;
  }
}

function mapFeedback(error: AuthApiError): FeedbackState {
  switch (error.code) {
    case 'NETWORK_ERROR':
      return { type: 'error', message: '网络连接异常，请检查网络后重试' };
    case 'TIMEOUT':
      return { type: 'error', message: '服务响应超时，请稍后重试' };
    case 'AUTH_REQUEST_IN_PROGRESS':
      return { type: 'warning', message: '登录请求正在处理中，请稍后重试' };
    case 'RATE_LIMITED':
    case 'AUTH_ACCOUNT_LOCKED':
      return {
        type: 'warning',
        message: '操作过于频繁，请在 {{seconds}} 秒后重试',
        remainingSeconds: Math.max(1, error.retryAfterSeconds ?? 60),
      };
    case 'AUTH_DEPENDENCY_UNAVAILABLE':
    case 'SYSTEM_ERROR':
    case 'UNKNOWN_ERROR':
      return { type: 'error', message: '服务暂时不可用，请稍后重试' };
    default:
      return { type: 'error', message: '登录失败，请重试' };
  }
}

async function handleSubmit() {
  if (submitDisabled.value || !validateForm() || !challenge.value) {
    return;
  }

  submitting.value = true;
  feedback.value = null;
  const requestId = retryRequestId.value ?? createRequestId();
  retryRequestId.value = requestId;

  try {
    await login({
      account: form.account.trim(),
      password: form.password,
      captchaId: challenge.value.captchaId,
      captchaCode: form.captchaCode,
      rememberMe: false,
      requestId,
    });
    retryRequestId.value = null;
    window.location.assign(getSafeRedirect(window.location.search));
  } catch (error) {
    const authError = error instanceof AuthApiError ? error : new AuthApiError({ code: 'UNKNOWN_ERROR' });

    if (authError.code === 'NETWORK_ERROR' || authError.code === 'TIMEOUT' || authError.code === 'AUTH_REQUEST_IN_PROGRESS') {
      feedback.value = mapFeedback(authError);
      return;
    }

    retryRequestId.value = null;

    if (authError.code === 'AUTH_CAPTCHA_INVALID' || authError.code === 'AUTH_CAPTCHA_EXPIRED') {
      await loadCaptcha({ focus: true, allowWhileSubmitting: true });
      errors.captchaCode = '验证码错误或已过期，请重新输入';
      return;
    }

    if (authError.code === 'AUTH_INVALID_CREDENTIALS' || authError.code === 'AUTH_ACCOUNT_DISABLED') {
      feedback.value = { type: 'error', message: '账号、密码或验证码不正确，请重试' };
      await loadCaptcha({ focus: true, allowWhileSubmitting: true });
      return;
    }

    feedback.value = mapFeedback(authError);
    if (feedback.value.remainingSeconds) {
      cooldownSeconds.value = feedback.value.remainingSeconds;
    }
  } finally {
    submitting.value = false;
  }
}

function handleCooldownEnd() {
  cooldownSeconds.value = 0;
  feedback.value = null;
}

function updateField(field: FieldName, value: string) {
  form[field] = value;
  errors[field] = '';
}

watch(
  () => [form.account, form.password, form.captchaCode],
  () => {
    if (!submitting.value) {
      retryRequestId.value = null;
    }
  },
);

onMounted(() => {
  captchaLoading.value = false;
  void loadCaptcha({ focus: false, forceCreate: true });
});

onBeforeUnmount(clearCaptchaTimer);
</script>

<template>
  <main class="login-page">
    <section
      class="login-card"
      aria-labelledby="login-title"
    >
      <header class="brand-area">
        <span
          class="brand-mark"
          aria-hidden="true"
        >L</span>
        <h1 id="login-title">
          后台登录
        </h1>
        <p>使用账号、密码和验证码登录系统</p>
      </header>

      <LoginFeedback
        v-if="feedback"
        :type="feedback.type"
        :message="feedback.message"
        :remaining-seconds="feedback.remainingSeconds"
        :closable="!feedback.remainingSeconds"
        @close="feedback = null"
        @cooldown-end="handleCooldownEnd"
      />

      <form
        novalidate
        @submit.prevent="handleSubmit"
      >
        <div class="form-field">
          <label for="account">账号</label>
          <el-input
            id="account"
            :model-value="form.account"
            maxlength="64"
            autocomplete="username"
            aria-required="true"
            :aria-invalid="Boolean(errors.account)"
            :aria-describedby="errors.account ? 'account-error' : undefined"
            placeholder="请输入账号"
            :disabled="formDisabled"
            @update:model-value="updateField('account', $event)"
            @blur="validateField('account')"
          />
          <p
            v-if="errors.account"
            id="account-error"
            class="field-error"
            role="alert"
          >
            {{ errors.account }}
          </p>
        </div>

        <div class="form-field">
          <label for="password">密码</label>
          <el-input
            id="password"
            :model-value="form.password"
            type="password"
            maxlength="128"
            autocomplete="current-password"
            show-password
            aria-required="true"
            :aria-invalid="Boolean(errors.password)"
            :aria-describedby="errors.password ? 'password-error' : undefined"
            placeholder="请输入密码"
            :disabled="formDisabled"
            @update:model-value="updateField('password', $event)"
            @blur="validateField('password')"
          />
          <p
            v-if="errors.password"
            id="password-error"
            class="field-error"
            role="alert"
          >
            {{ errors.password }}
          </p>
        </div>

        <CaptchaInput
          ref="captchaInputRef"
          :model-value="form.captchaCode"
          :captcha-id="challenge?.captchaId ?? ''"
          :image-data="challenge?.imageData ?? ''"
          :loading="captchaLoading"
          :error="captchaFieldError"
          :disabled="formDisabled"
          @update:model-value="updateField('captchaCode', $event)"
          @refresh="loadCaptcha({ focus: true })"
          @blur="validateField('captchaCode')"
        />

        <el-button
          class="submit-button"
          native-type="submit"
          type="primary"
          size="large"
          :loading="submitting"
          :disabled="submitDisabled"
          :aria-disabled="submitDisabled"
        >
          {{ submitting ? '登录中' : cooldownSeconds > 0 ? `请稍后重试` : '登录' }}
        </el-button>
      </form>
    </section>
  </main>
</template>

<style scoped>
.login-page {
  display: grid;
  min-height: 100vh;
  min-height: 100dvh;
  padding: 32px;
  background: #f5f7fa;
  place-items: center;
}

.login-card {
  width: min(440px, 100%);
  padding: 40px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  box-shadow: 0 8px 24px rgb(31 35 41 / 8%);
}

.brand-area {
  margin-bottom: 28px;
  text-align: center;
}

.brand-mark {
  display: inline-grid;
  width: 32px;
  height: 32px;
  margin-bottom: 12px;
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  background: #1677ff;
  border-radius: 8px;
  place-items: center;
}

.brand-area h1 {
  margin: 0;
  color: #1f2329;
  font-size: 20px;
  line-height: 28px;
}

.brand-area p {
  margin: 8px 0 0;
  color: #646a73;
  font-size: 14px;
  line-height: 20px;
}

.form-field {
  margin-bottom: 20px;
}

.form-field label {
  display: block;
  margin-bottom: 8px;
  color: #1f2329;
  font-size: 14px;
  line-height: 20px;
}

.field-error {
  margin: 6px 0 0;
  color: #d9363e;
  font-size: 12px;
  line-height: 18px;
}

.submit-button {
  width: 100%;
  height: 40px;
  margin-top: 24px;
  border-radius: 6px;
}

:deep(.el-input__wrapper) {
  min-height: 40px;
  border-radius: 6px;
}

:deep(.el-input__inner[aria-invalid="true"]),
:deep(.el-input__wrapper:has(.el-input__inner[aria-invalid="true"])) {
  --el-input-border-color: #d9363e;
  --el-input-focus-border-color: #d9363e;
}

@media (max-width: 1023px) {
  .login-page {
    padding: 32px;
  }

  .login-card {
    padding: 32px;
  }
}

@media (max-width: 767px) {
  .login-page {
    align-items: start;
    padding: 16px;
  }

  .login-card {
    padding: 24px;
  }
}
</style>
