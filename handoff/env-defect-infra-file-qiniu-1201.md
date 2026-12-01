# Environment defect — the infra-file gate's delete path calls the demo Qiniu bucket / 环境缺陷：文件门禁的删除路径打到示例七牛桶

**ID.** `ENV-1201-01`
**Recorded.** 2026-12-01
**Found during.** The D4 post-merge verification at `8e86567eab` (see the shared note `post-d4-verify-1130.md` and `handoff/d4-u1-followup-1130.md` for the change under test).
**Kind.** Environment / gate-fixture, not product code.

---

## English

### 1. Symptom

`scripts/run-infra-file-scenarios.mjs` fails 5 assertions in its scenario 3 ("delete only the creator's own file"), while the other 39 assertions in the same gate pass:

```
FAIL  批准后执行 — expected [executed], got [{"code":500,"data":null,"msg":"系统异常"}]
FAIL  删掉的就是那一行 — expected [3], got [undefined]
FAIL  那一行对模块而言已不在（逻辑删） — expected [0], got [1]
FAIL  台账记下了这笔写、且 result id 是那个文件 — expected [infra_file|3], got []
FAIL  台账读面（/ai/tool-effects）看得见这一笔 — expected [true], got [false]
```

Reading: the second caller's delete is correctly refused at the scope filter (403 `ROW_OUT_OF_SCOPE`, recorded on the audit chain); the first caller's own approved delete reaches the tool and returns HTTP 500 instead of executing.

### 2. Cause

The host log carries the real exception under the 500:

```
2026-12-01 08:00:16.453 [http-nio-48291-exec-2] ERROR GlobalExceptionHandler:342 - [defaultExceptionHandler]
java.lang.RuntimeException: software.amazon.awssdk.services.s3.model.S3Exception:
There is a problem with your account that prevents the operation from completing successfully.
Please use Contact Us (Service: S3, Status Code: 403, Request ID: IZAAAAA6wA4r-OwY) (SDK Attempt Count: 1)
  at …GovernedExecutionEngine.executeApproved → InfraFileTools$DeleteTool.execute
```

`InfraFileTools.DeleteTool.execute` deletes through the module's file service, which resolves the **master** storage config. In the gates datastore that config is the upstream demo row:

```
infra_file_config id 22 | 七牛存储器（示例） | storage 20 | master = true
config: endpoint s3-cn-south-1.qiniucs.com, bucket ruoyi-vue-pro, demo accessKey/accessSecret
```

The provider answers 403 at the account level ("There is a problem with your account…"), so the delete never reaches the DB update and the ledger row is never written. The same request path also logs a secondary `TenantContextHolder` NPE inside `YudaoAdministrator.isAdmin` (downgraded to a warning); the thrown exception is the S3 one.

### 3. Why this is not a D4 regression

- `git diff --name-only 7316c3f7ea 8e86567eab` contains no `.java`, `.sql`, `.xml`, `.properties` or `.yaml` file — D4 changed the overlay module, one UI patch, four scripts and one handoff document.
- The failing call is **outbound** to a third-party endpoint with demo credentials; it is independent of every file D4 touched.
- A rerun against the same seeded stack would hit the same provider answer; the gate's own-delete step cannot pass while the master config points at a disabled demo account.

### 4. Impact

- Today's suite reading is `42 passed / 1 failed / 1 skipped` (44 gates) instead of C1's `43 / 0 / 1`; the sole difference is this gate.
- Page and read assertions of the same gate (pagination, row-scope narrowing, hijack refusal, audit chain, projection limits) all pass; the defect is confined to the write-execution step of the delete tool.
- Any environment whose `infra_file_config.master = true` row is the upstream Qiniu demo row will fail this gate the same way.

### 5. Suggested disposition (not done here)

- The gates stack should not inherit a third-party master storage row. Options, in order of preference: (a) `scripts/bootstrap-gates-datastore.sh` sets the master to a local or DB storage config for the gates DB; (b) the gate seeds its own disposable storage config and points the two fixture rows at it; (c) the gate tolerates a provider refusal on the storage call and asserts only the DB-level outcome.
- Whichever is chosen, it is an environment/gate-fixture change; no product contract or runtime change is implied.
- Owner: the environment/gate setup (the 12-05 minutes or the defect list that carries gate infrastructure).

### 6. Acceptance for closing

On a freshly seeded gates datastore, the gate's own-file delete executes: the ledger carries `infra_file|<id>`, `infra_file.deleted = 1`, and the suite returns to `43 passed / 0 failed / 1 skipped` — pinned by one live run.

### 7. Evidence

- `target/post-d4-verify/scenario-logs/run-infra-file-scenarios.mjs.log` (5 FAIL lines, 34 ok)
- `target/post-d4-verify/host.log` (S3Exception stack at 2026-12-01 08:00:16.453)
- `target/post-d4-verify/gate-run.log` (`42 passed / 1 failed / 1 skipped`, ended 2026-12-01 08:13:11)
- DB probe: `select id, name, storage, master from infra_file_config where master = true;` → row 22 (七牛存储器（示例）)

