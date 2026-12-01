# C04 人工审批部件接口与数据库契约

适用用例：

- UC-10 查询贷款人信息
- UC-11 待审核贷款人工审批
- UC-12 查询审核记录

文档版本：2026-11-30（UC-10 已实现并通过 REST 验证；UC-11/UC-12 仍为待实现约定）

依据：

- 详细设计 §3.5（表 3-9 C04 软件部件表、表 3-10 公开操作与处理规则、3.5.2 流程、3.5.3 事务伪代码、3.5.4 数据与异常约束）
- 详细设计 图 3-8 / 3-9 / 3-10 及 `5.详细设计/顺序图/PlantUML/UC-10`、`UC-11`、`UC-12`
- 详细设计 表 3-25（人工审批事务）、表 3-26（统一错误类别）、表 3-27（用例追踪）
- 概要设计 表 3-2-3（M03 模块设计表）、M03-API-01～03、表 6-13～6-15（风险评估实体字典）
- `6.修改建议/概要设计与详细设计修改方案.docx` 第 2 章、附录 A.2/A.3（模型结果不得成为审批硬闸门）
- 当前实现：`project/src/main/java/com/project/loan/c04/borrower`（生产代码）与 `.../c04/borrower/dev`（本地联调适配器）

> 本文只覆盖 C04。C01 的接口文档见 `project/docs/c01/api-database-contract.md`，两份文档互不引用字段定义，公共约定各自独立成文，避免一方改动牵连另一方。
>
> 与 C01 的关系：**只复用其角色语义（`BORROWER` / `REVIEWER`）和会话结论（userId、role）**，不复制它的表，也不修改 `user_account`、`identity_profile`、`bank_card`。

## 当前实现

| 接口 | Controller | 请求 DTO | 内部 Command | 状态 |
|---|---|---|---|---|
| `POST /api/review/borrowers/search` | `BorrowerInfoController` | `BorrowerSearchRequest` | `BorrowerSearchCommand` | 已实现 |
| `POST /api/review/borrowers/detail` | `BorrowerInfoController` | `BorrowerDetailRequest` | `BorrowerDetailCommand` | 已实现 |

UC-10 用到的端口与本地实现：

| 端口 | 真实实现方 | 本地联调实现 | 替换条件 |
|---|---|---|---|
| `ReviewAccountPort` | C01（读取账户角色） | `DevReviewAccountAdapter` | C01 在 `Account` 上提供角色字段 |
| `IdentitySummaryPort` | C01（实名档案） | `DevIdentitySummaryAdapter` | C01 提供按姓名/证件号检索 |
| `ApplicationQueryPort` | C02（申请查询） | `DevApplicationQueryAdapter` | C02 交付只读查询 |
| `RiskResultQueryPort` | C03（模型结果） | `DevRiskResultAdapter` | C03 交付模型结果查询 |

本地联调配置（`application.yml`）：

| 配置项 | 默认值 | 作用 |
|---|---|---|
| `c04.review.reviewer-usernames` | `reviewer01` | 这些用户名在本地视为 `REVIEWER`，用于验证权限分支 |
| `c04.review.risk-model-required` | `false` | 对应修改方案的 `risk.model.required`，模型缺失默认不阻断 |

---

## 1 契约范围与边界

### 1.1 本部件负责

| 职责分组 | 设计中的类 | 对外操作 | 读写的表 |
|---|---|---|---|
| C04.1 借款人审核视图 | `BorrowerInfoService`、`ReviewAccessGuard` | `searchBorrowers`、`queryBorrower` | 不写表；申请、身份、风险数据全部经端口读取 |
| C04.2 人工结论 | `ManualReviewService`、`DecisionValidator` | `submitDecision`、`returnForSupplement`、`issueApprovalDecision` | 主写 `manual_assessment` |
| C04.3 审核记录 | `ReviewRecordService`、`ReviewHistoryMapper` | `queryReviewRecords`、`queryReviewRecordDetail` | 只读 `manual_assessment` |

### 1.2 本部件不负责

- 不写 `user_account`、`identity_profile`、`bank_card`（C01 主写）。
- 不写 `loan_application`、`application_materials`（C02 主写）；审批阶段变化一律通过 `C02.markReviewResult` 完成，C04 不直接执行 `UPDATE loan_application`。这条对应详细设计 §3.3.4“C04 不直接访问 C02 的 Mapper”。
- 不写 `risk_assessment`、`assessment_report`（C03 主写）；模型结果只读，人工审核不得修改分数、等级、原因码和报告。
- 不写 `loan_contract`、`electronic_signature`（C05 主写）；只在批准后调用 `C05.generateContract`。
- 不承担 C08 的监察与审计存储、C10 的流程编排。二者在 P0 不参与调用链（依据修改方案第 3 章）。

### 1.3 依赖的相邻部件端口

C04 通过端口调用其他部件，端口由对方实现，C04 只依赖接口签名。P0 阶段对方未交付时，用 `c04.borrower.dev` 下的本地适配器保证编译与联调。

| 端口（C04 定义） | 实现方 | 方法 | 失败语义 |
|---|---|---|---|
| `ReviewAccountPort` | C01 | `findAccount(accountId)` → 角色、账户状态 | 查不到返回 `null`，C04 按 `FORBIDDEN` 处理 |
| `IdentitySummaryPort` | C01 | `searchByNameOrIdNumber(realName, idNumber)`、`findByUserId(userId)` | 返回空集合表示无匹配；单查返回 `null` 表示无实名档案 |
| `ApplicationQueryPort` | C02 | `getApplication(applicationId)`、`getApplications(applicationIds)`、`searchApplications(userIds, pageNo, pageSize)` | 查不到返回 `null`；分页由 C02 完成 |
| `RiskResultQueryPort` | C03 | `findLatestValid(applicationId, applicationVersion)`、`explain(riskAssessmentId, role)` | **允许返回 `null`**（模型不可用），不返回默认等级 |

UC-11 起才需要的写入与事件端口（本版不定义，避免 UC-10 的实现被迫提供空方法）：

| 端口 | 实现方 | 方法 | 用途 |
|---|---|---|---|
| `ApplicationReviewPort` | C02 | `markReviewResult(applicationId, decision, expectedVersion, missingItems)` | 审批阶段版本条件更新 |
| `ContractCommandPort` | C05 | `generateContract(applicationId, approvalSnapshot)` | 批准后生成合同 |
| `LoanTimelinePort` | C08 | `queryTimeline(applicationId, reviewerId)` | 审核记录详情时间线 |

当前接口签名（与源码一致）：

