# 宿主起栈 —— 从干净检出一条命令

> English: [HOST-UP.md](HOST-UP.md)

这一页是从干净检出到「宿主答 `/app/capabilities` 200，并通过 W12 改走产品面的四道真栈门」的最短路径。
它假设读者没参与过本仓，除检出本身外不改动任何东西。

`scripts/host-up.sh` 是一层包装：它串起本仓已有的脚本 —— `scripts/bootstrap-gates-datastore.sh`、
`scripts/jdk25.sh` 与 `scripts/run-server.sh` —— 再加健康等待、四道门、pid 文件与读数文件。它不改产品
代码、不碰 `~/.m2`、不推送、不构建控制台界面。

## 1. 前置条件

- Git Bash（或任意 Bash）、`curl`、`node`，以及正在运行的 Docker Desktop。
- JDK 25 由 `scripts/jdk25.sh` 仅为本次运行解析；`JAVA_HOME` 与机器默认值保持不动。机器上没有 JDK 25 时，
  第一次运行会下载一份（唯一需要联网的一步）。
- 端口 `48191`（宿主）、`39871`（PostgreSQL）、`39872`（Redis）空闲。`48191` 被占用时脚本拒绝运行并说出
  占用的 pid；它绝不杀别的进程。
- 第一次运行时 Docker 需要能拉取 `pgvector/pgvector:pg17` 与 `redis:7-alpine`。

## 2. 那一条命令

```bash
bash scripts/host-up.sh --gates
```

它按顺序做这些事：

1. 前置：Docker 应答、JDK 25 解析成功、运行时字节核对、宿主端口空闲。
2. 数据存储：`scripts/bootstrap-gates-datastore.sh` 灌入上游 PostgreSQL schema、
   `deploy/demo-ecs/seed-manifest.txt` 的每一条 `load` 行，再灌 `sql/keelbase-bpm.sql` 与
   `sql/keelbase-fms.sql`。可重入。
3. jar：复用 `yudao-server/target/yudao-server.jar`；干净检出上它不存在，故用 JDK 25 跳过测试构建
   （约 4–5 分钟，约 549 MB）。加 `--rebuild` 可从当前检出强制重建。
4. 宿主：`scripts/run-server.sh` 跑在 `48191`，指向 gates 数据存储。
5. 健康：轮询 `http://127.0.0.1:48191/app/capabilities` 直到 200（最多 420 秒）。
6. 门禁：生成模块、CRM 客户、BPM OA 请假、FMS 凭证 —— 逐条记下退出码与 `N ok / M failed` 行。

加 `--reset` 会删掉 gates schema 重灌（破坏性）；一次运行在灌库中途被停时用它（见下面的坑）。

## 3. 一次正常运行的输出

```
health 200 after <秒>
  ok   run-generated-module-scenarios: 27 ok / 0 failed
  ok   run-crm-customer-scenarios: 48 ok / 0 failed
  ok   run-bpm-oa-leave-scenarios: 22 ok / 0 failed
  ok   run-fms-voucher-scenarios: 37 ok / 0 failed
PASS host-up: /app/capabilities 200 and all four gates green
```

读数与日志在 `target/host-up/`（被 git 忽略）：`readings.txt` 记着 HEAD、耗时、`health=200`，以及每道门
一行 `gate:<名字>`；`server.log`、`jar.log` 与各门自己的日志都在旁边。

## 4. 查看状态与收尾

```bash
bash scripts/host-up.sh status           # 健康、pid、jar、容器
bash scripts/host-up.sh down             # 只停本脚本起的宿主
bash scripts/host-up.sh down --datastore # 连同本脚本建的 gates 容器一起删
```

`down` 只停本脚本 pid 文件里的那个 pid。`down --datastore` 只删带 `keelbase.gates-datastore=1` 标签的
容器，故别的会话的容器不会被碰。

## 5. 坑与处理

- **端口被占。** 运行会以 `port 48191 is already listening (pid(s): …)` 停下并 exit 1。换端口：
  `HOST_PORT=48192 GATES_PG_PORT=39881 GATES_REDIS_PORT=39882 bash scripts/host-up.sh --gates`。
  选端口要避开本机排除段和其它会话的栈。
- **灌库中途被停。** 灌库脚本把「表数超过五张」当作已灌。一次中断的灌库可能留下半套 schema，下一轮便跳过
  灌库，门随后因缺表失败。用 `bash scripts/host-up.sh down --datastore`（换新容器）或
  `bash scripts/host-up.sh --reset --gates` 恢复。
- **运行时字节不是发布的那一份。** 三件产物确为发布字节时，前置阶段记 `runtime-bytes=published`；否则记
  `skipped`、打印原因，并用宿主自己的、会大声声明的跳过开关起栈 —— 那一次运行不得报成「跑了发布版运行时」。
  脚本从不改 `~/.m2`。
- **第一次启动慢。** 等待是秒级截止时间（`WAIT_SECONDS`，默认 420）。机器吃紧就把它调大，不要改脚本。
- **某道门红。** 宿主会留着便于排查，运行 exit 1；每道门的完整日志在 `target/host-up/`。

## 6. 200 不能证明什么

`/app/capabilities` 的 200 证明宿主在服务、门禁跑得起来。它不证明某个业务页面在浏览器里可用：本命令不构建
控制台界面，也不打开浏览器。

## 给没参与过的人：复读清单

1. Docker Desktop 在跑；端口 48191 / 39871 / 39872 空闲。
2. 跑 `bash scripts/host-up.sh --gates`。
3. 应看到 `PASS host-up` 行与四行 `0 failed` 的门禁读数。
4. 有异常就看 `target/host-up/readings.txt`。
5. 收尾跑 `bash scripts/host-up.sh down --datastore`；确认三个端口重新空闲。
