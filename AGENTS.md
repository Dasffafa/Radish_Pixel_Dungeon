# Radish Pixel Dungeon 项目指南

## 项目概述
Radish Pixel Dungeon 是基于 Shattered Pixel Dungeon 的 roguelike 游戏。
本项目的main和dev分支被保护，除非你是TheCatist或者Dasffafa（项目的所有者），否则不要试图push到这两个分支。提交和分支名称遵从conventional commits规范；可以在工作结束后提醒你的人类，可以选择将分支名告知项目所有者，或者发起一个pr。如果你的人类不懂相关概念，请你和他们解释。

## 编译验证
你可以进行编译验证，但不要运行:desktop:debug类会弹出游戏窗口的命令。
你可以直接进行修改，但是修改完成要给用户一个报告，告诉用户问题产生的原因和你的解决方案。
不要修改SPD-classes中的东西.
本项目有一个e2etest，运行花费的时间会非常长，如果你不是运行在/loop等长程无人值守环境下，提醒你的用户这件事情。

## 注释规范：
1. 本项目不使用javadoc，因此，你可以使用javadoc中一些比较好的功能（如ref，参数注解），但是不要使用html标签，这对人类来说是降低可读性。
2. 少即是多：严禁为显而易见的代码（如简单的getter/setter、标准的API调用、命名清晰的自解释逻辑）添加注释。
3. 禁止废话：严禁生成类似 // 定义一个变量、// 循环遍历数组、// 返回结果 这种复述代码字面意思的无意义注释。
4. 保留核心：只允许在以下场景编写注释：
   • 极其复杂的业务逻辑、非直观的算法或数学公式（解释“为什么这么做”，而不是“做了什么”）。
   • 关键的架构设计约束、避坑指南（Invariant）或临时的 Hack/Workaround 变通方案。
5. 语言要求：保持与项目一致的语言（除了event包之外，采用全中文），风格简洁、客观。

## Android 双版本打包
- **正式版**：`bash gradlew :android:assembleRelease`（使用 `android/keystores/release.jks`）
- **测试版（beta）**：`bash gradlew :android:assembleBeta`（使用 `android/keystores/beta.jks`，包名自动追加 `.beta`，应用名为 `Radish Pixel Dungeon Test Version`，图标带扳手角标）
- **签名密码配置**：从 `android/.env`（已被 `.gitignore`）读取 `KEYSTORE_PASSWORD`；首次缺失时可通过 `-PkeystorePassword=<密码>` 传入并自动写入 `android/.env`。
- **Firebase 配置**：`release` 版启用 Firebase，打包前会强制校验 `android/google-services.json`（已被 `.gitignore`）是否存在；`beta` 版不会引入Firebase文件。
- **包名隔离（禁止硬编码包名）**：测试版包名会自动追加 `.beta`，因此 `AndroidManifest.xml` 里凡是以包名为前缀的声明都必须用 `${applicationId}` 占位符跟随实际包名，禁止写死正式包名 `com.shatteredpixel.radishpixeldungeon`。典型是 `FileProvider` 的 `android:authorities` 必须写成 `${applicationId}.fileprovider`：正式版解析为 `com.shatteredpixel.radishpixeldungeon.fileprovider`，测试版解析为 `com.shatteredpixel.radishpixeldungeon.beta.fileprovider`；硬编码成正式包名会违反 Android authority 唯一性，与正式版同机安装时冲突报错。代码侧一律用 `context.getPackageName() + ".fileprovider"`（见 `AndroidPlatformSupport`），不要拼常量。新增 provider、permission、deep link 等声明时同理，只允许写 `${applicationId}`。

## 开发文档

先按任务场景查阅对应文档（遇到文档与代码不一致时，以当前代码为准并同步修正文档）：

### 2. 专题开发指南（`docs/萝卜地牢开发文档/`，完整索引见 `docs/萝卜地牢开发文档/README.md`）

| 涉及任务 | 必读文档 |
|---|---|
| 新增/修改近战武器、攻击流程、`AttackBundle` / `proc` 钩子 | `docs/萝卜地牢开发文档/weapon-dev-guide.md` |
| 伤害类型、`DamageInfo`、`OutgoingDamageModifier` / `IncomingDamageModifier` | `docs/萝卜地牢开发文档/damage-type-system-design.md` |
| 订阅/发布事件（`@SubscribeEvent` / `EventManager`） | `docs/萝卜地牢开发文档/event-system-usage.md` |
| 新增/修改附魔或诅咒 | `docs/萝卜地牢开发文档/enchantment-curse-sop.md` |
| 新增/修改怪物、NPC 或 Boss | `docs/萝卜地牢开发文档/PD-生物开发原则.md`、`docs/萝卜地牢开发文档/mob-dev-principles.md` |
| 新增 Item / Talent / Buff / HeroIcon 贴图（Runtime Atlas） | `docs/萝卜地牢开发文档/runtime-atlas-resource-guide.md` |
| Slice&Dice 图集资源（`SNDItems`） | `docs/萝卜地牢开发文档/snd_items.md` |
| 分支楼层与跨层楼梯配对 | `docs/萝卜地牢开发文档/branch_system.md` |
| 特殊门、特殊楼梯与战斗房 / 闸门系统 | `docs/萝卜地牢开发文档/how_to_use_special_doors.md`、`docs/萝卜地牢开发文档/gate-system-redesign.md` |
| 英雄皮肤系统 / 杂散职业与变身机制 | `docs/萝卜地牢开发文档/hero-skin-system.md`、`docs/萝卜地牢开发文档/jumble-skin-and-shift-system.md` |
| 不耗时动画阻塞 / GLSL 着色器 | `docs/萝卜地牢开发文档/animation-no-time-block.md`、`docs/萝卜地牢开发文档/GLSL_Shader_System.md` |
| 撰写版本更新日志（Changelog） | `docs/萝卜地牢开发文档/changelog_docs.md` |

### 3. 历史与进度文档（默认不作为开发指引）
- `docs/历史设计文档/`：历史方案与审查归档，仅在用户明确询问历史决策时查阅。
- `docs/萝卜地牢进度文档/`：待办、Bug 记录与未实现重构计划，不代表当前已上线代码。