```java
public interface ReviewAccountPort {
    ReviewAccount findAccount(String accountId);
}

public interface IdentitySummaryPort {
    List<BorrowerIdentity> searchByNameOrIdNumber(String realName, String idNumber);
    BorrowerIdentity findByUserId(String userId);
}

public interface ApplicationQueryPort {
    ReviewApplication getApplication(String applicationId);
    List<ReviewApplication> getApplications(Collection<String> applicationIds);
    PagedApplications searchApplications(Collection<String> userIds, int pageNo, int pageSize);
}

public interface RiskResultQueryPort {
    RiskResultView findLatestValid(String applicationId, int applicationVersion);
    RiskExplanation explain(String riskAssessmentId, String role);
}
```

`PagedApplications` 含 `total` 与 `records`，分页语义与数据库 `LIMIT/OFFSET` 一致；C04 不在内存里做全量切片。

### 1.4 与设计文档的对应关系

| 设计文档中的名字 | 本文的对外操作 | HTTP 路径 |
|---|---|---|
| 概要设计 M03-API-02 `submitReview` | `submitDecision`（批准/拒绝） | `POST /api/review/decisions` |
| 概要设计 M03-API-02 `submitReview`（补件分支） | `returnForSupplement` | `POST /api/review/supplements` |
| 概要设计 M03-API-03 `getReviewRecords` | `queryReviewRecords` | `POST /api/review/records/query` |
| 详细设计 `queryBorrower(applicationId)` | `queryBorrower` | `POST /api/review/borrowers/detail` |
| UC-10 顺序图“按姓名或证件号检索” | `searchBorrowers`（详细设计表 3-10 漏列，本文补上） | `POST /api/review/borrowers/search` |
| 详细设计 `issueApprovalDecision(applicationId)` | 内部操作，供 C05 取快照 | 不对外暴露 |
| 概要设计 M03-API-01 `getRiskData` | 不属于 C04；C04 只经 `RiskResultQueryPort` 读取 | 由 C03 提供 |

---

## 2 通用约定

### 2.1 请求格式

- 基础路径：`/api/review`
- 方法：沿用 C01 的约定，查询也使用 `POST`，避免查询条件进入 URL
- Content-Type：`application/json; charset=UTF-8`
- 时间格式：ISO-8601 UTC，例如 `2026-11-21T05:30:00Z`
- 枚举值：Java 枚举名称，区分大小写
- 金额：JSON 数字，保留两位小数；服务端用 `BigDecimal` 计算与比较，不使用浮点数
- 标识：统一为 36 位 UUID 字符串，与 C01 一致；不接受自增整数作为外部标识
- 期限：`loanTerm` 单位为**月**；若 C02 改为按天，必须同步改本契约与前端文案，不允许两处各写一个单位
- `null` 表示无值；列表无数据返回空数组，不返回 `null`

### 2.2 身份参数

P0 阶段 C01 的登录结果没有会话 Token，因此所有接口在请求体中携带 `reviewerId`。这是**临时约定**，与 C01 查询银行卡接口的妥协方式一致。

约束：

- `reviewerId` 只用于识别调用者，**不能代替角色校验**。`ReviewAccessGuard` 必须通过 `ReviewAccountPort` 读取真实角色，角色不是 `REVIEWER` 一律拒绝。
- 接入会话或网关后，`reviewerId` 改由服务端从 Token 注入，前端删除该字段，接口其余部分不变。
- 客户端传入的 `decision`、`reviewerId`、`concludedAt`、`modelResultUsed` 中，**只有 `decision` 是业务输入**；审核员身份、处理时间、模型是否可用均由服务端生成，不接受前端伪造（对应详细设计 §3.5.4）。

### 2.3 HTTP 状态建议

| HTTP 状态 | 使用场景 |
|---|---|
| `200 OK` | 请求已被业务正常处理，响应体中的业务状态可能成功也可能失败 |
| `400 Bad Request` | JSON 格式错误、字段类型错误 |
| `500 Internal Server Error` | 未处理的基础设施故障 |

与 C01 一致：业务失败（无权限、版本冲突、重复审批）仍返回 `200`，由响应中的 `status` 表达，前端必须检查状态字段。P0 不使用 `401/403`；引入会话后，缺失或过期 Token 改为 `401`。

### 2.4 分页

| 字段 | 规则 |
|---|---|
| `pageNo` | 从 1 开始，缺省 1，小于 1 按 1 处理 |
| `pageSize` | 缺省 20，最大 100，超过按 100 处理 |
| 排序 | 后端固定排序，前端不可指定；审核记录按 `concluded_at DESC, manual_assessment_id DESC` |
| 响应 | `total`、`pageNo`、`pageSize`、`records`；空结果为 `records: []` |

### 2.5 版本与幂等

- 审批以 `expectedVersion`（C02 的申请版本）为条件。版本不一致返回 `VERSION_CONFLICT`，前端提示刷新后重新确认，不允许“以最新版本覆盖提交”。
- 同一申请版本最多一条人工结论，由 `UNIQUE(application_id, application_version)` 保证；并发重复提交时后者返回 `ALREADY_REVIEWED`。
- 退回补件同样是一条人工结论，同样占用该申请版本的唯一位置。贷款人补件后 C02 生成新版本，才允许产生新的审核记录。
- 合同生成失败不撤销审批结论，也不允许重复审批；恢复入口只重试 `generateContract`。

### 2.6 当前重要限制

- UC-02 当前没有返回会话 Token，`reviewerId` 可被伪造，P0 只能在演示环境使用。
- 审核员身份**暂时由配置决定**：C01 的 `Account` 没有角色字段，登录快照固定为 `BORROWER`。本地由 `c04.review.reviewer-usernames` 把指定用户名视为 `REVIEWER`，`DevReviewAccountAdapter` 据此回答 `ReviewAccountPort`。接入账户角色后删除该适配器，C04 其余代码不变。
- C03 的 `evaluateRisk` 尚未实现，`findLatestValid` 在 P0 大概率返回 `null`。C04 必须按“模型结果可用/不可用”两种分支都能完成审批（依据修改方案附录 A.3）。
- C02、C05 没有代码，`ApplicationQueryPort`、`ContractCommandPort` 在 P0 只能是占位实现，事务边界只在同一数据源内成立。
- UC-10 的三类数据目前来自 `c04.borrower.dev` 的固定演示数据（u-1001～u-1003、app-1001～app-1003），账号名校验仍使用真实注册账户；因此“登录注册的借款人”不会出现在检索结果里，直到 C02 交付。
- 检索列表逐行读取模型结果（N+1）。C03 提供批量查询后改为一次读取，接口不变。

---

## 3 枚举与状态

### 3.1 `ReviewDecision`（人工结论）

