# 班级成绩管理系统（Java EE 课程设计）

基于 **Servlet + JSP + JDBC + MySQL** 的经典 Java EE 应用：登录后教师录入 / 维护成绩，学生查询本人成绩单，教师查看班级统计报表、导出 Excel、打印报表，关键操作留审计日志。

本项目已在 **IntelliJ IDEA 2024 + JDK 21 + Tomcat 9.0 + MySQL 8.0** 下实际运行通过。

---

## 一、技术栈

- 表现层：JSP + JSTL（`javax.servlet` 命名空间）
- 控制层：Servlet 3.1（注解 `@WebServlet` 映射，`web.xml` 做全局配置）
- 数据层：原生 JDBC + `PreparedStatement`（无 ORM，SQL 全部集中在 DAO）
- 数据库：MySQL 8.0（兼容 5.7），库名 `grade_db`，字符集 `utf8mb4`
- 导出：Apache POI 5.2.5 生成真正的 `.xlsx`
- 构建：Maven（war 打包），`maven.compiler.release=17`
- 服务器：**Tomcat 9.x（必须 9，10/11 是 jakarta 命名空间，不兼容）**

## 二、运行步骤（IDEA）

### 第 1 步：一键建库

```bash
mysql -u root -p --default-character-set=utf8mb4 < db/schema.sql
```

脚本会创建 `grade_db`、`score` 表（含唯一索引与统计索引）、`audit_log` 表，并插入 22 名学生 4 门科目共 88 条示例成绩（五档分数齐全，固定种子可复现）。

已经跑过旧版脚本、库里有数据不想重建的，执行升级脚本：

```bash
mysql -u root -p --default-character-set=utf8mb4 grade_db < db/upgrade_v1.1.sql
```

> 关于 `sql/grade_db.sql`：这是早期版本的初始化脚本（已废弃，仅作历史记录保留），内容为建库 + 成绩表 + 12 条示例成绩，**新环境不要再用它**；一键建库请执行上面的 `db/schema.sql`。

### 第 2 步：配置数据库连接

```bash
copy src\main\resources\application.properties.example src\main\resources\application.properties
```

然后改 `application.properties` 里的 `db.user` / `db.password`（模板见 `application.properties.example`）。
该文件含本机密码，已在 `.gitignore` 中排除，不进仓库。

### 第 3 步：用 IDEA 打开并配置 Tomcat

1. `File → Open` 选择 `pom.xml`，以 Maven 项目导入，等依赖下载完成；
2. `File → Project Structure → Project`：SDK 选 17 或 21，Language Level 17；
3. `Run → Edit Configurations → + → Tomcat Server → Local`：
   - Application server 选本机 Tomcat 9 目录；
   - 切到 **Deployment** 标签页：点 `+` → `Artifact` → 选择 `grade-management:war exploded`（若用打包方式，也可把 `target/grade-management.war` 添加到部署列表）；
   - 回到 Server 标签，Application context 填 `/grade-management`；
4. 运行，访问 `http://localhost:8080/grade-management/`。

> 版本兼容性说明：本项目控制层使用 **Servlet 3.1 / `javax.servlet` 命名空间**，不依赖 Tomcat 9 的私有扩展 API；必须运行在 Tomcat 9.x（`javax.servlet` 体系）。Tomcat 10/11 已切换为 `jakarta.servlet` 命名空间，直接部署会出现 `NoClassDefFoundError: javax/servlet/http/HttpServlet`，不能兼容；JDK 要求 17 或 21。

命令行等价方式：`mvn clean package`，把 `target/grade-management.war` 丢进 Tomcat 的 `webapps/`。

### 第 4 步：登录

| 角色 | 账号 | 密码 | 可用功能 |
| --- | --- | --- | --- |
| 教师 | `teacher` | `123456` | 录入/删除成绩、统计报表、导出、操作日志、查看任意学生 |
| 学生 | 本人学号，如 `2024001` | `123456` | 只看本人成绩单、导出本人成绩 |

账号与密码都在 `application.properties` 里配置；密码字段支持明文，也支持 `pbkdf2$...` 哈希（运行 `com.grade.util.PasswordUtil` 的 main 方法生成）。连续登录失败 5 次锁定 5 分钟（可配置）。

## 三、目录说明

