# C01/C02 账户、贷款申请与还款模块接口与数据库契约

适用用例：

- UC-01 注册账户
- UC-02 登录与身份分流
- UC-03 实名认证与银行卡管理
- UC-04 贷款申请
- UC-05 还款

文档版本：2026-12-04

依据：

- C01：`project/src/main/java/com/project/loan/c01` 下的注册、登录、实名与银行卡用例源码。
- C02：`project/docs/c01/接口文档.md` 中的 UC-04、UC-05 原始接口需求。

> UC-01、UC-02、UC-03，UC-04 的申请列表、银行卡查询、申请提交和模拟合同签署，以及 UC-05 的本月应还和还款细则查询接口均已通过 Spring MVC 实现，当前使用内存仓储和本地文件存储模拟器供联调。数据库实施基线固定为 MySQL 8.0 + MyBatis-Plus，但当前源码尚未提供数据库 Mapper 和持久化仓储实现类。当前没有正式 HTTP 会话实现。请求 DTO、Command、Result 和领域结果主要使用 Java record；业务字段严格依据当前 Command、Result 和 Entity 类。

> 账户标识统一为 `accountId`。登录响应、银行卡查询请求、内部 Command、领域对象和数据库外键不再使用 `userId`。

> C02 的 UC-04 和 UC-05 查询接口已按第 11 章契约实现 Controller、请求 DTO、业务状态、领域对象、读模型端口和内存适配器。还款计划生成和实际支付仍未定义；本地还款查询只读取通过模拟存储注入的 `repayment_plan` 数据。C02 的请求与响应字段统一使用英文驼峰命名，数据库列使用英文蛇形命名。

## C01 当前实现

| 接口 | Controller | 请求 DTO | 内部 Command |
|---|---|---|---|
| `POST /api/accounts/register` | `AccountRegistrationController` | `RegisterAccountRequest` | `RegisterAccountCommand` |
| `POST /api/auth/login` | `LoginController` | `LoginRequest` | `LoginCommand` |
| `POST /api/identity/verify` | `IdentityAndBankCardController` | `VerifyIdentityRequest` | `VerifyIdentityCommand` |
| `POST /api/bank-cards/bind` | `IdentityAndBankCardController` | `BindBankCardRequest` | `BindBankCardCommand` |
| `POST /api/bank-cards/query` | `IdentityAndBankCardController` | `BankCardQueryRequest` | `BankCardApplyCommand` |

## 1. 通用约定

### 1.1 请求格式

- 基础路径：`/api`
- Content-Type：`application/json; charset=UTF-8`
- 时间格式：ISO-8601，例如 `2026-11-16T10:30:00Z`
- 枚举值：使用 Java 枚举名称，区分大小写
- 表示“无值”的字段：返回 JSON `null`

### 1.2 HTTP 状态约定

| HTTP 状态 | 使用场景 |
|---|---|
| `200 OK` | 请求已被业务正常处理，响应体中的业务状态可能成功也可能失败 |
| `400 Bad Request` | JSON 格式错误、枚举值错误、必填字段为空或仅包含空白字符 |
| `500 Internal Server Error` | 未处理的基础设施故障 |

请求格式和必填字段错误由统一异常处理返回 `400` 和 `{ "code": "...", "message": "..." }`。请求已进入业务服务后的失败通过响应中的枚举状态表示，返回 `200`，前端必须继续检查状态字段。

### 1.3 当前重要限制

- UC-02 当前没有返回会话 Token，也未定义后续请求的认证头格式。
- 注册、登录、实名认证和银行卡数据当前保存在内存中，应用重启后全部丢失。
- 当前通过注册接口创建的账户在登录快照中固定为 `BORROWER`，本地联调没有创建 `REVIEWER` 账户的接口。
- 实名认证和银行卡接口统一使用 `accountId`，它同时是内部 Command、领域对象和数据库外键使用的账户标识。生产环境必须从可信登录会话读取账户标识并校验数据归属。
- 本地实名核验模拟器对通过必填校验的请求直接返回 `VERIFIED`。它不代表真实身份核验，接入外部服务时必须替换。
- UC-03 当前代码没有银行卡归属核验、默认卡和审计功能。
- 当前密码字段未做摘要或加密，数据库直接对应当前模型的 `password` 字段。这是现状，不是生产安全建议。

## 2. UC-01 注册账户

### 2.1 创建账户

`POST /api/accounts/register`

请求体：

