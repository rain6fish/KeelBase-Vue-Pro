# 宿主起栈 —— 从干净检出一条命令

> English: [HOST-UP.md](HOST-UP.md)

这一页是从干净检出到「宿主答 `/app/capabilities` 200，并通过 W12 改走产品面的四道真栈门」的最短路径。
它假设读者没参与过本仓。它不改任何被版本控制的文件；它会写 `target/`（被 git 忽略）、可能在
`~/.keelbase/jdk25` 缓存一份下载的 JDK、并创建 Docker 容器；`down --datastore` 删除本轮起的容器。

`scripts/host-up.sh` 是一层包装：它串起本仓已有的脚本 —— `scripts/bootstrap-gates-datastore.sh`、
`scripts/jdk25.sh` 与 `scripts/run-server.sh` —— 再加健康等待、四道门、pid 文件与读数文件。它不改产品
代码、不碰 `~/.m2`、不推送、不构建控制台界面。

## 1. 取得检出

```bash
git clone https://gitee.com/rain6fish/KeelBase-Vue-Pro.git
cd KeelBase-Vue-Pro
git switch main
```

本页是在 `main` 上写成并复读的（2026-12-10）。流程不依赖某个标签。

全新克隆没有 `target/`；这里的「干净检出」指没有 `target/yudao-server.jar` 的检出。

若沿用旧克隆，**绝不要在人共享的检出里跑 `git clean -fdx`。** 它会不问一句就删掉未跟踪与被忽略的文件 ——
包括别的会话未提交的改动、交接件和 `target/host-up/` 里的读数。先看清楚再删：

```bash
git status --short
```

若它列出的文件不是你写的，这个检出就是共享的：克隆一份新的，或在旁边另做一个克隆再跑。只属于你一个人的检出上，
`git clean -fdx` 会清掉构建产物；§3 的 `--rebuild` 能拿到同样的「干净构建」证据，且不删别的东西。

## 2. 前置条件

- Git Bash（或任意 Bash）、`curl`、`node`，以及**正在运行**的 Docker Desktop。前置阶段会调
  `docker info`，没在跑就停下并报 `docker is not answering — start Docker Desktop first`。
- JDK 25 由 `scripts/jdk25.sh` 仅为本次运行解析；`JAVA_HOME` 与机器默认值保持不动。机器上没有 JDK 25 时，
  第一次运行会下载一份 —— 这一步与第一次构建时的 Maven 依赖下载都要联网。Docker 镜像拉取发生在 Docker
  内部。
- `PATH` 上有 Maven 3.9.x（实测 3.9.16）与 Node（实测 v24.22.2；门禁是 ES 模块）。前置阶段查 `docker`、
  `curl`、`node`，但**不查** `mvn`：没有 Maven 时能过前置，却会在 jar 一步失败。
- 给重建的 jar 留出空间（`yudao-server/target/` 下约 549 MB），以及 Maven 本地仓库的空间。
- 端口 `48191`（宿主）、`39871`（PostgreSQL）、`39872`（Redis）空闲。`48191` 被占用时脚本拒绝运行并说出
  占用的 pid；它绝不杀别的进程。
- 默认端口在 Windows 上选在本机排除段之外。查看本机排除段：

  ```bash
  netsh interface ipv4 show excludedportrange protocol=tcp
  ```

  选中的端口若落在某个排除段里，Docker 发布不了它 —— 换一个不在任何段内的端口。
- 第一次运行时 Docker 需要能拉取 `pgvector/pgvector:pg17` 与 `redis:7-alpine`（同样要网，但发生在 Docker
  里，不在宿主机）。两个镜像都已缓存时不会拉。

## 3. 那一条命令

```bash
bash scripts/host-up.sh --gates
```

