# 课程助手 · 原生 Miuix UI 重写

按全局 AGENTS 的 Android 规范，把原 Flutter UI 重写为 **Kotlin + Jetpack Compose + Miuix** 原生应用。

## 已实现

- 底部 **GlassNavigationBar** 悬浮玻璃导航：签到 / 课程 / 账号
- 签到页：i西理 / 学习通 / 雨课堂 三平台完全分开，无“全部”、无演练模式、无粘贴链接；签到统一使用相机扫码
- 账号页：西理 / 学习通 / 雨课堂 三个平台独立列表，新增账号时自动选中当前平台
- **雨课堂真实链路**：原版协议扫码登录（登录后自动回填雨课堂姓名/UID；昵称为空或纯符号时显示「雨课堂用户+UID后四位」）（`/api/v3/user/login/pre-info` → `/api/v3/user/login`）+ 相机扫码签到（`/api/v3/app/scan` → `/api/v3/lesson/checkin`），Cookie 仅保存在本机
- 课程页：学习通 / 雨课堂切换，课程卡片、课程详情弹窗、刷新入口（演示数据）
- 账号页：本地账号增删改、启停开关、平台筛选、删除确认
- 本地账号保存在 SharedPreferences；**没有管理员/普通用户角色、没有登录闸门、没有邀请码，所有人直接使用全部功能**
- 深色 / 浅色跟随系统（`ColorSchemeMode.System`）
- 自适应图标 + 各密度 PNG
- **App 内自动更新**：启动 3 秒静默检查 GitHub Release，也可在「设置 → 检查更新」手动检查；下载 APK 后拉起系统安装器
- **GitHub Actions**：push / PR 自动编译 debug APK 并上传 artifact

## 明确移除

- 云仓库 / 云端账号池
- 邀请码、管理员、总账号、审核/封禁
- 旧云端仓库 / 邀请码 / 管理员系统
- 服务器地址、登录闸门、旧版云端更新

## 下一阶段

- 接入 i西理 CAS / 扫码签到真实接口
- 接入学习通真实课程与签到接口
- 雨课堂课程列表、定位签到等扩展接口

## 构建

```powershell
$env:JAVA_HOME='C:\Users\Administrator\toolchain\jdk\jdk-21.0.13.1+2'
$env:ANDROID_HOME='C:\Users\Administrator\toolchain\android-sdk'
& 'C:\Users\Administrator\toolchain\gradle-9.6.0\bin\gradle.bat' assembleDebug --offline
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

## 自动更新

- 仓库：https://github.com/xiebrooooo/campus-helper-ui
- 更新源：`https://api.github.com/repos/xiebrooooo/campus-helper-ui/releases/latest`
- 手机端需要允许「安装未知应用」
- 每次发布新版本时创建 GitHub Release 并上传 APK 附件即可

## 技术栈

- Kotlin 2.5.0 / AGP 9.5.3 / Gradle 9.6.0
- Compose BOM 2026.12.00
- Miuix 0.9.5-rc04（ui / preference / icons-symbol / glass）
