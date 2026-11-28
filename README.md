# PawSit 社区宠物寄养与上门喂养预约平台（后端）

面向社区居民的宠物服务预约平台后端。宠物主人出差、旅游期间，可以在线预约家庭寄养、上门喂养、遛狗服务；服务人员接单后完成签到、喂养记录和服务确认；管理员负责审核、用户管理、订单查询与数据导出。

- 技术栈：JDK 21 + Spring Boot 3.2 + MyBatis-Plus + MySQL 8 + JWT + Swagger(OpenAPI 3) + Apache POI
- 架构：单体分层（Controller / Service / Mapper / Entity），统一响应与异常，接口文档可视化
- 运行端口：`8080`；数据库：Docker 中的 MySQL 8（`root/123456`）
- 接口文档：启动后访问 <http://localhost:8080/swagger-ui.html>

## 一、功能清单

| 模块 | 功能 |
| --- | --- |
| 认证 | 手机号 / 邮箱 + 密码 + 验证码注册与登录；验证码重置密码；手机短信模拟、邮箱 SMTP 可配置；微信/支付宝登录（模拟）；JWT 鉴权 |
| 多角色 | 宠物主人 OWNER、服务人员 PROVIDER、管理员 ADMIN；注册可选主人/服务人员，管理员由系统初始化 |
| 宠物档案 | 增删改查、种类/性别/体重/疫苗/习性备注 |
| 寄养场所 | 服务人员维护自己的场所（营业状态、容量、设施、地址）；管理员可关闭违规场所 |
| 服务项目 | 寄养（按天）、上门喂养、遛狗（按次）；上架/下架；绑定场所；审核门槛 |
| 服务预约 | 日期区间、每日上门次数、时间段选择；服务端试算费用，支付超时自动取消 |
| 可预约性 | 寄养按场所床位逐日校验容量，上门/遛狗按护理师时段防冲突，过去时段不可选 |
| 费用与支付 | 基础金额 + 5% 平台服务费；微信/支付宝/模拟支付；取消订单模拟退款，生成支付流水 |
| 服务履约 | 接单/拒单、签到、喂养记录（含体重与照片）、完成提交、主人确认 |
| 评价 | 订单完成后一次性评价，自动刷新服务人员平均分；公开评价列表与回复字段 |
| 后台管理 | 用户/场所/服务项目增删改、服务人员审核、订单查询/取消退款/Excel 导出、运营统计；前端管理端位于 pawsit-app 的 /admin |
| 数据导出 | 按筛选条件导出订单 Excel（POI，最多 20000 条） |

## 二、快速开始

### 1. 前置条件

- JDK 21（已验证 21.0.9）
- Maven 3.9（已验证 3.9.16）
- Docker Desktop 中已运行 MySQL 8，映射 `3306`，账号 `root/123456`
- 无需手动建库建表：JDBC URL 带 `createDatabaseIfNotExist=true`，应用启动时执行 `schema.sql`

检查数据库：

```bash
docker ps | grep mysql
docker exec mysql mysql -uroot -p123456 -e "select version();"
```

### 2. 启动

```bash
cd D:/study/javaweb/code/backend/pawsit-backend
mvn clean package -DskipTests
java -jar target/pawsit-backend.jar
```

启动日志出现 `演示数据初始化完成` 后，访问：

- Swagger UI：<http://localhost:8080/swagger-ui.html>
- OpenAPI JSON：<http://localhost:8080/v3/api-docs>
- 公开接口：<http://localhost:8080/api/public/venues>

### 3. 默认账号（演示数据）

| 角色 | 手机号 | 邮箱 | 密码 | 说明 |
| --- | --- | --- | --- | --- |
| 管理员 | 13800000000 | admin@pawsit.cn | 123456 | 审核服务人员、查看统计与导出订单 |
| 宠物主人 | 13800000002 | owner@pawsit.cn | 123456 | 昵称“豆豆妈”，有两只宠物和一条已完成订单 |
| 服务人员 | 13900000001 | sitter1@pawsit.cn | 123456 | 昵称“林阿姨”，已审核通过，有场所与三个服务项目 |
| 服务人员 | 13900000002 | sitter2@pawsit.cn | 123456 | 昵称“王师傅”，已审核通过 |

> 演示数据只在 `sys_user` 为空时写入；如需重置，删除 `pawsit` 库后重启应用。

### 4. 登录与调用示例

```bash
# 登录，取 data.token
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"account":"13800000002","password":"123456"}'

# 费用试算（寄养 2 天）
curl -s -X POST http://localhost:8080/api/bookings/quote \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"serviceItemId":1,"startDate":"2026-12-01","endDate":"2026-12-03"}'
```

