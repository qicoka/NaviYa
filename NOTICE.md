# 声明与致谢（Notices & Attribution）

## 1. 项目来源

- NaviYa 由 [qicoka](https://github.com/qicoka) 发起，是独立精简重写的车机启动器项目。
- 需求与产品原型源自同一作者的 [StradaOS](https://github.com/qicoka/StradaOS) 项目，NaviYa 早期版本曾称作 `StradaOS Mini`。本仓库内的 Java 源码为面向极简启动器重新编写的独立实现，未复制或打包 StradaOS 或其它第三方应用的源代码。
- 本应用显示名与包名均为 `NaviYa`，`applicationId = com.naviya`、SharedPreferences 名称 `naviya`，沿用固定签名 `app/debug.keystore`。自 1.14 起不再使用 `com.stradaos.mini`，因此无法从旧版直接覆盖升级，需先卸载旧版。

## 2. 数据与网络服务（未在 APK 中打包，运行时联网调用）

| 服务 | 用途 | 端点 | 署名 / 许可 |
| --- | --- | --- | --- |
| Open-Meteo | 实时气温与 WMO 天气码 | `https://api.open-meteo.com/v1/forecast` | Weather data by [Open-Meteo.com](https://open-meteo.com/)，CC BY 4.0 |
| BigDataCloud Reverse Geocode Client | GPS 坐标转城市名（主接口） | `https://api.bigdatacloud.net/data/reverse-geocode-client` | [BigDataCloud](https://www.bigdatacloud.com/)，免费公共服务 |
| Nominatim / OpenStreetMap | GPS 坐标转城市名（备用接口） | `https://nominatim.openstreetmap.org/reverse` | © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright)，ODbL；遵循 [Nominatim Usage Policy](https://operations.osmfoundation.org/policies/nominatim/) |

应用内「设置 → 数据来源」以及本 README 均包含上述署名。所有接口均无需 API Key；天气与城市结果缓存 30 分钟以降低请求频率。

## 3. 外部应用与商标

NaviYa 仅通过 Android `Intent` 启动设备上已安装的第三方应用，不嵌入、不修改、不分发这些应用，也不包含其任何代码或资源。`Prefs.java` 中列出的包名仅用于识别与启动，常见包括：

- 地图 / 导航：高德地图 `com.autonavi.minimap`、高德车机版 `com.autonavi.amapauto`、百度地图 `com.baidu.BaiduMap`、百度地图车机版 `com.baidu.naviauto`、腾讯地图 `com.tencent.map`、搜狗地图 `com.sogou.map.android.maps`、花瓣地图 `com.huawei.maps.app`、Waze `com.waze`、Google Maps `com.google.android.apps.maps`、OsmAnd `net.osmand` / `net.osmand.plus`、Organic Maps `app.organicmaps`、Sygic `com.sygic.aura`、HERE WeGo `com.here.app.maps`、Yandex Navi `ru.yandex.yandexnavi`、TomTom `com.tomtom.gplay.navapp`。
- 音乐 / 音频：汽水音乐 `com.luna.music`、QQ 音乐 `com.tencent.qqmusic` / `com.tencent.qqmusiccar`、网易云音乐 `com.netease.cloudmusic`、酷狗音乐 `com.kugou.android` / `com.kugou.android.auto`、酷我音乐 `cn.kuwo.player`、咪咕音乐 `cmccwm.mobilemusic`、番茄音乐 `com.xs.fm.lite`、喜马拉雅 `com.ximalaya.ting.android`、全民K歌 `com.tencent.karaoke`、Poweramp `com.maxmpz.audioplayer`、Spotify `com.spotify.music`、VLC `org.videolan.vlc`、YouTube Music `com.google.android.apps.youtube.music` 等。

所有应用名称、图标与商标归各自权利人所有。演示视频 `docs/demo.mp4` 中出现的音乐播放器界面属于对应第三方应用，仅用于展示 NaviYa 的滑动切换交互，不构成任何授权或背书。

## 4. 构建工具与平台

- Android SDK / Android Gradle Plugin / Gradle Wrapper：Copyright Android Open Source Project，Apache License 2.0。
- Java / OpenJDK：GNU General Public License v2（含 Classpath Exception）。
- 应用自身不使用任何第三方 Java/Kotlin 依赖库，无广告、无统计 SDK、无推送服务。

## 5. 许可

NaviYa 源码以 [MIT License](LICENSE) 发布。第三方服务与外部应用的条款分别由其权利人规定。
