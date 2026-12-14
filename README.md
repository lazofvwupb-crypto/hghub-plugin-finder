# HGhub 片源插件查找器（Android APK）

一个可以直接装在安卓手机上的小工具：把社区里多个 **HGhub / HPP 插件清单** 汇总到一起，
自动去重、分类、打标签，支持**实时搜索**（边输入边过滤，无需联网）、下拉刷新、查看详情、
复制 JS 地址、下载 JS 到手机。

> 只做「清单检索与地址下载」，不内置、不代理、不分发任何影视内容。

**下载安装包**：[Releases · v2.0.0](https://github.com/lazofvwupb-crypto/hghub-plugin-finder/releases/latest) ｜ 仓库内文件：[dist/HGhubPluginFinder-2.0.0.apk](dist/HGhubPluginFinder-2.0.0.apk)

- 版本：2.0.0（versionCode 5）
- 最低系统：Android 7.0（minSdk 24），目标 Android 14（targetSdk 34）
- 包名：`com.hghub.pluginfinder`
- 安装包：`dist/HGhubPluginFinder-2.0.0.apk`（已签名，可直接安装）

## v2.0 更新（2026-12-14）

- **四个底部 Tab**：推荐 / 分类 / 全部 / 插件源，找片不再靠翻一长串列表。
- **推荐页**：编辑精选（每天轮换）、多库收录（被 ≥2 个清单收录的口碑插件）、新发现（本次刷新新增）、
  工具 & 搜索（搜片/直播/吃瓜）、高星推荐（649★ 精品库）五个板块，每个板块「更多 ›」进入完整列表。
- **分类浏览**：综合影视 / 电影 / 剧集 / 动漫 / 短剧 / 综艺 / 纪录片 / 体育 / 音乐 / 直播 / 搜索工具 /
  吃瓜资讯 / 其他；分类由插件名 + 描述关键词自动判定（纯本地规则，见 `Categories.kt`）。
- **成人内容隔离**：成人向插件默认不出现在任何列表里，点「🔞 成人」分类会先弹确认框，确认后才解锁
  （仅本次会话有效，退出重进恢复隐藏），首页分类卡片与「全部」Chip 都受同一开关控制。
- **插件卡片**：多行徽标（分类 · N 个清单收录 · HLS / 直链 / 多线路 / 采集接口 / 解析 / 需代理），
  详情页同样显示；搜索可匹配标签。
- **源管理**：9 个内置源按「默认源 / 社区综合 / 精品精选 / 短剧专题 / 工具搜索 / 我的自定义」分组，
  每个源显示适配器类型（JSON 清单 / Markdown / HTML / 链接列表 / 仓库扫描 / 单个 JS）与本次拉取状态
  （数量、成功/失败、缓存兜底、失败原因）；点源看它的插件，自定义源可移除，一键恢复默认。
- **添加自定义源**：可粘贴任意清单 / 仓库页 / 插件 JS 地址，先「测试适配」看到识别出的插件与示例，
  再保存并刷新；支持 JSON、顶层数组、Markdown 链接表、HTML 链接页、纯文本链接列表、单 JS、GitHub 仓库扫描。
- **其它**：缓存兜底时状态栏明确提示「网络不可用，显示的是本地缓存」；每次刷新记录「新发现」ID；
  v2.0 之后如果旧版本地缓存缺分类字段，首次启动会自动重新拉取并补齐分类。

## 下载与安装

**方式 A（推荐）**：打开 [Releases 页面](https://github.com/lazofvwupb-crypto/hghub-plugin-finder/releases/latest)，
下载 `HGhubPluginFinder-2.0.0.apk` 到手机，点击安装；首次会提示「允许安装未知来源应用」，允许后继续。

**方式 B**：在仓库里打开 [`dist/HGhubPluginFinder-2.0.0.apk`](dist/HGhubPluginFinder-2.0.0.apk)，
点右上角 **Download raw file** 下载后安装。

- 系统要求：Android 7.0+（minSdk 24），推荐 Android 10 及以上。
- 若通过微信 / QQ 收到 APK，Android 13+ 可能需要在「文件管理 → 下载」里找到它再安装。
- 安装包 SHA-256：`E0DF41231A9025447E278D0E96F077793B48549271FA55E71F145571DEF32FA4`（5,345,232 字节）。

## 使用方法

### 1. 首次启动：自动拉取 9 个内置清单

打开 App 后会自动并发拉取 9 个社区清单（通常几秒到十几秒），合并去重后共 **132 个**插件；
其中成人向插件默认隐藏，所以「全部」页默认显示「共 96 个插件 · 来自 8 个清单」
（第 9 个源 brady2037 的条目与其它库同名，被合并计入了收录数）。
右上角 ↻ 或下拉列表可随时手动刷新；每次成功拉取都会缓存，断网时显示上次结果。

### 2. 四个底部 Tab

| Tab | 怎么用 |
| --- | --- |
| **推荐** | 「编辑精选」每天轮换推荐约 10 个口碑插件；下面还有「多库收录」（被 ≥2 个清单收录的站点）、「新发现」（最近一次刷新新增）、「工具 & 搜索」、「高星推荐」板块；点板块右上角「更多 ›」看完整列表 |
| **分类** | 13 个分类卡片（综合影视 / 电影 / 剧集 / 动漫 / 短剧 / 综艺 / 纪录片 / 体育 / 音乐 / 直播 / 搜索工具 / 吃瓜资讯 / 其他），卡片上写着数量和示例插件；点进去是该分类的列表，可再按 Chip 和搜索框筛选 |
| **全部** | 搜索框 + 横向分类 Chip（全部 / 综合影视 / 电影 / … / 🔞 成人）；搜索是**本地实时过滤**，输入即出结果，匹配插件名、ID、作者、描述、分类与标签（如 `hls`、`短剧`、`直链`） |
| **插件源** | 按分组列出 9 个内置源：名称、仓库、说明、「默认 / 内置」徽标、适配器类型（JSON 清单等）、本次拉取数量和状态；点某个源看它名下的插件 |

每张插件卡片显示：名称、版本号、ID、描述、「分类 · N 个清单收录 · 特性标签（HLS / 直链 / 多线路 / 采集接口 / 解析 / 需代理）」以及来源仓库。

### 3. 找到插件之后：复制地址 → 导入播放器

点任意插件卡片进入**插件详情**：

1. **复制 JS 地址**：把该插件的 JS 文件地址（`raw.githubusercontent.com/...`）复制到剪贴板；
   到支持 **HPP 协议**的 HGhub 播放器里「导入插件 / 添加片源插件」，粘贴这个地址即可。
2. **下载到手机**：把 JS 原文下载并保存到应用私有目录 `files/plugins/<id>.js`，按钮会变成「已下载」，
   适合离线备份或查看源码（该目录不对外导出，其他 App 读不到）。
3. **浏览器打开**：用系统浏览器打开该 JS 地址，查看原文或手动另存。

### 4. 添加自己的清单源

1. 进「插件源」→ 点左上「＋ 添加自定义源」。
2. 粘贴以下任意一种地址：
   - 标准 `manifest.json`（数组 / `{"plugins":[…]}` / 映射对象都行）
   - GitHub 仓库页（如 `https://github.com/owner/repo`，会自动找清单，找不到则扫描仓库里的 `.js` 插件）
   - 含插件链接的 Markdown / HTML 页面
   - 每行一个 `.js` 的纯文本链接列表
   - 单个插件 JS 地址（直接读取其中的 `meta`）
3. 点「**测试适配**」——会显示识别结果，如「适配成功：单个 JS 插件 · 找到 1 个插件」及示例插件名；
   失败会给出具体原因（如地址格式不对、HTTP 404 等）。
4. 点「**保存并刷新**」，新源进入「我的自定义」分组并立即参与合并。
5. 不想要了：在源卡片右下角点「**移除**」→ 确认；或点右上「**恢复默认源**」一键恢复为内置的 9 个清单。

### 5. 成人内容

默认完全隐藏。点「🔞 成人」Chip 或「分类」里的成人卡片，会先弹确认框「请确认你已年满 18 岁并自行判断是否继续查看」；
点「已满 18 岁，继续」后本次会话内可见（36 个，带 🔞 徽标），退出 App 重进自动恢复隐藏。

### 6. 刷新失败怎么办

- 某个源这轮拉取失败：自动用上次缓存里同来源的插件兜底，界面提示「有 N 个源拉取失败，已用缓存或跳过」；
  具体哪个源失败、失败原因，在「插件源」页对应卡片的状态行可以看到。
- 内置源会按 `raw.githubusercontent.com → cdn.jsdelivr.net → raw → jsDelivr` 的顺序轮流重试。
- 全部失败：整体回退到本地缓存并提示「网络不可用，显示的是本地缓存」；请检查网络后点右上角 ↻。
- 若某个清单长期访问不了：把它对应的 jsDelivr 镜像地址（`https://cdn.jsdelivr.net/gh/owner/repo@branch/manifest.json`）
  作为自定义源添加，或到「插件源」里移除这个源。

### 7. 预览

| 推荐页 | 分类页 | 插件源 |
| --- | --- | --- |
| ![推荐页](dist/screenshots/11-推荐页.png) | ![分类页](dist/screenshots/12-分类页.png) | ![插件源](dist/screenshots/14-插件源页.png) |

| 全部 + 实时搜索 | 插件详情（徽标） | 添加自定义源 · 测试适配 |
| --- | --- | --- |
| ![全部页](dist/screenshots/13-全部页132个.png) | ![详情页](dist/screenshots/16-插件详情徽标.png) | ![测试适配](dist/screenshots/19-添加自定义源-适配成功.png) |

更多截图（含成人确认框、自定义源管理、空分类提示等）见 [`dist/screenshots/`](dist/screenshots/)。

## 功能

| 功能 | 说明 |
| --- | --- |
| 四个 Tab | 推荐 / 分类 / 全部 / 插件源，底部导航切换 |
| 推荐板块 | 编辑精选（每日轮换）、多库收录、新发现、工具 & 搜索、高星推荐 |
| 分类 & 标签 | 13 个分类自动判定；HLS / 直链 / 多线路 / 采集接口 / 解析 / 需代理 特性标签 |
| 成人内容确认 | 默认隐藏，点成人分类先确认，仅本次会话解锁 |
| 源管理 | 内置源分组展示 + 适配器类型 + 拉取状态；自定义源添加/测试/移除；恢复默认 |
| 实时搜索 | 输入即过滤，匹配插件名 / ID / 版本 / 描述 / 作者，大小写不敏感 |
| 多清单聚合 | 默认并发请求 9 个社区插件集，同 id / 同名自动去重，先出现的胜出，失败清单用上次缓存补齐 |
| 按来源分组 | 列表按「仓库标签 + 名称」排序，每条卡片底部显示来源仓库，天然按来源聚集 |
| 离线可用 | 每次成功拉取都会缓存，断网时直接显示上次结果 |
| 自动刷新 | 回到前台且清单超过 10 分钟未更新时自动刷新；也可下拉手动刷新 |
| 插件详情 | 查看版本、作者、描述、来源清单、JS 地址 |
| 复制 / 浏览器打开 | 一键复制 JS 地址，粘贴到播放器里导入 |
| 下载到手机 | 把插件 JS 保存到应用私有目录 `files/plugins/<id>.js` |
| 自定义清单源 | 设置页可填自己的清单地址（每行一个），支持恢复默认、一键清缓存 |

粘贴 `https://github.com/owner/repo` 这种仓库页地址会自动转成
`raw.githubusercontent.com/owner/repo/main/manifest.json`，GitLab 同理。

默认清单源（顺序即优先级，同 id 先出现者胜出）：

```
https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/manifest.json      21 条
https://raw.githubusercontent.com/lionlee0724/hghub-plugin/main/manifest.json    62 条
https://raw.githubusercontent.com/leohenshuai/hghub-plugins/main/manifest.json   23 条
https://raw.githubusercontent.com/skfunghk/hghub-plugins/main/manifest.json      12 条
https://raw.githubusercontent.com/Rensr0/hghub-plugins/main/manifest.json        7 条
https://raw.githubusercontent.com/brady2037/hghub-plugin/main/manifest.json       1 条
https://raw.githubusercontent.com/Beihaisir/HGhub-plugins/main/manifest.json      1 条
https://raw.githubusercontent.com/poisonhs/HGhub-Plugin/main/manifest/manifest.json        32 条（清单在子目录）
https://raw.githubusercontent.com/davncl-star/hghub-hongguo-plugins/main/dist/manifest.json 40 条（清单在子目录）
```

合并去重后共 **132 个**唯一插件（按 id + 名称两层去重：不同仓库给同一站点起的 id 常带
各自前缀，例如 `4kav` 与 `zhenguojian.4kav`，只按 id 会重复列两次）。

升级到 1.2 时，若旧版本偏好里存的是 1.1 的两条默认源，会自动清理并回落到新的默认清单；
1.3 直接沿用 1.2 的默认清单写入逻辑，不需要手动「恢复默认」。

每个清单同时会用 jsDelivr 镜像 `https://cdn.jsdelivr.net/gh/owner/repo@branch/path` 兜底重试，
某个清单这轮拉不到时，会用上次缓存里同来源的条目补齐，避免一次网络抖动让列表缩水。

清单格式很宽松：`{"plugins":[...]}`、顶层数组、`{"id": {…}}` 映射、甚至单个对象都能解析；
字段也做了别名兼容（`url/js/downloadUrl/file`、`name/title/label`、`version/ver/v` 等），
相对地址会按清单 URL 自动补全成绝对地址。

## 自行编译

环境：JDK 17 + Android SDK（compileSdk 34）。工程内已配置阿里云 / 华为云镜像，无需直连 Maven Central。

```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleRelease        # 产出 app/build/outputs/apk/release/app-release.apk
.\gradlew.bat testDebugUnitTest      # 44 个离线单测（含 1 个联网集成校验类，离线自动跳过）
```

**签名说明**：发布用的 keystore 与口令不随仓库分发（`keystore/`、`keystore.properties` 已在 `.gitignore` 中）。
本地发布时在项目根目录建一个 `keystore.properties`：

```properties
storeFile=keystore/your-release.jks
storePassword=你的口令
keyAlias=你的别名
keyPassword=你的口令
```

然后 `assembleRelease` 会用该密钥签名；没有这个文件时 release 产出未签名包，
想直接体验可以 `.\gradlew.bat assembleDebug`（debug 签名，可直接安装）。

## 代码结构

```
app/src/main/java/com/hghub/pluginfinder/
├── MainActivity.kt          首页四 Tab：推荐 / 分类 / 全部（搜索 + Chip）/ 源
├── PluginListActivity.kt    二级列表：推荐板块「更多」、分类卡片、某个源的插件
├── AddSourceActivity.kt     添加自定义源：测试适配 + 保存刷新
├── PluginDetailActivity.kt  详情 / 徽标 / 复制 / 下载
├── SettingsActivity.kt      老设置页（自定义清单源文本编辑、清缓存，仍可从菜单进入）
├── AppGraph.kt              轻量依赖入口
├── data/
│   ├── PluginItem.kt        插件模型（含分类/标签/收录数/精选）+ 搜索索引 + FetchResult / SourceOutcome
│   ├── Categories.kt        13 个分类的关键词判定、特性标签、成人识别与豁免
│   ├── Adapters.kt          适配器链：JSON / 单 JS / HTML / Markdown / URL 列表 / 仓库扫描 + JS meta 解析
│   ├── RecommendRules.kt    推荐页五个板块的选品规则（纯函数）
│   ├── SourceCatalog.kt     9 个内置源的分组、名称、描述与徽标
│   ├── ManifestParser.kt    宽松清单解析（纯 Kotlin，可单测）
│   ├── ManifestUrls.kt      地址归一（仓库页→raw）+ 来源标签提取
│   ├── PluginMerge.kt       多清单合并去重 + 收录数累计 + 分类排序 + 精选标记（纯函数，可单测）
│   ├── PluginRepository.kt  OkHttp 并发拉取 + 缓存回退 + 下载 JS
│   └── PluginStore.kt       SharedPreferences + 私有目录缓存 + 默认源迁移
└── ui/
    ├── PluginAdapter.kt     插件卡片（含徽标行）
    ├── RecommendAdapter.kt  推荐板块（标题行 + 插件行）
    ├── CategoryAdapter.kt   分类卡片
    ├── SourceAdapter.kt     源分组标题 + 源卡片（适配器类型 / 状态）
    ├── AdultGate.kt         成人内容确认框
    └── Formats.kt           时间 / 天序号工具
```

技术栈刻意做减法：纯 View + viewBinding + OkHttp + 协程，**不使用 Compose / Hilt / Room**，
避免注释处理器与编译器插件的版本耦合，构建更快也更稳。

## 已验证

- `assembleRelease` / `assembleDebug` 均构建成功，release APK 签名校验通过。
- 单元测试 44/44 通过：v2 新增分类判定、推荐规则、适配器链（JSON / 单 JS / Markdown / HTML / URL 列表 / 仓库扫描）
  与合并测试（多库收录计数、精选白名单、新排序规则）。
- 联网校验结果：CoderL98 清单解析出 21 个插件，样本 `4kav` 的 JS 实际下载 8941 字符；
  两个「清单在子目录」的仓库（poisonhs、davncl-star）也能解析出绝对地址，无残留 `../`。
- 离线模拟合并：9 个默认清单抓下来按 App 规则去重，得到 132 个唯一插件
  （lionlee0724 48、davncl-star 35、CoderL98 21、poisonhs 12、skfunghk 8、Rensr0 6、
  leohenshuai 1、Beihaisir 1）。

## 真机验证（2026-12-14，v1.1.0）

在 ASUS AI2501A / Android 16 上通过 `adb install` 装机后逐项点验，截图在 `dist/screenshots/`：

| 项目 | 结果 |
| --- | --- |
| 安装与启动 | `adb install` Success，冷启动无崩溃 |
| 联网拉清单 | 首次进入显示「共 21 个插件」 |
| 实时搜索 | 输入 `aowu` → 「匹配 1 / 21 个插件」，列表即时收敛 |
| 详情页 | 名称 / 版本 / 描述 / JS 地址 / 来源清单齐全 |
| 复制 JS 地址 | 触发系统剪贴板浮层，内容为 raw.githubusercontent 地址 |
| 下载到手机 | 「已下载到应用私有目录（9913 字符）」，按钮变「已下载」 |
| 浏览器打开 | 成功跳到 Chrome 打开该 JS 地址 |
| 恢复默认 / 清除缓存 | 「已清除 2 个缓存文件」，返回列表自动重新拉取 21 条 |

v1.2.0 已在同一台机器上覆盖安装成功（versionCode 3），实测状态行「共 89 个插件 · 来自 7 个清单」，
每张卡片额外显示来源仓库，详情页「来源清单」指向对应 manifest；截图见
`dist/screenshots/07-多清单89个.png`、`08-聚合详情.png`。

v1.3.0（versionCode 4）覆盖安装后实测「共 132 个插件 · 来自 8 个清单」——第 9 个源（brady2037）
只有一个「黄果短剧」，与 lionlee0724 的同名条目去重合并，因此来源标签少一个属预期。
搜索 `hongguo` 命中 davncl-star 的「紅果」，卡片上的 JS 地址已是补齐后的绝对路径
（`.../hghub-hongguo-plugins/main/dist/hongguo.js`），截图见
`dist/screenshots/09-132个插件.png`、`10-相对路径解析.png`。

v2.0.0（versionCode 5）最终包 `dist/HGhub插件查找器-v2.0.0.apk`：5,345,232 字节，SHA-256
`E0DF41231A9025447E278D0E96F077793B48549271FA55E71F145571DEF32FA4`，44 项单测全部通过。
在 ASUS AI2501A / Android 16 上 `adb install -r` 覆盖安装（保留 v1.3 的缓存与源配置）后逐项点验：

| 项目 | 结果 |
| --- | --- |
| 推荐页 | 四栏底部导航正常；「编辑精选」展示 hdmoli / 俄网搜索 / 奈飞工厂 / 好好看，卡片带「综合影视 · 3 个清单收录 · 解析」徽标 |
| 分类页 | 13 个分类自动归类：综合影视 34、电影 9、动漫 5、短剧 10、吃瓜资讯 8、其他 26…；成年人内容锁定为「需确认后查看」 |
| 全部页 | 默认隐藏成人内容时「共 96 个插件 · 来自 8 个清单」；确认已满 18 岁后 132 个全部可见；搜索 `hdmoli` → 「匹配 1 / 96 个插件」 |
| 详情页 | 徽标行「综合影视 · 解析 · 被 3 个清单收录」，JS 地址、来源清单、三个按钮正常 |
| 成人确认 | 弹窗「成人内容 / 请确认你已年满 18 岁…」→「已满 18 岁，继续」后进入成人列表（36 个，带 🔞 徽标） |
| 添加自定义源 | 从详情页复制 JS 地址→粘贴到「添加自定义源」→「测试适配」显示「适配成功：单个 JS 插件 · 找到 1 个插件」→「保存并刷新」后源数 9→10 |
| 移除自定义源 | 源页「我的自定义」下显示该源（适配器「单个 JS 插件」），点「移除」弹确认框，确认后回到 9 个清单并自动刷新 |
| 二级列表 | 推荐「更多」→「每日精选」10 个；空分类「音乐」→ 提示「该分类下暂时没有插件，去其他分类看看，或下拉刷新试试」 |

截图：`dist/screenshots/11-推荐页.png` … `23-空分类提示.png`。
装机后修掉两处小问题并重打包：① 搜索状态行的分母原本用全量 132（含被隐藏的成人条目），
改为当前可见池（未解锁 96 / 解锁后 132）；② 空分类的提示文案改为分类专用提示。

## 合规提示

本工具仅做「清单检索与地址下载」，不内置、不代理、不分发任何影视内容；
软件自己负责取得插件后如何使用。请遵守当地法律法规与目标站点的服务条款。
