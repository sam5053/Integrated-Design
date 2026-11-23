# C01 账户与身份模块接口文档

适用用例：

- UC-01 注册账户
- UC-02 登录与身份分流
- UC-03 实名认证与银行卡管理

文档版本：2026-11-23

依据：`project/src/main/java/com/project/loan/c01` 下的注册、登录、实名与银行卡用例源码。

> UC-01、UC-02、UC-03 本文列出的全部 HTTP 接口均已通过 Spring MVC 实现，当前使用内存仓储和本地实名核验模拟器供联调。数据库实施基线固定为 MySQL 8.0 + MyBatis-Plus，但当前源码尚未提供数据库 Mapper 和仓储实现类。当前也没有 HTTP 会话实现。请求 DTO、Command、Result 均使用 Java record；业务字段严格依据当前 Command、Result 和 Entity 类。

## 当前实现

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
- UC-03 实名认证和银行卡绑定接口的请求字段为 `accountId`，在 Controller 中转换为内部 Command 的 `userId`。生产环境必须从可信登录会话读取用户标识并校验数据归属。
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
  "userId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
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
  "userId": null,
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

`accountId` 在 Controller 中转换为内部 `VerifyIdentityCommand.userId`。字段为空时返回 `400`。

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

`accountId` 在 Controller 中转换为内部 `BindBankCardCommand.userId`。字段为空时返回 `400`。生产环境中的用户标识必须由服务端登录会话填充。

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
  "userId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `userId` | string | 是 | 要查询银行卡的用户标识，不能为空白 |

成功响应：

```json
{
  "status": "SUCCESS",
  "bankCards": [
    {
      "bankName": "示例银行",
      "maskedCardNumber": "**** **** **** 7890"
    },
    {
      "bankName": "另一家银行",
      "maskedCardNumber": "**** **** **** 5678"
    }
  ]
}
```

用户没有银行卡时仍返回成功，`bankCards` 为空数组：

```json
{
  "status": "SUCCESS",
  "bankCards": []
}
```

请求中的 `userId` 为空或仅包含空白字符时，REST 边界层返回 `400`：

```json
{
  "code": "VALIDATION_ERROR",
  "message": "userId: 用户标识不能为空"
}
```

状态说明：

| `status` | 含义 | 前端处理 |
|---|---|---|
| `SUCCESS` | 查询完成，包括用户名下没有银行卡 | 使用 `bankCards` 渲染银行卡列表，空数组显示空状态 |
| `INVALID_INPUT` | 直接调用应用服务时可能返回；HTTP 请求的空值会先被转换为 `400` | 提示登录状态异常或重新登录 |

本次用例约定用户默认已实名，因此查询应用服务不重复检查 `identity_profile`，直接按 `userId` 读取 `bank_card`。响应只提供 `bankName` 和 `maskedCardNumber`，不会把完整银行卡号传给前端。当前内存仓储按绑定顺序返回；MySQL 实现应按 `bound_at DESC` 返回最近绑定的卡。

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

本文档中的 HTTP 请求、响应和业务状态保持不变。MyBatis-Plus 只替换仓储实现，不改变 Controller 或前端契约。

当前数据库至少需要三张表：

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
    user_id            CHAR(36) NOT NULL,
    real_name          VARCHAR(100) NOT NULL,
    id_number          VARCHAR(32) NOT NULL,
    real_name_status   VARCHAR(20) NOT NULL DEFAULT 'VERIFIED',
    verified_at        DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (user_id),
    CONSTRAINT uk_identity_profile_id_number UNIQUE (id_number),
    CONSTRAINT fk_identity_profile_user
        FOREIGN KEY (user_id)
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
      AND user_id <> ?
) AS exists_flag;

-- 查询当前用户实名档案
SELECT
    user_id,
    real_name,
    id_number,
    real_name_status,
    verified_at
FROM identity_profile
WHERE user_id = ?;

-- 在实名事务中查询并锁定当前用户的实名档案
SELECT
    user_id,
    real_name,
    id_number,
    real_name_status,
    verified_at
FROM identity_profile
WHERE user_id = ?
FOR UPDATE;

-- 档案已存在时更新
UPDATE identity_profile
SET real_name = ?,
    id_number = ?,
    real_name_status = 'VERIFIED',
    verified_at = ?
WHERE user_id = ?;

-- 档案不存在时新增
INSERT INTO identity_profile (
    user_id,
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

实名表同时存在 `user_id` 主键和 `id_number` 唯一键，因此不推荐使用单条 `ON DUPLICATE KEY UPDATE` 完成 upsert：当身份证号已属于另一账户时，单条 upsert 难以区分冲突来源。应在事务内锁定当前用户档案，再根据是否存在分别执行 `UPDATE` 或 `INSERT`；`uk_identity_profile_id_number` 负责拦截并发争用同一身份证号的请求。

### 7.4 `bank_card`

用于保存用户银行卡。当前没有默认卡字段和有效性状态字段。

```sql
CREATE TABLE bank_card (
    card_id       CHAR(36) NOT NULL,
    user_id       CHAR(36) NOT NULL,
    card_number   VARCHAR(32) NOT NULL,
    bank_name     VARCHAR(100) NOT NULL,
    bound_at      DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (card_id),
    CONSTRAINT uk_bank_card_card_number UNIQUE (card_number),
    CONSTRAINT fk_bank_card_user
        FOREIGN KEY (user_id)
        REFERENCES user_account(account_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    INDEX idx_bank_card_user_bound (user_id, bound_at, card_id)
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
    user_id,
    card_number,
    bank_name,
    bound_at
) VALUES (?, ?, ?, ?, ?);

-- 查询用户名下全部银行卡
SELECT
    card_id,
    user_id,
    card_number,
    bank_name,
    bound_at
FROM bank_card
WHERE user_id = ?
ORDER BY bound_at DESC, card_id DESC;
```

`BankCardRepository.findByUserId(userId)` 由 `BankCardApplyService` 调用。当前数据库没有“有效性”字段，因此该方法返回用户名下全部银行卡。数据库实现应将查询结果映射为 `BankCard`，应用服务再统一转换为 `BankCardSummary` 并脱敏卡号。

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
