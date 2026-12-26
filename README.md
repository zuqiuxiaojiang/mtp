# MT Git 插件（纯 Java 版）

不依赖 Android SDK / Gradle 插件，Actions 里用 javac 直接编译成 jar，改名为 .mtp。

## 安装
MT管理器 → 设置 → 插件 → 安装插件 → 选 mt-git.mtp

## 调用
MT 终端/脚本里：
  exec com.mtgit.app.Executor <命令> [参数]
不带参数打印命令表。