响应示例（费用试算）：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "serviceItemId": 1,
    "serviceName": "家庭式寄养",
    "serviceType": "BOARDING",
    "serviceTypeText": "寄养",
    "unit": "DAY",
    "unitPrice": 68.00,
    "days": 2,
    "visitsPerDay": 1,
    "baseAmount": 136.00,
    "serviceFee": 6.80,
    "feeRate": 0.05,
    "totalAmount": 142.80,
    "description": "寄养 2 天 × 68 元/天"
  }
}
```

### 4.1 真实邮件（可选，零成本）

默认邮件为模拟模式（验证码回显 `debugCode`）。要发真实邮件：

```bash
copy local.properties.example local.properties
# 编辑 local.properties，填入 QQ 邮箱 SMTP 授权码后保存
```

`local.properties` 已被 `.gitignore` 忽略，后端通过 `spring.config.import` 自动加载；手机验证码始终保持模拟，不影响自动化测试。

### 5. 冒烟测试

服务启动后执行，脚本会真实走完主人下单、支付、服务人员履约、评价、取消退款、管理员审核与导出：

```bash
bash scripts/smoke-test.sh
```

最近一次执行结果：**41 项断言全部通过**，导出的 Excel 位于 `D:/test/pawsit-smoke/orders.xlsx`。

## 三、Docker 部署

项目已提供多阶段构建 `Dockerfile`、`docker-compose.yml` 与 `.env.example`，可一键启动 MySQL + 后端：

```bash
cd pawsit-backend
cp .env.example .env          # 修改 DB_PASSWORD / JWT_SECRET / 邮件配置
docker compose up -d --build
docker compose logs -f app
```

启动后访问 `http://服务器IP:8080/swagger-ui.html`，数据库与演示数据首次启动自动初始化。完整说明见 [docs/部署与Docker.md](docs/部署与Docker.md)。

> `.env`、`local.properties` 已被忽略，不会提交密钥；生产环境务必修改默认数据库密码与 JWT 密钥。

## 四、文档导航

| 文档 | 内容 |
| --- | --- |
| [docs/开发文档.md](docs/开发文档.md) | 架构分层、鉴权、状态机、计费规则、支付/邮件/OAuth 模拟、导出与定时任务、测试记录、已知限制 |
| [docs/接口文档.md](docs/接口文档.md) | 接口约定、错误码、54 个接口路径 / 71 个操作、关键接口请求/响应示例、枚举字典、时序图 |
| [docs/上线记录.md](docs/上线记录.md) | 本次服务器资源清单、已部署组件、访问地址、验证结果与待办 |
| [docs/部署与Docker.md](docs/部署与Docker.md) | Dockerfile、compose、环境变量、数据持久化与上线步骤 |
| [docs/数据库设计.md](docs/数据库设计.md) | ER 关系、10 张表逐字段说明、索引与状态字典 |
| [docs/openapi.json](docs/openapi.json) | 运行时导出的 OpenAPI 3 文档快照，可导入 Apifox/Postman |

## 五、目录结构

```text
pawsit-backend
├── pom.xml
├── README.md
├── docs/                          # 开发/接口/数据库文档与 OpenAPI 快照
├── scripts/smoke-test.sh          # 端到端冒烟测试
└── src/main
    ├── java/com/pawsit
    │   ├── PawsitApplication.java
    │   ├── common/                # Result/PageResult/异常/状态枚举/登录上下文
    │   ├── config/                # MyBatis-Plus、Swagger、Web、Jackson、种子数据、超时任务
    │   ├── security/              # JWT 工具、登录拦截器、@RequireRole
    │   ├── controller/            # 13 个控制器，按角色分包（主人/服务人员/管理员/公开）
    │   ├── service/ + impl/       # 业务接口与实现
    │   ├── mapper/                # MyBatis-Plus Mapper
    │   ├── entity/                # 10 张表实体
    │   └── dto/                   # 请求/响应对象（按模块分包）
    └── resources
        ├── application.yml
        └── db/schema.sql          # 幂等建表脚本，启动自动执行
```

## 六、常见问题

| 问题 | 处理 |
| --- | --- |
| 端口 8080 被占用 | 修改 `application.yml` 的 `server.port`，或关闭占用进程 |
| 连不上数据库 | 确认 Docker MySQL 已启动、端口 3306 映射正常、密码为 123456；可改 `spring.datasource.*` |
| 验证码收不到 | 手机号默认模拟短信；邮箱默认模拟邮件，`/api/auth/send-code` 的 `debugCode` 即为验证码；配置 `MAIL_MOCK=false` 与 SMTP 后邮箱发送真实邮件 |
| 登录 401/403 | 401 为 token 缺失/过期；403 为角色不匹配或账号被管理员禁用 |
| 服务人员无法发布场所/服务 | 需先填写服务人员资料并由管理员审核通过（`provider_profile.audit_status=APPROVED`） |
| 微信/支付宝登录如何变真实 | 答辩演示保持模拟即可；真实微信网页登录需开放平台认证（300 元）与企业主体，支付宝需实名/应用资质，参考 [开发文档 §5](docs/开发文档.md) |

## 七、后续扩展建议

- 接入 Redis 缓存验证码与登录态，加入接口限流与分布式锁
- 真实微信/支付宝 OAuth 与支付回调、对账、退款单
- 对象存储（OSS/MinIO）保存头像、宠物照片与喂养视频
- 服务人员排期与场所库存校验、地图距离计价
- 单元测试与 Testcontainers 集成测试、CI 流水线
