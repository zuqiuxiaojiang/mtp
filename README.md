# Git 工具 · MT管理器插件 V3（Java + JGit）

## 打包（电脑或  termux 均可，需 JDK 17 + Android SDK）
```
./gradlew :app:packageReleaseMtp
# 产物 app/build/outputs/mt-plugin/*.mtp
```
没有电脑：把整个目录压缩后发我，或直接导入 Android Studio 点 packageReleaseMtp。

## 安装
MT管理器 → 设置 → 插件 → 安装插件 → 选 .mtp → 重启 MT。
（测试插件需 MT VIP；MT ≥ 2.26.3）

## 用法
1. 在 MT 文本编辑器打开仓库里的任意文件。
2. 点顶部工具栏「编辑」→ Git。
3. 首次先点「认证设置」配 HTTPS 令牌或 SSH 私钥。

## 入口说明
MT 插件 V3 官方只开放 4 类接口：翻译引擎 / 文本编辑器快捷功能 / 浮动菜单 / 工具菜单。
**没有文件管理器菜单接口**，所以入口只能放在文本编辑器里，且需要先打开仓库内文件来定位仓库。

## 支持平台
GitHub / Gitee / GitLab / Gitea / Coding / 自定义（任意 git 服务器 + SSH）。

## 已实现功能
克隆、初始化、状态、添加、提交、拉取、推送、获取、分支增删改切、合并、
stash 暂存/恢复、标签、远程管理、日志、差异、逐行追溯、查看提交、
恢复文件、reset、revert、cherry-pick、rebase、清理未跟踪文件。

## 已知待验证点
- PluginView/PluginPopupMenu 等构建器链式写法按文档推测，若编译报错按官方 demo 调整。
- 冲突、密码过期等以异常文本展示。
