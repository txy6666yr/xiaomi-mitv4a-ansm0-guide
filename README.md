# 小米电视 4A 32 英寸（MiTV4-ANSM0）优化指南 + AV 自动切源助手

适用于 2017 款 **小米电视 4A 32 英寸**（型号 L32M5-AZ，代号 xmen，`ro.product.model=MiTV4-ANSM0`）：
**Android 6.0.1 (API 23) · PatchWall 21.9.1.2743 · 1GB 内存 / 4GB 存储 · Amlogic SoC · 32 位 armeabi-v7a · 1280x720**。

这个仓库记录了我在这台老电视上实测跑通的一整套做法：

1. 免 root 去广告 / 遥测（11 个包卸载清单）
2. 换第三方桌面（CleanYourTV 的桌面要 Android 8+ 装不了，改用中文分支 **tvhome-zh**）
3. 小米固件上的信号源切换方法（`com.xiaomi.mitv.tvplayer.EXTSRC_PLAY`，AV=2）
4. **av-autoswitch** 助手：`TvInputManager` 监听 AV 信号热插拔 → 有信号自动切 AV，没信号自动回到自定义 App（默认 myDV 抖音）
5. myDV 的 Cookie 登录踩坑与推送方法

## 相关项目

- **[Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv)**（CleanYourTV，62k★）：Android TV 去臃肿 + Apple TV 风桌面。它的 launcher minSdk 26，**Android 8 以下装不了**——否则直接用它就行。本仓库的 AV 自动切源助手思路也可以给 CleanYourTV 参考。
- **[mclhm8182/tvhome-zh](https://github.com/mclhm8182/tvhome-zh)**：CleanYourTV 桌面的中文分支，**minSdk 21（Android 5.0+）**，纯 Java 373KB，自带小米国行固件切信号源（HDMI1/2/3=23/24/25，AV=2）——老小米电视换桌面的正解。
- **[mytv-android/myDV](https://github.com/mytv-android/myDV)**：专为电视的抖音客户端，单 APK 含 armeabi-v7a/arm64-v8a/x86/x86_64，Android 6+。
- **AnyLauncher（tumuyan/AnyLauncher）**：不能设默认桌面时当跳板，但在本机 Android 6 上只响应触摸不响应遥控 OK（且只能靠“特定 Activity”列出只有 HOME 类别的桌面）——未采用。
- **LM Ultimate（com.wolf.lmu，闭源社区工具）**：中文社区换桌面的常见工具，但 v1.0.1 的 minSdk 是 24（Android 7），**这台 Android 6 装不了**（INSTALL_FAILED_OLDER_SDK）。

## 设备实测信息

| 项 | 值 |
|---|---|
| 型号 | L32M5-AZ（小米电视 4A 32 英寸） / `MiTV4-ANSM0` / `xmen` |
| 系统 | Android 6.0.1 (API 23)，PatchWall 21.9.1.2743 |
| SoC / ABI | Amlogic（`ro.board.platform=gxbaby`，`ro.hardware=amlogic`），armeabi-v7a（32 位） |
| 内存 / 存储 | 1GB / 4GB；屏幕 1280×720 |
| 硬解 | `OMX.amlogic.hevc.decoder.awesome`（HEVC）、`OMX.amlogic.avc.decoder.awesome`（H.264）、`OMX.amlogic.mpeg2.decoder.awesome`；没有 AV1（VP9 只有 Google 软解） |
| TV 输入源 | `com.droidlogic.tvinput`：`AV1InputService`(HW1)、`AV2InputService`、Hdmi1/2/3、DTV、ATV |
| 信号源切源 | `am start -n com.xiaomi.mitv.tvplayer/.ExternalSourceActivity -a com.xiaomi.mitv.tvplayer.EXTSRC_PLAY --ei input 2`（2=AV；HDMI1/2/3=23/24/25） |
| 开机广告 | 系统设置里 `boot_ad=0`（已关闭） |

## 一、开启 ADB

1. 设置 → 关于 → 连续点 **「产品型号」**（显示 MITV）7 次 → 提示进入开发者模式（**不要点“设备名称”**，那是工厂模式）
2. 设置 → 账号与安全 → 打开 **ADB 调试**
3. 电脑 `adb connect <电视IP>:5555`，电视弹框选“一律允许”

> 注意：**这台电视重启后 ADB 调试开关会自动关闭**，需要重新去账号与安全里打开。

## 二、去广告 / 遥测（11 个包）

实测 `pm uninstall --user 0` 全部成功，可恢复。

| 包名 | 作用 |
|---|---|
| `com.miui.systemAdSolution` | MSA 广告主组件 |
| `com.miui.tv.analytics` | 电视统计遥测 |
| `com.xiaomi.statistic` | 统计上报 |
| `com.xm.webcontent` | 网页内容推广 |
| `com.mitv.shoplugin` | 购物插件 |
| `com.mitv.cloudcontrol` | 云控（远程广告配置） |
| `com.xiaomi.mitv.tvpush.tvpushservice` | 推送服务（广告通知） |
| `com.xiaomi.gamecenter.sdk.service.mibox` | 游戏中心 SDK |
| `com.xiaomi.mibox.lockscreen` | 锁屏广告 |
| `com.xiaomi.mimusic2` | 预装音乐 |
| `com.xiaomi.mitv.tvmanager` | TV 管家 |

```sh
adb shell pm uninstall --user 0 com.miui.systemAdSolution com.miui.tv.analytics  # 逐个来
```

保留不动的：`com.gitv.dvb.live`（银河直播）、`com.sohu.inputmethod.sogou.tv`（输入法）、`com.xiaomi.mitv.tvplayer`（小米播放器，切信号源要用）、`com.xiaomi.mitv.upgrade`、支付/账号/设置/系统 UI 等。

## 三、换第三方桌面（Android 6 的唯二可行路）

要明白的坑：

- **`pm disable` / `pm disable-user` 禁不掉原厂桌面**：`com.mitv.tvhome` 是 uid 1000 系统共享 uid，ADB(shell uid 2000) 会被 `SecurityException: Permission Denial ... package uid=1000` 拒掉。
- Android 6 **没有 `cmd` / `pm set-home-activity`**；设置里没有默认桌面入口；`android.settings.HOME_SETTINGS` 页面不存在。
- 无障碍 HomeKeyService 只能劫持 `KEYCODE_ALL_APPS` 的小米遥控器；本机遥控器 Home 键发标准 `KEYCODE_HOME`，劫持无效。

**可行路径（实测）：**

1. 先装好并验证第三方桌面：**tvhome-zh**（`com.gathin.tvhome`，minSdk 21）→ [Releases](https://github.com/mclhm8182/tvhome-zh/releases)，或在 GitHub Actions/Release 下 `tvhome-zh-debug.apk`（0.4MB）
2. 备份原厂桌面 APK：`adb pull /data/app/com.mitv.tvhome-1/base.apk tvhome-stock-backup.apk`（约 55MB）
3. 卸掉原厂桌面（对 user 0）：
   ```sh
   adb shell pm uninstall --user 0 com.mitv.tvhome
   ```
   此时系统只剩 tvhome-zh 一个 HOME 桌面 → 开机 / Home 键自动进它。原厂桌面包没删（`pm list packages -u` 还能看到），可恢复。
4. 防复活：`adb shell pm uninstall --user 0 com.xiaomi.mitv.appstore`（小米应用商店/升级会把 PatchWall 重新装回来）。备份一下商店 APK 先。
5. 恢复原厂桌面：`adb shell cmd package install-existing com.mitv.tvhome`，或 `adb install -r -d tvhome-stock-backup.apk`。

> 其它桌面试过不合适：CleanYourTV Home（minSdk 26 装不了）、FLauncher（Flutter，1GB 内存启动慢又丑）、AnyLauncher（只认触摸；「特定 Activity」才能选 HOME-only 桌面）、LM Ultimate（minSdk 24 装不了）。

## 四、AV 信号自动切换助手（av-autoswitch）

**需求**：老人的电视接了 AV 机顶盒——机顶盒开着就自动播 AV，机顶盒关了自动回到 MyDV 抖音。

**原理**（本目录 `app/` 即源码，Java，minSdk 23，纯 Android SDK 无依赖）：

- 注册 `TvInputManager.TvInputCallback`：
  - `onInputAdded(inputId)` —— AV 信号来了（实测日志：`TvInputHal: onDeviceAvailable` → `notifyInputAddedLocked(com.droidlogic.tvinput/.services.AV1InputService/HW1)`）
  - `onInputRemoved(inputId)` —— AV 信号走了
- AV 来 → 发小米切源 Intent：`com.xiaomi.mitv.tvplayer.EXTSRC_PLAY` + `input=2`（Component `com.xiaomi.mitv.tvplayer/.ExternalSourceActivity`）
- AV 走 / 开机检测到没 AV（服务启动 10 秒后查 `getTvInputList()`）→ 打开用户选定的应用（默认 **myDV**，`com.github.mytv.dv/.MainActivity`；可在设置页改成 MyDouyin TV / 电视桌面 等）
- **开机自启**：小米固件开机会把没许可的第三方 app 置为 `stopped=true`（`dumpsys package` 可确认），BOOT_COMPLETED 广播被跳过→收不到。解法：用 **AccessibilityService**（系统开机主动绑定已启用的无障碍服务，不受 stopped 限制）→ `onServiceConnected` 里启动 WatchService。
  ```sh
  adb shell settings put secure enabled_accessibility_services "<原列表>:com.avautoswitch/.AvAccessibilityService"
  adb shell settings put secure accessibility_enabled 1
  ```
  （本机该设置重启后持久保留）
- 设置页：`com.avautoswitch/.MainActivity` 会列出电视可启动应用（MyDV / MyDouyin TV / 电视桌面 / ...），点选即改「AV 结束后打开谁」。它在 tvhome-zh 的应用列表里显示为 **「AV自动切源设置」**。
- 安装：`adb install -r av-autoswitch.apk` 然后 `adb shell am start -n com.avautoswitch/.MainActivity`（启动一次清掉 stopped 状态 + 打开设置）。
- APK 构建：推 `app/` 到 GitHub 自动用 Actions 出 `app-debug.apk`（见 `.github/workflows/build.yml`）。

已实测全链路：开机有 AV → 直接 AV；开机无 AV → 约 10 秒后 MyDV；AV 出现 → 切 AV；AV 消失 → MyDV。

## 五、myDV 抖音 Cookie 登录踩坑

- 报 **「识别到 1 项 · 缺 sessionid，可能未登录」**：把 Cookie-Editor 导出的 **JSON** 粘进去了。它要的是一行 Header String：`name=value; name2=value2; …`（按 `;` 或换行拆分找 sessionid）。用 Cookie-Editor 的 Export → **Header String**，或把 JSON 数组自己拼 `name=value` 用 `; ` 连起来（这台导出 72 条）。
- 抖音的 sessionid 是 HttpOnly，`document.cookie` 拿不到，必须用扩展导出。
- 电视端 myDV 起了个推送服务：`http://<电视IP>:9986/api/submit`，POST JSON：`{ "cookie": "...", "security_payload": "...", "private_key": "..." }`（后两个可选，来自抖音网页 Console 提取的 ticket/ts_sign/私钥，用于点赞评论等互动）。
- 本机实测：把 JSON 转成 header string push 进去 → `{"success":true,"message":"推送成功！登录信息已更新"}` → 登录成功。

## 六、其它小贴士

- myDV 视频编码：这台有 HEVC 硬解也可以用 H.265，但 1GB 内存的老 Amlogic 上 H.264 最稳，推荐设置「优先 H.264」
- 屏幕 1280x720，画质档可以调高一档（720p）
- 关机顶盒之前听过一个“倒计时后自动退出 AV”——那是 tvplayer 自己的无信号退出，助手会同时发跳转，两者不冲突

## 免责声明

以上全是个人在自家电视上的实测记录，不同固件/批次可能有差异；卸载系统组件前请自行备份；操作可恢复但风险自担。