This record changes no code, no SQL and no configuration; it is a registration only.

---

## 中文

### 一、症状

`scripts/run-infra-file-scenarios.mjs` 在场景 3（「删除只认创建者」）里有 5 条断言失败，同一道门另外 39 条通过：

```
FAIL  批准后执行 — expected [executed], got [{"code":500,"data":null,"msg":"系统异常"}]
FAIL  删掉的就是那一行 — expected [3], got [undefined]
FAIL  那一行对模块而言已不在（逻辑删） — expected [0], got [1]
FAIL  台账记下了这笔写、且 result id 是那个文件 — expected [infra_file|3], got []
FAIL  台账读面（/ai/tool-effects）看得见这一笔 — expected [true], got [false]
```

读数：第二个调用方的删除被行范围切面正确拒绝（403 `ROW_OUT_OF_SCOPE`，已记入审计链）；第一个调用方**自己的**文件在批准后执行，工具返回 HTTP 500，而非执行。

### 二、成因

500 之下的真实异常在宿主日志里：

```
2026-12-01 08:00:16.453 [http-nio-48291-exec-2] ERROR GlobalExceptionHandler:342 - [defaultExceptionHandler]
java.lang.RuntimeException: software.amazon.awssdk.services.s3.model.S3Exception:
There is a problem with your account that prevents the operation from completing successfully.
Please use Contact Us (Service: S3, Status Code: 403, Request ID: IZAAAAA6wA4r-OwY) (SDK Attempt Count: 1)
  at …GovernedExecutionEngine.executeApproved → InfraFileTools$DeleteTool.execute
```

`InfraFileTools.DeleteTool.execute` 经模块的文件服务删除，而文件服务取的是**主**存储器配置。门禁库里这条主配置正是上游示例行：

```
infra_file_config id 22 | 七牛存储器（示例） | storage 20 | master = true
config：endpoint s3-cn-south-1.qiniucs.com、bucket ruoyi-vue-pro、示例 accessKey/accessSecret
```

服务商在账号层面回了 403（「There is a problem with your account…」），于是删除从未走到数据库更新，台账行也从未写下。同一条请求路径上还有一处 `TenantContextHolder` 空指针出现在 `YudaoAdministrator.isAdmin`（已降级为警告）；真正抛出的是那条 S3 异常。

### 三、为什么不是 D4 回归

- `git diff --name-only 7316c3f7ea 8e86567eab` 没有任何 `.java`、`.sql`、`.xml`、`.properties` 或 `.yaml` 文件 —— D4 改的是叠加模块、一份界面补丁、四个脚本、一份交接文档。
- 失败点是一次**出站**第三方调用、用的是示例凭据，与 D4 碰过的任何文件无关。
- 对同一套已灌库的栈重跑会得到同样的服务商答复；只要主配置指向被停用的示例账号，这道门「自己的文件删除」一步就过不了。

### 四、影响

- 本次整套读数是 `42 passed / 1 failed / 1 skipped`（44 道），而非 C1 的 `43 / 0 / 1`；唯一差别就是这一道门。
- 同一道门的页面与读面断言（分页、行范围收窄、越权拒绝、审计链、投影限度）全部通过；缺陷只限于删除工具的执行一步。
- 任何环境的 `infra_file_config.master = true` 行若是上游七牛示例行，都会以同样方式失败。

### 五、建议处置（本次未做）

- 门禁栈不应继承第三方示例主存储器行。可选做法，按偏好排序：(a) `scripts/bootstrap-gates-datastore.sh` 给门禁库把主存储器指向本地或数据库存储配置；(b) 门禁自种一份一次性存储配置，把两行夹具指过去；(c) 门禁容忍存储调用被服务商拒绝，只断言数据库层面的结果。
- 无论选哪种，都属于环境／门禁夹具改动；不涉及产品契约或运行时的改动。
- 归属：环境／门禁搭建（12-05 纪要或承载门禁基础设施的缺陷清单）。

### 六、收口验收

在新的门禁库上，该门「自己的文件」删除执行成功：台账带 `infra_file|<id>`、`infra_file.deleted = 1`，整套读数回到 `43 passed / 0 failed / 1 skipped` —— 由一次真栈运行钉住。

### 七、证据

- `target/post-d4-verify/scenario-logs/run-infra-file-scenarios.mjs.log`（5 条 FAIL，34 ok）
- `target/post-d4-verify/host.log`（S3Exception 栈，2026-12-01 08:00:16.453）
- `target/post-d4-verify/gate-run.log`（`42 passed / 1 failed / 1 skipped`，结束 2026-12-01 08:13:11）
- 库探测：`select id, name, storage, master from infra_file_config where master = true;` → 第 22 行（七牛存储器（示例））

本记录不改任何代码、SQL 或配置；仅作登记。