> **工作时段守卫。** 有些操作员机器上挂着一个前置命令钩子，工作时段内拒绝改动 Docker 的命令（本线机器是
> 05:00–19:00）。它会扫读传给 `bash` 的脚本体，而本包装器的脚本体里就有 `docker run/exec/rm` —— 故在那段
> 窗口里，`--gates`、`status`、`down` 乃至 `--help` 全都会被拒，报的话是「推送、部署、迁移或删除」。
> 被拒是**机器策略**，不是脚本故障：什么都没有跑。在窗口外运行，或向机器的主人申请豁免；**不要**绕过钩子。

它按顺序做这些事：

1. 前置：Docker 应答、JDK 25 解析成功、运行时字节核对、宿主端口空闲。这一阶段在第一条数据存储日志前
   要花 **10 秒到约 4 分钟，视机器负载而定** —— 先跑的是运行时字节核对与 JDK 解析，缓存已热时在低端。
   不是卡住了。
2. 数据存储：`scripts/bootstrap-gates-datastore.sh` 灌入上游 PostgreSQL schema、
   `deploy/demo-ecs/seed-manifest.txt` 的每一条 `load` 行，再灌 `sql/keelbase-bpm.sql` 与
   `sql/keelbase-fms.sql`。可重入。干净灌库在**空闲机器上约 2 分钟，有其它构建并行时可达约 9 分钟**。
3. jar：复用 `yudao-server/target/yudao-server.jar`；干净检出上它不存在，故用 JDK 25 跳过测试构建 ——
   机器有负载时 **5–10 分钟**（与其它构建并行时实测 6 分 45 秒；约 549 MB）。加 `--rebuild` 可从当前检出
   强制重建。`target/` 里已有的 jar 即使来自更早的提交也会被复用；`readings.txt` 只记 `jar=present`，
   不记 jar 的来源。要拿「干净检出」的证据，用 `--rebuild` 或从全新克隆开始。复用别人可能用过的检出之前，
   先看 `target/host-up/readings.txt` 最后一条 `head=`：它点名上一轮读的是哪个检出，旁边若写着 `jar=present`，
   那只 jar 至少有这么旧 —— 不一定是照那个 HEAD 构建的。只有 `--rebuild` 能让「jar 是哪个提交建的」成为答案，
   而不是推断。
4. 宿主：`scripts/run-server.sh` 跑在 `48191`，指向 gates 数据存储。
5. 健康：轮询 `http://127.0.0.1:48191/app/capabilities` 直到 200（最多 420 秒）。
6. 门禁：生成模块、CRM 客户、BPM OA 请假、FMS 凭证 —— 逐条记下退出码与 `N ok / M failed` 行。

加 `--reset` 会删掉 gates schema 重灌（破坏性）；一次运行在灌库中途被停时用它（见下面的坑）。

端口查两次：前置一次，jar 构建之后再查一次。第二次很关键 —— 构建要好几分钟，别的进程可能在这段窗口里
占走 `48191`。

## 4. 一次正常运行的输出

```
07:23:53 datastore: bootstrap-gates-datastore.sh (idempotent; ...)
07:24:56 datastore ready (gates-pg:39871/gates)
07:24:56 jar present — skipping the Maven build (...)      # 或 "jar built: <字节数> bytes"
07:27:54 health 200 after 176s (46 checks)
health: 200 http://127.0.0.1:48191/app/capabilities
pid:    3996
owner:  this script's pid file
jar:    present (...)
state:  .../target/host-up
container: gates-pg Up ...
container: gates-redis Up ...
  ok   run-generated-module-scenarios: 27 ok / 0 failed
  ok   run-crm-customer-scenarios: 48 ok / 0 failed
  ok   run-bpm-oa-leave-scenarios: 24 ok / 0 failed
  ok   run-fms-voucher-scenarios: 39 ok / 0 failed
PASS host-up: /app/capabilities 200 and all four gates green
```

耗时、jar 行与容器行每轮会不同。门禁数字随门禁脚本走：上面这组读于 2026-12-16（`ed542eac66`）；
门禁更新过的树可能打出更大的数 —— PASS 行并不要求与它们一致。

