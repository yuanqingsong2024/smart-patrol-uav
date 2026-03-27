# 一键部署快速上手

本文档面向第一次接手项目的人，只保留最常用的部署、检查、验收、清理命令。

## 1. 你真正需要记住的一个入口

优先使用总控脚本：

### Linux/macOS
```bash
bash scripts/run-all.sh
```

### Windows PowerShell
```powershell
powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1
```

默认行为：
1. 部署前后端与依赖服务
2. 检查前端/后端健康状态
3. 执行最小 smoke 验收

如果你更喜欢短命令，也可以直接使用根目录 npm scripts：

```bash
npm run ops:run:mini
npm run ops:run:full
npm run ops:check
npm run ops:smoke
npm run ops:cleanup
```

---

## 2. 三种运行模式

### 2.1 默认模式（推荐）
适合完整环境：前端 + 后端 + Postgres + Redis + Kafka + MinIO

```bash
bash scripts/run-all.sh
```

### 2.2 mini 模式
适合快速验证基础链路：前端 + 后端 + Postgres + Redis

```bash
bash scripts/run-all.sh mini
```

### 2.3 full 模式
适合完整联调场景。

```bash
bash scripts/run-all.sh full
```

---

## 3. 常用动作

### 3.1 只部署
```bash
bash scripts/run-all.sh full deploy-only
```

### 3.2 只检查
```bash
bash scripts/run-all.sh full check-only
```

### 3.3 只跑 smoke 验收
```bash
bash scripts/run-all.sh full smoke-only
```

### 3.4 清理环境（保留卷）
```bash
bash scripts/run-all.sh default cleanup
```

### 3.5 清理环境并删除卷
```bash
bash scripts/run-all.sh full cleanup purge
```

---

## 4. 部署成功后访问地址

- 前端：`http://localhost:15173`
- 后端：`http://localhost:18080`
- 健康检查：`http://localhost:18080/actuator/health`
- MinIO（default/full）：`http://localhost:19001`

---

## 5. 常见问题

### 5.1 提示 Docker 未启动
请先启动 Docker Desktop，再重新执行脚本。

### 5.2 smoke 失败
优先检查：
- 后端是否已成功启动
- 数据库初始化是否完成
- `http://localhost:18080/actuator/health` 是否可访问

### 5.3 需要媒体闭环验收
执行 smoke 前设置：

```bash
export MEDIA_CALLBACK_SECRET=smart-patrol-callback-secret
```

---

## 6. 推荐使用顺序

第一次启动：
```bash
bash scripts/run-all.sh mini
npm run ops:run:mini
```

如果你只想执行最小 smoke 验收，可直接使用：

```bash
npm run ops:smoke:mini
```

准备完整联调：
```bash
bash scripts/run-all.sh full
npm run ops:run:full
```

结束后清理：
```bash
bash scripts/run-all.sh full cleanup
npm run ops:cleanup:full
```