```json
{
  "username": "loan_user",
  "password": "123456",
  "phone": "13800138000"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `username` | string | 是 | 登录用户名，必须唯一 |
| `password` | string | 是 | 当前按原值保存 |
| `phone` | string | 是 | 手机号，必须唯一 |

成功响应：

```json
{
  "accountId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "realNameStatus": "UNVERIFIED",
  "registrationStatus": "SUCCESS"
}
```

用户名重复：

```json
{
  "accountId": null,
  "realNameStatus": null,
  "registrationStatus": "USERNAME_ALREADY_EXISTS"
}
```

手机号重复：

```json
{
  "accountId": null,
  "realNameStatus": null,
  "registrationStatus": "PHONE_ALREADY_EXISTS"
}
```

状态说明：

| `registrationStatus` | 前端处理 |
|---|---|
| `SUCCESS` | 进入登录页 |
| `USERNAME_ALREADY_EXISTS` | 提示用户名已占用，可引导登录 |
| `PHONE_ALREADY_EXISTS` | 提示手机号已注册，可引导登录 |
| `INVALID_INPUT` | 枚举已定义，但 HTTP 边界会先拦截空字段；该状态仅保留给直接调用应用服务的场景 |

REST 边界层已对 `username`、`password` 和 `phone` 执行非空白校验，校验失败返回 `400 Bad Request` 和统一错误体。数据库 `NOT NULL` 与唯一约束仍是最终防线。当前内存仓储仅用于接口联调，数据库阶段应通过 MyBatis-Plus Mapper 和 `AccountRepository` 实现替换。

## 3. UC-02 登录与身份分流

### 3.1 按角色登录

`POST /api/auth/login`

请求体：

```json
{
  "account": "username/phone",
  "password": "123456",
  "requestedRole": "BORROWER"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `account` | string | 是 | 用户名或手机号 |
| `password` | string | 是 | 登录密码 |
| `requestedRole` | enum | 是 | `BORROWER` 或 `REVIEWER` |

必填字段为空或角色枚举无效时返回 `400`，例如：

```json
{
  "code": "VALIDATION_ERROR",
  "message": "account: 账号不能为空"
}
```

登录成功：

```json
{
  "loginStatus": "SUCCESS",
  "accountId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "username": "user_name",
  "role": "BORROWER",
  "realNameStatus": "UNVERIFIED",
  "realNameVerificationRequired": true
}
```

登录失败：

```json
{
  "loginStatus": "ROLE_MISMATCH",
  "accountId": null,
  "username": null,
  "role": null,
  "realNameStatus": null,
  "realNameVerificationRequired": false
}
```

状态说明：

| `loginStatus` | 前端处理 |
|---|---|
| `SUCCESS` | 按 `role` 进入贷款人首页或审核员工作台 |
| `INVALID_INPUT` | 直接调用应用服务时可能返回；HTTP 请求的空值会先被转换为 `400` |
| `ACCOUNT_NOT_FOUND` | 提示账号不存在 |
| `PASSWORD_INCORRECT` | 提示密码错误 |
| `ROLE_MISMATCH` | 提示选择正确登录入口 |

### 3.2 前端需注意

`realNameVerificationRequired` 是由 `LoginResult.isRealNameVerificationRequired()` 派生的响应字段。当前实现仅在登录成功、角色为 `BORROWER` 且 `realNameStatus` 为 `UNVERIFIED` 时返回 `true`。完成实名认证后再次登录，内存仓储会同步返回 `realNameStatus = "VERIFIED"` 和 `realNameVerificationRequired = false`。

当前注册接口创建的本地账户均为 `BORROWER`。在没有数据库适配器或测试种子数据时，请求 `REVIEWER` 入口会返回 `ROLE_MISMATCH`。

当前 `LoginResult` 没有 `sessionToken` 字段。后续请求如何证明登录身份，需要由认证会话或网关另行定义。

## 4. UC-03 实名认证

### 4.1 提交实名认证

`POST /api/identity/verify`

外部请求体：

```json
{
  "accountId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "realName": "张三",
  "idNumber": "110101199001011234"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `accountId`| string | 是 | 账户ID，由系统生成 |
| `realName` | string | 是 | 真实姓名 |
| `idNumber` | string | 是 | 身份证号，必须唯一归属一个账户 |

`accountId` 原样转换为内部 `VerifyIdentityCommand.accountId`。字段为空时返回 `400`。

成功响应：

```json
{
  "status": "SUCCESS",
  "realNameStatus": "VERIFIED",
  "maskedIdNumber": "1101**********1234"
}
```

失败响应示例：

```json
{
  "status": "IDENTITY_ALREADY_BOUND",
  "realNameStatus": "UNVERIFIED",
  "maskedIdNumber": null
}
```

状态说明：

| `status` | 含义 | 前端处理 |
|---|---|---|
| `SUCCESS` | 实名认证成功 | 展示脱敏证件号和成功状态 |
| `INVALID_INPUT` | 直接调用应用服务时可能返回；HTTP 请求的空值会先被转换为 `400` | 提示修改字段 |
| `IDENTITY_ALREADY_BOUND` | 证件号已绑定其他账户 | 提示身份冲突 |
| `EXTERNAL_REJECTED` | 外部实名核验拒绝 | 提示检查姓名和证件号 |
| `PENDING_CONFIRMATION` | 外部服务返回未知状态 | 提示稍后重试 |

当前 `LocalVerificationProviderClient` 是本地模拟器，对通过必填校验的请求返回 `VERIFIED`，因此本地调用通常会得到 `SUCCESS`。它不是实际身份核验实现，生产环境必须替换为真实外部服务，并处理 `EXTERNAL_REJECTED` 和 `PENDING_CONFIRMATION`。

## 5. UC-03 银行卡绑定与查询

### 5.1 绑定银行卡

`POST /api/bank-cards/bind`

外部请求体：

```json
{
  "accountId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "cardNumber": "6222021234567890",
  "bankName": "示例银行"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `accountId`| string | 是 | 账户ID，由系统生成 |
| `cardNumber` | string | 是 | 银行卡号，当前要求全局唯一 |
| `bankName` | string | 是 | 银行名称 |

`accountId` 原样转换为内部 `BindBankCardCommand.accountId`。字段为空时返回 `400`。生产环境中的账户标识必须由服务端登录会话填充。

成功响应：

```json
{
  "status": "SUCCESS",
  "cardId": "ed82d8ec-d136-4e52-9486-5945ed59f9b4",
  "maskedCardNumber": "**** **** **** 7890"
}
```

失败响应：

```json
{
  "status": "IDENTITY_NOT_VERIFIED",
  "cardId": null,
  "maskedCardNumber": null
}
```

状态说明：

| `status` | 含义 | 前端处理 |
|---|---|---|
| `SUCCESS` | 银行卡已保存 | 展示脱敏卡号 |
| `INVALID_INPUT` | 直接调用应用服务时可能返回；HTTP 请求的空值会先被转换为 `400` | 提示补齐字段 |
| `IDENTITY_NOT_VERIFIED` | 当前用户尚未实名认证 | 引导先完成实名认证 |
| `CARD_ALREADY_BOUND` | 卡号已被绑定 | 提示银行卡已存在 |

### 5.2 查询用户名下全部银行卡

`POST /api/bank-cards/query`

请求体：

```json
{
  "accountId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `accountId` | string | 是 | 要查询银行卡的账户标识，不能为空白 |

成功响应：

```json
{
  "status": "SUCCESS",
  "bankCards": [
    {
      "cardId": "ed82d8ec-d136-4e52-9486-5945ed59f9b4",
      "bankName": "示例银行",
      "maskedCardNumber": "**** **** **** 7890"
    },
    {
      "cardId": "8bc54805-1d19-4fdf-ad7a-f5d91d35c12c",
      "bankName": "另一家银行",
      "maskedCardNumber": "**** **** **** 5678"
    }
  ]
}
```

响应字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| `cardId` | string | 银行卡稳定 ID，用于提交贷款申请时定位银行卡 |
| `bankName` | string | 银行名称 |
| `maskedCardNumber` | string | 脱敏银行卡号，仅供展示 |

用户没有银行卡时仍返回成功，`bankCards` 为空数组：

```json
{
  "status": "SUCCESS",
  "bankCards": []
}
```

请求中的 `accountId` 为空或仅包含空白字符时，REST 边界层返回 `400`：

```json
{
  "code": "VALIDATION_ERROR",
  "message": "accountId: 账户ID不能为空"
}
```

状态说明：

| `status` | 含义 | 前端处理 |
|---|---|---|
| `SUCCESS` | 查询完成，包括用户名下没有银行卡 | 使用 `bankCards` 渲染银行卡列表，空数组显示空状态 |
| `INVALID_INPUT` | 直接调用应用服务时可能返回；HTTP 请求的空值会先被转换为 `400` | 提示登录状态异常或重新登录 |

本次用例约定用户默认已实名，因此查询应用服务不重复检查 `identity_profile`，直接按 `accountId` 读取 `bank_card`。响应提供稳定的 `cardId`、`bankName` 和 `maskedCardNumber`，不会把完整银行卡号传给前端。当前内存仓储按绑定顺序返回；MySQL 实现应按 `bound_at DESC` 返回最近绑定的卡。



## 6. 前端推荐调用顺序

```text
1. POST /api/accounts/register
2. POST /api/auth/login
3. POST /api/identity/verify
4. POST /api/bank-cards/bind
5. POST /api/bank-cards/query

```

约束：

- 未注册成功的账户不能登录。
- 未实名账户不能绑定银行卡。
- 银行卡绑定成功前必须存在当前用户的实名档案。
- 查询银行卡按用户默认已实名的前提执行，无银行卡返回空列表而非业务失败。
- 所有业务结果都应检查状态字段，不能只依赖 HTTP 200。

## 7. 数据库与持久化接口

数据库实施基线：

- 数据库：MySQL 8.0.19 及以上版本。
- 存储引擎：`InnoDB`。
- 字符集：`utf8mb4`，排序规则使用 `utf8mb4_0900_ai_ci`。
- 数据访问层：MyBatis-Plus 3.5.x，使用适配 Spring Boot 3 的 `mybatis-plus-spring-boot3-starter`。
- MySQL 驱动：`com.mysql:mysql-connector-j`。
- 标识与时间：领域对象生成 UUID 字符串；`DATETIME(6)` 统一保存 UTC 时间，响应时再按客户端时区展示。

本文档已统一使用 `accountId`。对 C01 而言，MyBatis-Plus 只替换仓储实现，不改变已列出的 Controller 或前端契约；C02 数据库结构属于待落地设计，见第 11 章。

C01 三张表的可执行定稿位于 `project/src/main/resources/db/migration/V1__create_c01_tables.sql`，本文只说明字段含义、数据访问和事务约定。

C01 当前数据库至少需要三张表：

```text
user_account
identity_profile
bank_card

user_account 1 ─── 0..1 identity_profile
user_account 1 ─── 0..* bank_card
```

### 7.1 数据库连接配置

开发环境数据库名使用 `loan_risk`，初始化示例：

```sql
CREATE DATABASE IF NOT EXISTS loan_risk
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE loan_risk;
```

Spring Boot 配置示例：

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: "${DB_URL:jdbc:mysql://localhost:3306/loan_risk?useUnicode=true&characterEncoding=UTF-8&connectionTimeZone=UTC&rewriteBatchedStatements=true}"
    username: "${DB_USERNAME:loan_app}"
    password: "${DB_PASSWORD}"

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
    default-enum-type-handler: org.apache.ibatis.type.EnumTypeHandler
  global-config:
    banner: false
    db-config:
      id-type: input
```

约定：

- `password` 通过环境变量或未提交的本地配置提供，不得提交真实密码。
- URL 使用 `connectionTimeZone=UTC`，保证 MySQL 会话按 UTC 解释时间。
- UUID 由现有领域对象生成，因此 MyBatis-Plus 主键策略使用 `input`，不启用自动 ID。
- 应用账号不应使用 MySQL `root` 用户，生产环境必须启用 TLS 并授予最小权限。
- 复杂查询和更新 SQL 写入 Mapper XML；简单主键查询、新增可使用 `BaseMapper`。

### 7.2 `user_account`

用于注册、登录、角色和实名状态查询。

```sql
CREATE TABLE user_account (
    account_id       CHAR(36) NOT NULL,
    username         VARCHAR(64) NOT NULL,
    password         VARCHAR(255) NOT NULL,
    phone            VARCHAR(32) NOT NULL,
    role             VARCHAR(20) NOT NULL DEFAULT 'BORROWER',
    real_name_status VARCHAR(20) NOT NULL DEFAULT 'UNVERIFIED',
    created_at       DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (account_id),
    CONSTRAINT uk_user_account_username UNIQUE (username),
    CONSTRAINT uk_user_account_phone UNIQUE (phone),
    CONSTRAINT chk_user_account_role
        CHECK (role IN ('BORROWER', 'REVIEWER')),
    CONSTRAINT chk_user_account_real_name_status
        CHECK (real_name_status IN ('UNVERIFIED', 'VERIFIED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
```

字段对应关系：

| Java 字段 | 数据库列 | 约束 |
|---|---|---|
| `accountId` | `account_id` | 主键 |
| `username` | `username` | 唯一、非空 |
| `password` | `password` | 非空；当前仍为原值 |
| `phone` | `phone` | 唯一、非空 |
| 登录模型 `role` | `role` | 默认 `BORROWER` |
| `realNameStatus` | `real_name_status` | 默认 `UNVERIFIED` |
| `createdAt` | `created_at` | 非空，UTC |

`Account` 类本身没有 `role` 字段，但 `LoginAccount` 需要角色。数据库登录实现必须读取 `user_account.role`，不能像当前内存实现一样固定返回 `BORROWER`。审核员测试账号只能通过开发或测试环境的种子数据创建。

数据库操作：

```sql
-- 注册前检查用户名
SELECT EXISTS (
    SELECT 1
    FROM user_account
    WHERE username = ?
) AS exists_flag;

-- 注册前检查手机号
SELECT EXISTS (
    SELECT 1
    FROM user_account
    WHERE phone = ?
) AS exists_flag;

-- 保存新账户
INSERT INTO user_account (
    account_id,
    username,
    password,
    phone,
    role,
    real_name_status,
    created_at
) VALUES (?, ?, ?, ?, 'BORROWER', 'UNVERIFIED', ?);
```

唯一约束是并发场景下的最终防线。若 `INSERT` 抛出唯一键冲突，仓储实现应将其转换为明确的用户名或手机号重复结果，不能吞掉异常后返回成功。

### 7.3 `identity_profile`

用于保存实名结果。

```sql
CREATE TABLE identity_profile (
    account_id         CHAR(36) NOT NULL,
    real_name          VARCHAR(100) NOT NULL,
    id_number          VARCHAR(32) NOT NULL,
    real_name_status   VARCHAR(20) NOT NULL,
    verified_at        DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (account_id),
    CONSTRAINT uk_identity_profile_id_number UNIQUE (id_number),
    CONSTRAINT fk_identity_profile_account
        FOREIGN KEY (account_id)
        REFERENCES user_account(account_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    CONSTRAINT chk_identity_profile_status
        CHECK (real_name_status IN ('UNVERIFIED', 'VERIFIED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
```

数据库操作：

```sql
-- 检查证件号是否被其他账户绑定
SELECT EXISTS (
    SELECT 1
    FROM identity_profile
    WHERE id_number = ?
      AND account_id <> ?
) AS exists_flag;

-- 查询当前用户实名档案
SELECT
    account_id,
    real_name,
    id_number,
    real_name_status,
    verified_at
FROM identity_profile
WHERE account_id = ?;

-- 在实名事务中查询并锁定当前用户的实名档案
SELECT
    account_id,
    real_name,
    id_number,
    real_name_status,
    verified_at
FROM identity_profile
WHERE account_id = ?
FOR UPDATE;

-- 档案已存在时更新
UPDATE identity_profile
SET real_name = ?,
    id_number = ?,
    real_name_status = 'VERIFIED',
    verified_at = ?
WHERE account_id = ?;

-- 档案不存在时新增
INSERT INTO identity_profile (
    account_id,
    real_name,
    id_number,
    real_name_status,
    verified_at
) VALUES (?, ?, ?, 'VERIFIED', ?);

-- 同步账户实名状态，必须与上一条写入处于同一事务
UPDATE user_account
SET real_name_status = 'VERIFIED'
WHERE account_id = ?;
```

`user_account.real_name_status` 是登录和银行卡绑定的权威状态。`identity_profile.real_name_status` 用于实名档案自身的状态表达，两处必须在同一事务中保持一致。

实名表同时存在 `account_id` 主键和 `id_number` 唯一键，因此不推荐使用单条 `ON DUPLICATE KEY UPDATE` 完成 upsert：当身份证号已属于另一账户时，单条 upsert 难以区分冲突来源。应在事务内锁定当前账户档案，再根据是否存在分别执行 `UPDATE` 或 `INSERT`；`uk_identity_profile_id_number` 负责拦截并发争用同一身份证号的请求。

### 7.4 `bank_card`

用于保存用户银行卡。当前没有默认卡字段和有效性状态字段。

```sql
CREATE TABLE bank_card (
    card_id       CHAR(36) NOT NULL,
    account_id    CHAR(36) NOT NULL,
    card_number   VARCHAR(32) NOT NULL,
    bank_name     VARCHAR(100) NOT NULL,
    bound_at      DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (card_id),
    CONSTRAINT uk_bank_card_card_number UNIQUE (card_number),
    CONSTRAINT fk_bank_card_account
        FOREIGN KEY (account_id)
        REFERENCES user_account(account_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    INDEX idx_bank_card_account_bound (account_id, bound_at, card_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
```

数据库操作：

```sql
-- 检查银行卡是否已经绑定
SELECT EXISTS (
    SELECT 1
    FROM bank_card
    WHERE card_number = ?
) AS exists_flag;

-- 保存银行卡
INSERT INTO bank_card (
    card_id,
    account_id,
    card_number,
    bank_name,
    bound_at
) VALUES (?, ?, ?, ?, ?);

-- 查询用户名下全部银行卡
SELECT
    card_id,
    account_id,
    card_number,
    bank_name,
    bound_at
FROM bank_card
WHERE account_id = ?
ORDER BY bound_at DESC, card_id DESC;
```

`BankCardRepository.findByAccountId(accountId)` 由 `BankCardApplyService` 调用。当前数据库没有“有效性”字段，因此该方法返回账户名下全部银行卡。数据库实现应将查询结果映射为 `BankCard`，应用服务再统一转换为 `BankCardSummary` 并脱敏卡号。

### 7.5 MyBatis-Plus Mapper 约定

建议使用独立的持久化对象，避免将 MyBatis-Plus 注解直接混入领域实体：

```text
com.project.loan.infrastructure.persistence
├── mapper
│   ├── UserAccountMapper.java
│   ├── IdentityProfileMapper.java
│   └── BankCardMapper.java
├── dataobject
│   ├── UserAccountDO.java
│   ├── IdentityProfileDO.java
│   └── BankCardDO.java
└── repository
    ├── MyBatisAccountRepository.java
    ├── MyBatisLoginAccountRepository.java
    ├── MyBatisIdentityProfileRepository.java
    └── MyBatisBankCardRepository.java
```

Mapper 接口继承 `BaseMapper<T>`，并在启动类或配置类上使用 `@MapperScan`。对应关系如下：

| 现有仓储接口 | MyBatis-Plus Mapper | 主要方法 |
|---|---|---|
| `AccountRepository` | `UserAccountMapper` | 用户名/手机号存在性检查、账户 `insert` |
| `LoginAccountRepository` | `UserAccountMapper` | 按用户名或手机号查询登录快照 |
| `IdentityProfileRepository` | `IdentityProfileMapper` | 证件号冲突检查、锁定查询、实名档案 `insert`/`update` |
| `BankCardRepository` | `BankCardMapper` | 卡号检查、`insert`、按用户查询并倒序 |

实现要求：

- 领域对象主键已生成，DO 主键使用 `@TableId(type = IdType.INPUT)`。
- DO 字段使用驼峰命名，并通过全局 `map-underscore-to-camel-case` 对应数据库蛇形列名；需要覆盖时可使用 `@TableField`。
- `existsByUsername`、`existsByPhone`、`existsByCardNumber` 使用参数绑定 SQL，禁止字符串拼接。
- 登录查询必须返回 `account_id`、`username`、`phone`、`password`、`role`、`real_name_status`。
- 银行卡列表通过 XML 编写显式查询并设置 `ORDER BY bound_at DESC, card_id DESC`，不要依赖数据库默认返回顺序。
- 内存仓储应限定在测试或 `memory` Profile 中；启用数据库实现时只能存在一套仓储 Bean。

## 8. 登录数据库查询

`LoginAccountRepository` 定义了 `findByUsername(username)` 和 `findByPhone(phone)` 两个方法，MyBatis-Plus Mapper 需要分别支持：

```sql
-- findByUsername
SELECT
    account_id,
    username,
    phone,
    password,
    role,
    real_name_status
FROM user_account
WHERE username = ?;

-- findByPhone
SELECT
    account_id,
    username,
    phone,
    password,
    role,
    real_name_status
FROM user_account
WHERE phone = ?;
```

应用层先按用户名查询，未找到时再按手机号查询。由于 `username` 和 `phone` 都有唯一约束，正常情况下每次最多返回一条记录。数据库实现必须把查询到的 `role` 映射为 `UserRole`，不能固定返回 `BORROWER`。

## 9. 事务与跨表一致性

所有会修改多张表或依赖“先检查后写入”的应用服务方法使用 Spring：

```java
@Transactional(rollbackFor = Exception.class)
```

事务边界应位于 Service 层，不能把事务控制放在 Controller 或 Mapper 中。MySQL 唯一键冲突应从 `DataIntegrityViolationException` 或 MyBatis/Spring 转换后的 `DuplicateKeyException` 中识别，并映射为对应的业务状态。

### 9.1 注册事务

应用服务可以预先检查用户名和手机号，以便尽早返回可读状态，但数据库写入仍需满足：

1. `user_account.username` 唯一约束必须存在。
2. `user_account.phone` 唯一约束必须存在。
3. 插入失败时事务必须回滚。
4. 并发冲突产生的重复键异常必须转换为 `USERNAME_ALREADY_EXISTS` 或 `PHONE_ALREADY_EXISTS`。

仅依赖“先查询再插入”不能防止两个并发请求同时通过检查。

### 9.2 实名认证事务

外部实名服务调用不应长时间占用数据库事务。建议先完成外部核验，再开启一个短事务执行：

1. 检查 `identity_profile.id_number` 是否已属于其他账户。
2. 新增或更新 `identity_profile`。
3. 更新 `user_account.real_name_status = 'VERIFIED'`。
4. 全部成功后再提交。

`uk_identity_profile_id_number` 是并发实名场景的最终防线。若只保存实名档案而 `user_account.real_name_status` 更新失败，整个事务必须回滚。当前公开的 `IdentityProfileRepository` 没有单独的账户状态更新方法，数据库集成时需要补齐该能力；可以扩展仓储契约，也可以由专门的持久化服务在同一事务中完成两步更新。

### 9.3 银行卡绑定事务

银行卡绑定使用短事务：

1. 从 `user_account` 或实名仓储确认当前用户实名状态为 `VERIFIED`。
2. 检查 `bank_card.card_number` 是否已绑定。
3. 插入 `bank_card`。
4. 唯一键冲突时返回 `CARD_ALREADY_BOUND` 并回滚。

应用账号、实名档案和银行卡表均使用 InnoDB，确保事务和外键约束生效。

## 10. 当前未定义的接口或字段

以下内容在旧版设计中存在，但当前 UC-01、UC-02、UC-03 代码中没有实现，前端和数据库不应按旧版接口预留：

- 验证码发送与校验接口
- 注册审计接口
- 登录会话 Token 字段
- 登录失败次数与账户锁定
- 实名授权确认和授权摘要
- 实名失败编号 `IDENTITY_001` 至 `IDENTITY_003`
- 银行卡与本人归属核验
- 银行卡默认卡字段
- 银行卡绑定审计
- 密码摘要或加密字段

## 11. C02 贷款申请与还款契约

### 11.1 适用范围与实现状态

本章覆盖原接口文档中的 6 个调用：

| 原文档章节 | 建议路由 | Content-Type | 说明 |
|---|---|---|---|
| 6.1 | `POST /api/loan-applications/list` | `application/json` | 查询当前账户全部贷款申请 |
| 6.2.1 | `POST /api/bank-cards/query` | `application/json` | 复用 C01 银行卡查询接口 |
| 6.2.2 | `POST /api/loan-applications` | `multipart/form-data` | 上传材料并创建申请 |
| 6.3 | `POST /api/loan-contracts/sign` | `application/json` | 生成/签署贷款合同 |
| 7.1 | `POST /api/repayments/current-month` | `application/json` | 查询本月应还及明细入口 |
| 7.2 | `POST /api/repayments/detail` | `application/json` | 查询单笔还款细则 |

UC-04 的四个路由已由 `com.project.loan.c02.loanapplication` 包实现，包含申请列表、申请提交和模拟合同签署；银行卡查询继续复用 C01。UC-05 的两个还款查询接口由 `com.project.loan.c02.repayment` 包实现。当前 C02 仓储、合同、还款计划、申请材料和查询数据均为进程内模拟实现，应用重启后数据会丢失。

跨模块约束：

- 原文档请求通过 `accountId` 传入账户。生产环境必须从可信登录会话取得 `accountId`，并逐次校验申请、合同、还款记录是否属于该账户；不能信任客户端传入的其他账户标识。
- 金额统一使用非负、最多两位小数的十进制值。前端以 JSON number 传递，服务端用 `BigDecimal`/`DECIMAL` 处理，禁止使用二进制浮点做金额计算。
- 银行卡返回只允许脱敏卡号。完整卡号不得出现在贷款申请、还款或合同响应中。
- 数据库时间统一保存 UTC；UC-05 的“本月”按业务时区 `Asia/Shanghai` 计算自然月 `[本月一日 00:00, 下月一日 00:00)`，再转换为对应的数据库日期边界。
- 原有接口文档只描述贷款人侧查询与提交，没有定义审核员审批、放款、主动还款或还款计划生成接口。

### 11.2 通用响应约定

成功业务响应的 `status` 固定为 `SUCCESS`。业务失败仍按 C01 约定返回 HTTP `200`，由 `status` 表达可展示的业务结果；请求结构、字段类型或必填校验失败返回 HTTP `400`。

| HTTP 状态 | 使用场景 |
|---|---|
| `200 OK` | 请求已进入业务处理；必须继续检查响应 `status` |
| `400 Bad Request` | JSON 或 multipart 结构错误、必填字段为空、字段类型错误、枚举非法 |
| `413 Payload Too Large` | 上传文件超出服务端限制 |
| `415 Unsupported Media Type` | 上传文件类型不受支持 |
| `500 Internal Server Error` | 未处理的数据库、文件存储或基础设施故障 |

HTTP 错误体沿用统一结构：

```json
{
  "code": "VALIDATION_ERROR",
  "message": "accountId: 账户ID不能为空"
}
```


### 11.3 UC-04：查看用户的所有贷款申请

`POST /api/loan-applications/list`

请求体：

```json
{
  "accountId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `accountId` | string | 是 | 当前登录账户 ID，不能为空白 |

成功响应：

```json
{
  "status": "SUCCESS",
  "applications": [
    {
      "applicationId": "f21a78f8-a4ce-44b0-8b50-921745a2215e",
      "loanAmount": 50000.00,
      "loanTerm": 1,
      "applicationDate": "2026-12-01T02:15:30Z",
      "bankName": "示例银行",
      "maskedCardNumber": "**** **** **** 7890",
      "applicationStatus": "APPROVED"
    }
  ]
}
```

用户没有申请时仍返回成功：

```json
{
  "status": "SUCCESS",
  "applications": []
}
```

响应字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| `applicationId` | string | 贷款申请稳定 ID，后续签署合同必须使用 |
| `loanAmount` | number | 贷款申请金额，保留两位小数 |
| `loanTerm` | number | 申请期限，单位为年；取值为 `0.5`、`1`、`2` 或 `6` |
| `applicationDate` | string | `applied_at` 的 ISO-8601 UTC 时间 |
| `bankName` | string | 申请所用银行卡的银行名称 |
| `maskedCardNumber` | string | 申请所用银行卡的脱敏卡号 |
| `applicationStatus` | enum | 见下表 |

建议统一申请状态：

| `applicationStatus` | 含义 | 前端行为 |
|---|---|---|
| `SUBMITTED` | 已提交，等待审核 | 展示审核中 |
| `UNDER_REVIEW` | 审核处理中 | 展示审核中 |
| `APPROVED` | 审核通过，可进入合同签署 | 显示“签署合同”入口 |
| `REJECTED` | 审核拒绝 | 展示拒绝状态 |
| `CONTRACT_SIGNED` | 合同已签署 | 等待后续放款/还款计划 |
| `DISBURSED` | 已放款 | 展示放款完成 |
| `REPAYING` | 还款中 | 显示还款入口 |
| `COMPLETED` | 已结清 | 展示结清 |

失败业务状态建议：

| `status` | 场景 |
|---|---|
| `ACCOUNT_NOT_FOUND` | 账户不存在 |
| `INVALID_INPUT` | 绕过 HTTP 校验直接调用应用服务 |

申请列表按 `applied_at DESC, application_id DESC` 排序，空数组表示没有申请，不返回 `null`。`applicationId` 是列表进入合同签署流程所需的字段，前端不得根据银行卡号或申请时间自行拼接申请标识。

### 11.4 UC-04：获取用户所有已绑定银行卡

`POST /api/bank-cards/query`

请求体：

```json
{
  "accountId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `accountId` | string | 是 | 当前账户 ID，不能为空白 |

成功响应：

```json
{
  "status": "SUCCESS",
  "bankCards": [
    {
      "bankName": "示例银行",
      "maskedCardNumber": "**** **** **** 7890",
      "cardId": "ed82d8ec-d136-4e52-9486-5945ed59f9b4"
    },
    {
      "bankName": "另一家银行",
      "maskedCardNumber": "**** **** **** 5678",
      "cardId": "8bc54805-1d19-4fdf-ad7a-f5d91d35c12c"
    }
  ]
}
```

没有银行卡时不报错：

```json
{
  "status": "SUCCESS",
  "bankCards": []
}
```

响应字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| `bankName` | string | 银行名称 |
| `maskedCardNumber` | string | 脱敏银行卡号，仅供展示 |
| `cardId` | string | 银行卡稳定 ID，供提交申请时使用 |

原文档约定申请用户默认已完成实名。被实名状态拦截的账户仍会得到银行卡列表的空数组；提交申请时服务端必须再次检查实名状态，不能只依赖页面入口控制。银行卡结果按 `bound_at DESC, card_id DESC` 排序。


### 11.5 UC-04：上传申请信息

`POST /api/loan-applications`

请求类型为 `multipart/form-data`，不是 JSON：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `accountId` | string | 是 | 当前账户 ID |
| `loanAmount` | number | 是 | 申请金额，必须大于 0，最多两位小数 |
| `loanTerm` | number | 是 | 贷款期限，在半年、一年、两年、六年间选择 |
| `cardId` | string | 是 | 从 11.4 银行卡列表取得的当前账户银行卡 ID |
| `applyFile` | file | 是 | 申请材料文件 |

请求示例：

```text
accountId=9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc
loanAmount=50000.00
loanTerm=0.5
cardId=ed82d8ec-d136-4e52-9486-5945ed59f9b4
applyFile=@application.pdf
```

成功响应：

```json
{
  "status": "SUCCESS",
  "applicationId": "f21a78f8-a4ce-44b0-8b50-921745a2215e",
  "applicationDate": "2026-12-01T02:15:30Z",
  "applicationStatus": "SUBMITTED"
}
```

业务失败响应保持相同结构：

```json
{
  "status": "CARD_NOT_FOUND",
  "applicationId": null,
  "applicationDate": null,
  "applicationStatus": null
}
```

建议失败状态：

| `status` | 含义 | 前端处理 |
|---|---|---|
| `ACCOUNT_NOT_FOUND` | 账户不存在 | 返回登录页或提示账户异常 |
| `IDENTITY_NOT_VERIFIED` | 账户尚未实名 | 引导完成实名认证 |
| `CARD_NOT_FOUND` | `cardId` 不存在或不属于当前账户 | 刷新银行卡列表后重新选择 |
| `INVALID_LOAN_AMOUNT` | 金额非正数或小数位超限 | 提示修改金额 |
| `INVALID_LOAN_TERM` | 期限不是半年、一年、两年或六年 | 提示重新选择贷款期限 |
| `APPLY_FILE_REQUIRED` | 缺少材料 | 要求重新上传 |
| `APPLY_FILE_INVALID` | 文件类型或内容不合法 | 提示支持的文件格式 |
| `UPLOAD_FAILED` | 文件存储失败 | 提示稍后重试 |

原文档没有给出文件格式和大小限制。实施前建议统一确认，例如“PDF/JPEG/PNG，单文件不超过 10 MB”。无论最终参数为何，服务端都必须校验，不能只依赖前端选择器。

当前本地实现采用上述建议值：仅接受 `application/pdf`、`image/jpeg`、`image/png`，单文件不超过 10 MB。申请材料保存在内存对象存储模拟器中，只把模拟存储键写入申请记录。

提交顺序：

```text
校验 multipart 字段
→ 校验账户和实名状态
→ 按 cardId 和 accountId 查找 bank_card，确认银行卡归属
→ 校验金额、期限与文件
→ 保存文件并取得对象存储路径
→ 在短事务中插入 loan_application
→ 返回申请 ID、UTC 申请时间和 SUBMITTED 状态
```

数据库保存 `bank_card_id`，并按该银行卡生成 `maskedCardNumber` 快照供申请列表和历史页面展示。只保存文件路径或对象存储键，不保存二进制大字段。数据库插入失败时应清理已保存文件；清理失败必须记录日志并由补偿任务处理，不能把孤儿文件当作申请成功。

### 11.6 UC-04：签署合同

`POST /api/loan-contracts/sign`

入口只对 `applicationStatus = APPROVED` 的申请显示，但服务端仍必须校验，不能仅依赖页面隐藏按钮。

请求体：

```json
{
  "applicationId": "f21a78f8-a4ce-44b0-8b50-921745a2215e"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `applicationId` | string | 是 | 当前账户名下的贷款申请 ID |

成功响应：

```json
{
  "status": "SUCCESS",
  "contractId": "c3796a43-b0ed-4be6-814d-690a3dd17f4f"
}
```

原文档明确暂不实现电子签名，因此当前阶段 `status` 默认返回 `SUCCESS`。这并不表示可以跳过申请归属、申请状态和重复签署检查。即使签名暂为模拟，也应生成并持久化稳定的 `contractId`，否则页面刷新后无法再次定位合同。

当前 Spring MVC 接口已经实现状态和重复签署检查，并在内存仓储中生成稳定 `contractId`。接口当前仍只提交 `applicationId`，而项目尚无 HTTP 会话；因此本地实现暂按申请 ID 定位记录。生产环境必须从可信登录会话取得 `accountId`，再按 `applicationId + accountId` 校验申请归属。

建议失败状态：

| `status` | 含义 |
|---|---|
| `APPLICATION_NOT_FOUND` | 申请不存在 |
| `APPLICATION_NOT_APPROVED` | 申请尚未通过审核 |
| `CONTRACT_ALREADY_SIGNED` | 已存在有效合同；可根据产品要求返回既有合同或提示重复签署 |
| `CONTRACT_SIGN_FAILED` | 合同生成或状态更新失败 |

目标实现应在事务中锁定申请、校验状态、插入合同并更新申请状态；`loan_contract.application_id` 唯一约束用于阻止并发签署产生两份合同。模拟签名阶段可将合同记为 `GENERATED`，接入正式签名后再转为 `SIGNED`。

### 11.7 UC-05：查询本月应还

`POST /api/repayments/current-month`

请求体：

```json
{
  "accountId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `accountId` | string | 是 | 当前账户 ID，不能为空白 |

成功响应：

```json
{
  "status": "SUCCESS",
  "totalDueThisMonth": 3250.50,
  "repayments": [
    {
      "repaymentId": "5f68b6e8-756b-4f9b-810a-438336da6674",
      "applicationDate": "2026-06-15T08:20:00Z",
      "dueThisMonth": 1800.25
    },
    {
      "repaymentId": "7eb2f78e-92c2-491a-a99e-3a8a7bc153b3",
      "applicationDate": "2026-09-03T03:10:00Z",
      "dueThisMonth": 1450.25
    }
  ]
}
```

没有本月应还时：

```json
{
  "status": "SUCCESS",
  "totalDueThisMonth": 0,
  "repayments": []
}
```

响应字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| `totalDueThisMonth` | number | 当前账户本月所有计划记录的剩余应还金额之和 |
| `repayments` | array | 本月有剩余应还的计划记录 |
| `repaymentId` | string | 还款计划行稳定 ID |
| `applicationDate` | string | 对应贷款申请的 UTC 申请时间 |
| `dueThisMonth` | number | 该计划行在本月的剩余应还金额，即 `total_due - paid_amount` 且不小于 0 |

纳入列表的计划状态为 `PENDING`、`PARTIALLY_PAID` 或 `OVERDUE`；`PAID` 不纳入。若当月计划已全部还清，返回空数组和总额 `0`。失败业务状态建议为 `ACCOUNT_NOT_FOUND`、`INVALID_INPUT`。

“本月”由服务端计算，查询参数应转换为 `[monthStart, nextMonthStart)` 的日期范围，避免使用 `YEAR(due_date)`、`MONTH(due_date)` 导致索引失效，也避免依赖数据库服务器默认时区。

当前实现按 `Asia/Shanghai` 计算自然月，并直接从还款计划读取剩余应还金额，不做利息重算：

```text
dueThisMonth = max(total_due - paid_amount, 0)
totalDueThisMonth = Σ dueThisMonth
```

本月应还查询使用内存还款计划存储模拟 `repayment_plan`。计划生成仍属于其他业务流程，目前没有自动生成接口；联调前必须向 `InMemoryRepaymentPlanStore` 写入受控测试计划，否则查询返回成功、总额 `0` 和空数组。

### 11.8 UC-05：查询每笔还款细则

`POST /api/repayments/detail`

请求体：

```json
{
  "repaymentId": "5f68b6e8-756b-4f9b-810a-438336da6674"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `repaymentId` | string | 是 | 还款计划行稳定 ID |

成功响应：

```json
{
  "status": "SUCCESS",
  "loanAmount": 50000.00,
  "bankName": "示例银行",
  "maskedCardNumber": "**** **** **** 7890",
  "applicationDate": "2026-06-15T08:20:00Z",
  "remainingPeriods": 8
}
```

失败响应保持字段结构：

```json
{
  "status": "REPAYMENT_NOT_FOUND",
  "loanAmount": null,
  "bankName": null,
  "maskedCardNumber": null,
  "applicationDate": null,
  "remainingPeriods": null
}
```

字段说明：

| 字段 | 类型 | 说明 |
|---|---|---|
| `loanAmount` | number | 原始贷款申请金额 |
| `bankName` | string | 申请所用银行卡的银行名称 |
| `maskedCardNumber` | string | 申请所用银行卡的脱敏卡号 |
| `applicationDate` | string | 原始贷款申请时间 |
| `remainingPeriods` | integer | 该贷款下状态不是 `PAID` 的计划行数，包含当前未结清期次 |

建议失败状态：

| `status` | 含义 | 前端处理 |
|---|---|---|
| `REPAYMENT_NOT_FOUND` | 还款记录不存在 | 返回应还列表并刷新 |
| `INVALID_INPUT` | 绕过 HTTP 校验直接调用应用服务 | 提示刷新后重试 |

还款细则请求和查询服务均只使用 `repaymentId`，不要求 `accountId`，也不依赖账户请求头。服务端按还款计划定位对应申请和银行卡信息后返回细则。

### 11.9 前端推荐调用顺序

```text
1. POST /api/auth/login
2. POST /api/bank-cards/query
3. POST /api/loan-applications
4. POST /api/loan-applications/list
5. POST /api/loan-contracts/sign
6. POST /api/repayments/current-month
7. POST /api/repayments/detail
```

约束：

- 没有银行卡时仍可打开申请页，但提交申请必须失败并引导绑卡。
- 未实名账户不能提交贷款申请。
- 查询申请列表无数据时展示空状态，不视为错误。
- 只有 `APPROVED` 申请可以签署合同。
- 查询本月应还无数据时返回总额 `0` 和空数组。
- 所有业务响应都必须检查 `status`，不能只看 HTTP 状态码。

### 11.10 C02 数据库关系

C01 已定义 `user_account` 和 `bank_card`。C02 在 MySQL 8.0 + InnoDB 基线上增加三张目标表：

```text
user_account 1 ─── 0..* loan_application
bank_card    1 ─── 0..* loan_application
loan_application 1 ─── 0..1 loan_contract
loan_application 1 ─── 0..* repayment_plan
```

建议将 C02 建表语句放入独立迁移文件，例如 `V2__create_c02_tables.sql`，并在 C01 的 `user_account`、`bank_card` 已存在后执行。本章尚未包含对应的可执行迁移文件。

### 11.11 `loan_application`

用于保存贷款申请、材料位置、使用的银行卡和审核/后续业务状态。

```sql
CREATE TABLE loan_application (
    application_id              CHAR(36) NOT NULL,
    account_id                  CHAR(36) NOT NULL,
    bank_card_id                CHAR(36) NOT NULL,
    loan_amount                 DECIMAL(18, 2) NOT NULL,
    loan_term_months            SMALLINT UNSIGNED NOT NULL,
    apply_file_path             VARCHAR(512) NOT NULL,
    masked_card_number_snapshot VARCHAR(32) NOT NULL,
    application_status          VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED',
    applied_at                  DATETIME(6) NOT NULL COMMENT 'UTC',
    updated_at                  DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (application_id),
    CONSTRAINT fk_loan_application_account
        FOREIGN KEY (account_id)
        REFERENCES user_account(account_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    CONSTRAINT fk_loan_application_bank_card
        FOREIGN KEY (bank_card_id)
        REFERENCES bank_card(card_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    CONSTRAINT chk_loan_application_amount
        CHECK (loan_amount > 0),
    CONSTRAINT chk_loan_application_term
        CHECK (loan_term_months IN (6, 12, 24, 72)),
    CONSTRAINT chk_loan_application_status
        CHECK (
            application_status IN (
                'SUBMITTED',
                'UNDER_REVIEW',
                'APPROVED',
                'REJECTED',
                'CONTRACT_SIGNED',
                'DISBURSED',
                'REPAYING',
                'COMPLETED'
            )
        ),
    INDEX idx_loan_application_account_applied
        (account_id, applied_at, application_id),
    INDEX idx_loan_application_status
        (application_status, updated_at)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
```

字段对应关系：

| API/领域字段 | 数据库列 | 说明 |
|---|---|---|
| `applicationId` | `application_id` | UUID 主键 |
| `accountId` | `account_id` | 申请所属账户 |
| `cardId` | `bank_card_id` | 稳定引用 `bank_card.card_id` |
| `loanAmount` | `loan_amount` | 原始贷款金额 |
| `loanTerm` | `loan_term_months` | API 按年提交，数据库以月保存：`0.5/1/2/6` 对应 `6/12/24/72` |
| `applyFile` | `apply_file_path` | 对象存储键或服务端文件路径 |
| `maskedCardNumber` | `masked_card_number_snapshot` | 提交时用于页面展示的脱敏卡号快照 |
| `applicationStatus` | `application_status` | 统一英文枚举 |
| `applicationDate` | `applied_at` | UTC 申请时间 |

`bank_card_id` 和 `account_id` 均来自当前可信账户上下文。写入前必须确认所引用的银行卡也属于同一账户；仅依靠两个独立外键不能表达这一业务约束，因此应用层校验不可省略。

查询申请列表：

```sql
SELECT
    la.application_id,
    la.loan_amount,
    la.loan_term_months,
    la.applied_at,
    bc.bank_name,
    la.masked_card_number_snapshot,
    la.application_status
FROM loan_application la
JOIN bank_card bc ON bc.card_id = la.bank_card_id
WHERE la.account_id = ?
ORDER BY la.applied_at DESC, la.application_id DESC;
```

应用层把 `loan_term_months` 除以 12 后映射为按年返回的 `loanTerm`，并转换为 `BigDecimal`，例如数据库值 `6` 映射为接口值 `0.5`。结果映射不直接暴露 `apply_file_path`、完整卡号或其他账户信息。

### 11.12 `loan_contract`

用于保存合同标识和模拟/正式签署状态。

```sql
CREATE TABLE loan_contract (
    contract_id      CHAR(36) NOT NULL,
    application_id   CHAR(36) NOT NULL,
    contract_status  VARCHAR(20) NOT NULL DEFAULT 'GENERATED',
    generated_at     DATETIME(6) NOT NULL COMMENT 'UTC',
    signed_at        DATETIME(6) NULL COMMENT 'UTC',
    updated_at       DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (contract_id),
    CONSTRAINT uk_loan_contract_application
        UNIQUE (application_id),
    CONSTRAINT fk_loan_contract_application
        FOREIGN KEY (application_id)
        REFERENCES loan_application(application_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    CONSTRAINT chk_loan_contract_status
        CHECK (contract_status IN ('GENERATED', 'SIGNED', 'VOID')),
    CONSTRAINT chk_loan_contract_signed_at
        CHECK (
            (contract_status = 'GENERATED' AND signed_at IS NULL)
            OR (contract_status IN ('SIGNED', 'VOID'))
        )
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
```

原文档暂不实现真实电子签名，因此接口当前可以返回 `SUCCESS`，但数据库仍应持久化合同记录。模拟阶段使用 `contract_status = 'GENERATED'` 且 `signed_at = NULL`；接入真实签名后再更新为 `SIGNED`。`uk_loan_contract_application` 保证一个申请最多有一份有效合同。

### 11.13 `repayment_plan`

用于保存每笔贷款按期的本金、利息、应还金额、已还金额和状态。UC-05 的列表与细则都从该表读取，不再从贷款申请临时推算。

```sql
CREATE TABLE repayment_plan (
    repayment_id       CHAR(36) NOT NULL,
    application_id     CHAR(36) NOT NULL,
    period_no          SMALLINT UNSIGNED NOT NULL,
    due_date           DATE NOT NULL,
    principal_due      DECIMAL(18, 2) NOT NULL,
    interest_due       DECIMAL(18, 2) NOT NULL DEFAULT 0.00,
    total_due          DECIMAL(18, 2) NOT NULL,
    paid_amount        DECIMAL(18, 2) NOT NULL DEFAULT 0.00,
    repayment_status   VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at         DATETIME(6) NOT NULL COMMENT 'UTC',
    updated_at         DATETIME(6) NOT NULL COMMENT 'UTC',
    paid_at            DATETIME(6) NULL COMMENT 'UTC',
    PRIMARY KEY (repayment_id),
    CONSTRAINT uk_repayment_application_period
        UNIQUE (application_id, period_no),
    CONSTRAINT fk_repayment_application
        FOREIGN KEY (application_id)
        REFERENCES loan_application(application_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    CONSTRAINT chk_repayment_period
        CHECK (period_no > 0),
    CONSTRAINT chk_repayment_amounts
        CHECK (
            principal_due >= 0
            AND interest_due >= 0
            AND total_due >= 0
            AND paid_amount >= 0
            AND paid_amount <= total_due
            AND total_due = principal_due + interest_due
        ),
    CONSTRAINT chk_repayment_status
        CHECK (
            repayment_status IN (
                'PENDING',
                'PARTIALLY_PAID',
                'PAID',
                'OVERDUE'
            )
        ),
    INDEX idx_repayment_due_status
        (due_date, repayment_status, repayment_id),
    INDEX idx_repayment_application_due
        (application_id, due_date, repayment_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
```

金额约定：

- `total_due` 必须等于 `principal_due + interest_due`，并由数据库 `CHECK` 校验。
- `paid_amount = 0` 时状态为 `PENDING` 或 `OVERDUE`；`0 < paid_amount < total_due` 时为 `PARTIALLY_PAID` 或 `OVERDUE`；全部支付后为 `PAID` 且 `paid_at` 非空。
- 逾期转态需要定时任务或放款域负责，不在本接口范围内自动切换。
- 原始接口没有付款动作，因此本节只定义查询，不定义 `paid_amount` 的更新接口。

### 11.14 提交申请的数据访问

提交申请时直接使用银行卡 ID，并通过账户归属条件查询银行卡。目标流程：

```text
按 cardId 和 accountId 查询 bank_card
→ 无记录返回 CARD_NOT_FOUND
→ 获得当前账户银行卡
→ 复用 C01 脱敏函数生成 maskedCardNumber 快照
```

查询银行卡归属：

```sql
SELECT
    card_id,
    account_id,
    card_number,
    bank_name
FROM bank_card
WHERE card_id = ?
  AND account_id = ?;
```

插入申请：

```sql
INSERT INTO loan_application (
    application_id,
    account_id,
    bank_card_id,
    loan_amount,
    loan_term_months,
    apply_file_path,
    masked_card_number_snapshot,
    application_status,
    applied_at,
    updated_at
) VALUES (?, ?, ?, ?, ?, ?, ?, 'SUBMITTED', ?, ?);
```

提交申请使用短事务：

1. 在事务外完成 multipart 解析、文件类型/大小校验和文件存储。
2. 开启事务，确认账户存在且 `real_name_status = 'VERIFIED'`。
3. 确认 `bank_card_id` 属于当前 `account_id`。
4. 插入 `loan_application`。
5. 提交事务；失败时回滚并清理已保存文件。

文件上传不能用数据库事务保证对象存储的原子性，必须明确失败补偿。大文件不应放入单个数据库事务中缓慢写入。

### 11.15 签署合同的数据访问

签署使用短事务：

```sql
-- 1. 锁定申请并校验归属和状态
SELECT
    application_id,
    account_id,
    application_status
FROM loan_application
WHERE application_id = ?
  AND account_id = ?
FOR UPDATE;

-- 2. 查询已有合同
SELECT
    contract_id,
    contract_status,
    generated_at,
    signed_at
FROM loan_contract
WHERE application_id = ?;

-- 3. 无合同时生成
INSERT INTO loan_contract (
    contract_id,
    application_id,
    contract_status,
    generated_at,
    signed_at,
    updated_at
) VALUES (?, ?, 'GENERATED', ?, NULL, ?);

-- 4. 更新申请状态
UPDATE loan_application
SET application_status = 'CONTRACT_SIGNED',
    updated_at = ?
WHERE application_id = ?
  AND application_status = 'APPROVED';
```

申请锁定后首先检查 `account_id` 和 `application_status`。若状态更新影响行数为 `0`，说明状态已变化，事务必须回滚并重新读取。并发签署由 `uk_loan_contract_application` 最终拦截；捕获唯一键冲突后可返回既有 `contract_id` 或 `CONTRACT_ALREADY_SIGNED`，但必须保持幂等语义一致。

### 11.16 本月应还查询

服务端先按 `Asia/Shanghai` 计算 `month_start` 和下月一日 `next_month_start`，再按 `DATE` 查询：

```sql
SELECT
    rp.repayment_id,
    la.applied_at,
    rp.total_due - rp.paid_amount AS outstanding_amount
FROM repayment_plan rp
JOIN loan_application la
  ON la.application_id = rp.application_id
WHERE la.account_id = ?
  AND rp.due_date >= ?
  AND rp.due_date < ?
  AND rp.repayment_status IN ('PENDING', 'PARTIALLY_PAID', 'OVERDUE')
  AND rp.total_due > rp.paid_amount
ORDER BY rp.due_date ASC, rp.repayment_id ASC;
```

总额可以直接对上述结果求和。若数据量较大，使用独立聚合查询：

```sql
SELECT
    COALESCE(SUM(rp.total_due - rp.paid_amount), 0.00) AS total_outstanding
FROM repayment_plan rp
JOIN loan_application la
  ON la.application_id = rp.application_id
WHERE la.account_id = ?
  AND rp.due_date >= ?
  AND rp.due_date < ?
  AND rp.repayment_status IN ('PENDING', 'PARTIALLY_PAID', 'OVERDUE')
  AND rp.total_due > rp.paid_amount;
```

列表和总额必须使用同一日期边界、账户和状态条件，避免总额与明细不一致。该接口为只读查询，不需要显式事务。

### 11.17 还款细则查询

主查询：

```sql
SELECT
    rp.repayment_id,
    rp.application_id,
    rp.period_no,
    la.loan_amount,
    bc.bank_name,
    la.masked_card_number_snapshot,
    la.applied_at
FROM repayment_plan rp
JOIN loan_application la
  ON la.application_id = rp.application_id
JOIN bank_card bc
  ON bc.card_id = la.bank_card_id
WHERE rp.repayment_id = ?;
```

剩余期数：

```sql
SELECT COUNT(*) AS remaining_periods
FROM repayment_plan
WHERE application_id = ?
  AND repayment_status <> 'PAID';
```

还款记录不存在时返回 `REPAYMENT_NOT_FOUND`。

### 11.18 C02 事务、一致性与并发

使用 InnoDB、外键和显式事务，关键约束如下：

| 操作 | 事务范围 | 数据库最终防线 |
|---|---|---|
| 创建申请 | 账户/银行卡校验 + 插入申请 | 外键、金额与状态 `CHECK` |
| 签署合同 | 锁定申请 + 插入合同 + 更新申请 | 申请锁、合同申请唯一键、状态条件更新 |
| 查询应还 | 只读，无显式事务 | `due_date` 索引、账户归属条件 |
| 查询细则 | 只读，无显式事务 | `repayment_id` 主键查询 |

并发签署同一申请时，唯一键保证只有一份合同。重复请求应返回同一结果，不应因为并发而留下“合同已创建、申请仍是 APPROVED”的半完成状态。

申请表与合同表的状态转换必须一致。以下更新必须在同一事务中完成：

```text
loan_contract 新增 GENERATED/SIGNED
→ loan_application.application_status = CONTRACT_SIGNED
```

还款计划不由 UC-04/UC-05 查询接口生成。其生成应属于审核通过后、合同签署后或放款后的独立领域流程，但原始文档没有定义该流程。数据库联调和验收前必须由项目补充“谁在何时生成计划”的规则，或使用受控种子数据。

### 11.19 C02 待确认事项

以下内容原文档没有定义，不能由当前文档误称为已实现：

- 6 条建议路由是否作为最终路径。
- 申请文件允许的格式、大小、病毒扫描和保留期限。
- 审核员提交审批结果、放款以及还款计划生成的接口和业务规则。
- 合同模板、正式签名、撤回、作废及合同版本规则。
- 实际扣款/主动还款接口，以及部分还款、提前还款和逾期罚息规则。
- 身份证、银行卡之外的贷款风控材料及授权范围。
- C02 已将申请请求的脱敏卡号改为稳定 `cardId`。C01 银行卡查询响应、前端类型和 Mock 数据现已同步支持该字段。
