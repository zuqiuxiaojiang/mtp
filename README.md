# 生产消耗报表 · MT 插件（文件存储版）

## 本版解决什么
上一版「本地HTTP服务版」已能让页面正常打开（绕开 openBuiltinBrowser 对 file:// 强补 http:// 的问题），
但发现**数据存不住**：新增记录后返回首页/重进插件又变 0 条。
原因：MT 内置浏览器每次打开页面可能是新的存储分区，localStorage 跨进消失。

本版把数据**落到插件私有目录的 JSON 文件**，通过本地 HTTP 服务的 `/api/data` 接口读写，
跨页面、跨重进都不丢。localStorage 仍保留作降级兜底。

## 改了什么（相对本地HTTP服务版）
1. `LocalHttpServer.java`
   - 新增数据文件 `report-data.json`（放在 webroot 同级，即 filesDir 下）
   - 新增路由：`GET /api/data` 读文件返回 JSON；`POST /api/data` 把 body 写入文件
   - 仅监听 127.0.0.1，不占外网端口、不需 INTERNET 权限
2. `bridge.js`
   - 新增文件存储层：`fileLoadSync()`（init 同步拉取，保证渲染前拿到）、`fileSave()`（异步写）
   - `init()` 优先级：文件 > localStorage > 出厂 data.js；文件为空数组=用户清空过，保持空
   - `persist()` 每次写入同时 POST 到文件（新增/删除/导入/复位/清空都会落盘）
   - 修 bug：`sigOf()` 原来算了 head/tail 却没 return，永远返回 undefined，签名判断失效；现已正确返回
3. 其余（页面、图例、统计、导入导出 data.js 格式、入口类、构建配置）均未动

## 数据存储位置
`filesDir/report-data.json`（webroot 同级），内容是标准 JSON 数组，与导出 data.js 字段一致。

## 用法
1. GitHub 仓库清空，把本包内容传到**根目录**
2. 推送 → Actions → 等新构建 → 下 `prod-report-mtp` 里的 .mtp
3. MT 卸载所有旧「生产消耗报表」插件 → 退出 MT 再进 → 装新 mtp
4. 文本编辑器顶部工具栏点「生产消耗报表」
5. 验证：新增一条 → 保存到本机 → 返回报表（应显示该条）→ 退出插件重进（仍应显示）

## 交底
- 现在有两条存储通道：文件（主）+ localStorage（兜底）。只要本地 HTTP 服务在，就以文件为准。
- 若重进仍丢：确认新 mtp 已装（点菜单不是打开官网）；解压 mtp 看 classes 里 LocalHttpServer 是否含 /api/data。
- 导入/导出 data.js 功能不变，导出即当前数据、可直接覆盖工程 data.js。
