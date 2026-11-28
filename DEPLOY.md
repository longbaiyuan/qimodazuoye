# DEPLOY.md — 税务业务基础管理系统部署手册

> 目标：**一个没有参与开发的人，照着这份文档可以从零把系统跑起来**。
> 技术基线固定：Java EE 8 / `javax.*` / **Tomcat 9** / **MySQL 8**。不要拿 Tomcat 10/11 来跑，它们只认 `jakarta.*`，会导致接口全部 404。

---

## 0. 环境前提（必须先确认）

| 组件 | 版本要求 | 本机验证命令 | 说明 |
|------|----------|--------------|------|
| 操作系统 | Windows 10/11、Linux、macOS 均可 | `ver` / `uname -a` | 文档命令以 Git Bash / bash 为例，Windows 可用 `*.bat` 同名脚本 |
| JDK | JDK 8 / 11（编译用 JDK 21 `--release 8` 亦可） | `java -version` | 运行时建议 JDK 8 或 11，与 JavaEE8 匹配 |
| Maven | 3.9.6（仓库已带 `mvnw`，无需另装） | `./mvnw -v` | Windows 用 `mvnw.cmd -v` |
| Tomcat | **9.0.x**（本文实测 9.0.98） | `catalina.bat version` / `./catalina.sh version` | 检查 `Server version: Apache Tomcat/9.0.x` |
| MySQL | 8.0.x | `mysql --version` | 也可用 Docker 内的 `mysql:8.0` |
| Docker（方式二） | Docker 20+ / Compose v2 | `docker compose version` | 方式一不需要 Docker |

端口约定：Tomcat HTTP `8080`；MySQL 本地演示用 `3307`（避免与系统已装的 3306 实例冲突）；Docker Compose 内部 MySQL 用 `3306`。如果端口被占用，见 §6 故障分支。

---

## 1. 获取代码

```bash
git clone https://github.com/longbaiyuan/qimodazuoye.git
cd qimodazuoye
git log --oneline -5                 # 确认拿到的是最新提交
```

## 2. 构建 WAR

```bash
./mvnw clean package -DskipTests    # Windows: mvnw.cmd clean package -DskipTests
ls -lh target/qimo.war              # 产物约 10 MB
```

构建使用 `javax.servlet-api:4.0.1`(provided)、`jersey-container-servlet:2.35`、`jersey-media-json-jackson:2.35`、`jersey-hk2:2.35`、`mysql-connector-j:8.0.33`。可用下面命令自检基线：

```bash
git grep -n "jakarta" || echo "OK: 无 jakarta 残留"
grep -n "javax.servlet\|jersey.version\|mysql-connector" pom.xml
```

`web.xml` 显式注册 `org.glassfish.jersey.servlet.ServletContainer`，映射 `/api/*`，因此上下文路径 `/qimo` 下接口为 `/qimo/api/*`。

## 3. 数据库初始化

### 3.1 方式 A：已有 MySQL 8 实例

```bash
# 若使用 3307 的独立实例（推荐，不影响系统 3306 服务）
mysql -h 127.0.0.1 -P 3307 -u root --default-character-set=utf8mb4 < sql/init.sql
mysql -h 127.0.0.1 -P 3307 -u root -e "SHOW TABLES FROM taxdb;"
```

> Windows 下 `mysql < 脚本.sql` 必须带 `--default-character-set=utf8mb4`，否则 UTF-8 中文会报 `ERROR 1366 Incorrect string value`。

`sql/init.sql` 只负责 `CREATE DATABASE taxdb` 与 8 张表；**演示数据（4 个账号、5 个纳税人、4 个税种、申报/审核/缴款/发票样例）由应用首次启动时 `SeedData.seed()` 自动写入**，不需要手动 INSERT。建表语句与 `Database.createSchema()` 完全一致且都带 `IF NOT EXISTS`，先跑脚本或让应用自建表都可以，不会冲突。

### 3.2 方式 B：没有 MySQL，用 Docker 起一个

```bash
docker run -d --name tax-mysql -p 3307:3306 \
  -e MYSQL_ROOT_PASSWORD=taxdemo -e MYSQL_DATABASE=taxdb \
  -v "$PWD/sql/init.sql:/docker-entrypoint-initdb.d/init.sql:ro" \
  mysql:8.0 --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci
```

### 3.3 数据库连接配置（三选一，密码不进仓库）

优先级：`-Dtax.db.*` JVM 参数 > 环境变量 `TAX_DB_*` > `classpath:db.properties` > 内置默认值。

```bash
# 推荐：环境变量（Docker / 云服务器都适用）
export TAX_DB_URL="jdbc:mysql://127.0.0.1:3307/taxdb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
export TAX_DB_USER=root
export TAX_DB_PASSWORD=

# 或：复制模板为本地配置（已被 .gitignore 排除）
cp src/main/resources/db.properties.example src/main/resources/db.properties
# 编辑 db.properties 里的 url/user/password
```

