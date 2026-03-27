# 测试计划总览

本文档用于记录 API/WS/性能/回归测试的总体计划与执行清单。

## 1. API 合约测试
- 请求/响应字段校验
- 错误码与边界条件覆盖

## 2. WS 联调
- 遥测/告警/AI 推送联调
- 断链与重连用例

## 3. 性能测试
- 大屏指标刷新与渲染性能
- 高并发请求下的响应时间

## 4. 回归测试
- 计划 → 任务 → 监控主流程
- 正常/异常路径覆盖

### 4.1 最小联调脚本（可执行）
为了快速验证主链路是否贯通，提供最小联调脚本（登录 → 设备 → 航线 → 计划 → 任务 → 监控）。

**Linux/macOS：**
```bash
BASE_URL=http://localhost:18080 SMOKE_USERNAME=superadmin SMOKE_PASSWORD=admin123 bash scripts/api-smoke.sh
```

**Windows PowerShell：**
```powershell
$env:BASE_URL="http://localhost:18080"; $env:SMOKE_USERNAME="superadmin"; $env:SMOKE_PASSWORD="admin123"; powershell -ExecutionPolicy Bypass -File scripts/api-smoke.ps1
```

脚本会输出 WS 地址（`/ws/tasks?token=...`），可用于验证实时推送是否可连接。

### 4.2 后端测试执行（无本机 Maven）
若本机未安装 Maven，可直接通过 Docker 执行后端测试：

**Linux/macOS：**
```bash
bash scripts/backend-test.sh
```

**Windows PowerShell：**
```powershell
powershell -ExecutionPolicy Bypass -File scripts/backend-test.ps1
```

该脚本会使用 `maven:3.9.6-eclipse-temurin-17` 镜像执行：
`mvn -f backend/pom.xml -pl platform test`

## 5. Cloud API 联调
- 设备/任务/遥测/媒体链路
- 回调验签与幂等测试