| 值 | 含义 | 写入 `manual_assessment.decision` | 传给 C02 的审批阶段 |
|---|---|---|---|
| `APPROVED` | 批准 | 是 | `已通过` |
| `REJECTED` | 拒绝 | 是 | `已拒绝` |
| `RETURNED_FOR_SUPPLEMENT` | 退回补件，不形成拒绝 | 是 | `待补件` |

校验规则：

- `/api/review/decisions` 只接受 `APPROVED`、`REJECTED`；传 `RETURNED_FOR_SUPPLEMENT` 返回 `INVALID_INPUT`。
- `/api/review/supplements` 只产生 `RETURNED_FOR_SUPPLEMENT`，不接受客户端指定结论。
- 退回补件**不得**写成 `REJECTED`（详细设计 §3.3.4、表 3-10）。

### 3.2 申请审批阶段映射

C04 不定义申请状态，只通过端口传语义。下表同时给出 C02 的库内取值（中文枚举）与本文 JSON 使用的代码，两套值由 C02 的适配层转换，前端只认代码：

| C04 传入 | C02 落库（中文枚举） | JSON 代码 | 是否终态 |
|---|---|---|---|
| —（未审批） | `待审核` | `PENDING_REVIEW` | 否 |
| —（审核中） | `审核中` | `UNDER_REVIEW` | 否 |
| `APPROVED` | `已通过` | `APPROVED` | 是（后续由 C05/C06 推进，不在本字段） |
| `REJECTED` | `已拒绝` | `REJECTED` | 是 |
| `RETURNED_FOR_SUPPLEMENT` | `待补件`（原 ER 无此值，属设计补充） | `PENDING_SUPPLEMENT` | 否 |

### 3.3 审批结果状态 `SubmitDecisionStatus`

| 值 | 含义 | 前端处理 |
|---|---|---|
| `SUCCESS` | 结论已保存 | 按 `decision` 与 `contractStatus` 展示结果 |
| `INVALID_INPUT` | 缺少申请、结论或意见为空/超长 | 标出字段，要求补齐 |
| `APPLICATION_NOT_FOUND` | 申请不存在或已被删除 | 返回列表刷新 |
| `FORBIDDEN` | 非审核员、账户不可用或无该申请处理范围 | 提示无权限，回到登录页 |
| `VERSION_CONFLICT` | `expectedVersion` 与当前申请版本不一致 | 强制刷新后重新确认，禁止直接重提 |
| `ALREADY_REVIEWED` | 该申请版本已有有效人工结论 | 刷新，展示已有结论 |
| `RISK_RESULT_REQUIRED` | 配置要求必须存在有效模型结果，但当前没有 | 展示模型不可用原因，按流程处理 |
| `CONTRACT_GENERATION_FAILED` | **不返回**：审批成功但合同生成失败，见 5.1 的 `contractStatus` |

### 3.4 退回补件状态 `ReturnForSupplementStatus`

| 值 | 含义 | 前端处理 |
|---|---|---|
| `SUCCESS` | 补件任务已建立，申请进入待补件 | 展示缺失项清单 |
| `INVALID_INPUT` | 缺失项清单为空、申请或版本为空 | 要求至少填写一项缺失材料 |
| `APPLICATION_NOT_FOUND` | 申请不存在 | 返回列表 |
| `FORBIDDEN` | 无审核权限或不在处理范围 | 提示无权限 |
| `VERSION_CONFLICT` | 版本已变化 | 刷新后重新判断 |
| `ALREADY_REVIEWED` | 该版本已有结论 | 刷新，展示已有结论 |

### 3.5 查询类状态

| 状态 | 适用接口 | 含义 |
|---|---|---|
| `SUCCESS` | 全部查询 | 查询完成，包括结果为空 |
| `INVALID_INPUT` | 全部查询 | 条件为空或格式不合法 |
| `FORBIDDEN` | 全部查询 | 非审核员或无查询权限 |
| `APPLICATION_NOT_FOUND` | 借款人详情 | 申请不存在 |
| `NOT_FOUND` | 审核记录详情 | 记录不存在 |

---

## 4 UC-10 查询贷款人信息

### 4.1 按姓名或证件号检索

`POST /api/review/borrowers/search`

请求体：

