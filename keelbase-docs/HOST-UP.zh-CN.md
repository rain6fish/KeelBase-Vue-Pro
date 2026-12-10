# 宿主起栈 —— 从干净检出一条命令

> English: [HOST-UP.md](HOST-UP.md)

这一页是从干净检出到「宿主答 `/app/capabilities` 200，并通过 W12 改走产品面的四道真栈门」的最短路径。
它假设读者没参与过本仓。它不改任何被版本控制的文件，也不改检出之外的文件；它建的 Docker 容器由
`down --datastore` 删除。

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

## 2. 前置条件

- Git Bash（或任意 Bash）、`curl`、`node`，以及**正在运行**的 Docker Desktop。前置阶段会调
  `docker info`，没在跑就停下并报 `docker is not answering — start Docker Desktop first`。
- JDK 25 由 `scripts/jdk25.sh` 仅为本次运行解析；`JAVA_HOME` 与机器默认值保持不动。机器上没有 JDK 25 时，
  第一次运行会下载一份 —— 这是 Docker 之外唯一需要联网的一步。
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

它按顺序做这些事：

1. 前置：Docker 应答、JDK 25 解析成功、运行时字节核对、宿主端口空闲。这一阶段在第一条数据存储日志前可能
   花一到两分钟 —— 先跑的是运行时字节核对与 JDK 解析，不是卡住了。
2. 数据存储：`scripts/bootstrap-gates-datastore.sh` 灌入上游 PostgreSQL schema、
   `deploy/demo-ecs/seed-manifest.txt` 的每一条 `load` 行，再灌 `sql/keelbase-bpm.sql` 与
   `sql/keelbase-fms.sql`。可重入。干净灌库约两分钟。
3. jar：复用 `yudao-server/target/yudao-server.jar`；干净检出上它不存在，故用 JDK 25 跳过测试构建 ——
   机器有负载时 **5–10 分钟**（与其它构建并行时实测 6 分 45 秒；约 549 MB）。加 `--rebuild` 可从当前检出
   强制重建。
4. 宿主：`scripts/run-server.sh` 跑在 `48191`，指向 gates 数据存储。
5. 健康：轮询 `http://127.0.0.1:48191/app/capabilities` 直到 200（最多 420 秒）。
6. 门禁：生成模块、CRM 客户、BPM OA 请假、FMS 凭证 —— 逐条记下退出码与 `N ok / M failed` 行。

加 `--reset` 会删掉 gates schema 重灌（破坏性）；一次运行在灌库中途被停时用它（见下面的坑）。

端口查两次：前置一次，jar 构建之后再查一次。第二次很关键 —— 构建要好几分钟，别的进程可能在这段窗口里
占走 `48191`。

## 4. 一次正常运行的输出

```
health 200 after <秒>
  ok   run-generated-module-scenarios: 27 ok / 0 failed
  ok   run-crm-customer-scenarios: 48 ok / 0 failed
  ok   run-bpm-oa-leave-scenarios: 22 ok / 0 failed
  ok   run-fms-voucher-scenarios: 37 ok / 0 failed
PASS host-up: /app/capabilities 200 and all four gates green
```

读数与日志在 `target/host-up/`（被 git 忽略）。`readings.txt` 记着 HEAD、配置的端口/容器、
`runtime-bytes=`、`datastore-created:<容器>=`（Docker 创建时间）、`host-pid=`、`host-adopted=`、
`health=200`、等待时长，以及每道门一行 `gate:<名字>`。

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

`down` 只停本脚本 pid 文件里的那个 pid。`down --datastore` 只删本脚本点名的那两个容器
（`GATES_PG_CONTAINER` / `GATES_REDIS_CONTAINER`，默认 `gates-pg` / `gates-redis`），且它们须各带
`keelbase.gates-datastore=1` 标签。它不按标签扫全部容器，故别的会话的容器不会被碰。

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
  `PG_PORT`、`REDIS_PORT`）；包装器不读它们，会报错指出该用哪个变量。
- **构建期间端口被别的会话占走。** 前置端口检查只是一次性的。若 jar 构建期间端口开始答 200，这个 200
  不证明本轮起了宿主：构建之后脚本会再查，并拒绝采纳，记下 `health=foreign-200` 或
  `health=foreign-port`。跑 `status` —— `owner` 行说明这个 200 是否属于本脚本的 pid 文件。换一个空闲
  `HOST_PORT` 重跑。
- **共享机器：同名容器已存在。** 灌库脚本把「已有 `gates-pg` / `gates-redis`」当作可复用，哪怕那是别的
  会话建的，半套 schema 会被静默跳过。起栈前先 `docker ps`；默认容器名归先建的那个会话。出现这种情况时，
  包装器会打印并记下 `datastore: pre-existing container(s): …`（含 Docker 创建时间）。要隔离就传上面那套
  完整配置。对自己没建的容器，**绝不要**用 `--reset` 或 `down --datastore` 去恢复 —— 两者都会毁掉容器里
  别人的 schema。
- **灌库中途被停。** 灌库脚本把「表数超过五张」当作已灌。一次中断的灌库可能留下半套 schema，下一轮便跳过
  灌库，门随后因缺表失败。用 `bash scripts/host-up.sh down --datastore`（换新容器）或
  `bash scripts/host-up.sh --reset --gates` 恢复 —— 只对本轮拥有的容器做。
- **运行时字节不是发布的那一份。** 三件产物确为发布字节时，前置阶段记 `runtime-bytes=published`；否则记
  `skipped`、打印原因，并用宿主自己的、会大声声明的跳过开关起栈 —— 那一次运行不得报成「跑了发布版运行时」。
  脚本从不改 `~/.m2`。
- **第一次启动慢。** 等待是秒级截止时间；机器吃紧就把它调大，不要改脚本：
  ```bash
  WAIT_SECONDS=900 bash scripts/host-up.sh --gates
  ```
- **某道门红。** 宿主会留着便于排查，运行 exit 1；每道门的完整日志在 `target/host-up/`。

## 7. 200 不能证明什么

`/app/capabilities` 的 200 证明宿主在服务、门禁跑得起来。它不证明某个业务页面在浏览器里可用：本命令不构建
控制台界面，也不打开浏览器。

## 给没参与过的人：复读清单

1. 检出 `main`（§1）；Docker Desktop 在跑。
2. 查端口 48191 / 39871 / 39872 空闲，并跑 `docker ps` 看 `gates-pg` / `gates-redis` 是否已存在。端口或
   默认容器被占时，用 §6 的完整隔离配置。
3. 跑 `bash scripts/host-up.sh --gates`。
4. 应看到 `PASS host-up` 行与四行 `0 failed` 的门禁读数。
5. 有异常就看 `target/host-up/readings.txt`；`host-pid` / `host-adopted` 说明是谁的宿主在答，
   `server.log` 只在本轮起了宿主时才存在。
6. 收尾跑 `bash scripts/host-up.sh down --datastore`；确认三个端口重新空闲。
