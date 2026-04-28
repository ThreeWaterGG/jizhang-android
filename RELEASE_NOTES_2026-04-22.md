# 2026-04-22 Release Notes

## 发布包信息

- 渠道：release
- 基础版本：1.0.2
- 发布标识：official
- 安装包名：`com.example.jizhang`
- 应用显示名：记账助手
- versionCode：3
- versionName：`1.0.2`

## 本次发布目标

- 基于当前已收敛的源码，输出可直接覆盖旧版安装的正式 `release` 安装包。
- 恢复正式包名，替换此前独立修复版的并存安装策略。
- 保留当前滚动处理、提示语编辑和备份导出展示等最新界面与交互调整。

## 相对上个 Release 的当前代码状态

### 1. 条目列表滚动

- 保留“条目列表优先消费滚动，触顶或触底后不把剩余惯性继续传给外层整页”的最新实现。
- 保留顶部/底部边界提示和右侧简易滚动条。
- 该实现已进入发布包，但仍建议后续继续真机验证慢拖与大力 fling 的边界手感。

实现位置：
- `app/src/main/java/com/example/jizhang/ui/JiZhangApp.kt`

### 2. 首页提示语区域

- 支持点击提示语后直接编辑。
- 点击提示语区域外部时，退出编辑态并收起键盘。
- 已包含此前对白色残留边框的修正。

默认提示语：
- `少点冲动消费呀，今天也要记清每一笔开销`

### 3. 筛选与统计

- 当前快捷筛选为：`今天 / 本周 / 本月`
- “本周”按周一作为起点。
- 支持通过日期选择器选择任意一天并自动定位到所属周。

### 4. 备份与导出

- 备份导出仍为 JSON 文件。
- 建议导出文件名带时间戳，例如：
  - `jizhang-backup-20260422_153000.json`
- “上次导出位置”显示真实文件名与导出时间，不再显示 document id。

相关实现：
- `app/src/main/java/com/example/jizhang/data/LedgerRepository.kt`
- `app/src/main/java/com/example/jizhang/ui/JiZhangApp.kt`

### 5. 安装与数据隔离

- 当前 release 使用正式包名。
- 安装时会覆盖旧版 `com.example.jizhang`。
- 数据将沿用正式包下已有的本地存储，不再通过不同包名做隔离。

## 当前关键文件

- `app/src/main/java/com/example/jizhang/ui/JiZhangApp.kt`
- `app/src/main/java/com/example/jizhang/data/LedgerRepository.kt`
- `app/src/main/java/com/example/jizhang/MainActivity.kt`
- `app/build.gradle.kts`
- `RELEASE_NOTES_2026-04-21.md`
