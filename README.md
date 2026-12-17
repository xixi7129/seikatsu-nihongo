# 生活日语

一款简体中文 Android 应用，适合会读假名、还不太会用日语交流的学习者。在超市和便利店、餐厅、公共交通三个场景中学习双语短对话，听日语并选择合适的接话。首页支持续学和查看错题。

三个场景各含 5 段对话和 5 道题。对话、题干和示范回答的音频随 APK 安装，打开即可免费离线使用。学习进度和错题存于当前手机。

## 构建

需要 JDK 17、Android SDK Platform 36 和 Android SDK Build Tools 35.0.0。应用支持 Android 8.0（API 26）及以上。将 `ANDROID_HOME` 指向 SDK，或通过 Android Studio 打开项目以配置 SDK。

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

macOS 和 Linux 使用 `./gradlew`。如果 ZIP 下载清除了脚本的执行权限，可以使用 `sh ./gradlew`。调试 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 内容与配音

课程文本和题目见 [content.json](app/src/main/assets/content.json)。每个主题的编号对应三段配音。题目选项的 `correctIndex` 从 0 开始。更改日语台词时，用 [配音生成脚本](tools/generate_audio.py) 生成对应资源并试听。随仓库提供的成品音频可直接用于构建。

日语配音使用 **VOICEVOX Nemo**。[配音条款与署名](app/src/main/assets/audio/NOTICE.txt)

## 签名与发布

正式构建通过当前进程环境的 `NIHONGO_KEYSTORE`、`NIHONGO_STORE_PASSWORD`、`NIHONGO_KEY_ALIAS`、`NIHONGO_KEY_PASSWORD` 读取发布签名配置。由发布者在仓库之外保管密钥和密码。设置四项后运行下列命令，再用 Android SDK 的 `apksigner` 核验 APK 签名。

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease
```

更新沿用应用 ID 和签名证书并提高 `versionCode`。在真机上确认飞行模式下可以播放全部三类音频，答错后可查看记录，退出能续学，覆盖安装保留记录。

完成发布手续核验后，在 GitHub Releases 公开候选 APK 和版本说明。用中国大陆安卓手机在未登录 GitHub 的情况下，通过普通 Wi-Fi 和手机蜂窝网络分别验证候选包的完整下载、安装和打开，再将验收通过的版本标为正式版。

## 许可

应用代码采用 [MIT 许可证](LICENSE)。配音遵循 [VOICEVOX Nemo 条款](https://voicevox.hiroshiba.jp/nemo/term/)。
