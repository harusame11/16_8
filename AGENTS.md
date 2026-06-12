# 禁食守护 / 16:8 禁食守门员 — AGENTS.md

## 项目概述

一款面向个人减肥和饮食自律场景的 Android App。用户设置每日 16:8 间歇性断食计划，App 在禁食期间通过 UsageStatsManager 检测用户是否打开外卖/购物/零食类 App，并发送高优先级通知提醒，帮助用户减少冲动点餐和破戒行为。

**核心定位**：用户自愿开启的自律辅助工具，而非强制控制工具。用户始终拥有最终控制权，但通过确认、冷静期、记录和监督机制降低误关闭和冲动关闭的概率。

## 技术栈

| 层面 | 技术选型 |
|------|----------|
| 语言 | Kotlin |
| IDE | Android Studio |
| UI 框架 | Jetpack Compose |
| 架构模式 | MVVM |
| 异步 | Coroutines + Flow |
| 本地键值存储 | DataStore (Preferences) |
| 本地数据库 | Room |
| 后台任务 | WorkManager |
| 后台保活 | Foreground Service |
| App 使用检测 | UsageStatsManager |
| 通知 | Notification (高优先级 / Heads-up) |

## 项目结构（建议）

```
app/
├── src/main/java/com/example/fastingguardian/
│   ├── FastingGuardianApp.kt          # Application
│   ├── MainActivity.kt                # 唯一 Activity (Compose)
│   ├── ui/
│   │   ├── theme/                     # Material 3 主题
│   │   ├── home/                      # 首页
│   │   ├── settings/                  # 设置页
│   │   ├── fastingplan/               # 断食计划设置
│   │   ├── monitoredapps/             # 被监控 App 列表
│   │   ├── warningdetail/             # 禁食提醒详情页
│   │   ├── closeguard/                # 关闭守护确认页
│   │   ├── cooldown/                  # 冷静期页
│   │   ├── supervisorpassword/        # 监督人密码页
│   │   ├── todayrecord/               # 今日记录页
│   │   ├── privacypolicy/             # 隐私说明页
│   │   └── permissionguide/           # 权限引导页
│   ├── data/
│   │   ├── local/
│   │   │   ├── db/
│   │   │   │   ├── AppDatabase.kt
│   │   │   │   ├── dao/
│   │   │   │   └── entity/
│   │   │   └── datastore/
│   │   │       └── UserPreferences.kt
│   │   ├── repository/
│   │   └── model/
│   ├── domain/
│   │   ├── model/                     # 领域模型
│   │   ├── usecase/                   # 用例
│   │   └── service/
│   │       ├── GuardForegroundService.kt
│   │       └── UsageStatsMonitor.kt
│   └── util/
│       ├── TimeCalculator.kt          # 禁食/进食时间计算
│       ├── NotificationHelper.kt
│       └── PermissionHelper.kt
```

## 核心业务规则

### 禁食状态判断

```
若 eatingStart < eatingEnd（不跨天）:
  当前时间 ∈ [eatingStart, eatingEnd) → eating
  否则 → fasting

若 eatingStart > eatingEnd（跨天）:
  当前时间 ≥ eatingStart 或 当前时间 < eatingEnd → eating
  否则 → fasting
```

### 风险提醒触发条件（全部满足才触发）

1. `guardEnabled = true`
2. 当前状态为 `fasting`
3. 当前前台 App 的 packageName 在 MonitoredApp 表中且 `enabled = true`
4. 该 App 不在提醒冷却期内

### 关闭守护规则

- **禁食期间关闭**：必须二次确认 → 冷静期倒计时 → （监督人密码） → 最终确认 → 记录破戒风险
- **进食期间关闭**：可简化确认，但仍需记录关闭事件
- 所有关闭入口（首页按钮、设置页、常驻通知按钮）都必须进入关闭流程，不允许一键关闭

### 防误关闭核心原则

> 产品目标是：**不能被误关闭，而不是不能被关闭。**

- 用户始终可以关闭，但必须经过确认和冷静期
- 不承诺系统不可杀死或服务不可停止
- 被系统杀死后引导用户重新开启

## 数据表设计

### UserSettings（DataStore）
`fastingMode`, `eatingStartTime`, `eatingEndTime`, `guardEnabled`, `cooldownSeconds`, `supervisorPasswordEnabled`, `notificationEnabled`