读数与日志在 `target/host-up/`（被 git 忽略）。`readings.txt` 记着 HEAD、配置的端口/容器、
`runtime-bytes=`、`head-after-build=`（jar 步骤之后再读一次 HEAD）与 `head-moved=1`（运行期间检出被移动）、
`datastore-created:<容器>=`（本轮起的容器，附 Docker 创建时间）、`datastore-reused-own:<容器>=`（本状态更早
一轮记过、这次又找到的容器，例如 Docker 重启之后）、`datastore-adopted:<容器>=`（别的会话建的既有容器）、
宿主起栈前本轮创建的容器仍在时的 `datastore-intact=ok` —— 或不在时的 `datastore-gone:<容器>=`、
`datastore-replaced:<容器>=` / `datastore-stopped:<容器>=` / `datastore-paused:<容器>=`，daemon 不再应答时的
`datastore-daemon-down=<容器>`，`host-pid=`、`host-adopted=`、`health=200`、
等待时长，以及每道门一行 `gate:<名字>`。
`--rebuild` 替换本脚本已起的宿主时，这次停止记为 `previous-host=stopped`，而不是本轮的一条 `down=`。

- `host-adopted=false` 表示宿主由本轮起；`host-adopted=true` 表示复用了本脚本自己的 pid 文件里那个已在
  运行的宿主。
- 若端口答 200 但本脚本没有活着的 pid 文件，**不采纳**：运行以 `health=foreign-200` 停下。故一行
  `health=200` 永远指向本脚本 pid 文件拥有的宿主。
- `server.log` 只在本轮起了宿主时写入；复用宿主时，`readings.txt` 旁边的那份日志来自它自己先前那一轮。

## 5. 查看状态与收尾

```bash
bash scripts/host-up.sh status           # 健康、pid、归属、jar、容器
bash scripts/host-up.sh down             # 只停本脚本起的宿主
bash scripts/host-up.sh down --datastore # 连同本脚本建的 gates 容器一起删
```

`down` 只停本脚本 pid 文件里的那个 pid。`down --datastore` 只删**本状态起的、或已归本状态的**容器：运行会把
每个容器的 Docker id 记在 `target/host-up/` 下，删除前先核对这个 id。同名容器若由别的会话创建——或由不记 id
的旧版脚本创建——即使带着 `keelbase.gates-datastore=1` 标签，也一律不动。本状态更早一轮记过、这次又找到的
容器（例如 Docker 重启之后）仍归本状态，会被删除。

给 `status` 与 `down` 传与 `up` 相同的 `HOST_PORT`、`GATES_PG_PORT`、`GATES_REDIS_PORT`、
`GATES_PG_CONTAINER`、`GATES_REDIS_CONTAINER`、`GATES_DB`；否则它们看的是默认名字与端口，不是你起的
那一套。

## 6. 坑与处理

- **前置阶段端口被占。** 运行会以 `port 48191 is already listening (pid(s): …)` 停下并 exit 1。换一套
  **完整隔离**的配置 —— 端口、容器名与库名一起换：
  ```bash
  HOST_PORT=48192 \
  GATES_PG_PORT=39881 GATES_REDIS_PORT=39882 \
  GATES_PG_CONTAINER=w21-pg GATES_REDIS_CONTAINER=w21-redis GATES_DB=w21 \
  bash scripts/host-up.sh --gates
  ```
  选端口要避开本机排除段（见 §2）和其它会话的栈。这些是**包装器**的输入名。
  `bootstrap-gates-datastore.sh` 用的是另一组名字（`PG_CONTAINER`、`REDIS_CONTAINER`、`PG_DB`、
  `PG_PORT`、`REDIS_PORT`）；包装器不读它们，会报错指出该用哪个变量。`status` 与 `down` 要带同一组
  变量；上面那段只对一条命令生效。
