# 税务业务基础管理系统（纳税人 / 申报 / 审核 / 查询）

一句话功能描述：管理员、审核员与纳税人登录后，围绕「纳税人档案 → 纳税申报 → 审核 → 缴款 / 发票 / 统计查询」完成一条有业务规则约束的税务基础业务闭环。

## 技术栈（课程固定基线）

| 层次 | 选型 |
|------|------|
| 规范 | **Java EE 8**，全部使用 `javax.*` 包名（`javax.servlet.*` 4.0.1、`javax.ws.rs.*` 2.1） |
| Web 容器 | **Apache Tomcat 9.0.x**（Servlet 4.0 / JSP 2.3），**禁止 Tomcat 10+** |
| REST | Jersey 2.35（`jersey-container-servlet` + Jackson + HK2） |
| 持久层 | 原生 **JDBC + MySQL 8.0**（`mysql-connector-j` 8.0.33），DAO 全部使用 `PreparedStatement` |
| 前端 | 原生 HTML / CSS / JavaScript + JSP 健康检查页，无前端框架 |
| 构建 | Maven 3.9.6（`mvnw` 内置 wrapper），`maven.compiler.release=8` |
| 部署 | 本地 Tomcat 9 WAR、Docker Compose（Tomcat 9 镜像 + MySQL 8 容器） |

> 仓库中不得出现 `jakarta.*`、Tomcat 10+ 配置或 Jakarta EE 依赖。可用 `git grep -n jakarta` 自检；历史冲突案例见 [docs/AI-CONFLICT-LOG.md](docs/AI-CONFLICT-LOG.md)。

## 业务实体与核心用例

实体：`Taxpayer`（纳税人）、`TaxDeclaration`（申报单）、`AuditRecord`（审核记录）、`TaxType`（税种）、`Payment`（缴款）、`Invoice`（发票）、`User`（账号）、`OperationLog`（操作日志）。

核心用例：
1. 登录 / 注销（Token 会话，停用账号禁止登录）。
2. 纳税人档案列表、条件查询、新增 / 编辑（纳税人识别号唯一、注销状态校验）。
3. 新增纳税申报（计税金额 ≥ 0、所属期起止合法、注销纳税人 / 停用税种禁止申报，税额 = 计税金额 × 税率）。
4. 提交申报 → 审核通过 / 驳回，全流程写 `audit_record` 留痕（**已提交 / 已审核的申报不允许再修改或删除**）。
5. 缴款登记、发票开具、统计看板与多条件查询（按角色做数据隔离，纳税人只能看自己的数据）。

真实业务规则示例：`DeclarationService.create()` 校验「已注销纳税人不能申报」「该税种已停用，不能申报」「计税金额不能小于 0」「所属期起始日期不能晚于结束日期」；`submit()` / `update()` 校验状态机；`AuditService` 强制写审核人、审核时间与意见。

演示账号（首次启动由 `SeedData` 自动写入）：

| 账号 | 口令 | 角色 |
|------|------|------|
| `admin` | `admin123` | 系统管理员 |
| `auditor` | `audit123` | 审核员 |
| `taxpayer` | `demo123` | 纳税人（只能查看本人数据） |

## 分层结构

```
src/main/java/com/example/qimo/
├── config/      Database(MySQL JDBC)、DatabaseInitializer(@WebListener)、异常映射、CORS 过滤器
├── model/       8 个业务实体 + 分页/登录 DTO
├── resource/    JAX-RS 资源层（@Path / @GET / @POST），仅做参数接收与响应封装
├── service/     业务规则、状态机、权限校验、SQL 组装（PreparedStatement 参数化）
└── util/        AuthContext、PasswordUtil、SqlUtil、Statuses 等
src/main/webapp/
├── login.html / index.html      前端页面
├── assets/js/                   API 封装与各页面逻辑
├── health.jsp                   健康检查（含数据库连通性）
└── WEB-INF/web.xml              Servlet 3.1 描述符，显式注册 Jersey 2.x
sql/init.sql                     MySQL 8 建库建表脚本
scripts/verify.sh                部署后一键验证脚本
```

## 本地开发启动方式

```bash
# 1. 准备 MySQL 8，并执行建库脚本（详见 DEPLOY.md）
mysql -h 127.0.0.1 -P 3307 -u root < sql/init.sql

# 2. 配置连接（三选一：环境变量 / db.properties / JVM 参数）
cp src/main/resources/db.properties.example src/main/resources/db.properties
# 编辑 db.properties 填入实际地址、账号、口令；该文件已被 .gitignore 排除

# 3. 构建 WAR
./mvnw clean package -DskipTests        # 产物 target/qimo.war

# 4. 部署到 Tomcat 9（不要部署到 Tomcat 10/11，javax.* 应用会 404 / ClassNotFound）
cp target/qimo.war "$CATALINA_HOME/webapps/qimo.war"
"$CATALINA_HOME/bin/catalina.bat" run

# 5. 验证
bash scripts/verify.sh http://127.0.0.1:8080/qimo
# 浏览器访问 http://127.0.0.1:8080/qimo/login.html
```

应用上下文路径为 `/qimo`，REST 接口前缀 `/qimo/api/`，健康检查 `/qimo/health.jsp`。

## 部署方式

完整可复现步骤（含 Docker Compose 一键启动、命令级记录、故障分支）见 **[DEPLOY.md](DEPLOY.md)**。

部署工件清单：`Dockerfile`、`docker-compose.yml`、`.env.example`、`DEPLOY.md`、`sql/init.sql`、`src/main/resources/db.properties.example`、`src/main/webapp/health.jsp`、`scripts/verify.sh`。

## 配对部署验证

> 本节为实验六 / 七 / 八要求的证据登记位，需由搭档在**其本人环境**中按 `DEPLOY.md` 从 `git clone` 开始独立部署后，由双方共同填写并附截图 / issue 链接；未实际完成前不得填写「成功」。

| 项目 | 内容 |
|------|------|
| 搭档姓名 | 待登记 |
| 搭档独立部署我的项目的结果 | 待登记（成功 / 部分成功 / 未成功 + 说明） |
| 搭档环境 | 待登记（OS / JDK / Maven / Tomcat 9 / MySQL 8 / 容器运行时） |
| 证据 | 待补：搭档仓库中对我项目的部署记录、GitHub issue 链接或截图 |
| 我部署搭档项目 | 见实验六报告与 [docs/PAIR-DEPLOY.md](docs/PAIR-DEPLOY.md) |

## 实验进度

| 实验 | 内容 | 仓库对应产出 |
|------|------|--------------|
| 实验四 | AI 辅助编程入门、正式选题、初始 MVP | 分层源码、冲突记录 `docs/AI-CONFLICT-LOG.md` |
| 实验五 | 核心业务闭环、三层代码审查、首次外部部署 | `DeclarationService` / `AuditService`、`DEPLOY.md`、`Dockerfile` |
| 实验六 | 独立部署搭档项目 | `docs/PAIR-DEPLOY.md`（部署记录与文档评分） |
| 实验七 | 双向部署确认、部署加固 | 配置外置、`health.jsp`、`scripts/verify.sh`、`docker-compose.yml` |
| 实验八 | 最终提交与课程总结 | 本 README、部署工件清单、commit 历史 |
