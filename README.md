# NaviYa

NaviYa 是一款面向车机 / 横屏设备，也适合旧手机改作车载导航屏的极简 Android 启动器（Launcher）。首页只保留时间、日期、城市与天气，通过一条半透明悬浮滑动条在「首页 → 音乐 → 地图」之间循环切换；音乐与地图页直接全屏启动用户选定的第三方 App。应用体积小（约 40 KB 以内，不含演示视频），无第三方库依赖，可作为默认桌面使用，也可当作普通应用从图标打开。

> 英文速览：NaviYa is a minimal Android car launcher. The home screen shows only clock, date, city and weather. A 20%-opacity floating swipe bar cycles Home → Music → Map, launching the user-selected music and map apps full screen. Supports 中文 / English, first-run setup, tech HUD styling, gallery background, and dual launcher/app mode.

## 演示视频

[docs/demo.mp4](docs/demo.mp4) 是实机效果录像（H.264，2436×1120，约 8.8 秒，1.3 MB），展示了悬浮条从音乐页滑回首页、首页时钟/城市/天气以及设置页滚动效果。该录像录制于改版前的 StradaOS Mini 1.07，用于演示滑动切换交互机制；NaviYa 1.10 在此基础上增加了中文/英文双语、首次启动引导、科技 HUD 视觉与背景铺满。

## 为什么采用「悬浮条 + 全屏启动第三方 App」

Android 系统不允许把一个 App 的 `Activity` 或 `View` 直接嵌入另一个 App 的布局中。因此 NaviYa 不复制、不内嵌高德地图或音乐 App 的界面，而是通过 `Intent` 全屏启动目标应用，再叠加一个 `WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY` 悬浮滑动条（低版本回退 `TYPE_PHONE`）。这样第三方地图/音乐始终是原生完整界面，导航、语音、后台播放都不受影响。

## 典型场景：没有车机，用老手机在车上当导航屏

不一定要有原车车机或安卓大屏。把一台闲置的旧 Android 手机固定在中控位置，用主力手机开热点给它共享网络，就能变成一块专用的「导航 + 音乐 + 时间天气」屏。NaviYa 本身只有约 57 KB、没有常驻后台服务，首页只显示时间、日期、城市、天气，导航与播放完全交给设备上已安装的高德地图 / 音乐 App，老手机负担很小。

推荐配置步骤：

1. 老手机（Android 5.0 以上、GPS 正常）安装 NaviYa、高德地图（手机版或车机版均可）和常用音乐 App；在主力手机上打开「设置 → 个人热点」，让老手机连接该 Wi-Fi 热点。如果车上有 USB 数据口，也可以用 USB 网络共享，网络更稳且顺带供电。
2. 首次打开 NaviYa 按引导选择语言（中文 / English）、地图 App 选高德、音乐 App 选常用播放器；随后授予定位权限和「显示在其他应用上层」权限（悬浮条需要）。
3. 建议把 NaviYa 设为默认桌面，这样按 Home 键随时回到首页；若只想把它当普通应用，从图标打开并在首页左上角「退出」即可。NaviYa 前台运行时默认保持屏幕常亮。
4. 把老手机横屏固定在中控支架上，在设置中把「屏幕方向」设为横屏、「滑动条位置」选顶部或底部；需要的话从相册选一张背景图保持比例铺满，或关掉「顶部左右滑动」只保留点按页签以防误触。
5. 行车中操作：首页看时间/天气/城市 → 顶部从左向右滑一次进入音乐 → 再滑一次进入高德地图导航 → 再滑一次回到首页；悬浮条始终浮在导航/音乐界面之上，不用退出导航就能切歌或看时间。

网络与流量：NaviYa 自身只请求天气和城市名，且缓存 30 分钟，流量几乎可以忽略；热点流量主要来自地图在线路况与音乐串流。GPS 定位不依赖移动网络，如果热点断开或不想开热点，可以在高德里下载离线地图实现离线导航，音乐也改为本地文件，此时老手机完全不需要联网也能导航和放歌，只是 NaviYa 首页的天气/城市会显示最后一次缓存结果。建议把主力手机热点名称与密码固定，老手机开启自动重连，上车即可用。