```json
{
  "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
  "realName": "张三",
  "idNumber": "110101199001011234",
  "pageNo": 1,
  "pageSize": 20
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `reviewerId` | string | 是 | 审核员账户标识，P0 由前端传入，见 §2.2 |
| `realName` | string | 条件必填 | 姓名，模糊匹配；与 `idNumber` 至少填一个 |
| `idNumber` | string | 条件必填 | 完整证件号，精确匹配；必须为 18 位（17 位数字 + 数字或 `X`），否则 `INVALID_INPUT`；两者都填时取“与” |
| `pageNo` | int | 否 | 缺省 1 |
| `pageSize` | int | 否 | 缺省 20，最大 100 |

成功响应：

```json
{
  "status": "SUCCESS",
  "total": 1,
  "pageNo": 1,
  "pageSize": 20,
  "records": [
    {
      "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
      "applicationVersion": 3,
      "maskedRealName": "张*",
      "maskedIdNumber": "1101**********1234",
      "loanAmount": 50000.00,
      "loanTerm": 12,
      "loanPurpose": "装修",
      "applicationStatus": "PENDING_REVIEW",
      "submittedAt": "2026-11-20T02:10:00Z",
      "riskLevel": "MEDIUM"
    }
  ]
}
```

约定：

- **按申请展开**：一名贷款人可能有多笔申请，列表一行对应一笔申请，`applicationId` 即后续 `queryBorrower` 的入口。这样避免前端再做一次“贷款人→申请”的二级选择。
- `riskLevel` 可为 `null`（模型不可用），前端不得据此隐藏该行。
- 检索由 C01 的实名档案命中，C04 只在这些 `userId` 范围内取申请，不使用客户端传入的用户标识。P0 不实现“审核员分派”，所有审核员可见全部申请；若将来引入分派，在此处按 C02 的分派字段过滤。

状态说明：

| `status` | 前端处理 |
|---|---|
| `SUCCESS` | 渲染列表；`records` 为空显示空状态并提示调整条件 |
| `INVALID_INPUT` | 提示至少输入姓名或完整证件号 |
| `FORBIDDEN` | 提示无查询权限并回到登录页 |

### 4.2 查看借款人审核视图

`POST /api/review/borrowers/detail`

请求体：

```json
{
  "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
  "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc"
}
```

成功响应：

```json
{
  "status": "SUCCESS",
  "application": {
    "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
    "applicationVersion": 3,
    "applicationStatus": "PENDING_REVIEW",
    "loanAmount": 50000.00,
    "loanTerm": 12,
    "loanPurpose": "装修",
    "submittedAt": "2026-11-20T02:10:00Z"
  },
  "borrower": {
    "userId": "c7a1e3f0-2b4d-4c6e-8f90-1234567890ab",
    "maskedRealName": "张*",
    "maskedIdNumber": "1101**********1234",
    "maskedPhone": "138****8000",
    "realNameStatus": "VERIFIED"
  },
  "materials": [
    {
      "materialType": "INCOME_PROOF",
      "summary": "近 6 个月工资流水",
      "submittedAt": "2026-11-20T02:05:00Z"
    }
  ],
  "risk": {
    "available": true,
    "riskAssessmentId": "a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d",
    "riskLevel": "MEDIUM",
    "score": 68,
    "reasonCodes": ["DEBT_RATIO_HIGH"],
    "explanation": "负债收入比偏高，建议人工复核",
    "modelVersion": "mock-v1",
    "assessedAt": "2026-11-20T02:20:00Z"
  },
  "riskRequired": false,
  "progress": [
    { "stage": "SUBMITTED", "status": "CONFIRMED", "updatedAt": "2026-11-20T02:10:00Z" },
    { "stage": "RISK_ASSESSED", "status": "CONFIRMED", "updatedAt": "2026-11-20T02:20:00Z" }
  ]
}
```

模型不可用时（**这是合法成功响应，不是错误**）：

```json
{
  "status": "SUCCESS",
  "application": {
    "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
    "applicationVersion": 3,
    "applicationStatus": "PENDING_REVIEW",
    "loanAmount": 50000.00,
    "loanTerm": 12,
    "loanPurpose": "装修",
    "submittedAt": "2026-11-20T02:10:00Z"
  },
  "borrower": {
    "userId": "c7a1e3f0-2b4d-4c6e-8f90-1234567890ab",
    "maskedRealName": "张*",
    "maskedIdNumber": "1101**********1234",
    "maskedPhone": "138****8000",
    "realNameStatus": "VERIFIED"
  },
  "materials": [],
  "risk": {
    "available": false,
    "unavailableReason": "RISK_RESULT_UNAVAILABLE",
    "modelVersion": null
  },
  "riskModelRequired": false,
  "progress": []
}
```

`unavailableReason` 当前由 C04 填 `RISK_RESULT_UNAVAILABLE`；C03 接入后若能把超时、无数据等原因透出，按 `MODEL_TIMEOUT`、`NO_VALID_RESULT` 等更具体的代码返回，字段名不变。

字段与拒绝条件：

| 字段 | 来源 | 说明 |
|---|---|---|
| `application.*` | `ApplicationQueryPort.getApplication` | `applicationVersion` 是后续审批必须回传的版本 |
| `borrower.*` | `IdentitySummaryPort.findByUserId` | 默认全部掩码，见 §10.2 |
| `materials[]` | `ApplicationQueryPort` | 只给类型与摘要，不给文件正文 |
| `risk.available` | `RiskResultQueryPort` | `false` 时不返回 `riskLevel`/`score`/`explanation`，不得补默认值 |
| `riskRequired` | 配置 `risk.model.required` | 前端据此决定是否允许提交审批，见 5.1 |
| `progress[]` | `ApplicationQueryPort` 或 `LoanTimelinePort` | 只读展示，不由 C04 计算 |

拒绝条件：

- `applicationId` 为空 → `INVALID_INPUT`
- 申请不存在 → `APPLICATION_NOT_FOUND`
- 非审核员，或申请不在其处理范围（`ReviewAccessGuard` 拒绝） → `FORBIDDEN`
- 查看行为记入审计；审计写失败不影响返回

### 4.3 脱敏与字段权限

P0 只返回掩码字段，**不提供**查看完整证件号、完整手机号或完整银行卡号的接口。详细设计 UC-10 第 97～104 行的“字段级授权展示”标为 P1，届时另加 `POST /api/review/borrowers/sensitive-field` 并单独鉴权与审计，不得用前端掩码反推。

---

## 5 UC-11 待审核贷款人工审批

### 5.1 提交批准或拒绝

`POST /api/review/decisions`

请求体：

```json
{
  "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
  "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "expectedVersion": 3,
  "decision": "APPROVED",
  "opinion": "材料齐全，负债率偏高但可覆盖，同意按申请额度和期限放款。",
  "viewedAssessmentId": "a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `reviewerId` | string | 是 | 审核员账户标识 |
| `applicationId` | string | 是 | 申请标识 |
| `expectedVersion` | int | 是 | 审核员看到的申请版本，必须与当前版本一致 |
| `decision` | enum | 是 | `APPROVED` 或 `REJECTED` |
| `opinion` | string | 是 | 人工意见，去空白后非空，长度 ≤ 500 |
| `viewedAssessmentId` | string | 否 | 审核员查看过的模型评估标识，仅用于留痕，不阻断提交 |

`modelResultUsed` **不在请求中**：由服务端根据“当前申请版本是否存在有效模型结果”生成，客户端传入一律忽略。这条与详细设计 §3.5.4“审核员ID和处理时间须由后端验证或生成”同源。

成功响应：

```json
{
  "status": "SUCCESS",
  "manualAssessmentId": "5e6f7a8b-9c0d-4e1f-8a2b-3c4d5e6f7a8b",
  "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "applicationVersion": 3,
  "decision": "APPROVED",
  "modelResultUsed": true,
  "concludedAt": "2026-11-21T05:30:00Z",
  "applicationStatus": "APPROVED",
  "contractStatus": "GENERATED",
  "contractId": "b9c8d7e6-f5a4-4b3c-2d1e-0f9a8b7c6d5e"
}
```

`contractStatus` 取值：

| 值 | 含义 | 前端处理 |
|---|---|---|
| `NOT_REQUIRED` | 拒绝，不需生成合同 | 展示拒绝结论 |
| `GENERATED` | 合同已生成 | 展示“已通过”，提示等待用户签约 |
| `GENERATION_FAILED` | 审批已通过，合同生成失败 | 展示“审批已通过，合同待重试生成”，**不要**让审核员重新审批 |

拒绝响应示例（意见为空）：

```json
{
  "status": "INVALID_INPUT",
  "manualAssessmentId": null,
  "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "applicationVersion": 3,
  "decision": null,
  "modelResultUsed": false,
  "concludedAt": null,
  "applicationStatus": null,
  "contractStatus": null,
  "contractId": null
}
```

状态说明：

| `status` | 含义 | 前端处理 |
|---|---|---|
| `SUCCESS` | 结论已提交并生效 | 按 `contractStatus` 展示 |
| `INVALID_INPUT` | 申请、结论、版本缺失，或意见为空/超长 | 标出字段 |
| `APPLICATION_NOT_FOUND` | 申请不存在 | 返回列表 |
| `FORBIDDEN` | 非审核员或不在处理范围 | 提示无权限 |
| `VERSION_CONFLICT` | 申请版本已变化 | 强制刷新并让审核员重新确认，**不保留**旧提交 |
| `ALREADY_REVIEWED` | 该版本已有结论 | 刷新展示已有结论 |
| `RISK_RESULT_REQUIRED` | `risk.model.required=true` 且无有效模型结果 | 提示“当前配置要求模型结论”，按流程处理 |

### 5.2 退回补件

`POST /api/review/supplements`

请求体：

```json
{
  "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
  "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "expectedVersion": 3,
  "missingItems": ["近 6 个月银行流水", "收入证明原件"],
  "opinion": "流水缺失，无法判断还款能力。"
}
```

成功响应：

```json
{
  "status": "SUCCESS",
  "manualAssessmentId": "6f7a8b9c-0d1e-4f2a-9b3c-4d5e6f7a8b9c",
  "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "applicationVersion": 3,
  "decision": "RETURNED_FOR_SUPPLEMENT",
  "missingItems": ["近 6 个月银行流水", "收入证明原件"],
  "concludedAt": "2026-11-21T05:35:00Z",
  "applicationStatus": "PENDING_SUPPLEMENT"
}
```

约束：

- `missingItems` 去重后至少 1 项，单项长度 ≤ 100，最多 20 项；为空返回 `INVALID_INPUT`。
- `opinion` 非空，≤ 500；它与缺失项一起构成补件要求。
- 退回补件**不生成合同**，`contractStatus` 固定为 `NOT_REQUIRED`，响应中不返回该字段。
- 补件任务的状态由 C02 维护（`待补件` 是 C02 的审批阶段，不是 C04 的任务表）；C04 只保存不可变的结论与缺失项快照，避免两处各存一份任务状态。

### 5.3 批准方案快照（内部）

`issueApprovalDecision(applicationId)` 不对外暴露，只由 C05 在 `generateContract` 内部调用，用于取得不可变快照。C05 不得读取 `manual_assessment` 表。

快照内容：

```json
{
  "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
  "applicationVersion": 3,
  "manualAssessmentId": "5e6f7a8b-9c0d-4e1f-8a2b-3c4d5e6f7a8b",
  "decision": "APPROVED",
  "approvedAmount": 50000.00,
  "approvedTerm": 12,
  "riskLevel": "MEDIUM",
  "decidedAt": "2026-11-21T05:30:00Z"
}
```

拒绝条件：没有有效 `APPROVED` 结论、结论属于旧版本、或快照字段缺失时返回“未通过”，C05 必须拒绝生成合同（对应表 3-10“未通过则拒绝”）。

### 5.4 审批事务与合同生成

严格按修改方案附录 A.3，**不包含** `require effectiveRiskResult` 硬闸门：

```text
begin local transaction
  current = C02.getApplication(applicationId)
  require reviewerAccess && opinionNotBlank
  require current.version == expectedVersion
  require current.status is reviewable (待审核 / 审核中)
  risk = optional(RiskResultQueryPort.findLatestValid(applicationId, current.version))
  if risk == null:
      require config.risk.model.required == false
  insert manual_assessment (unique applicationId+version)
      modelResultUsed = (risk != null)
  C02.markReviewResult(applicationId, decision, expectedVersion, missingItems)
  require updatedRows == 1
commit
publish ManualDecisionMade                      // P2 才接入 C08/C10，P0 允许为空实现
if decision == APPROVED:
    C05.generateContract(applicationId, snapshot)
    on failure: 更新 contract_status = GENERATION_FAILED，保留已批准事实
```

要点：

- 模型调用与结果读取在业务事务之外完成；失败只记录为“不可用”，不写 `risk_assessment`，也不改申请状态。
- `manual_assessment` 与 `loan_application` 的更新在**同一本地事务**内提交（对应表 3-25）。任一步失败整体回滚，`updatedRows != 1` 视为版本冲突。
- 合同生成在事务提交之后调用；失败时只更新 `contract_status`，**不**回滚审批结论，也**不**让审核员重新审批。
- 重试只重跑 `generateContract`，以 `manual_assessment_id` 为幂等键；C05 重复生成时返回既有 `contractId`。

---

## 6 UC-12 查询审核记录

### 6.1 分页查询审核记录

`POST /api/review/records/query`

请求体：

```json
{
  "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
  "applicationId": "",
  "decision": "APPROVED",
  "from": "2026-11-01T00:00:00Z",
  "to": "2026-11-21T23:59:59Z",
  "pageNo": 1,
  "pageSize": 20
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `reviewerId` | string | 是 | 调用者，用于鉴权 |
| `applicationId` | string | 否 | 精确匹配；空串按不筛选处理 |
| `decision` | enum | 否 | `APPROVED` / `REJECTED` / `RETURNED_FOR_SUPPLEMENT` |
| `from` / `to` | string | 否 | `concluded_at` 的闭区间；只给一端也合法 |
| `pageNo` / `pageSize` | int | 否 | 见 §2.4 |

成功响应：

```json
{
  "status": "SUCCESS",
  "total": 2,
  "pageNo": 1,
  "pageSize": 20,
  "records": [
    {
      "manualAssessmentId": "5e6f7a8b-9c0d-4e1f-8a2b-3c4d5e6f7a8b",
      "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
      "applicationVersion": 3,
      "maskedRealName": "张*",
      "loanAmount": 50000.00,
      "loanTerm": 12,
      "decision": "APPROVED",
      "modelResultUsed": true,
      "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
      "concludedAt": "2026-11-21T05:30:00Z",
      "contractStatus": "GENERATED"
    },
    {
      "manualAssessmentId": "6f7a8b9c-0d1e-4f2a-9b3c-4d5e6f7a8b9c",
      "applicationId": "8c6e2d10-3a5b-4c7d-9e1f-2a3b4c5d6e7f",
      "applicationVersion": 1,
      "maskedRealName": "李*",
      "loanAmount": 20000.00,
      "loanTerm": 6,
      "decision": "RETURNED_FOR_SUPPLEMENT",
      "modelResultUsed": false,
      "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
      "concludedAt": "2026-11-20T09:12:00Z",
      "contractStatus": "NOT_REQUIRED"
    }
  ]
}
```

约定：

- “申请号”目前用 `applicationId` 实现：C02 的 ER 没有业务申请号字段。若 C02 后续补 `application_no`，本接口增加同名可选字段，`applicationId` 保留。
- `maskedRealName`、`loanAmount`、`loanTerm` 来自 C02/C01，查询时按 `applicationId` 批量取，禁止在 C04 里 JOIN 他人表（见 §8.4）。
- 查询条件不合法只返回 `INVALID_INPUT`，不返回部分结果。

### 6.2 审核记录详情

`POST /api/review/records/detail`

请求体：

```json
{
  "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
  "manualAssessmentId": "5e6f7a8b-9c0d-4e1f-8a2b-3c4d5e6f7a8b"
}
```

成功响应：

```json
{
  "status": "SUCCESS",
  "record": {
    "manualAssessmentId": "5e6f7a8b-9c0d-4e1f-8a2b-3c4d5e6f7a8b",
    "applicationId": "9d7f34f8-74cf-4cc4-a05c-a40a0d66c3cc",
    "applicationVersion": 3,
    "decision": "APPROVED",
    "opinion": "材料齐全，负债率偏高但可覆盖，同意按申请额度和期限放款。",
    "modelResultUsed": true,
    "riskAssessmentId": "a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d",
    "reviewerId": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
    "concludedAt": "2026-11-21T05:30:00Z",
    "applicationStatus": "APPROVED",
    "contractStatus": "GENERATED",
    "contractId": "b9c8d7e6-f5a4-4b3c-2d1e-0f9a8b7c6d5e"
  },
  "timeline": [
    {
      "event": "MANUAL_DECISION_MADE",
      "operator": "4b1f0c62-7d2a-4e5f-9c3b-1a2d3e4f5a6b",
      "occurredAt": "2026-11-21T05:30:00Z",
      "detail": "APPROVED"
    }
  ]
}
```

约定：

- `timeline` 来自 `LoanTimelinePort`；P0 返回空数组，前端隐藏该区块，不视为错误。
- 详情只读，不提供修改、撤回或删除接口；结论修订只能由新的申请版本产生新记录。
- 非审核员 → `FORBIDDEN`；记录存在但不在授权范围 → `FORBIDDEN`；记录不存在 → `NOT_FOUND`。先按主键读取，再判归属，避免把“无权查看”写成“不存在”而导致排查困难。

### 6.3 导出（P1，接口预留）

`POST /api/review/records/export`

P0 不实现。契约预留：同一筛选条件 + 独立导出权限 + 只发布完整脱敏文件。未获授权返回 `FORBIDDEN`，不生成部分文件；导出行为审计为必需项。在此之前前端不得提供导出按钮。

---

## 7 前端调用顺序

```text
审核员登录（C01 UC-02，requestedRole=REVIEWER）
  ↓
1. POST /api/review/borrowers/search     检索或直接进入待审核列表
2. POST /api/review/borrowers/detail     取申请、借款人、材料、模型解释、进度
3. POST /api/review/decisions            批准/拒绝（或走 supplements 退回补件）
4. POST /api/review/records/query        查询历史
5. POST /api/review/records/detail       查看单笔完整链路
```

约束：

- 第 3 步必须回传第 2 步拿到的 `applicationVersion`；版本冲突时回到第 2 步重新读取，不能自动重试。
- `risk.available=false` 时仍允许第 3 步（除非 `risk.model.required=true`）；页面必须显示“模型结果不可用”及原因。
- 任一接口先判断 `status`，再使用业务字段；不能只看 HTTP 200。

---

## 8 数据库接口

C04 只建、只写一张业务表；`review_access_log` 为可选审计表。DDL 以 MySQL 8.0 / InnoDB 为例（详细设计 §2.1）。

### 8.1 `manual_assessment` 人工评估

对应概要设计表 6-15，并补齐详细设计 §3.5.4 与表 3-28 要求但原 ER 缺失的字段。

```sql
CREATE TABLE manual_assessment (
    manual_assessment_id  VARCHAR(36)  NOT NULL,
    application_id        VARCHAR(36)  NOT NULL,
    application_version   INT          NOT NULL,
    user_id               VARCHAR(36)  NOT NULL,
    reviewer_id           VARCHAR(36)  NOT NULL,
    risk_assessment_id    VARCHAR(36)  NULL,
    model_result_used     TINYINT(1)   NOT NULL DEFAULT 0,
    decision              VARCHAR(30)  NOT NULL,
    assessment_opinion    VARCHAR(500) NOT NULL,
    missing_items_json    TEXT         NULL,
    approved_amount       DECIMAL(18,2) NULL,
    approved_term         INT          NULL,
    approved_terms_json   TEXT         NULL,
    concluded_at          DATETIME(3)  NOT NULL,
    contract_status       VARCHAR(20)  NOT NULL DEFAULT 'NOT_REQUIRED',
    contract_id           VARCHAR(36)  NULL,
    created_at            DATETIME(3)  NOT NULL,
    PRIMARY KEY (manual_assessment_id),
    CONSTRAINT uq_manual_assessment_version
        UNIQUE (application_id, application_version),
    CONSTRAINT chk_manual_assessment_decision
        CHECK (decision IN ('APPROVED', 'REJECTED', 'RETURNED_FOR_SUPPLEMENT')),
    CONSTRAINT chk_manual_assessment_contract_status
        CHECK (contract_status IN ('NOT_REQUIRED', 'PENDING', 'GENERATED', 'GENERATION_FAILED'))
);

CREATE INDEX idx_manual_assessment_application
    ON manual_assessment (application_id);

CREATE INDEX idx_manual_assessment_reviewer_time
    ON manual_assessment (reviewer_id, concluded_at);

CREATE INDEX idx_manual_assessment_decision_time
    ON manual_assessment (decision, concluded_at);
```

字段对应关系：

| 概要设计表 6-15 字段 | 本文列 | 说明 |
|---|---|---|
| 人工评估ID | `manual_assessment_id` | 主键，UUID |
| 模型评估ID | `risk_assessment_id` | 可空；模型不可用时为 `null` |
| 申请ID | `application_id` | 由 C02 提供 |
| 用户ID | `user_id` | 被评估的贷款人 |
| 评估结果 | `decision` | 在“通过/拒绝”外增加 `RETURNED_FOR_SUPPLEMENT` |
| 评估意见 | `assessment_opinion` | 非空，≤ 500 |
| 评估时间 | `concluded_at` | 服务端生成，UTC |

补充字段的理由：

| 列 | 依据 |
|---|---|
| `application_version` | 表 3-28“业务版本与幂等”；审批必须绑定申请版本，唯一约束防止同一版本重复审批 |
| `reviewer_id` | §3.5.4“审核员ID…须由后端验证或生成”；原 ER 没有审核人列，无法查“谁审的” |
| `model_result_used` | 修改方案 A.3；模型不可用时审批仍可提交，必须留痕 |
| `missing_items_json` | UC-11 退回补件的缺失项快照，JSON 数组；非补件时为 `null` |
| `approved_amount` / `approved_term` / `approved_terms_json` | §3.5.4“批准方案包含批准额度、期限、费用及还款安排的快照”；费用与还款安排规则未定，暂存 JSON 可空 |
| `contract_status` / `contract_id` | §3.5.2“合同生成失败保留已批准事实，恢复时只重试生成合同”；没有这两列无法判断是否需要重试 |

不可变约束：

- 结论字段（`decision`、`assessment_opinion`、`missing_items_json`、`approved_*`、`concluded_at`、`reviewer_id`、`model_result_used`）**只允许 INSERT，不允许 UPDATE**。
- 唯一允许的后续更新是 `contract_status`、`contract_id` 两列，且只能由合同生成/重试流程写入。
- `contract_status` 的 `PENDING` 只在同步调用改为异步生成时使用；P0 同步调用下不会出现该值，保留它只为避免将来加一列。
- 任何结论修订都以新申请版本追加新行，不覆盖历史。这与表 3-10“重复审批时拒绝”、§3.5.4“历史修订以追加记录表示”一致。

### 8.2 `review_access_log` 查询与导出审计（可选，P1）

P0 可并入 C11 的统一审计，不单独建表。若 C11 不提供，按下列结构补充：

```sql
CREATE TABLE review_access_log (
    access_log_id       VARCHAR(36) NOT NULL,
    reviewer_id         VARCHAR(36) NOT NULL,
    action              VARCHAR(20) NOT NULL,
    application_id      VARCHAR(36) NULL,
    manual_assessment_id VARCHAR(36) NULL,
    condition_summary   VARCHAR(500) NULL,
    result              VARCHAR(20) NOT NULL,
    occurred_at         DATETIME(3) NOT NULL,
    PRIMARY KEY (access_log_id),
    CONSTRAINT chk_review_access_action
        CHECK (action IN ('SEARCH', 'DETAIL', 'RECORD_QUERY', 'RECORD_DETAIL', 'EXPORT')),
    CONSTRAINT chk_review_access_result
        CHECK (result IN ('ALLOWED', 'FORBIDDEN'))
);

CREATE INDEX idx_review_access_reviewer_time
    ON review_access_log (reviewer_id, occurred_at);
```

审计只追加，不记录完整证件号、完整卡号或意见全文之外的敏感内容。

### 8.3 SQL 操作清单

```sql
-- 插入人工结论（审批事务内）
INSERT INTO manual_assessment (
    manual_assessment_id, application_id, application_version, user_id,
    reviewer_id, risk_assessment_id, model_result_used, decision,
    assessment_opinion, missing_items_json, approved_amount, approved_term,
    approved_terms_json, concluded_at, contract_status, contract_id, created_at
) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'NOT_REQUIRED', NULL, ?);

