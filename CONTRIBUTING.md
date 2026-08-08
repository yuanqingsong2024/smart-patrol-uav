# Contributing to Smart Patrol UAV

感谢您对智巡低空巡查平台的关注！我们欢迎各种形式的贡献，包括但不限于 bug 修复、功能开发、文档改进、测试补充等。

---

## 📋 目录

- [行为准则](#行为准则)
- [快速开始](#快速开始)
- [开发环境](#开发环境)
- [贡献类型](#贡献类型)
- [开发流程](#开发流程)
- [代码规范](#代码规范)
- [提交信息规范](#提交信息规范)
- [测试要求](#测试要求)
- [文档要求](#文档要求)
- [Pull Request 流程](#pull-request-流程)
- [常见问题](#常见问题)

---

## 行为准则

参与本项目即表示您同意遵守我们的 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。请务必阅读并遵守。

---

## 快速开始

### 1. Fork 项目

点击 GitHub 页面右上角的 **Fork** 按钮，将仓库 fork 到您的账户。

### 2. 克隆代码

```bash
# 克隆您 fork 的仓库
git clone https://github.com/<your-username>/smart-patrol-uav.git
cd smart-patrol-uav

# 添加上游仓库作为远程源（可选但推荐）
git remote add upstream https://github.com/<original-owner>/smart-patrol-uav.git
```

### 3. 创建分支

```bash
# 基于 main 分支创建功能分支
git checkout -b feat/your-feature-name
# 或修复分支
git checkout -b fix/issue-description
```

---

## 开发环境

### 前置要求

- **Java**: 17+
- **Node.js**: 20+
- **Maven**: 3.9+
- **Docker**: 24+ (用于本地测试)

### 环境变量配置

复制环境变量模板：

```bash
cp .env.dji.example .env
```

详细配置请参考 [docs/QUICK_START.md](docs/QUICK_START.md)。

### 本地开发

```bash
# 后端开发（使用 Docker）
npm run ops:run:mini

# 前端开发
cd frontend
npm ci
npm run dev
```

### 运行测试

```bash
# 后端测试
mvn -f backend/pom.xml -pl platform -am test

# 前端 lint
cd frontend && npm run lint
```

---

## 贡献类型

我们欢迎以下类型的贡献：

| 类型 | 描述 | 分支前缀 |
|------|------|----------|
| `feat` | 新功能 | `feat/` |
| `fix` | Bug 修复 | `fix/` |
| `docs` | 文档改进 | `docs/` |
| `style` | 代码格式（不影响功能） | `style/` |
| `refactor` | 重构（不修复问题也不加功能） | `refactor/` |
| `perf` | 性能改进 | `perf/` |
| `test` | 添加或修正测试 | `test/` |
| `chore` | 构建/工具变更 | `chore/` |
| `ci` | CI/CD 配置 | `ci/` |

---

## 开发流程

### 1. 选择问题

- 查看 [Issues](https://github.com/yuanqingsong2024/smart-patrol-uav/issues) 选择您想处理的问题
- 如果要处理现有问题，请在 issue 下留言告知我们您正在处理
- 如果要添加新功能，建议先开 issue 与维护者讨论

### 2. 开发

```bash
# 确保在最新代码基础上开发
git checkout main
git pull upstream main

# 创建功能分支
git checkout -b feat/your-feature-name

# 开发您的功能...

# 运行测试确保通过
mvn -f backend/pom.xml -pl platform -am test
cd frontend && npm run lint
```

### 3. 提交代码

```bash
# 查看变更
git status
git diff

# 添加变更文件
git add .

# 提交（遵循提交规范，见下方）
git commit -m "feat(scope): add new feature"
```

### 4. 推送并创建 PR

```bash
# 推送到您的 fork
git push origin feat/your-feature-name

# 在 GitHub 上创建 Pull Request
```

---

## 代码规范

### Java 后端

- 遵循 [Java Code Conventions](https://www.oracle.com/java/technologies/javase/code-conventions.html)
- 使用中文注释解释业务逻辑
- 方法长度建议不超过 50 行
- 公共 API 必须有 Javadoc 注释
- 避免 `System.out.println`，使用日志框架

```java
/**
 * 获取任务详情
 *
 * @param taskId 任务ID
 * @return 任务详情
 * @throws TaskNotFoundException 当任务不存在时抛出
 */
public TaskDetail getTaskDetail(String taskId) {
    // ...
}
```

### TypeScript 前端

- 使用 TypeScript strict 模式
- 组件使用中文注释
- 避免使用 `any` 类型
- 使用有意义的变量命名

```typescript
// 好的示例
const flightDuration = computed(() => Math.round(totalSeconds / 60));

// 避免
const d = computed(() => Math.round(t / 60));
```

### Vue 组件

- 使用 Composition API (`<script setup>`)
- Props 使用 TypeScript 类型定义
- 组件文件使用 PascalCase

---

## 提交信息规范

我们遵循 [Conventional Commits](https://www.conventionalcommits.org/) 规范：

```
<type>(<scope>): <subject>

[optional body]

[optional footer(s)]
```

### 格式示例

```
feat(device): add device binding validation

Add validation logic to prevent binding conflicts
when a device is already assigned to another airport.

Closes #123
```

```
fix(auth): resolve token refresh race condition

The token refresh was causing race conditions in concurrent requests.
Added mutex lock to ensure only one refresh happens at a time.
```

### 类型说明

| Type | Description |
|------|-------------|
| `feat` | 新功能 |
| `fix` | Bug 修复 |
| `docs` | 文档变更 |
| `style` | 代码格式（不影响功能） |
| `refactor` | 重构 |
| `perf` | 性能改进 |
| `test` | 测试相关 |
| `chore` | 构建/工具变更 |

---

## 测试要求

### 后端测试

- 新功能必须包含单元测试
- Bug 修复必须包含回归测试
- 测试覆盖率应保持在 70% 以上

```bash
# 运行特定测试类
mvn -f backend/pom.xml -pl platform -Dtest=TaskServiceTest test

# 生成覆盖率报告
mvn -f backend/pom.xml -pl platform -am jacoco:report
```

### 前端测试

- 核心组件应有基本测试覆盖
- 使用 Vitest 进行单元测试

### Smoke 测试

```bash
# 运行完整 smoke 测试
npm run ops:smoke
```

---

## 文档要求

### 新功能文档

添加新功能时，请同步更新以下文档：

1. **README.md** - 如果是用户可见的功能
2. **docs/** - 添加详细的实现文档
3. **API 注释** - 为新接口添加 Swagger/OpenAPI 注释

### 文档语言

- **代码注释**：中文
- **用户文档**：中文（README）/ 英文
- **API 文档**：中英双语（推荐）

---

## Pull Request 流程

### PR 检查清单

在提交 PR 之前，请确认：

- [ ] 代码遵循项目代码规范
- [ ] 已添加/更新相关测试
- [ ] 所有测试通过 (`mvn test`, `npm run lint`)
- [ ] 已更新相关文档
- [ ] 提交信息符合规范
- [ ] 分支是从最新的 main 派生的

### PR 描述模板

请使用 PR 模板，提供：

1. **描述**：简述变更内容
2. **类型**：功能/修复/重构/文档等
3. **相关 Issue**：关联的 Issue（如有）
4. **测试说明**：如何验证此变更
5. **截图**：UI 变更请提供截图

### Review 流程

1. 维护者会 Review 您的代码
2. 可能会提出修改意见
3. 请及时响应 Review 意见
4. 获得至少 1 个维护者 approve 后会合并

---

## 常见问题

### Q: 如何设置开发环境？

请参考 [docs/QUICK_START.md](docs/QUICK_START.md)。

### Q: 遇到构建错误怎么办？

1. 确保 Java 17+ 和 Maven 3.9+ 已安装
2. 清理并重新构建：`mvn clean install`
3. 如果问题持续，请开 Issue 并附上错误日志

### Q: 可以直接提交代码到 main 分支吗？

**不可以**。所有代码必须通过 Pull Request 审核后才能合并。

### Q: 如何联系维护者？

- 开 Issue 进行讨论
- 发送邮件至项目维护者邮箱

---

## 许可证

通过贡献代码，您同意您的贡献将在 Apache License 2.0 下发布。

---

感谢您的贡献！ 🎉
