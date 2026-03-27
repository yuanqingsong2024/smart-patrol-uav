# 登录问题排查说明

本文档用于说明默认账号登录失败时的常见原因，以及本地初始化数据的处理方式。

## 1. 默认账号

- `superadmin / admin123`
- `admin / admin123`
- `demo / demo123`

以上默认账号定义在 `docker/init/02-auth-schema.sql` 中。

## 2. 为什么明明是默认账号仍然可能登录失败

### 2.1 本地数据库已经存在旧数据

`docker/init/*.sql` 只会在 PostgreSQL 数据目录首次初始化时执行。

同时，`02-auth-schema.sql` 中的账号初始化使用了：

```sql
ON CONFLICT (username) DO NOTHING;
```

这意味着：如果你的本地数据库里已经存在 `admin` 或 `superadmin` 账号，那么重新启动容器不会覆盖旧密码，默认口令 `admin123` 也不会被重新写入。

### 2.2 登录失败次数触发了限流

后端默认开启登录失败限流，配置位于：

- `backend/platform/src/main/resources/application.yml`
- `audit.logs.login-failure-threshold=5`
- `audit.logs.login-failure-window-minutes=10`

如果在 10 分钟内连续失败达到 5 次，系统会暂时拒绝继续登录。

## 3. 建议处理方式

### 方式一：重建本地数据库卷（推荐用于本地开发）

如果你只是本地联调，最直接的方法是删除旧数据卷后重新启动，让初始化 SQL 重新执行。

示例流程：

1. 停掉当前容器
2. 删除 PostgreSQL 对应数据卷
3. 重新执行项目的本地启动命令

这样会重新写入 `superadmin / admin123`、`admin / admin123` 等默认账号。

### 方式二：手动更新已有账号密码

如果你的本地库不方便删除，可以直接在数据库中更新 `auth_account` 表内对应账号的密码字段。

## 4. 当前前端行为说明

登录页现在会优先展示后端返回的真实错误信息：

- 普通账号密码错误：显示“用户名或密码不正确”
- 登录失败次数过多：显示“登录失败次数过多，请稍后再试”

这样可以区分是凭证错误，还是被限流拦截。

## 5. 登录页刷新 404 的说明

前端路由已切换为 `hash` 模式，例如：

```text
/#/login
```

这样做的原因是当前仓库内未提供 Nginx / Spring MVC 的 SPA fallback 转发配置。
如果继续使用 history 模式，在静态部署或后端未兜底转发时，浏览器直接刷新 `/login` 会被服务端当作真实路径处理，从而返回 404。