使用建议：用点烟器 USB 供电并尽量设置「充满即停 / 熄火断电」，避免旧电池长期满电鼓包；关闭老手机的系统自动更新与无关通知，防止弹窗盖住导航；导航 GPS 信号弱时把手机放在靠近前挡风玻璃的位置；若需要把声音送到车机音响，可用一路蓝牙连接到车机或车载 FM 发射器，并关闭老手机媒体音量以外的提示音。

## 核心功能

- **首页**：垂直居中显示等宽科技数字时钟、日期、GPS 城市名与实时气温/天气描述；时钟按 `88:88` 实测宽度与屏幕可用高度共同缩小字号（竖屏 72sp 起、横屏 56sp 起），避免 `10:59` 被截断或横屏时温度被挤出屏幕。
- **悬浮滑动条**：三等分页签「首页 / 音乐 / 地图」，20% 黑底（`0x33000000`）+ 青色细边与指示条；点按切换，从左向右滑动按 `0 → 1 → 2 → 0` 循环，反向亦循环；滑动判定为水平位移大于 `60 dp` 且大于垂直位移的 `1.4` 倍，短点击仍触发页签。
- **应用选择**：音乐与地图 App 在首次启动引导或设置中任选，列表来自系统已安装应用，并把国内常用音乐/地图包名置顶（音乐含汽水音乐、QQ 音乐、网易云音乐、酷狗、酷我、咪咕、番茄音乐等；地图含高德、百度、腾讯、搜狗、花瓣地图及车机版）；也可选「自动」，使用候选列表中第一个已安装的应用。
- **首次启动引导**：首次打开默认依次弹出三步：界面语言（中文 / English）→ 音乐 App → 地图 App；音乐与地图步骤可点「稍后设置」跳过。完成后写入 `setup_done`，以后不再弹出。
- **中英双语**：界面文案、天气描述、日期格式、城市逆地理编码语言全部随语言切换；语言表集中在 `I18n.java`，切换语言只改一个偏好项并刷新当前页，不重启 Activity。
- **科技视觉**：深空蓝黑底（`#070C14`）、青色高亮（`#22E3FF`）、自定义 `HudView` 网格与四角 HUD 标线、青色发光时钟、半透明描边控件。
- **相册背景**：从相册选图后保存到应用私有目录 `background.jpg`，以 `ImageView.ScaleType.CENTER_CROP` 居中保持原图比例、裁剪铺满整个屏幕（不拉伸变形、不出现黑边），上方叠加 HUD 网格；可随时更换或恢复默认背景。
- **天气与城市**：Open-Meteo 实时温度与 WMO 天气码；BigDataCloud 主接口 + Nominatim 备用接口按 GPS 逆地理编码取城市名；30 分钟缓存，手动「刷新」或权限刚授予时忽略缓存立即重取。
- **设置局部刷新**：修改任意设置项只更新该行文字或可见性，不重建整页、不跳回顶部；必须重建的场景（进入/退出设置、屏幕旋转、按 Home 返回）会保留 `ScrollView` 滚动位置。
- **屏幕常亮**：前台运行时加 `FLAG_KEEP_SCREEN_ON`，切到后台自动清除。
- **旋转同步**：Manifest 声明 `configChanges`，`onConfigurationChanged()` 重建悬浮条与当前页，悬浮窗口的 `screenOrientation` 与 Activity 方向同步。
- **桌面 / 应用双模式**：`Main` 带 `CATEGORY_HOME` 可作为默认桌面；独立 `IconActivity` 只带 `CATEGORY_LAUNCHER`（不带 `HOME`），确保在会隐藏桌面类应用的车机应用列表中也能显示图标。首页左上角「退出」可随时关闭。

## 页面与交互

