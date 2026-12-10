# 高校开放实验室预约管理系统

> 面向高校实验室开放共享场景的预约管理平台：学生/教师在线预约时段 → 管理员审批 → 二维码签到核验，
> 并可下发实验报告任务、在线批改、统计分析与台账导出。

本项目为本科毕业设计，采用前后端分离架构，包含**三端**：

| 端 | 技术 | 说明 |
| --- | --- | --- |
| Web 管理端 | Vue 3 + Vue Router + Element Plus + ECharts + Vite | 预约审批、实验室/用户/系统配置、数据可视化、台账导出 |
| 微信小程序端 | uni-app（Vue 3 语法）→ 微信小程序 | 学生/教师移动端预约、扫码员现场核验 |
| 后端服务 | Java 17 + Spring Boot 3.1 + MyBatis-Plus + MySQL 8 | REST API、鉴权、审批流转、导出、二维码 |

---

## 一、技术栈

- **后端**：Java 17、Spring Boot 3.1.2、MyBatis-Plus 3.5.3、MySQL 8.0、HikariCP
- **鉴权**：JWT（jjwt 0.12）+ 自定义 `HandlerInterceptor` 实现登录态与角色校验
- **文档导出**：Apache POI（Excel 台账）、iText 7（PDF 审批单，含中文宋体与嵌图）
- **二维码**：ZXing（生成 / 解析）
- **批量导入**：EasyExcel
- **AI 助手**：规则式中文意图解析 + BM25 检索；可选接入 OpenAI 兼容大模型（DeepSeek / 通义 / Kimi），未配置时自动降级
- **测试**：JUnit 5 + Spring Boot Test（含并发场景集成测试）
- **部署**：Docker 多阶段构建 + Docker Compose

---

## 二、功能矩阵

| 模块 | 学生 | 教师 | 管理员 | 扫码员 |
| --- | :-: | :-: | :-: | :-: |
| 实验室/时段查询 | ✅ | ✅ | ✅ | |
| 提交预约（时段冲突校验） | ✅ | ✅ | | |
| 取消待审批预约 | ✅ | ✅ | | |
| 审批（通过/驳回 + 驳回原因） | | | ✅ | |
| 审批单导出（Excel / PDF + 二维码 + 公章） | | | ✅ | |
| 扫码核验（当日 + 时段 + 提前 1 小时） | | | | ✅ |
| 实验报告任务下发 / 提交 / 批改打分 | ✅ | ✅ | | |
| 统计可视化（7 日趋势、占用率、审批分布） | | | ✅ | |
| 用户/班级/实验室管理、Excel 批量导入 | | | ✅ | |
| IP 白名单（校内网段访问控制） | | | ✅ | |
| 智能助手（自然语言预约 / 规则问答） | ✅ | ✅ | ✅ | |

---

## 三、系统架构

```
┌──────────────────┐   ┌──────────────────┐
│  Vue3 Web 管理端  │   │  uni-app 小程序端 │
└────────┬─────────┘   └────────┬─────────┘
         │  REST / JSON（JWT Bearer）  │
         └────────────┬──────────────┘
                      ▼
         ┌─────────────────────────────┐
         │  Spring Boot 3（Controller）│
         │   ↓  JwtInterceptor（鉴权）  │  ← IP 白名单拦截器
         │   ↓  Service（业务/事务）    │
         │   ↓  MyBatis-Plus Mapper    │
         └──────────────┬──────────────┘
                        ▼
                 ┌────────────┐
                 │  MySQL 8   │  12 张表
                 └────────────┘
```

分层：`controller → service → mapper`，统一 `Result<T>` 响应体，
`@RestControllerAdvice` 收口异常，DTO 与实体分离。

---

## 四、快速开始

### 方式一：Docker Compose（推荐）

```bash
docker compose up -d          # 启动 MySQL + 后端，自动建表并灌入演示数据
docker compose logs -f app    # 观察后端启动日志
```

- 后端：http://localhost:8080
- MySQL：`localhost:3307`（宿主机 3306 常被本机 MySQL 占用，故映射到 3307）
- 停止并清空数据：`docker compose down -v`

### 方式二：本地运行

```bash
# 1. 建库并导入结构与演示数据
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS lab_reservation_db DEFAULT CHARSET utf8mb4;"
mysql -uroot -p lab_reservation_db < springboot-create-manual/src/main/resources/schema.sql
mysql -uroot -p lab_reservation_db < springboot-create-manual/src/main/resources/data.sql

# 2. 启动后端（默认 8080；数据库口令可用环境变量 DB_USERNAME / DB_PASSWORD 覆盖）
cd springboot-create-manual
mvn spring-boot:run

# 3. 启动 Web 端（默认 3000，已配置 /api 代理到 8080）
cd springboot-create-manual/frontend
npm install && npm run dev
```