### MonitoredApp（Room）
`id`, `packageName`, `appName`, `category`, `riskLevel`(HIGH/MEDIUM/LOW), `enabled`

### RiskEvent（Room）
`id`, `eventTime`, `packageName`, `appName`, `riskLevel`, `fastingState`, `warningShown`, `userAction`(ignored/acknowledged/opened_fasting_page/recorded_craving/unknown), `note`

### GuardEvent（Room）
`id`, `eventTime`, `eventType`(guard_started/stopped/stop_requested/stop_cancelled/restarted/permission_missing/service_killed_suspected), `source`, `fastingState`, `reason`, `supervisorPasswordUsed`, `cooldownCompleted`

### CooldownEvent（Room）
`id`, `startTime`, `endTime`, `durationSeconds`, `completed`, `cancelled`, `result`

## 通知渠道

| 通知类型 | 渠道 | 优先级 | 用途 |
|----------|------|--------|------|
| 常驻通知 | Guard Service | LOW | 前台服务必需，显示守护状态 |
| 风险提醒 | Risk Warning | HIGH | 禁食期间打开风险 App |
| 权限异常 | Permission Alert | DEFAULT | 权限被关闭时提醒 |
| 服务中断 | Service Interrupted | DEFAULT | 服务异常终止时提醒 |

## 权限需求

| 权限 | 用途 | 申请时机 |
|------|------|----------|
| `PACKAGE_USAGE_STATS` | 检测当前前台 App | 开启守护前，显示详细说明后引导至系统设置 |
| `POST_NOTIFICATIONS` (Android 13+) | 发送提醒通知 | 首次需要时申请 |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SPECIAL_USE` | 前台服务保活 | 启动守护服务时 |
| `RECEIVE_BOOT_COMPLETED` | 开机后提醒重新开启守护 | 可选 |

## MVP 范围

### 必做（P0）
16:8 时间计算、首页倒计时、UsageStatsManager 检测、风险 App 列表、禁食提醒通知、Foreground Service、防误关闭基础流程、本地风险日志、权限引导、隐私说明页

### 不做（MVP）
AccessibilityService、悬浮窗强提醒、自动点击、云同步、账号系统、好友监督、AI 饮食分析、体重曲线、热量识别、复杂多日计划

## 编码规范

### Kotlin / Compose
- 遵循 Kotlin 官方代码风格和 Android Kotlin Style Guide
- Composable 函数使用 `PascalCase`，参数使用 `camelCase`
- ViewModel 中使用 `StateFlow` 而非 `LiveData` 暴露给 Compose
- 使用 `remember` / `mutableStateOf` 管理 Compose 内部状态
- 避免在 Composable 中直接执行副作用，统一在 `LaunchedEffect` / `DisposableEffect` 或 ViewModel 中处理
- 字符串文案使用 `strings.xml` 资源，不使用硬编码中文

### 架构
- MVVM：Activity/Fragment(Compose) → ViewModel → Repository → DataSource(DataStore/Room)
- ViewModel 使用 `viewModelScope`，不直接持有 Context 引用
- Repository 负责数据和业务逻辑，ViewModel 负责 UI 状态管理
- DI 使用手动依赖注入或 Hilt（根据 MVP 规模决定）

### 命名约定
- Activity: `MainActivity`
- ViewModel: `{Feature}ViewModel`（如 `HomeViewModel`）
- Repository: `{Feature}Repository`（如 `GuardRepository`）
- Entity: `{Name}Entity`（如 `RiskEventEntity`）
- Dao: `{Name}Dao`（如 `RiskEventDao`）
- Composable Screen: `{Feature}Screen`（如 `HomeScreen`）

### 隐私与合规
- 权限申请前必须显示说明页，用户必须主动点击"我了解，去开启"
- 不读取用户输入内容、聊天内容、商品详情、购物车内容
- MVP 阶段数据默认只保存在本地，不上传云端
- UsageStatsManager 只读取 App 包名，不读取 App 内部内容

## 当前状态

- [ ] 项目初始化
- [ ] 基础架构搭建
- [ ] P0 功能开发
- [ ] P1 功能开发
- [ ] 厂商适配测试
- [ ] Google Play 上架