-- 判断该申请版本是否已有结论（也可直接依赖唯一约束捕获重复）
SELECT manual_assessment_id, decision, concluded_at
FROM manual_assessment
WHERE application_id = ? AND application_version = ?;

-- 查询当前申请版本的最新结论（用于“是否已审核”展示）
SELECT *
FROM manual_assessment
WHERE application_id = ?
ORDER BY application_version DESC, concluded_at DESC
LIMIT 1;

-- 审核记录分页（条件拼接按 MyBatis 动态 SQL，参数化）
SELECT manual_assessment_id, application_id, application_version, user_id,
       reviewer_id, decision, model_result_used, concluded_at, contract_status
FROM manual_assessment
WHERE concluded_at >= ?
  AND concluded_at <= ?
  AND (? IS NULL OR decision = ?)
  AND (? IS NULL OR application_id = ?)
ORDER BY concluded_at DESC, manual_assessment_id DESC
LIMIT ? OFFSET ?;

SELECT COUNT(*)
FROM manual_assessment
WHERE concluded_at >= ?
  AND concluded_at <= ?
  AND (? IS NULL OR decision = ?)
  AND (? IS NULL OR application_id = ?);

-- 记录详情
SELECT *
FROM manual_assessment
WHERE manual_assessment_id = ?;