### 默认账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 管理员 | admin | admin123 |
| 扫码员 | scanner | 123456 |
| 教师 | t001 | 123456 |
| 学生 | s001 / s002 | 123456 |

> 演示项目口令为明文存储；生产环境应改为 BCrypt 摘要并加盐。

---

## 五、核心设计说明

### 1. 时段冲突判定

预约冲突本质是**两个时间区间是否相交**，判定条件为：

```sql
已有开始时间 < 本次结束时间 AND 已有结束时间 > 本次开始时间
```

采用左闭右开语义，因此 `10:00-12:00` 与 `12:00-14:00` 不计为冲突。
对应实现见 `LabReservationService#checkLabAvailable`，并为
`(lab_id, reservation_date, status)` 建立联合索引。

### 2. 审批并发控制（防"双批"）

初版实现是典型的 check-then-act：先查有无冲突、再更新状态，两步之间没有任何保护，
两个管理员同时点击"通过"时，两条重叠申请会被**同时批准**。

现改为三层防护：

| 层次 | 手段 | 解决的问题 |
| --- | --- | --- |
| 事务 | `@Transactional(rollbackFor = Exception.class)` | 校验与更新要么全成功、要么全回滚 |
| 悲观锁 | `SELECT ... FOR UPDATE` 锁实验室行 | 同一实验室的审批串行化，杜绝双批 |
| 条件更新 | `WHERE id = ? AND status = 'PENDING'` | 重复点击/重试幂等，只生效一次 |

此外事务隔离级别取 `READ_COMMITTED`：悲观锁只保证互斥，冲突校验语句还必须能读到
前一个事务刚提交的记录，否则仍会基于过期快照放行。

> 该行为由 `ApprovalConcurrencyTest` 用两个线程真实并发验证：修复前稳定复现 2 条同时通过，
> 修复后有且仅有 1 条通过。

### 3. 审批单导出（Excel / PDF）

- Excel：POI 生成台账，支持按日期区间、申请人姓名筛选；
- PDF：iText 7 生成 A4 审批单，含**中文字体处理**（`STSong-Light` + `UniGB-UCS2-H` 编码）、
  内嵌 ZXing 生成的核验二维码、叠加公章图片（透明度与定位可通过参数调整）。

### 4. 扫码核验

审批通过后生成含预约编号的二维码；扫码员端（小程序）解析后调用 `/api/scan/verify`，
服务端校验：预约状态为 `APPROVED`、**日期为当天**、当前时间落在
`[开始时间 - 1h, 结束时间]` 区间内，并按失败原因返回差异化提示（未到时间 / 不在时段 / 已过期）。

### 5. 列表查询的 N+1 优化

预约列表需回填实验室名、申请人姓名、审批人姓名。原实现逐条 `getById`，
一页 50 条会产生 100+ 次数据库往返（N+1）。

现改为：先归集各类 ID，按维度各发一次 `IN` 查询，内存中做映射——
**无论返回多少条，固定 4 次查询**。

### 6. 访问控制

- JWT 拦截器：解析 `Authorization: Bearer <token>`，向 `request` 注入 `userId / username / role`；
- IP 白名单拦截器：支持单 IP、CIDR 网段、起止 IP 区间三种写法，用于限制仅校内网可访问。

### 7. 实验室智能助手（大模型可选接入）

一句话完成「找实验室 → 核对时段 → 提交预约」，或直接问规则，例如：

```
明天下午两点约 B201 两小时
晚上七点半 B202 有没有空
签到能提前多久扫码
```

处理链路：

```
用户输入
  ├─ IntentParser（规则式）：中文日期/时间/时长 → 结构化意图
  │     今天/明天/后天/周X、14:00-16:00、下午两点半、一个半小时
  ├─ 预约/查空：实验室模糊匹配 + 开放时间与午间闭馆校验
  │     + 时段冲突校验（复用 LabReservationService，与审批共用同一套规则）
  └─ 知识问答：BM25 召回规则片段
        ├─ 配了大模型 → 以召回片段为上下文生成答案（禁止编造）
        └─ 没配大模型 → 直接返回检索原文，功能照样可用
```

**为什么这样设计**（面试可讲）：

1. **大模型是增强项而非依赖**：`LlmClient` 任何异常都返回 `Optional.empty()`，
   上层降级到本地检索，答辩现场断网也能演示；
2. **不让模型碰业务判断**：能不能约由 `checkLabAvailable`（数据库 + 行锁那套）决定，
   模型只负责"把话说顺"，避免它在时段冲突上幻觉；
