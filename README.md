<div align="center">

<img src="docs/images/promo-hero-banner.jpg" alt="WeSDAU 课程表 — LiquidGlass 校园助手" width="100%" />

<br />
<br />

# WeSDAU 课程表

### 专为山东农业大学打造的一站式 LiquidGlass 校园助手

**把课表、成绩、考试、空教室、宿舍电费、图书馆预约与智能门锁，装进一块通透顺滑的液态玻璃里。**

<p>
  <a href="https://github.com/SleexyDev/WeSDAU/releases">
    <img src="https://img.shields.io/badge/Version-V0.4.9-3159D9?style=for-the-badge" alt="Version 0.4.9" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin & Compose" />
  <img src="https://img.shields.io/badge/UI-LiquidGlass-5BA4FF?style=for-the-badge" alt="LiquidGlass UI" />
</p>

[快速开始](#-30-秒上手) · [功能全景](#-一站式校园能力全景) · [液态玻璃美学](#-liquidglass-液态玻璃与个性外观) · [界面实拍](#-界面实拍) · [本地构建](#-版本与本地构建)

</div>

---

## ✨ 为什么是 WeSDAU？

在山农的每一天，你是不是也经常在不同网页和小程序之间来回切换？

- ⏰ **早八出门前**：想一眼确认教室在南校还是北校、第几节上课、老师是谁；
- 📚 **课间找自习**：想知道此时此刻哪栋教学楼还有空教室，顺手预约图书馆座位；
- 📈 **期末等出分**：不想一遍遍手动刷新教务系统，只想新成绩一出来就自动通知自己；
- ⚡ **回到宿舍后**：想顺手查一眼宿舍剩余电量和每日用电趋势，快欠费前直接续电，再一键打开智能门锁；
- 🧭 **跨班蹭课 / 查课**：想看看朋友班级的课表，或随时离线翻看全校任意专业班级安排。

**WeSDAU** 把这些高频却零散的校园日常收束到一款轻量、原生、好看的 Android 应用中：数据本地缓存、断网也能查课表；全界面融入 **LiquidGlass 液态玻璃折射动效**，让每天抬手看课表都变成一件赏心悦目的小事。

---

## 🧭 一站式校园能力全景

<div align="center">
  <img src="docs/images/promo-campus-hub.jpg" alt="WeSDAU 一站式校园功能生态" width="96%" />
  <br />
  <sub>四大核心底栏 + 右下角扇形快捷轮盘，覆盖学业与宿舍生活全场景</sub>
</div>

<br />

### 1. 四大核心页面（底部液态玻璃导航）

| 模块 | 亮点体验 |
| :--- | :--- |
| 📅 **个人 & 全校课表** | 左右丝滑切换周次，清晰呈现课程名、教室、教师与周数；支持**全校任意学院 / 年级 / 专业 / 班级课表**筛选查询，无个人登录记录时启动自动续看上次全校课表；支持自定义添加、编辑、备注同步、拖拽删除与撤销。 |
| 📝 **考试安排** | 一键同步学期考试时间、考场与科目信息，期末备考心中有数，不再临考前手忙脚乱翻教务。 |
| 📊 **成绩查询 & 出分提醒** | 按学期或「全部」流畅浏览成绩列表，自动汇总**总学分、平均成绩、平均绩点（GPA）**，点击可查看单科成绩详情；支持**后台自动检测新成绩推送**（可自定义检测间隔）及高清成绩单导出。 |
| 🏫 **空教室 & 教室搜索** | 按校区、周次、星期、节次精准筛选空闲教室，同时支持**教室关键词搜索**，自习室一搜即得。 |

### 2. 扇形快捷轮盘（一站式校园生活）

轻点课表页右下角悬浮轮盘，秒开高频校园服务：

- ⚡ **宿舍电费查询与充值**：实时查看宿舍剩余电量、**每日用电历史**与充值记录，支持快捷生成充值缴费入口，告别突然跳闸。
- 📖 **图书馆座位预约**：内置统一身份认证（CAS）自动填充，一次配置即可直达图书馆座位预约系统。
- 🔐 **公寓智能门锁**：与图书馆预约共用同一套统一门户凭据，进门开锁不再反复输密码。
- 🎓 **培养方案**：清晰追踪各模块修读进度与学分完成情况，毕业规划一目了然。
- 🏅 **等级考试**：集中查看四六级、计算机等社会/等级考试记录与成绩。

### 3. 贴心日常效率工具

- 🔔 **精准课前提醒**：采用“仅调度下一节课、触发后链式接力”的轻量化机制，兼顾准时与省电，并内置主流国产机型后台保活引导。
- 🖼️ **多样式导出与分享**：一键导出**本周课表图片**、**本学期课表图片**、**成绩单长图**或 **CSV 表格**，发给同学、存进相册都顺手。
- 🧩 **双形态桌面小组件**：提供**详细**与**紧凑**两款桌面微件，不打开 App 也能在主屏幕一眼看清下一节课。
- ☁️ **云端公告与在线更新**：支持图文公告推送、应用内检查更新一键下载，以及内置意见反馈通道。

---

## 💎 LiquidGlass 液态玻璃与个性外观

<div align="center">
  <img src="docs/images/promo-liquid-glass.jpg" alt="LiquidGlass 浅色与深色自适应主题" width="96%" />
  <br />
  <sub>浅色清透 · 深色沉静 · 实时光学折射与自适应对比度</sub>
</div>

<br />

- **真实光学质感**：基于 Jetpack Compose 与实时 Backdrop 折射引擎打造，底部导航栏、扇形轮盘、弹窗、按钮、成绩与空教室卡片均呈现细腻的液态玻璃模糊与高光边缘。
- **昼夜自如切换**：完整适配**浅色模式、深色模式、跟随系统**三种外观，课程色块在明暗主题下分别独立调色，保证相邻课程清晰可辨。
- **你的课表你做主**：支持导入自定义壁纸背景，并可自由拖拽定位、调节缩放与背景清晰度；液态玻璃组件会自动采样背景明暗，实时调整透明度、边框与文字色彩，换什么图都清晰耐看。

---

## 📱 界面实拍（V0.4.9 真机截取）

### 课表主页 · 扇形快捷轮盘 · 液态玻璃菜单

<table>
  <tr>
    <td width="33%" align="center"><img src="docs/images/v049-schedule.webp" alt="V0.4.9 课表主页与自定义壁纸" width="94%" /></td>
    <td width="33%" align="center"><img src="docs/images/v049-radial-menu.webp" alt="V0.4.9 扇形快捷轮盘" width="94%" /></td>
    <td width="33%" align="center"><img src="docs/images/v049-more-menu.webp" alt="V0.4.9 更多液态玻璃菜单" width="94%" /></td>
  </tr>
  <tr>
    <td align="center"><sub>📅 自定义壁纸与悬浮液态底栏</sub></td>
    <td align="center"><sub>🎯 右下角扇形快捷轮盘展开</sub></td>
    <td align="center"><sub>✨ 「更多」液态玻璃悬浮菜单</sub></td>
  </tr>
</table>

### 成绩查询 · 单科成绩构成 · 考试安排 · 空教室搜索

<table>
  <tr>
    <td width="25%" align="center"><img src="docs/images/v049-scores.webp" alt="V0.4.9 成绩查询与出分提醒" width="96%" /></td>
    <td width="25%" align="center"><img src="docs/images/v049-score-detail.webp" alt="V0.4.9 单科成绩构成详情" width="96%" /></td>
    <td width="25%" align="center"><img src="docs/images/v049-exams.webp" alt="V0.4.9 考试安排" width="96%" /></td>
    <td width="25%" align="center"><img src="docs/images/v049-rooms.webp" alt="V0.4.9 空教室查询与搜索" width="96%" /></td>
  </tr>
  <tr>
    <td align="center"><sub>📊 成绩统计 & 出分提醒</sub></td>
    <td align="center"><sub>🔍 单科平时/期末构成</sub></td>
    <td align="center"><sub>📝 考试安排玻璃卡片</sub></td>
    <td align="center"><sub>🏫 空教室分组 & 搜索</sub></td>
  </tr>
</table>

### 默认浅色 / 深色主题 & 全校课表

<table>
  <tr>
    <td width="33%" align="center"><img src="docs/images/screenshot-schedule-light.webp" alt="浅色模式课程表" width="90%" /></td>
    <td width="33%" align="center"><img src="docs/images/screenshot-schedule-dark.webp" alt="深色模式课程表" width="90%" /></td>
    <td width="33%" align="center"><img src="docs/images/screen-public-login.jpg" alt="全校课表登录" width="90%" /></td>
  </tr>
  <tr>
    <td align="center"><sub>☀️ 浅色模式 · 清爽通透</sub></td>
    <td align="center"><sub>🌙 深色模式 · 护眼克制</sub></td>
    <td align="center"><sub>🌐 全校课表免密查询</sub></td>
  </tr>
</table>

### 课表 / 成绩单导出 & 桌面小组件

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/images/export-class-schedule.webp" alt="课表图片导出" width="86%" /></td>
    <td width="50%" align="center"><img src="docs/images/export-transcript.webp" alt="成绩单导出" width="86%" /></td>
  </tr>
  <tr>
    <td align="center"><sub>🖼️ 高清课表长图导出</sub></td>
    <td align="center"><sub>📑 成绩单图片导出</sub></td>
  </tr>
</table>

<p align="center">
  <img src="docs/images/widget-detailed.webp" alt="详细桌面小组件" height="145" />
  &nbsp;&nbsp;&nbsp;
  <img src="docs/images/widget-compact.webp" alt="紧凑桌面小组件" height="145" />
</p>
<p align="center"><sub>🧩 详细 & 紧凑双形态桌面小组件</sub></p>

---

## 🚀 30 秒上手

1. **安装应用**：前往 [Releases](https://github.com/SleexyDev/WeSDAU/releases) 下载最新 `WeSDAU_V0.4.9.apk` 安装到手机。
2. **登录或免密查课**：
   - 使用山东农业大学教务系统账号登录，自动同步个人课表、考试、成绩与培养方案；
   - 或在登录页切换到 **「全校课表」**，直接按学院与班级浏览任意班级课表。
3. **玩转校园服务**：
   - 通过底部液态玻璃导航栏切换「课表 / 考试 / 成绩 / 空教室」；
   - 点开右下角**扇形轮盘**直达宿舍电费、图书馆预约、智能门锁、培养方案与等级考试；
   - 在右上角 **「更多」** 中定制主题外观、专属背景、课前提醒与课表导出。

> [!NOTE]
> 当学校教务系统维护或短暂断网时，在线查询可能会暂时不可用，但已同步至本地的课表等缓存数据依然可以随时离线查看。

---

## 🛠️ 版本与本地构建

| 项目 | 详情 |
| :--- | :--- |
| **当前版本** | `V0.4.9` (`versionCode = 24`) |
| **最低系统** | Android 8.0（API 26）及以上 |
| **开发语言** | Kotlin |
| **UI 与视觉** | Jetpack Compose · `kyant0/backdrop` (LiquidGlass) · `kyant0/shapes` |
| **后台调度** | AndroidX WorkManager · 精准链式提醒 |

<details>
<summary><strong>📦 展开查看本地构建步骤</strong></summary>

项目使用 Android Gradle Plugin 构建，请确保本机已配置 **JDK 17+** 与对应的 Android SDK：

```bash
# Windows
.\gradlew.bat :app:assembleRelease

# macOS / Linux
./gradlew :app:assembleRelease
```

构建完成后，Release APK 将输出至：

```text
app/build/outputs/apk/release/WeSDAU_V0.4.9.apk
```

</details>

---

<div align="center">

<img src="docs/images/app-logo.svg" alt="WeSDAU Logo" width="44" />

**让在山农的每一天，都安排得更从容一点。**

<sub>如果 WeSDAU 帮到了你，欢迎点一颗 ⭐ Star 支持持续迭代！</sub>

</div>
