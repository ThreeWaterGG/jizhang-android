# 记账助手

记账助手是一个离线可用的 Android 记账应用，用于快速记录日常收支，并按天、周、月查看统计和明细。数据默认保存在手机本地，不依赖账号或网络服务。

## 功能

- 记录事项名称和金额，自动保存录入时间
- 查看今天、本周、本月的记录数量和总金额
- 按日期、周、月份切换历史明细
- 长按明细后删除单条记录
- 自定义首页提示文案
- 导出 JSON 备份，并从 JSON 文件恢复数据
- 使用 Room 本地数据库持久化

## 环境要求

- Android Studio Ladybug 或更新版本
- JDK 17
- Android SDK 35
- Gradle 8.7 或 Android Studio 内置 Gradle
- Android 8.0 或更新系统，项目 `minSdk` 为 26

## 安装使用

### 方式一：用 Android Studio 运行

1. 克隆仓库：

   ```bash
   git clone git@github.com:ThreeWaterGG/jizhang-android.git
   cd jizhang-android
   ```

2. 用 Android Studio 打开项目根目录。

3. 等待 Gradle Sync 完成。

4. 连接 Android 手机并打开 USB 调试，或启动 Android 模拟器。

5. 选择 `app` 运行配置，点击 Run。

安装完成后，在手机上打开“记账助手”。输入事项和金额后保存，即可在首页看到统计和最近记录。

### 方式二：命令行构建 Debug APK

如果本机已经安装 JDK 17、Android SDK 和 Gradle，可以在项目根目录执行：

```bash
gradle :app:assembleDebug
```

生成文件位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

安装到已连接设备：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 备份和恢复

应用内“数据管理”区域支持导出和导入 JSON：

- 导出：选择保存位置后，会把当前所有记录写入 JSON 文件。
- 导入：选择之前导出的 JSON 文件，会用文件内容恢复记录。

建议在换手机、卸载应用或清理数据前先导出备份。

## Release 打包

仓库不会提交签名证书和签名密码。需要打 release 包时，把 `release-keystore.jks` 放在项目根目录，并通过 Gradle property 或环境变量提供签名信息。

PowerShell 示例：

```powershell
$env:JIZHANG_RELEASE_STORE_PASSWORD="你的store密码"
$env:JIZHANG_RELEASE_KEY_ALIAS="你的key alias"
$env:JIZHANG_RELEASE_KEY_PASSWORD="你的key密码"
gradle :app:assembleRelease
```

也可以把这些值放到本机用户级 `gradle.properties`，不要提交到仓库：

```properties
JIZHANG_RELEASE_STORE_PASSWORD=你的store密码
JIZHANG_RELEASE_KEY_ALIAS=你的key alias
JIZHANG_RELEASE_KEY_PASSWORD=你的key密码
```

生成文件位于：

```text
app/build/outputs/apk/release/
```

## 项目结构

```text
app/src/main/java/com/example/jizhang/
├── MainActivity.kt
├── data/        # Room 数据库、DAO、Repository、数据模型
└── ui/          # Jetpack Compose 界面
```

## 注意事项

- `local.properties`、`release-keystore.jks`、Android SDK、Gradle 缓存和构建产物都已加入 `.gitignore`。
- 当前仓库不包含 Gradle Wrapper；推荐直接用 Android Studio 打开，或在本机安装 Gradle 8.7。
- 应用数据保存在本机，卸载应用可能会删除本地记录，请先导出备份。
