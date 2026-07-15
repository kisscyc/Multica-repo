# login frontend

基于 Vue 3、Vite、TypeScript 与 Element Plus 的验证码登录页。登录态由后端通过 HttpOnly Cookie 写入，前端不读取或持久化 token。

## 本地运行

```bash
npm install
npm run dev
```

接口默认走同源 `/api/v1/auth/*`。跨域联调地址通过 `VITE_API_BASE_URL` 注入，禁止在源码中写生产地址。

后端未就绪时，可启用 MSW：

```bash
npm exec msw init public --save
cp .env.example .env.local
# 将 VITE_ENABLE_API_MOCK 改为 true
npm run dev
```

Mock 的验证码固定为 `A7K9`。

## 质量检查

```bash
npm run lint
npm run type-check
npm run test
npm run build
```

## 接口约定

- `POST /api/v1/auth/captchas`
- `POST /api/v1/auth/captchas/{captchaId}/refresh`
- `POST /api/v1/auth/login`
- 所有请求携带 Cookie；登录成功凭证仅由 `Set-Cookie` 下发。
- 网络错误或超时后的人工重试复用同一个 `requestId`；明确业务错误后重新生成。