-- 合同生成结果回写（只改这两列）
UPDATE manual_assessment
SET contract_status = ?, contract_id = ?
WHERE manual_assessment_id = ?;
```

### 8.4 不 JOIN 他人表

`manual_assessment` 只有 `application_id`、`user_id`，没有申请人姓名、金额、期限的冗余列。列表与详情的展示字段通过端口获取：

- 检索：先由 `IdentitySummaryPort.searchByNameOrIdNumber` 命中用户，再调用 `ApplicationQueryPort.searchApplications(userIds, pageNo, pageSize)` 取当页申请，分页与总数都由 C02 给出；
- 详情：`ApplicationQueryPort.getApplication` 一次取齐申请、材料与进度，`IdentitySummaryPort.findByUserId` 取掩码所需的身份字段。

UC-10 阶段 C04 不读 `manual_assessment`，所以列表没有“是否已审核”列；UC-12 才需要按 `application_id` 反查人工结论。

禁止写成 `SELECT ... FROM manual_assessment m JOIN loan_application a ON ...`：那会让 C04 依赖 C02 的表结构，C02 改字段时 C04 一起坏。若分页性能无法接受，由 C02 以**只读视图**方式提供（如 `v_review_application`），视图定义归 C02 所有，C04 只 SELECT，且必须写进接口文档。

---

## 9 事务与跨表一致性

### 9.1 审批提交事务

同一本地事务内：

1. 校验审核员角色与处理范围（`ReviewAccountPort`，只读，可放在事务外）。
2. `getApplication` 取当前版本与状态。
3. 校验 `expectedVersion`、意见非空、状态可审。
4. 读取模型结果（可选，允许为空）。
5. `INSERT manual_assessment`；唯一约束冲突即视为 `ALREADY_REVIEWED`。
6. `C02.markReviewResult(...)`；`updatedRows != 1` 视为 `VERSION_CONFLICT`。
7. 提交。

任一步失败整体回滚，`manual_assessment` 不留下半条记录。

### 9.2 退回补件事务

与 9.1 同构，区别是 `decision=RETURNED_FOR_SUPPLEMENT`、必须带 `missingItems`、不生成合同、`contract_status='NOT_REQUIRED'`。C02 在同一事务内把申请置为`待补件`。

### 9.3 合同生成恢复

- 事务提交后调用 `C05.generateContract`。
- 成功：`contract_status='GENERATED'`，写 `contract_id`。
- 失败：`contract_status='GENERATION_FAILED'`，**保留** `APPROVED` 事实。
- 恢复入口只按 `manual_assessment_id` 重试生成，不重新走审批，不产生新的 `manual_assessment`。
- C05 必须按 `applicationId + applicationVersion` 幂等：重复调用返回既有合同。

### 9.4 并发控制

| 场景 | 控制手段 |
|---|---|
| 两个审核员同时提交同一版本 | `UNIQUE(application_id, application_version)`，后到者 `ALREADY_REVIEWED` |
| 审核期间贷款人补件，版本变化 | `expectedVersion` 条件更新，`updatedRows=0` → `VERSION_CONFLICT` |
| 同一审批重复提交（前端重试） | 唯一约束兜底，返回既有结论；不产生第二条记录 |
| 合同重复生成 | C05 按申请版本幂等，C04 只回写同一行 |

---

## 10 权限与审计

### 10.1 `ReviewAccessGuard` 规则

| 检查 | 规则 | 不通过 |
|---|---|---|
| 调用者存在 | `ReviewAccountPort.findAccount(reviewerId) != null` | `FORBIDDEN` |
| 角色 | `role == REVIEWER` | `FORBIDDEN` |
| 账户状态 | 可用（未被禁用） | `FORBIDDEN` |
| 申请存在 | `getApplication != null` | `APPLICATION_NOT_FOUND` |
| 申请可审 | 状态为`待审核`/`审核中`，且版本匹配 | `VERSION_CONFLICT` 或 `ALREADY_REVIEWED` |

P0 不实现“审核员只能处理分配给自己的申请”：ER 没有分派字段。若需要，由 C02 增加 `assigned_reviewer_id` 后在本表扩展一行规则。

### 10.2 脱敏矩阵

| 字段 | 默认返回 | 说明 |
|---|---|---|
| 姓名 | `张*` | 保留首字 |
| 证件号 | `1101**********1234` | 保留前 4 后 4，与 C01 `maskIdNumber` 规则一致 |
| 手机号 | `138****8000` | 保留前 3 后 4 |
| 银行卡号 | `**** **** **** 7890` | 只给后 4 位，与 C01 `BankCardSummary` 一致 |
| 材料 | 类型 + 摘要 | 不给文件正文与下载地址 |
| 人工意见 | 完整 | 审核员之间可见，用于复核 |
| 模型原因码/说明 | 完整 | 贷款人侧才需裁剪（C03 负责） |

P0 不返回完整证件号、完整手机号、完整卡号；任何“查看完整信息”的入口都不得由前端掩码反推。

### 10.3 审计

- 必须记录：审批提交（谁、何时、哪笔申请、哪个版本、什么结论）、退回补件、合同生成结果。
- 建议记录：检索与详情查看、审核记录查询与导出。
- 审计写失败不阻断业务提交，但必须写应用日志并带 `traceId` 可追溯。

---

## 11 当前未定义 / 待团队确认

### 11.1 未定义的接口或字段

- 登录会话 Token 与 `reviewerId` 的服务端注入（依赖 C01 的 UC-02 补 Token）。
- 审核员账户的开通流程：C01 注册固定 `BORROWER`，当前没有把账户提升为 `REVIEWER` 的受控操作。本地用 `c04.review.reviewer-usernames` 临时判定，接入后删除。
- 审核员字段级权限（查看完整证件号/卡号）与对应审计（P1）。
- 审核记录导出（P1，见 6.3）。
- 审核员与申请的分派关系（ER 无字段，暂不实现）。
- 业务申请号 `application_no`（ER 无字段，暂用 `applicationId`）。
- 统一响应包装（`code`/`message`/`data`/`traceId`）：C01 未使用，C04 跟随 C01 的扁平结构，避免两个部件风格分裂；若团队统一包装，需两部件同时改。
- 分页上限与排序策略的产品确认（当前固定 20/100 与 `submittedAt DESC`）。
- C01 的实名检索能力：UC-10 需要按姓名/证件号查找，C01 当前只能按 `userId` 查；本地由 `DevIdentitySummaryAdapter` 提供演示数据。

### 11.2 与现有设计文档的偏差（实现时按本文，并同步改文档）

| 序号 | 设计文档现状 | 本文处理 | 依据 |
|---|---|---|---|
| 1 | 详细设计 §3.5.3 伪代码含 `require effectiveRiskResult(current.version)`，模型失败即无法审批 | 改为可选读取，缺失时按 `risk.model.required` 决定是否拒绝，默认允许并记录 `modelResultUsed=false` | 修改方案第 2 章、附录 A.2/A.3；与概要设计 T03“是否通过仍由审核员决定”一致 |
| 2 | 表 3-10 未列“按姓名/证件号检索” | 增加 `searchBorrowers` / `POST /api/review/borrowers/search` | UC-10 顺序图第 64 行、需求“通过姓名或身份证号查询贷款人” |
| 3 | ER 与概要设计用 `INT` 主键，C01 用 `String` UUID | 本文统一 `VARCHAR(36)` UUID；若团队最终选 `INT`，只改 DDL 与端口签名，业务逻辑不变 | 与 C01 保持一致，避免跨部件 ID 转换层 |
| 4 | 表 6-15 无 `reviewer_id`、版本、`modelResultUsed`、合同状态，无法实现“谁审的/防重复/重试合同” | 按 §8.1 在原 7 个字段之外补齐 9 列 | 详细设计 §3.5.4、表 3-28 |
| 5 | 概要设计 M03-API 名与详细设计 C04 操作名不一致 | 以详细设计为准，映射见 §1.4 | 保持文档-代码-图同号同名 |
| 6 | 详细设计 §3.1 未标注 C04 的交付阶段 | C04 为 P0；P0 不依赖 C08/C10 | 修改方案第 3 章、表 3-27 加“阶段”列的建议 |
| 7 | 表 3-10 `queryReviewRecords` 的“申请号”在 ER 中不存在 | 暂用 `applicationId` 精确匹配，C02 补号后再加可选字段 | 概要设计表 6-11 无申请号列 |
| 8 | 旧契约与代码位于 `code/C04`（纯 Java、包 `UC_10`），与 Maven 工程并行 | 已迁移到 `project/src/main/java/com/project/loan/c04/borrower`；`code/C04` 不再维护 | 提交 f3b935e“修改文件架构以符合 maven 架构” |
| 9 | C01 无实名检索、C02 无申请查询、C03 无模型结果，UC-10 无数据可查 | 用 `c04.borrower.dev` 四个本地适配器提供固定演示数据；端口签名不变，替换适配器即接真实数据 | 修改方案“契约先行、模拟实现先行” |

以上 9 条需要在第一次联调前与 C01、C02、C03、C05 的负责人对齐；其中第 1 条影响验收口径，建议写进测试用例（“模型失败仍可审批”）。
