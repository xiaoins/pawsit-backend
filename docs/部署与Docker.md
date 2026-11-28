# PawSit 后端 Docker 部署

## 架构

```text
浏览器 / 前端（静态站点）
          │
          ▼
   pawsit-backend :8080   ── JWT / REST API
          │
          ▼
   pawsit-mysql :3306     ── MySQL 8（容器内部网络）
```

`docker-compose.yml` 同时启动 MySQL 与后端。首次启动时：

- MySQL 自动创建 `pawsit` 库；
- 后端 `schema.sql` 自动建表；
- `DataInitializer` 写入演示账号、场所、服务与种子订单。

前端（`pawsit-app`、`pawsit-story`）为纯静态站点，可部署到 Nginx、对象存储或 Qoder Sites，通过 `VITE_API_BASE_URL` / `VITE_APP_URL` 指向本服务。

## 1. 准备环境

- Docker 24+ 与 Docker Compose v2
- 服务器放行 `8080`（或自定义 `APP_PORT`）
- 生产环境请准备随机 `JWT_SECRET` 与高强度 `DB_PASSWORD`

## 2. 配置

```bash
cd pawsit-backend
cp .env.example .env
```

编辑 `.env`：

| 变量 | 说明 |
| --- | --- |
| `DB_PASSWORD` | MySQL root 密码，必须修改 |
| `JWT_SECRET` | JWT 签名密钥，至少 32 字符，必须修改 |
| `APP_PORT` | 宿主机映射端口，默认 8080 |
| `MAIL_MOCK` | `true` 模拟邮件；`false` 走真实 SMTP |
| `MAIL_HOST/PORT/USERNAME/PASSWORD/FROM` | 真实 SMTP 配置（QQ 邮箱端口 465，授权码作为密码） |

`.env` 已加入 `.gitignore`，不要提交。

## 3. 构建与启动

> 国内服务器从 Docker Hub 拉取基础镜像可能较慢，可先在 Docker Desktop / daemon 配置镜像加速（如阿里云容器镜像加速器），或手动拉取后重命名：
>
> ```bash
> docker pull docker.m.daocloud.io/library/eclipse-temurin:21-jre
> docker tag docker.m.daocloud.io/library/eclipse-temurin:21-jre eclipse-temurin:21-jre
> docker pull docker.m.daocloud.io/library/maven:3.9-eclipse-temurin-21
> docker tag docker.m.daocloud.io/library/maven:3.9-eclipse-temurin-21 maven:3.9-eclipse-temurin-21
> ```
>
> 构建阶段已使用 `docker/maven-settings.xml` 配置阿里云 Maven 镜像。


```bash
docker compose up -d --build
docker compose ps
docker compose logs -f app
```

验证：

```bash
curl http://127.0.0.1:8080/api/public/venues
open http://127.0.0.1:8080/swagger-ui.html
```

演示账号（首次启动自动写入）：

| 角色 | 手机号 | 邮箱 | 密码 |
| --- | --- | --- | --- |
| 管理员 | 13800000000 | admin@pawsit.cn | 123456 |
| 宠物主人 | 13800000002 | owner@pawsit.cn | 123456 |
| 服务人员 | 13900000001 | sitter1@pawsit.cn | 123456 |
| 服务人员 | 13900000002 | sitter2@pawsit.cn | 123456 |

## 4. 数据持久化与备份

MySQL 数据存放在命名卷 `pawsit-mysql`：

```bash
# 备份
docker exec pawsit-mysql mysqldump -uroot -p"$DB_PASSWORD" pawsit > backup.sql

# 恢复
docker exec -i pawsit-mysql mysql -uroot -p"$DB_PASSWORD" pawsit < backup.sql
```

> `docker compose down -v` 会删除数据卷，属于不可恢复操作，执行前务必备份。

## 5. 更新发布

```bash
git pull
docker compose up -d --build app
```

后端镜像采用多阶段构建（Maven 构建 + JRE 21 运行），构建产物不包含源码与测试文件。

## 6. 反向代理（可选）

Nginx 示例：

```nginx
server {
    listen 80;
    server_name api.example.com;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

HTTPS 请在 Nginx / 云负载均衡层配置证书。

## 7. 常见问题

| 问题 | 处理 |
| --- | --- |
| 8080 被占用 | 修改 `.env` 的 `APP_PORT`，或停止占用进程 |
| app 启动时 MySQL 未就绪 | compose 已配置 healthcheck 与 `depends_on`；仍失败可 `docker compose restart app` |
| 收不到验证码邮件 | 检查 `MAIL_MOCK=false`、SMTP 授权码与发件人；QQ 邮箱需开启 SMTP 服务 |
| 修改了 `.env` 不生效 | `docker compose up -d app` 重新创建容器 |
| 前端请求跨域 | 后端已开启 CORS；也可用 Nginx 将 `/api` 反代到 8080 |

## 8. 安全清单

- 修改默认数据库密码与 JWT 密钥
- 不要把 `.env`、`local.properties`、SMTP 授权码提交到仓库
- 生产环境建议只暴露 Nginx 的 443，8080 仅内网访问
- 定期备份 `pawsit-mysql` 数据卷