内置默认值即上面的 3307 + root + 空密码，仅用于本机教学演示；生产环境必须显式设置口令。

---

## 4. 部署方式一：Tomcat 9 直接部署 WAR（本机 / 云服务器）

```bash
# 4.1 下载并解压 Tomcat 9（示例 9.0.98）
curl -L -o apache-tomcat-9.0.98.zip \
  https://archive.apache.org/dist/tomcat/tomcat-9/v9.0.98/bin/apache-tomcat-9.0.98-windows-x64.zip
unzip -q apache-tomcat-9.0.98.zip
export CATALINA_HOME="$PWD/apache-tomcat-9.0.98"
"$CATALINA_HOME/bin/catalina.bat" version       # Linux: ./bin/catalina.sh version

# 4.2 确认是 9.x，再部署 WAR（WAR 文件名决定上下文路径）
cp target/qimo.war "$CATALINA_HOME/webapps/qimo.war"

# 4.3 启动（Linux：./bin/catalina.sh run）
export JAVA_HOME="C:/Program Files/Java/jre1.8.0_491"   # 按实际 JDK 路径调整
"$CATALINA_HOME/bin/catalina.bat" run
```

云服务器（Linux）等价命令：

```bash
wget https://archive.apache.org/dist/tomcat/tomcat-9/v9.0.98/bin/apache-tomcat-9.0.98.tar.gz
tar -xzf apache-tomcat-9.0.98.tar.gz -C /opt
sudo useradd -r -m -U -d /opt/tomcat -s /bin/false tomcat
sudo cp target/qimo.war /opt/tomcat/webapps/qimo.war
sudo /opt/tomcat/bin/catalina.sh run          # 或注册 systemd 服务
sudo ufw allow 8080/tcp                       # 云服务器还需在安全组放行 8080
```

启动日志出现 `Deployment of web application archive ... qimo.war has finished` 即部署完成。

## 5. 部署方式二：Docker Compose 一键启动（推荐给搭档 / 教师复现）

```bash
cp .env.example .env            # 按需修改 MYSQL_ROOT_PASSWORD / APP_PORT
./mvnw clean package -DskipTests
docker compose up -d --build
docker compose ps
docker compose logs -f app
```

`docker-compose.yml` 会启动 `mysql:8.0` 与基于 `tomcat:9-jdk8` 的应用容器，MySQL 先通过 healthcheck 再启动应用，初始化脚本自动挂载到 `/docker-entrypoint-initdb.d/`。停止：`docker compose down`（加 `-v` 会清掉数据卷）。

## 6. 验证访问方式

```bash
# 6.1 健康检查页（同时探测数据库连通性，返回纯文本 OK 或 FAIL）
curl -fsS http://127.0.0.1:8080/qimo/health.jsp

# 6.2 登录拿 Token
TOKEN=$(curl -fsS -X POST http://127.0.0.1:8080/qimo/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | python -c "import sys,json;print(json.load(sys.stdin)['token'])")
echo "$TOKEN"

# 6.3 带 Token 访问受保护接口
curl -fsS -H "Authorization: Bearer $TOKEN" \
  'http://127.0.0.1:8080/qimo/api/taxpayers?page=1&size=10'

# 6.4 一键验证脚本（健康检查 + 登录 + 纳税人列表 + 申报列表）
bash scripts/verify.sh http://127.0.0.1:8080/qimo

# 6.5 浏览器
# http://127.0.0.1:8080/qimo/login.html   （admin / admin123）
# 外部访问把 127.0.0.1 换成服务器公网 IP，例如 http://<公网IP>:8080/qimo/login.html
```

核心业务闭环验证顺序：登录 → 纳税人列表 → 新增申报（计税金额 / 所属期校验）→ 提交审核 → 审核通过 → 列表状态变为「已审核」→ 查询统计看板。若输入负数金额、起止日期倒置、或对已注销纳税人申报，应返回 `400` 与明确中文错误提示。

## 7. 常见问题（故障分支）

