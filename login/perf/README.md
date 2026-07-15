# 登录压测说明

`k6/login-smoke.js` 是 KIS-10 定义的压测入口。它不包含任何真实账号、密码、验证码或生产地址；禁止对生产用户中心执行。

脚本会调用创建验证码和登录接口，覆盖真实 `endpoint:login` 指标。被测服务必须以隔离的 `perf` profile 启动，并为该环境的测试用户配置确定性验证码；应用会拒绝在非 `perf` profile 下配置该验证码。

## 验收流量模型

1. 5 分钟升至 1000 VU，维持 15 分钟，再 5 分钟降载；每个虚拟用户每 3～5 秒执行一次登录操作。
2. 单独执行 500 QPS、60 秒的登录突发，以及 700 QPS 验证码创建/刷新场景。
3. 业务失败（错误密码、验证码错误、429）与系统失败必须分别统计。

## 通过线

- 登录：P95 ≤ 500ms、P99 ≤ 1000ms、系统错误率 ≤ 0.1%。
- 验证码：P95 ≤ 100ms、P99 ≤ 200ms、系统错误率 ≤ 0.1%。
- Auth CPU ≤ 70%、内存 ≤ 75%；Redis CPU/内存 ≤ 60%/70%；MySQL CPU/连接 ≤ 60%/70%。

## 执行

```bash
SPRING_PROFILES_ACTIVE=perf AUTH_PERF_CAPTCHA_CODE=K6A7 mvn -f login/backend/pom.xml spring-boot:run

k6 run \
  -e BASE_URL=https://login-loadtest.example \
  -e LOGIN_ACCOUNT=perf-user \
  -e LOGIN_PASSWORD=perf-password \
  -e CAPTCHA_CODE=K6A7 \
  login/perf/k6/login-smoke.js
```

本次未执行 k6：当前运行环境未安装 `k6`，且没有可用于压力环境的 Redis、MySQL、用户中心和隔离账号。Maven 单元测试和 MockMvc 集成测试已通过；压测应在满足上述依赖后执行并附上结果。
