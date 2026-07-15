import { createApp } from 'vue';
import { ElAlert, ElButton, ElInput, ElSkeleton, ElSkeletonItem } from 'element-plus';
import 'element-plus/dist/index.css';
import App from './App.vue';
import './styles/base.css';

async function bootstrap() {
  if (import.meta.env.DEV && import.meta.env.VITE_ENABLE_API_MOCK === 'true') {
    const { worker } = await import('./mocks/browser');
    await worker.start({ onUnhandledRequest: 'bypass' });
  }

  const app = createApp(App);
  app.use(ElAlert);
  app.use(ElButton);
  app.use(ElInput);
  app.use(ElSkeleton);
  app.use(ElSkeletonItem);
  app.mount('#app');
}

void bootstrap();