- **看端口在做什么。** 要看三个端口是否空闲（Git Bash）：
  ```bash
  netstat -ano | grep -E ':(48191|39871|39872) '
  ```
- **构建期间或启动瞬间端口被别的会话占走。** 前置端口检查只是一次性的。若 jar 构建期间端口开始答 200，这个 200
  不证明本轮起了宿主：构建之后脚本会再查，并拒绝采纳，记下 `health=foreign-200` 或
  `health=foreign-port`。等自己宿主起来的循环里也有同一道检查：背后没有本轮活 pid 的 200 会记成
  `health=foreign-200` 并 exit 1，即使别的进程是在「构建后检查」与「本轮 bind」之间抢到的端口也一样。
  跑 `status` —— `owner` 行说明这个 200 是否属于本脚本的 pid 文件。换一个空闲 `HOST_PORT` 重跑。
- **共享机器：同名容器已存在。** 灌库脚本把「已有 `gates-pg` / `gates-redis`」当作可复用，哪怕那是别的
  会话建的，半套 schema 会被静默跳过。起栈前先 `docker ps`；默认容器名归先建的那个会话。**别的名字**的容器
  （`w55-pg`、`w56-redis` …）不构成复用风险 —— 灌库脚本从不采纳它们 —— 但它们占着宿主机端口，故要看全列表
  才知道哪些端口真的空闲：

  ```bash
  docker ps --format '{{.Names}}\t{{.Ports}}'
  docker ps --filter label=keelbase.gates-datastore=1 --format '{{.Names}}\t{{.Ports}}'
  ```

  第二条列出属于某个 gates 栈的容器 —— 本会话的或别人的。外来的那一对只要不和你要用的三个端口重叠就没事；
  重叠了就改用隔离配置。出现这种情况时，
  包装器会打印并记下 `datastore: pre-existing container(s): …`（含 Docker 创建时间）。要隔离就传上面那套
  完整配置。对自己没建的容器，**绝不要**用 `--reset` 或 `down --datastore` 去恢复 —— 两者都会毁掉容器里
  别人的 schema。
- **灌库中途被停。** 灌库脚本把「表数超过五张」当作已灌。一次中断的灌库可能留下半套 schema，下一轮便跳过
  灌库，门随后因缺表失败。用 `bash scripts/host-up.sh down --datastore`（换新容器）或
  `bash scripts/host-up.sh --reset --gates` 恢复 —— 只对本轮拥有的容器做。
- **冷启动首次 init。** 全新容器的 PostgreSQL entrypoint 会短暂跑一个临时的 initdb 服务。灌库脚本现在会等到
  正式服务的 TCP 端口就绪再 `CREATE DATABASE`（并对关停/启动窗口重试，含语句中途被切断的情形），故冷启动
  首跑不再撞上 `database system is shutting down`；若仍出现，重跑该命令即可 —— 库只会建一次，下一轮直接复用。
- **构建期容器消失。** 别的会话收尾或 Docker 引擎重启，可能在 jar 构建期间删掉本轮创建的容器。起宿主前，
  包装器会核对本轮创建的每个容器仍是同一个 id、仍在运行；否则停下，记下 `datastore-gone:<容器>=`
  （或 `datastore-replaced` / `datastore-stopped`），不起宿主。暂停的容器记
  `datastore-paused:<容器>=`，Docker daemon 不再应答则记 `datastore-daemon-down=<容器>` —— 只有 daemon
  仍应答时，空的 `inspect` 才读成「消失」。重跑，或改用上面隔离配方里那套本会话
  独有的名字。核对失败时还会在 `target/host-up/datastore-loss.txt`（或 `$HOST_UP_STATE`）留下固定文件名的
  现场：UTC 与本地检测时间、原因与记录/当前 id、两个数据存储容器的完整 `docker container inspect`
  （容器已不在时记 `inspect failed` 与 stderr）、daemon 未应答时 `docker info` 失败的尾部、
  `docker ps -a` 中同名行与 `keelbase.gates-datastore=1`
  标签行（含 Docker 报的状态与退出码）、采集里点到该容器的事件行（时间、类型、动作、名称、id；没有则写
  `<unrecognized: …>`），以及构建期事件采集的尾部。该采集是一个有界的 `docker events`
  进程，只过滤两个数据存储容器：数据存储就绪后启动，追加写入
  `target/host-up/datastore-events.log`（或 `$HOST_UP_STATE`），在宿主启动完成或脚本退出
  （EXIT/INT/TERM）时停止，并用 `--until` 截止时间兜底。它不是常驻进程，不留下运行中的东西；但与一次性
  尾部读取不同，它能记下 jar 构建期间的删除。归因时先读这个现场：Docker 引擎重启会表现为 die/stop 事件
  而没有别的客户端发来的 destroy；别的会话收尾会看到 destroy；采集为空则说明删除早于采集启动，或 Docker
  已不再保留这些事件。