| 页面 | 标识 | 内容 / 行为 |
| --- | --- | --- |
| 首页 | `TopBar.HOME = 0` | 时间、日期、城市、天气、左上角「退出」、右上角「设置」、设置左侧「刷新」 |
| 音乐 | `TopBar.MUSIC = 1` | 全屏启动所选音乐 App，悬浮条保持在最上层 |
| 地图 | `TopBar.MAP = 2` | 全屏启动所选地图 App，悬浮条保持在最上层 |
| 设置 | 首页「设置」进入 | 悬浮条隐藏，显示带常显滚动条的设置页，底部「返回首页」或按系统返回键均回到本应用首页 |

手势规则由 `TopBar` 内部的 `onInterceptTouchEvent` + `onTouchEvent` 实现：`ACTION_DOWN` 不拦截，保证短点击到达页签；`ACTION_MOVE` 达到阈值后拦截并触发 `TopBar.swipe()`。可在设置中关闭「顶部左右滑动」，此时仅保留点按切换。

## 首次启动引导

1. 语言选择（必选）：整页显示「中文」与「English」两个大按钮，点选后立即生效并刷新首页文案与天气描述；不依赖系统列表弹窗，旧手机与横屏都能直接点到。
2. 音乐 App 选择：列出所有已安装可启动应用，国内常用音乐 App（含汽水音乐）置顶；可点「稍后设置 / Set later」跳过。
3. 地图 App 选择：同上，国内常用地图 App（高德、百度、腾讯等）置顶；完成后写入 `setup_done = true`，并询问是否设为默认桌面。

以上三项在「设置」中随时可以重新配置。

## 设置项完整清单

| 项目 | 偏好键 | 默认值 | 可选项 / 说明 |
| --- | --- | --- | --- |
| 界面语言 | `lang` | `0`（中文） | `0` 中文 / `1` English；显示当前语言与「点此切换」，弹窗为两个大按钮；切换后刷新天气城市语言 |
| 音乐 App | `music_pkg` | 自动 | `auto` = 候选列表首个已安装应用，或指定包名 |
| 地图 App | `map_pkg` | 自动 | 同上 |
| 背景图片 | 文件 `background.jpg` | 无 | 相册选图，复制到私有目录，`CENTER_CROP` 保持比例铺满 |
| 恢复默认背景 | 同上 | 有背景时显示 | 删除 `background.jpg`，立即恢复深空蓝黑底 |
| 顶部左右滑动 | `swipe` | `true` | 开 / 关，关闭后仅支持点击页签 |
| 屏幕方向 | `orient` | `0` 自动 | 自动 / 横屏 / 竖屏，同步作用于 Activity 与悬浮条 |
| 滑动条位置 | `bar_pos` | `0` 顶部 | 顶部 / 中间 / 底部 |
| 显示在其他应用上层 | 系统权限 | 未授予时显示 | 点击跳转 `ACTION_MANAGE_OVERLAY_PERMISSION` |
| 设为默认桌面 | 系统设置 | 未设置时显示 | 点击跳转 `ACTION_HOME_SETTINGS` |
| 版本 | `versionName` | 当前 `1.10` | 只读，取自 PackageManager |
| 数据来源 | 只读 | — | 展示 Open-Meteo / BigDataCloud / OpenStreetMap 署名 |
| 返回首页 | — | — | 关闭设置页，显示首页与悬浮条；系统返回键在设置页同样回到首页 |

偏好名称为 `naviya`，与 `applicationId` 一致。

## 源码结构

```text
NaviYa/
├── .github/workflows/build.yml          # GitHub Actions 云端构建 APK
├── app/
│   ├── build.gradle                     # 模块配置、签名、版本
│   ├── debug.keystore                   # 固定 debug 签名（保证后续可覆盖安装）
│   └── src/main/
│       ├── AndroidManifest.xml          # 权限、组件、queries、configChanges
│       ├── java/com/naviya/
│       │   ├── Main.java                # 首页、设置、首次引导、背景、时钟、旋转、常亮
│       │   ├── TopBar.java              # 悬浮滑动条（手势、位置、方向、外观）
│       │   ├── Prefs.java               # SharedPreferences 与已安装应用枚举
│       │   ├── I18n.java                # 中英文文案表与天气码翻译
│       │   ├── Weather.java             # 定位、天气、城市逆地理编码与缓存
│       │   └── IconActivity.java        # 纯 LAUNCHER 图标入口
│       └── res/
│           ├── mipmap-*/ic_launcher.png # NaviYa 科技风启动图标
│           └── values/strings.xml       # 应用名 NaviYa
├── docs/demo.mp4                        # 实机效果录像
├── build.gradle / settings.gradle / gradle.properties
├── gradlew / gradlew.bat / gradle/wrapper/
├── LICENSE                              # MIT 许可
└── NOTICE.md                            # 来源、第三方服务与商标声明
```

