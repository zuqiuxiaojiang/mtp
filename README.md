# 生产消耗报表 · MT 插件（云端构建）

## 重要：必须整个目录上传到仓库根目录
仓库根目录必须能看到：settings.gradle / build.gradle / gradlew / gradle/ / app/
缺 gradlew 或 gradle/ 会导致 "未检测到 Gradle 构建结果"。

## 云端出包
推送后 Actions 自动跑，或手动 Run workflow。
成功后在 Artifacts 下载 prod-report-mtp.zip，解压得 .mtp。

## 本地出包
    ./gradlew :app:packageReleaseMtp
产物：app/build/outputs/mt-plugin/*.mtp

## 说明
- mt-plugin 插件由 settings.gradle 的 pluginManagement 从 maven.mt2.cn 解析
- mt-api.jar 仅 compileOnly，SDK 类由 MT 运行时提供，不进 dex
- pluginSdkVersion 由 mt-plugin 插件自动生成（V3），不要手写 manifest.json