| 现象 | 原因 | 排查与修复 |
|------|------|------------|
| 接口全 404 / `ClassNotFoundException: javax.servlet.*` | **用了 Tomcat 10 / 11**（只支持 `jakarta.*`） | `catalina.bat version` 确认必须是 `9.0.x`；换成 Tomcat 9，不要改包名去迁就容器 |
| `jakarta.*` 编译报错 | 依赖被误升级到 Jakarta EE 9+ | 检查 `pom.xml` 版本，执行 `git grep -n jakarta`；本项目只允许 `javax.*` |
| `Communications link failure` / `数据库初始化失败` | MySQL 没启动、端口或口令不对 | `mysql -h 127.0.0.1 -P 3307 -u root -e "SELECT 1"`；核对 `TAX_DB_URL`；确认安全组/防火墙放行 |
| `Access denied for user 'root'` | 口令不一致 | 用 `TAX_DB_PASSWORD` 显式注入，或复制 `db.properties.example` 填写；不要硬编码到源码 |
| `ERROR 1366 Incorrect string value` | Windows mysql 客户端按 GBK 读 UTF-8 脚本 | 导入时加 `--default-character-set=utf8mb4` |
| `Port 8080 required ... already in use` | 端口冲突（本机可能还有 Tomcat 11） | 改 `$CATALINA_HOME/conf/server.xml` 的 `<Connector port="8081">`，或 `netstat -ano \| findstr 8080` 找到占用进程后停掉 |
| WAR 未解压、页面 404 | Tomcat 没权限写 webapps / WAR 拷贝不完整 | 看 `logs/catalina.*.log`，确认 `qimo.war` 大小完整、目录属主正确，必要时手动解压或重启 |
| 上下文路径错误，静态页 404 | WAR 名不是 `qimo.war`，或访问了根路径 | 上下文路径 = WAR 文件名；必须访问 `/qimo/login.html`，接口是 `/qimo/api/*`；改名为 `ROOT.war` 可去掉前缀 |
| 登录成功但列表为空 | 种子数据未写入 | `SELECT COUNT(*) FROM taxdb.sys_user;` 应为 4；首次启动由 `SeedData` 写入，删库后重启会重新写入 |
| CORS / 前端取不到数据 | 前端 `API.base='api'` 是相对路径 | 必须与页面同域访问（通过 `/qimo/login.html` 进入），不要直接用 `file://` 打开 HTML |
| Docker 里应用连不上 MySQL | 用了 `127.0.0.1` 而不是服务名 | Compose 内必须写 `jdbc:mysql://mysql:3306/taxdb`，且 `depends_on: condition: service_healthy` |
| 列表接口 500：`Every derived table must have its own alias` | 从 H2 迁到 MySQL 8 后，统计 SQL `SELECT COUNT(*) FROM (...)` 的派生表必须有别名（H2 不要求） | 已在 7 个 Service 的 `count()` 中统一改为 `) AS _cnt`，重新打包部署后 `scripts/verify.sh` 全部通过 |
| 热部署替换 WAR 后偶发 500：`非法访问：此Web应用程序实例已停止` | Tomcat 取消部署旧上下文与部署新 WAR 之间有约 3~5 秒空窗，此时请求会打到已停止的 ClassLoader | 等待 `catalina` 日志出现 `deployWAR ... has finished` 后再访问；正式部署建议 stop → 换 WAR → start，而不是直接覆盖 |
| 启动日志警告 JDBC 驱动未注销 | Web 应用停止时 MySQL 驱动的 `AbandonedConnectionCleanupThread` 未主动关闭 | 属 Tomcat 卸载告警，不影响本次运行；彻底做法是在 `ServletContextListener.contextDestroyed()` 中调用 `AbandonedConnectionCleanupThread.checkedShutdown()` |

> 本次真实排查记录：`scripts/verify.sh` 第一次执行时纳税人列表返回 500，从 `logs/catalina.*.log` 定位到 `TaxpayerService.count()` 的派生表缺别名，批量修复 7 处后二次验证全部通过；另有一次 500 发生在热部署空窗期，等待部署完成日志后消失。失败记录同样保留，不只写「部署成功」。

## 8. 部署工件清单（仓库实际路径）

| 工件 | 路径 |
|------|------|
| 镜像定义 | `Dockerfile` |
| 一键编排 | `docker-compose.yml` |
| 环境变量模板 | `.env.example` |
| 数据库初始化 | `sql/init.sql` |
| 配置模板 | `src/main/resources/db.properties.example` |
| 健康检查页 | `src/main/webapp/health.jsp` |
| 部署后验证脚本 | `scripts/verify.sh` |
| 本手册 | `DEPLOY.md` |
| 项目说明 / 配对部署验证 | `README.md` |
| 冲突与配对记录 | `docs/AI-CONFLICT-LOG.md`、`docs/PAIR-DEPLOY.md` |

## 9. 本次部署实测记录（2026-11-28）

- `catalina.bat version` → Apache Tomcat/9.0.98；JDK 1.8.0_491；MySQL 8.0.46（127.0.0.1:3307）。
- `./mvnw clean package -DskipTests` → `target/qimo.war`（9,919,922 字节）构建成功。
- `bash scripts/verify.sh http://127.0.0.1:8080/qimo` → 健康检查 OK、登录返回 Token、纳税人/申报列表返回真实数据、负数计税金额 HTTP 400。
- 首次验证出现 500 `Every derived table must have its own alias`，修复 7 处后二次验证全部通过；另一次 500 出现在热部署空窗期。
- Git Bash 下 `catalina.sh` 因 `CATALINA_HOME` 含冒号无法启动，改用 `catalina.bat run`。