## 关键实现细节

- **背景铺满**：`bgIv.setScaleType(ImageView.ScaleType.CENTER_CROP)`，居中保持原图宽高比、按屏幕比例裁掉多余边缘，既不变形也无黑边；读取图片时先用 `inJustDecodeBounds` 测尺寸并按屏幕长边做 `inSampleSize` 降采样，避免大图 OOM；`HudView` 覆盖在其上绘制极淡青色网格与四角标线。
- **设置局部刷新**：`addRow()` 返回 `Row`（持有行视图与值 `TextView`）；点击后只调用 `row.set(...)` 或 `view.setVisibility(...)`。`build()` 在重建设置页前记录 `scrollY`，重建后用 `post()` 恢复。
- **天气缓存**：`Weather.load()` 先回调 SharedPreferences 中的缓存（30 分钟内不再请求），并限制 5 分钟内不重复请求网络；缓存保存 `wx_code`（WMO 天气码）而非固定语言描述，因此切换语言后旧缓存也能立即显示对应语言。`refresh()` 清空缓存时间戳与内存缓存后立即重取。
- **定位**：优先 `getLastKnownLocation(GPS)`，再 `NETWORK`；无缓存且已授予定位权限时，在新线程等待最多 6 秒定位更新；无定位时天气回退北京坐标、城市显示「北京 / Beijing」。
- **时间自适应**：`fitTime()` 以 `Paint.measureText("88:88")` 与当前文本宽度的较大值约束宽度，以 `屏高 - 上下悬浮条留白 - 其余内容实测高度` 约束高度，任一超出即按比例缩小字号（竖屏 `72 sp`、横屏 `56 sp` 起），`setSingleLine(true)` 禁止折行；首页内容整体垂直居中，横屏不会裁掉底部温度。
- **应用列表**：`Prefs.apps()` 用 `ACTION_MAIN + CATEGORY_LAUNCHER` 枚举所有可启动应用，按内置候选包名表排序置顶（国内常用 App 在前、海外及本地播放器在后），其余按名称排序；排除自身包名。

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` | 在音乐/地图等第三方应用之上显示悬浮滑动条；Android 6.0+ 需用户手动授权 |
| `INTERNET` | 请求 Open-Meteo 天气、BigDataCloud / Nominatim 城市名 |
| `ACCESS_COARSE_LOCATION` | 获取当前坐标以查询当地天气与城市；不申请 `ACCESS_FINE_LOCATION` |

`AndroidManifest.xml` 的 `<queries>` 声明了高德、百度、腾讯地图与汽水音乐、QQ 音乐、网易云音乐等常用包名，以及通用 LAUNCHER intent，保证在 Android 11+ 包可见性限制下仍能发现并启动目标应用。

## 安装与升级

- 最低支持 Android 5.0（API 21），`targetSdk 28`。
- 应用显示名与包名均为 **NaviYa**（`applicationId = com.naviya`），沿用固定签名 `app/debug.keystore`。由于包名已从 `com.stradaos.mini` 变更，从旧版 StradaOS Mini / NaviYa 1.13 升级需先卸载旧版再安装（旧设置与背景图不会自动迁移）。
- 版本规则按用户约定执行：每次改动 `versionName` 加 `0.01`，`versionCode` 从 `1000` 起每次加 `1`（当前 `1.16 / 1016`），避免部分车机出现「不能降级安装」提示。
- 发布地址：GitHub Releases 的 `v1.16` 标签下提供 `NaviYa-1.16.apk` 与通用链接 `NaviYa.apk`。

## 构建方式

**云端（推荐）**：向本仓库 `main` 分支推送或手动触发 GitHub Actions，工作流 `.github/workflows/build.yml` 使用 JDK 17 执行 `./gradlew --no-daemon assembleDebug`，产物为 `NaviYa-debug` artifact。

**本地**：安装 Android SDK（compileSdk 35）后执行：

```bash
./gradlew assembleDebug
```

离线快速语法校验（无需网络下载依赖，使用本机 `android.jar`）：

```bash
javac -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$ANDROID_HOME/platforms/android-34/android.jar" \
  -d /tmp/naviya-check app/src/main/java/com/naviya/*.java