- **运行时字节不是发布的那一份。** 三件产物确为发布字节时，前置阶段记 `runtime-bytes=published`；否则记
  `skipped`、打印原因，并用宿主自己的、会大声声明的跳过开关起栈 —— 那一次运行不得报成「跑了发布版运行时」。
  脚本从不改 `~/.m2`。在 Git Bash/MSYS 上，若 `unzip` 本身因加载器错误失败，产物读取回退到 PowerShell
  自带的 .NET zip 读取器；不需要额外工具。
- **第一次启动慢。** 等待是秒级截止时间；机器吃紧就把它调大，不要改脚本：
  ```bash
  WAIT_SECONDS=900 bash scripts/host-up.sh --gates
  ```
- **某道门红。** 宿主会留着便于排查，运行 exit 1；每道门的完整日志在 `target/host-up/`。

## 7. 200 不能证明什么

`/app/capabilities` 的 200 证明宿主在服务、门禁跑得起来。它不证明某个业务页面在浏览器里可用：本命令不构建
控制台界面，也不打开浏览器。若确实想看浏览器里的控制台，`scripts/serve-host-ui.mjs` 可以服务一份已构建的
界面并把接口代理到运行中的宿主；那条路径不在本命令的范围内。

## 8. 一次审计任务

`--gates` 证明这套栈答得出东西；它没有点明什么叫「一次审计任务」。下面三条，任何一条都算一次，由短到长。
三条都以**读到审计轨**收尾 —— 不是以聊天答案收尾，答案里不带工具结果。

### (a) 读生成模块门禁自带的审计断言

生成模块门禁在每位调用方的回合前后各数一次 `ai_audit_logs` 行数，并断言行数涨了（`scripts/run-generated-module-scenarios.mjs`
里名为 `admin 的执行状态（审计轨）` 与 `它的执行状态（审计轨）` 的检查）。所以跑完
`bash scripts/host-up.sh --gates`，本身就已经包含一次经审计轨验证的任务。

成功形态：输出行 `ok run-generated-module-scenarios: 27 ok / 0 failed`，那 27 条检查里含这两条。它们读的是
数据库，聊天答案本身不算证据。

### (b) 用 `psql` 自己读行

门禁跑完后，审计行留在 gates 库里 —— 但全量 `--gates` 结束时只剩**最后一道门**的行（见下文注）。
默认容器与端口下：

```bash
docker exec -i -e PGPASSWORD=password gates-pg psql -U root -d gates \
  -tAc "select id, tool, outcome, user_id from ai_audit_logs order by id desc limit 5"
```

成功形态：至少一行 `tool = list_generated_products`、`outcome = executed` —— 就是生成模块门禁跑的那个工具。
若你起的是隔离栈（§6），换成它的容器与库名。这条直接读审计轨，不需要令牌。