3. **不自动建单**：解析出可预约后返回 `CONFIRM_BOOKING` 动作，用户确认才 `confirm=true` 提交，
   避免一句闲聊就产生一条预约；
4. **中文切词用 bigram**：不引入分词器，「预约需要提前多久」切成
   预约/约需/需要/要提/提前/前多/多久，短文本召回够用，冷启动零成本。

接口：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/ai/chat` | 对话；`{message, confirm}` |
| GET | `/api/ai/health` | 是否接入大模型、知识库片段数 |

接入大模型（可选，三个环境变量）：

```bash
AI_BASE_URL=https://api.deepseek.com/v1
AI_API_KEY=sk-xxxx
AI_MODEL=deepseek-chat
```

不配置时 `/api/ai/health` 返回 `llmConfigured=false`，走本地规则检索，行为完全一致；
配置了但调用失败（超时、401、余额不足）时，回答前缀会提示「大模型暂时不可用，已降级为规则库检索」。

**前端入口**：登录后右下角出现「AI 助手」悬浮球，点开即用，学生/教师/管理员页面均可见。

- `?ai=1` 直接展开面板（答辩演示、截图用）
- `?ask=明天下午两点约B201两小时` 进入页面自动发起一次对话

预约类问题解析成功后会返回 `CONFIRM_BOOKING`，前端渲染成「确认预约 15:00-16:30」按钮，点一下才真正提交：

![预约意图识别与确认](docs/images/ai-booking.png)

规则类问题走检索 + 大模型生成，顶部徽标会标明本次回答来自「大模型」还是「规则库」：

![大模型回答与来源](docs/images/ai-llm.png)

---

## 六、测试

```bash
cd springboot-create-manual
mvn test
```

测试使用**独立数据库** `lab_reservation_test`（见 `src/test/resources/application-test.yml`，
可通过 `TEST_DB_URL / TEST_DB_USERNAME / TEST_DB_PASSWORD` 覆盖），不会影响业务库。

覆盖场景：

| 用例 | 验证点 |
| --- | --- |
| `concurrentApprovalOnlyOneWins` | 两线程并发批准重叠时段，只能有一条生效 |
| `repeatedApprovalIsIdempotent` | 重复审批同一申请不重复改状态 |
| `overlapBoundaryRules` | 首尾相接不算冲突、任何交叠都算冲突 |
| `submitRejectsApprovedOverlap` | 提交时时段已被批准则直接拒绝 |

AI 模块为纯单元测试（不启动 Spring、不连数据库）：

| 用例 | 验证点 |
| --- | --- |
| `IntentParserTest`（9 例） | 「明天下午两点」「周三两点」「一个半小时」「晚上七点半」等中文表达解析；未出现「约」字的隐式预约也能识别 |
| `Bm25IndexTest`（5 例） | 问「提前多久」命中预约规则、问「签到」命中签到规则；中文二元组 + 英文数字切词 |

合计 17 个用例：`mvn test` 全绿。

---

## 七、目录结构

```
.
├── docker-compose.yml                 # MySQL + 后端一键启动
├── docs/                              # 答辩与简历材料
├── springboot-create-manual/
│   ├── Dockerfile                     # 多阶段构建
│   ├── pom.xml
│   ├── src/main/java/com/itheima/
│   │   ├── common/                    # Result、JWT、二维码、IP 工具
│   │   ├── config/                    # 拦截器注册、跨域、MyBatis-Plus
│   │   ├── controller/                # 11 个 REST 控制器
│   │   ├── dto / entity / vo / mapper
│   │   ├── exception/                 # 全局异常处理
│   │   └── service/                   # 业务与事务
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── schema.sql                 # 建表脚本（可重复执行）
│   │   └── data.sql                   # 演示数据
│   ├── src/test/                      # 并发与规则测试
│   └── frontend/                      # Vue 3 Web 端
└── lab-reservation-miniprogram/       # uni-app 小程序端
```

---

## 八、已知不足与改进方向

诚实记录，避免过度包装：

1. **口令明文存储** —— 应改为 BCrypt，并增加登录失败次数限制；
2. **未引入缓存** —— 实验室列表、时段占用等热点数据可加 Redis + 失效策略；
3. **单库单表** —— 数据量继续增长时需要分表与读写分离；
4. **导出规模** —— POI 全量写内存，大数据量应换 EasyExcel 分片 + `SXSSF` 流式写；
5. **缺少审计日志** —— 审批、导出等敏感操作应留痕；
6. **未做方法级权限** —— 当前为拦截器级校验，可引入 Spring Security + `@PreAuthorize`。