```

## 已知限制

- 悬浮滑动条需要「显示在其他应用上层」权限；未授权时仅在 NaviYa 自身页面可见，设置中提供一键跳转授权。
- 天气与城市依赖网络；离线时显示最后一次缓存结果，首次无缓存则为空。
- BigDataCloud / Nominatim 为免费公共服务，可能存在速率限制；应用已做 30 分钟缓存与请求失败静默降级。
- 背景使用 `CENTER_CROP` 保持比例铺满，极端长宽比图片会裁掉上下或左右边缘，不会拉伸变形；如需显示完整图片需另行裁剪成屏幕比例。
- 输入法、系统对话框或车机系统栏可能遮挡悬浮条，可通过「滑动条位置」调整到顶部/中间/底部。

## 许可与致谢

本项目代码采用 [MIT License](LICENSE)。关于原始项目来源、外部数据服务署名、第三方商标与构建工具声明，详见 [NOTICE.md](NOTICE.md)。

## 更新记录

- **1.16 / 1016**：悬浮条「首页」页签始终回到 NaviYa 自身首页（用 ApplicationContext 启动，与是否默认桌面无关，避免旧 Activity 引用失效）；首页改为垂直居中、缩小时钟（竖屏 72sp / 横屏 56sp）并按可用高度自适应，修复横屏底部温度被裁掉的问题。
- **1.15 / 1015**：启动图标改为绿色圆角方形 + 白色 Y + 橙色圆点（透明底，不含文字），补充 xxhdpi / xxxhdpi 密度资源。
- **1.14 / 1014**：包名（applicationId / namespace / Java 包）与 SharedPreferences 名称统一改为 `com.naviya` / `naviya`；地图与音乐候选列表将国内常用 App 置顶，新增汽水音乐、腾讯地图、百度地图车机版、酷狗车机版、咪咕音乐、番茄音乐等；因包名变更，升级需卸载旧版。
- **1.13 / 1013**：背景图改为 `CENTER_CROP` 居中保持比例铺满（不变形、无黑边）；设置页按系统返回键改为回到应用首页而不是退出应用。
- **1.12 / 1012**：修复首页三个按钮布局参数未生效导致铺满全屏、文字挤在中央并形成整屏蓝色色块的问题；按钮恢复为左上角「退出」、右上角「设置」、设置左侧「刷新」，改为 20% 黑底青边；启动图标改为透明底。
- **1.11 / 1011**：首次启动语言选择改为整页两个大按钮（中文 / English），设置页语言项显示当前语言与「点此切换」并使用同样的两按钮弹窗；应用列表增加候选包名兜底，避免旧手机列表为空。
- **1.10 / 1010**：更名为 NaviYa；新增中英双语、首次启动语言/音乐/地图引导、科技 HUD 风格与新图标、背景 `FIT_XY` 拉伸铺满、数据来源展示与完整文档。
- **1.09 / 1009**：设置页改为局部刷新，保留滚动位置；清理无用代码。
- **1.08 / 1008**：设置页各项只更新当前行，不再整页重建跳回顶部。
- **1.07 / 1007**：相册背景、横屏滚动条、屏幕常亮、定位权限刷新、城市名称。
- **1.05 / 1005**：固定签名、`versionCode` 提升到 1000+，解决降级提示；新增独立 `IconActivity` 提供应用图标。
- **1.01–1.04**：悬浮滑动条、桌面/应用双模式、旋转同步、时间自适应、天气与城市查询。