```
grade-management-javaee
├── README.md                       # 本文件：题目、技术栈、运行、目录、AI 声明
├── AI_LOG.md                       # AI 工具使用记录（时间/工具/提示要点/采纳与修改）
├── .gitignore                      # 排除 target、IDE 工作区、数据库配置、密钥、日志
├── pom.xml                         # Maven：war 打包、JDK 17、JSTL、MySQL 驱动、POI
├── db/                             # 数据库脚本（一键建库）
│   ├── schema.sql                  # 建库 + 建表 + 索引 + 初始化数据
│   └── upgrade_v1.1.sql            # 旧库升级：补唯一索引 + 建 audit_log
├── sql/
│   └── grade_db.sql                # 早期废弃初始化脚本（历史记录，新环境勿用）
├── docs/
│   ├── 需求/需求规格说明书.md        # 用例图、用例描述、功能/非功能清单、验收标准（v0.2 定稿）
│   ├── 设计/架构设计说明书.md        # 分层图、模块图、部署图、ADR、非功能措施
│   ├── 设计/数据库设计说明书.md      # E-R、表结构、索引与查询的对应关系
│   ├── 设计/接口清单.md             # 全部 Servlet 路由、参数、权限、返回
│   ├── 测试/测试用例集.md           # 功能/异常/安全用例与预期结果
│   ├── 测试/测试报告.md             # 实际执行结果与结论
│   ├── 测试/缺陷登记与回归记录.md    # 缺陷单与回归结论
│   ├── 演示/操作指引.md             # 中期演示步骤、异常案例与故障排查
│   ├── 安全自查表.md                # 逐项自查（注入、越权、CSRF、密码存储…）
│   ├── 部署说明.md                  # 环境准备、部署步骤、常见故障
│   ├── 工程总结报告.md              # 目标达成、问题与解决、改进方向
│   ├── 评审迭代记录.md              # 三轮文档迭代（v0.1 → v0.2 → 终轮）
│   └── 提交与分支指引.md            # 分支模型、提交信息规范、标签与自检（由本人执行）
└── src/main/
    ├── java/com/grade/
    │   ├── model/Score.java                # 成绩实体（isPass / 等级）
    │   ├── util/AppConfig.java             # 读配置：-D 参数 → 环境变量 → properties
    │   ├── util/DBUtil.java                # 连接获取与统一关闭
    │   ├── util/AuthUtil.java              # 角色常量、账号密码校验、限流参数
    │   ├── util/PasswordUtil.java          # PBKDF2 哈希与校验（兼容明文配置）
    │   ├── util/CsrfUtil.java              # CSRF 令牌生成/校验/轮换
    │   ├── util/Validation.java            # 统一输入校验（学号/姓名/科目/成绩/凭据）
    │   ├── filter/EncodingFilter.java      # UTF-8 编码
    │   ├── filter/AuthFilter.java          # 登录校验 + 角色权限
    │   ├── filter/CsrfFilter.java          # 所有 POST 的 CSRF 校验
    │   ├── service/AuditService.java       # 审计日志服务层（解耦 Servlet 与 DAO）
    │   ├── dao/ScoreDAO.java               # 全部成绩 SQL（CRUD + 统计 + 原子 upsert + 分页）
    │   ├── dao/AuditDAO.java               # 操作日志写入与查询
    │   └── servlet/                       # Home/Login/Logout/Teacher/Student/Stat/Export/Audit
    ├── resources/application.properties(.example)
    └── webapp/
        ├── WEB-INF/web.xml                # 编码、JSP 编码、Session 30 分钟、错误页
        ├── WEB-INF/jspf/header.jspf、footer.jspf
        ├── css/style.css
        └── index/home/login/teacher/student/stat/audit/forbidden/error.jsp
```

## 四、功能一览

- **首页 `/home`**：工作台。五个概况数字（学生数、成绩条数、平均分、及格率、优秀率）+ 快捷入口 + 最近 6 条录入，未登录只读。
- **教师录入 `/teacher`**（教师）：录入 / 更新 / 删除成绩；同一学生同一科目重复提交自动覆盖；按学号、姓名、科目检索，按成绩或时间排序。
- **学生查询 `/student`**：个人平均分、及格率、最高 / 薄弱科目、与班级同科平均的差值；学生账号登录后锁定本人学号。
- **统计报表 `/stat`**（教师）：报表摘要、五档分数段分布、学生排名前 8、各科平均分与及格率，可打印 A4。
- **导出 `/export`**：POI 生成 `.xlsx`，六列（学号 / 姓名 / 科目 / 成绩 / 等级 / 是否及格，不含录入时间），统一黑色「等线」，冻结表头 + 自动筛选；导出全班时附班级平均分与及格率。成绩按页分批读取、边读边写出（`pageSize` 默认 500），避免大结果集一次性加载。学生只能导出本人。`?format=csv` 可导出 UTF-8 CSV。
- **操作日志 `/audit`**（教师）：登录成功 / 失败 / 锁定、保存、删除、导出的记录，含账号、角色、详情、IP、时间。

