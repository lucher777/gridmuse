# 格韵数独 (GridMuse)

**English** ([README.md](README.md)) | **简体中文**

一款基于 **Kotlin** 与 **Jetpack Compose** 原生打造的纯净离线、高质感双语数独应用。

- **官网主页**：[https://gridmuse.pages.dev](https://gridmuse.pages.dev)
- **直装版（支持应用内自动更新）**：[GridMuse-v1.0.5-direct.apk](https://github.com/lucher777/gridmuse/releases/download/v1.0.5/GridMuse-v1.0.5-direct.apk)（`1.48 MB`）
- **商店纯净版（零联网权限）**：[GridMuse-v1.0.5-store.apk](https://github.com/lucher777/gridmuse/releases/download/v1.0.5/GridMuse-v1.0.5-store.apk)（`1.46 MB`）
- **隐私政策**：[https://gridmuse.pages.dev/privacy](https://gridmuse.pages.dev/privacy)
- **联系邮箱**：[lucherzhou@gmail.com](mailto:lucherzhou@gmail.com)

<p align="center">
  <img src="docs/screenshots/home.png" width="22%" />
  <img src="docs/screenshots/game-light.png" width="22%" />
  <img src="docs/screenshots/game-dark.png" width="22%" />
  <img src="docs/screenshots/challenge.png" width="22%" />
</p>

## 核心亮点

- **纯 Kotlin 数独核心引擎（`:core:sudoku`）**
  - 支持 `4×4`、`6×6`、`9×9` 三档规格与从「入门」到「宗师」6 个难度梯度，快速回溯 + MRV 启发式保证唯一解。
  - **人类逻辑逐步提示**：支持唯余法（Naked Single）、摒除法（Hidden Single）、区块摒除（Pointing / Claiming）、显性数对（Naked Pair）与链式推理，并在棋盘上绘制激光排查路径。
- **五大玩法「挑战中心」**
  - **段位试炼**：随着胜场从数独新秀晋级至宗师，自动匹配对应难度。
  - **限时极速**：3 分钟倒计时冲刺。
  - **一命零失误**：1 次失误即出局的极限严谨模式。
  - **17 数魔鬼题**：经唯一解校验的最小 17 线索极限题面。
  - **每日巅峰**：按日期固定题种的全日打卡挑战。
- **精致动效与全形态适配（`:app`）**
  - **四套主题皮肤**：莫兰迪雾蓝、羊皮纸墨、抹茶护眼、暗夜黑金，一键平滑过渡换肤。
  - **120Hz 物理动效**：连续滑动液体胶囊导航条、卡片 3D 轮转入场动画、水波纹落子、触感按键反馈与通关礼花。
  - **中英双语实时切换**：支持应用内无缝切换「中文 / English」，无需重启。
  - **六套 44.1 kHz 游戏化交互音效（v1.0.5）**：跳一跳、消消乐、Switch卡扣、围棋竹韵、钢琴弦音、街机金币，支持连续填数五声音阶连击与设置内点选试听。
  - **微缩棋盘视觉换肤样板卡（v1.0.5）**：莫兰迪雾蓝、羊皮纸墨、抹茶护眼、暗夜黑金，实时展示数字与高亮质感并支持平滑过渡换肤。
  - **手势返回与精细图标（v1.0.1）**：支持局内右滑跟手返回与系统返回接管、定制顶部胶囊返回/暂停/设置图标，并上调 4×4 / 6×6 / 9×9 各档默认线索数。
  - **折叠屏 / 阔屏 / 平板适配**：支持折叠开合与旋转热重排不断局，宽屏自动切为左侧悬浮导航轨 + 右侧 3×3 九宫格数字键盘。
- **双变体发布与隐私安全**
  - `store` 纯净版仅申请 `VIBRATE` 震动权限，**零联网权限**、无广告、无任何第三方追踪 SDK，面向 Google Play / F-Droid / IzzyOnDroid / 三星商店。
  - `direct` 官网直装版额外集成经 SHA-256 校验的应用内检查更新与一键升级功能（拉取 `https://gridmuse.pages.dev/version.json`），同样无广告无追踪。

## 本地编译与运行

```bash
# 运行核心引擎与提示求解器单元测试
./gradlew :core:sudoku:test

# 构建 Debug 安装包（直装版 / 商店版）
./gradlew :app:assembleDirectDebug :app:assembleStoreDebug
```

### 正式签名 Release 打包

通过环境变量 `GRIDMUSE_KEYSTORE_PROPS` 指向本地签名配置文件，或在项目根目录放置 `keystore.properties`（已加入 `.gitignore`，包含 `storeFile`、`storePassword`、`keyAlias`、`keyPassword`）：

```bash
./gradlew :app:assembleDirectRelease :app:assembleStoreRelease
```

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
