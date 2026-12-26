# MT Git 工具（精简版 · 零 MT 私有 API 依赖）

纯 JGit 实现，支持 GitHub / Gitee / GitLab / Gitea / Coding / 自建 Git 服务。

## 为什么能编译成功
不引用 bin.mt.plugin.api.*（MT 私有类，公开仓库没有）。
打包方式：编译出 jar → 重命名为 .mtp。

## 用法
MT「终端/脚本」中执行：
  exec com.mtgit.app.Executor <仓库路径> <命令> [参数]
不带参数会打印完整命令表。

## 平台凭据
HTTPS：exec ... auth <用户名> <个人访问令牌>
SSH：把私钥路径写入插件目录下的 git_auth.properties（key=ssh）