## 五、安全与健壮性措施

- **密码存储**：`PasswordUtil` 提供 PBKDF2WithHmacSHA256（12 万次迭代、16 字节随机盐），配置值以 `pbkdf2$` 开头即按哈希校验。
- **SQL 注入**：所有 SQL 走 `PreparedStatement` 参数绑定，无字符串拼接。
- **越权**：`AuthFilter` 按角色拦截，学生访问 `/teacher`、`/stat`、`/audit` 返回 403；导出与查询在后端强制使用 session 中的学号，改地址栏无效。
- **CSRF**：`CsrfFilter` 校验全部 POST 的 `_csrf` 令牌，登录成功后轮换令牌。
- **重复提交 / 并发**：`INSERT ... ON DUPLICATE KEY UPDATE` 单语句原子写入，依赖唯一索引；POST 后 302 重定向（PRG），刷新不会重复提交。
- **暴力破解**：连续失败 5 次锁定 5 分钟；登录成功后 `invalidate` 旧 session 防会话固定。
- **非法参数**：`Validation` 统一校验学号格式、姓名、科目、成绩 0~100、凭据长度与控制字符，错误提示直接回显页面。
- **审计**：关键操作写 `audit_log`，写入失败不阻断业务。

## 六、AI 工具使用声明

本项目在开发过程中使用 AI 编程助手（豆包 / Doubao）辅助完成代码重构、SQL 与文档草稿；所有 AI 产出均经本人阅读、实际运行验证后采纳，使用过程按课程要求在 `AI_LOG.md` 中逐条留痕（时间、工具、目的、提示要点、产出摘要、采纳与修改情况）。本人能够解释并现场修改系统的核心实现（分层结构、权限过滤链、POI 导出、原子 upsert、统计 SQL）。

## 七、常见问题

1. **404**：context 是 `/grade-management`，访问地址必须带这个前缀。
2. **`The absolute uri: http://java.sun.com/jsp/jstl/core cannot be resolved`**：`WEB-INF/lib` 缺 JSTL，用 `war exploded` 部署或先 `mvn clean package`，不要把 `src/main/webapp` 当 docBase。
3. **中文乱码**：确认 `EncodingFilter` 生效、IDEA 文件编码 UTF-8、库表为 `utf8mb4`。
4. **500 数据库错误**：MySQL 未启动 / 密码不对 / 没建库；MySQL 8 需 URL 带 `allowPublicKeyRetrieval=true`（已默认）。
5. **`NoClassDefFoundError: javax/servlet/http/HttpServlet`**：用了 Tomcat 10+，换 Tomcat 9。
6. **端口占用**：改 Tomcat HTTP 端口，同步改访问地址。
7. **导出的是真 Excel 吗**：是，POI 写的 `.xlsx`，不是 CSV 改后缀。
8. **一直回到登录页**：浏览器禁用 Cookie（登录靠 `JSESSIONID`）；或用了 `-Dauth.teacher.password=...` 覆盖导致密码不符。
9. **「表单已过期或来源校验失败」**：CSRF 令牌失效（长时间停留或换了 session），回到页面刷新后重新提交。
10. **数据库没有 `audit_log` 表**：执行 `db/upgrade_v1.1.sql`（或重新执行 `db/schema.sql`）。

## 八、数据库设计（简版）

`score`：`id` 主键自增、`student_id` 学号、`student_name` 姓名、`subject` 科目、`score` DECIMAL(5,2) 0~100、`input_time` 录入时间。唯一索引 `uk_student_subject(student_id, subject)` 保证一人一科一条并支撑原子 upsert；`idx_subject`、`idx_score` 服务统计查询；学号查询走唯一索引最左前缀，故不重复建索引。

`audit_log`：`actor` 账号、`role` 角色、`action` 操作、`detail` 详情、`ip` 来源、`created_at` 时间；`idx_created_at` 支撑日志页倒序取最近 N 条，`idx_actor` 支撑按人追溯。

详细 E-R、索引与查询的匹配关系见 `docs/设计/数据库设计说明书.md`。
