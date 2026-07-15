<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue';

interface Props {
  type: 'error' | 'warning';
  message: string;
  remainingSeconds?: number;
  closable?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  remainingSeconds: 0,
  closable: true,
});

const emit = defineEmits<{
  (event: 'close'): void;
  (event: 'cooldown-end'): void;
}>();

const remaining = ref(props.remainingSeconds);
let timer: number | undefined;

const renderedMessage = computed(() =>
  props.message.replace('{{seconds}}', String(remaining.value)),
);

function stopTimer() {
  if (timer !== undefined) {
    window.clearInterval(timer);
    timer = undefined;
  }
}

function startTimer(value: number) {
  stopTimer();
  remaining.value = Math.max(0, Math.ceil(value));
  if (remaining.value === 0) {
    return;
  }

  timer = window.setInterval(() => {
    remaining.value -= 1;
    if (remaining.value <= 0) {
      stopTimer();
      emit('cooldown-end');
    }
  }, 1_000);
}

watch(() => props.remainingSeconds, startTimer, { immediate: true });
onBeforeUnmount(stopTimer);
</script>

<template>
  <el-alert
    class="login-feedback"
    :type="type"
    :closable="closable"
    show-icon
    :title="renderedMessage"
    role="alert"
    aria-live="polite"
    @close="emit('close')"
  />
</template>

<style scoped>
.login-feedback {
  margin-bottom: 20px;
}
</style>