**全量跑完之后，上面要你找的行已经没了。** 好几道门在启动时截断 `ai_audit_logs`
（`run-crm-customer-scenarios.mjs`、`run-bpm-oa-leave-scenarios.mjs` 等），而它们排在生成模块门之后 ——
故最后五行是最后一道门的（2026-12-16 实测全是 `review_fms_voucher`）。要看生成模块门自己的行，栈起着时
单独跑那道门：

```bash
HOST_URL=http://127.0.0.1:48191 PG_CONTAINER=gates-pg PG_DB=gates \
  node scripts/run-generated-module-scenarios.mjs
```

它会先截断、再跑、把行留下：`list_generated_products` / `executed` 随即出现在最后五行。选项 (a) 不需要这些。

### (c) 带令牌问审计读面

宿主在 `/audit/logs` 答运行时的审计读面（根路径，不在 `/admin-api` 下）。先登录；令牌在信封的
`data.accessToken` 里：

```bash
curl -s -X POST http://127.0.0.1:48191/admin-api/system/auth/login \
  -H 'Content-Type: application/json' -H 'tenant-id: 1' \
  -d '{"username":"admin","password":"Admin@2026$KeelBase"}'
```

从零灌出来、且演示账号已经落地的库装的是这个口令；更早的库仍是上游的 `admin123`。若登录回的 `code` 非 0，
`system_users` 那一行的哈希会点名状态 —— `scripts/admin-credential.mjs` 两种都列了。然后：

```bash
curl -s "http://127.0.0.1:48191/audit/logs?limit=5" \
  -H "Authorization: Bearer <accessToken>" -H 'tenant-id: 1'
```

成功形态：一组行，最新的在前，每行带谁、何时、动作、工具、结果与授权；门禁那几条 `list_generated_products`
只在生成模块门是最后一个碰表的门时在其中（(b) 下面的注解释了原因与做法）。`/audit/logs` 收 `userId`、`since`、`until`、`objectType` + `objectId`、`isError`、`limit`、`offset`，
没声明的参数一律拒（半个对象过滤是 400）。要看完整的审计员问题 ——「某对象、某时间范围内发生过什么」——
见 [`KEELBASE-AUDIT-SEARCH.zh-CN.md`](KEELBASE-AUDIT-SEARCH.zh-CN.md)。

(b)、(c) 两条是照本仓自己的脚本与宿主登录面写的。本页 2026-12-10 那次复读早于它们，2026-12-14 的非作者
复读又在起栈前被工作时段守卫挡下。两条都已在 2026-12-16 的**全新克隆**上复跑过 —— (b) 下面那条截断注就是
那次复跑的产物。哪一条与实况不符，以脚本和宿主的答复为准。

**这里度量不了：「求助次数 ≤ 2」。** 一页文档数不出读者要问人多少次；那需要一次真人运行来数。本页不声称这条
判据已达成。

## 给没参与过的人：复读清单

1. 检出 `main`（§1）—— 全新克隆，不是共享检出；Docker Desktop 在跑。
2. 查端口 48191 / 39871 / 39872 空闲，并跑 `docker ps` 看 `gates-pg` / `gates-redis` 是否已存在。端口或
   默认容器被占时，用 §6 的完整隔离配置。
3. 跑 `bash scripts/host-up.sh --gates` —— 在工作时段守卫的窗口之外（§3）。
4. 应看到 `PASS host-up` 行与四行 `0 failed` 的门禁读数。
5. 做一次审计任务（§8），例如 (b)：读最后几条 `ai_audit_logs`，找到门禁那条
   `list_generated_products` / `executed`。
6. 有异常就看 `target/host-up/readings.txt`；最后一条 `head=` 也说明上一轮读的是哪个检出。`host-pid` /
   `host-adopted` 说明是谁的宿主在答，`server.log` 只在本轮起了宿主时才存在。
7. 收尾跑 `bash scripts/host-up.sh down --datastore`；确认三个端口重新空闲：
   `netstat -ano | grep -E ':(48191|39871|39872) '` 没有输出。
