# AI 建议 vs JavaEE8 基线 — 冲突记录（实验四 / 五 / 七 / 八共用）

课程基线：**Java EE 8 + `javax.*` + Tomcat 9 + MySQL 8 + JDBC**。AI 助手在生成代码、依赖和部署方案时，默认倾向输出较新的 Jakarta EE / Spring Boot 生态，必须逐条识别并拒绝。

| # | AI 建议内容 | 冲突点 | 我的处置 | 验证结果 |
|---|-------------|--------|----------|----------|
| 1 | `pom.xml` 用 `jakarta.servlet-api:6.1.0` + `jersey-container-servlet:4.0.0-M2` + `weld-se-core:6.0.3` | Jakarta EE 10 命名空间 `jakarta.*`，课程要求 JavaEE8 `javax.*`；Jersey 4 / Weld 6 只跑在 Tomcat 10+ | 拒绝。改为 `javax.servlet-api:4.0.1`(provided)、`jersey-*:2.35`、`jersey-hk2`，移除 Weld/CDI 依赖与 `beans.xml` | `./mvnw -DskipTests package` 构建成功，`git grep -n jakarta` 无输出 |
| 2 | 源码 `import jakarta.ws.rs.*` / `jakarta.servlet.annotation.WebListener` | 包名全称属于 Jakarta EE 9+，Tomcat 9 的 `javax.servlet` 类加载不到 | 拒绝。17 个 Java 文件统一改回 `javax.ws.rs.*` / `javax.servlet.*`；新增 Servlet 3.1 `web.xml` 显式注册 Jersey 2.x | Tomcat 9 启动无 `ClassNotFoundException`，`/api/*` 可访问 |
| 3 | 运行配置建议用 IDE 里现成的 **Tomcat 11.0.22**，或"直接升级到 Tomcat 10" | Tomcat 10+ 只支持 `jakarta.servlet`，`javax.*` 应用会全部 404 | 拒绝。重新下载 **Apache Tomcat 9.0.98**，运行配置切到 9.x；Dockerfile 固定 `FROM tomcat:9-jdk8` | `catalina.bat version` 输出 9.0.98；WAR 部署后健康检查通过 |
| 4 | "换成 Spring Boot 3 内嵌容器就不用管版本了" | Spring Boot 3 强制 Jakarta EE 9+，且脱离课程 JavaEE8 分层要求 | 拒绝。保留 Servlet + JAX-RS + Service + JDBC 四层结构，不使用 Spring Boot | 分层目录与 `web.xml` 保持不变 |
| 5 | 用 H2 文件库 `jdbc:h2:file:~/.qimo-tax/taxdb` 免安装数据库 | 课程要求 MySQL 8；且 H2 的 `CREATE INDEX IF NOT EXISTS` 语法在 MySQL 8 会报错 | 拒绝。改用 `mysql-connector-j:8.0.33` + `sql/init.sql`，索引写进 `CREATE TABLE` | MySQL 8 导入脚本成功，8 张表创建，应用自动写入演示数据 |
| 6 | 数据库连接串、账号口令直接写在 `Database.java` 里 | 安全性审查：口令硬编码，云服务器 / Docker 无法替换 | 拒绝。改为 `系统属性 > 环境变量 > db.properties > 默认值` 四级外置，模板 `db.properties.example`，`.env.example` | 通过 `TAX_DB_URL/USER/PASSWORD` 注入生效，`db.properties` 被 `.gitignore` 排除 |

## 实验五：AI 生成代码的三层审查记录（节选）

| 审查位置 | AI 原始输出 | 审查发现 | 处置 | 依据 |
|----------|-------------|----------|------|------|
| `DeclarationService.buildSearch()` | 字符串拼接 `WHERE ... + keyword` | **安全性**：SQL 注入风险 | 拒绝，改为 `?` 占位符 + `List<Object> params` 参数绑定 | 所有用户输入必须参数化 |
| `AuthService.login()` / `AuthContext` | 直接从请求头取用户 ID 当作身份 | **安全性 / 越权**：可伪造身份访问他人申报 | 拒绝，改为服务端 Token→User 查表并做角色隔离（`assertAccess`） | 身份必须服务端校验 |
| `Database.getConnection()` | 每次调用都新建连接且未关闭 | **可维护性**：连接泄漏、资源未关闭 | 修改，统一 try-with-resources | JDBC 资源必须显式关闭 |
| `DeclarationService.create()` | 只做 CRUD，不校验金额与所属期 | **正确性**：负数金额、日期倒置也能入库 | 修改，增加 4 条业务规则与状态机校验 | 业务规则不能只有 CRUD |

## 实验七：AI 辅助加固的兼容性判断

- 建议：`docker-compose.yml` 用 `depends_on` + `healthcheck` 等 MySQL 就绪后再启动应用 → **适用**，与 Tomcat 9 / JavaEE8 无关，属于编排层能力，已采纳。
- 建议：Dockerfile 用 `FROM tomcat:latest` → **不适用**，latest 当前为 Tomcat 11（Jakarta），`javax.*` WAR 会 404；已固定为 `tomcat:9-jdk8`。
- 建议：部署脚本里用 `jakarta.*` 的微服务健康检查端点 → **不适用**，本项目是 JavaEE8 单体 WAR，改为自建 `health.jsp` + `scripts/verify.sh`。
