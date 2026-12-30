# 生产消耗报表 · MT 插件（云端构建版）

本工程用 **GitHub Actions 云端编译**，直接产出标准 `.mtp`，
解决手机 AIDE 离线编译「mt-api.jar 进不了 dex → 未知类型的接口」的问题。

## 一、3 步云端出 mtp（手机浏览器即可）

1. **传代码到 GitHub**
   - 浏览器打开 github.com → 登录 → 右上角 `+` → New repository
   - 名字 `prod-report-mt`，选 Public（或 Private 均可），勾 Add a README → Create
   - 进仓库 → Add file → Upload files → 把本包**全部文件**（含 `.github`、`app`、`gradle`、gradlew 等）拖进去 → Commit changes

2. **跑构建**
   - 仓库顶部 → Actions → 左侧「Build MT Plugin」→ 右「Run workflow」
   - 等 10~20 分钟，黄点变绿勾（红叉=失败，把日志最后 20 行发我）

3. **下载安装**
   - 点进绿勾任务 → 底部 Artifacts → 下载 `prod-report-mtp.zip` → 解压出 `.mtp`
   - MT 管理器 → 设置 → 插件 → 安装 → 选该 mtp（VIP 直接装）

## 二、装完怎么用
- 文本编辑器 → 设置 → 自定义分组 → 编辑工具菜单 → 出现「生产消耗报表」
- 或编辑器顶部工具栏「编辑」分组里找图标
- 点击 = 释放网页到 filesDir 并用 MT 内置浏览器打开，数据 localStorage 本地存

## 三、关键说明
- 入口类 `ProdReportMenu` 继承 `BaseTextEditorToolMenu`（官方工具菜单接口），
  override 了 name/icon/checkVisible/onMenuClick，签名已对照 mt-api.jar 核对。
- `app/build.gradle` 用 `compileOnly files('libs/mt-api.jar')` +
  应用 `mt-plugin` 插件；SDK 类由 mt-plugin 插件在打包阶段打进 mtp，
  这正是手机离线 compileOnly 做不到、而云端能做对的地方。
- `settings.gradle` 已配置 `maven.mt2.cn`（pluginManagement + dependencyResolutionManagement 两处）。
- `manifest.json` 是**兜底**：万一 mt-plugin 插件块产物结构有差异，可用它 +
  classes.dex + assets 手动压 zip 改 mtp。

## 四、构建红叉常见原因
- 「mt-plugin 插件找不到」→ settings.gradle 的 pluginManagement 没加 maven.mt2.cn（本包已加）
- 「packageReleaseMtp 任务不存在」→ 插件 id 写成 `mt-plugin` 未生效，把日志发我改
- 「JDK 版本」→ 已锁 JDK 17 + Gradle 8.1（AGP 8.1.4 要求）
