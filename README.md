# MyNH

## MyNHentai, 一款以UI/UX设计为主要开发方向的同时实现较为符合人类操作偏好的现代 Nhentai 客户端
本项目使用 [miuix](https://github.com/compose-miuix-ui/miuix/) 作为设计主题。意愿上本项目使用 jetpack compose + kotlin 作为前后端的实现，在提供优美视觉效果的同时保证了良好的兼容性与优雅的性能表现。

## 离线阅读与下载

在作品详情页缓存后，可从收藏页的“已下载”视图打开离线作品，不需要先加入收藏。已保存的页面优先从本地读取，尚未保存的页面需要网络；列表显示已保存页数，也可以删除单个作品。系统清理临时缓存不会删除主动保存的离线内容，设置中仍可统一清理。

下载队列支持查看进度、取消和重试。应用再次打开时会恢复中断的任务，逐页下载会复用已经完成的页面；失败或主动取消的任务不会自动重试。

收藏和标签黑名单的本地修改会与待同步记录一起保存。网络失败时保留修改，后续同步重试；拉取远端数据时保留尚未提交的本地增删。

## CI 构建与版本号

设置页底部的“关于”入口提供应用版本、项目源码、问题反馈和第三方开源许可。关于页布局与动态背景移植自 Miuix 示例，固定使用默认的 OS3 全屏动态效果；顶部 N 标志与应用名使用示例相同的 foreground 材料，省电模式暂停背景动画。

第三方许可使用 AboutLibraries 生成和解析。GitHub Actions 在构建前运行 `:app:exportLibraryDefinitions`，将依赖信息导出到 `app/build/generated/aboutLibraries/assets/aboutlibraries.json`，随后打包进 Debug 和 Release APK，并核对两份 APK 内的 JSON 与生成结果一致。工作流同时上传 JSON 供下载检查，生成文件不提交到源码仓库。

每次推送或手动触发 GitHub Actions，CI 会运行离线、同步与下载测试，再构建 Debug 和 Release APK，并核对两个 APK 的版本名和版本号。产物名称包含语义版本、`versionCode` 和源码提交短 SHA。实机验收下载 Debug APK；CI 缓存其签名密钥以便后续覆盖安装，缓存被清理后需卸载旧验收包，卸载会清除应用数据。Release APK 尚未配置发布签名。

根目录 `version.properties` 是版本来源，当前为 `versionName=1.0.0`、`versionCodeBase=239`。CI 的 `versionCode` 始终为 `239 + github.run_number`，发布时也不重置基数；重跑同一次工作流保持版本号。此前成功产物的版本号为 `239`，切换基数后会有一次正常跳号，例如下一次运行号为 `189` 时版本号为 `428`。普通推送和手动选择 `none` 都生成 `X.Y.Z-dev.CODE`，其中 `X.Y.Z` 指源码中当前的正式版本基准，不会预先提升到下一个版本，也不会改写源码。

正式发布：在 GitHub **Actions → Android CI/CD → Run workflow** 中选择仓库默认分支（当前为 `miuix`），并选择 `bump`：`patch`（默认，`1.0.0 → 1.0.1`）、`minor`（`1.0.0 → 1.1.0`）或 `major`（`1.0.0 → 2.0.0`）。`none` 只构建开发版。正式发布只允许在仓库默认分支执行；CI 先计算一次新版本并用于本次全部构建，待测试、Debug/Release 构建、版本元数据核对和产物上传成功后，才提交 `version.properties` 并创建带注释的 `vX.Y.Z` 标签，最后原子推送提交与标签。如果构建期间默认分支发生变化，或标签已存在，发布会失败，不覆盖现有标签。工作流串行执行且不会取消正在发布的运行。

发布提交由 `GITHUB_TOKEN` 推送，不会递归触发新工作流；本次运行已经提供正式版本的 APK，摘要列出最终提交与标签。外部推送 `vX.Y.Z` 标签也会触发正式版构建，不再 bump；标签必须与该提交的 `version.properties` 完全匹配，否则失败。

本地构建默认使用文件中的正式版本名和基数 `239`，可用 `-PversionName=1.0.0-dev.500 -PversionCode=500` 覆盖。设备已安装更高 `versionCode` 的 CI 包时，本地构建应通过 `-PversionCode=更大的数字` 覆盖后再安装；Android 版本号上限为 `2100000000`。

## 关于前景
本项目不一定会勤于更新或实现在当前基础之上的更多特性、功能和拓展。

你可以在 issues 许愿，但本项目没有实现它们的义务。

当然，本项目非常赞同有意愿者通过 fork 本仓库来继续开发，倘若有下游向本仓库发起 pull request 则亦然如此。
