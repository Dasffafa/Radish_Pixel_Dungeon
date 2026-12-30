# 区域与首领配乐

音频设置中的配乐选择从 0.9.39 起适用于 Android 和桌面端。选择保存在本机，导入旧档不改变偏好。沿用主线五区，苔藓洞穴、重犯牢房、矿区和宝库分别使用下水道、监狱、洞穴和都市的探索设置。犹格召唤的拳头与本体属于同一场战斗。

0.9.40 更换了机甲第二首《火力全开》的音频，保留 `mech_b` 文件名与玩家选择。新循环为 50 秒，成品综合响度为 −18.5 LUFS。

## 编辑曲目

- 音频位于 `core/src/main/assets/music/radish/`。本批 44 首为项目新增的原创器乐，用 OpenAI Sound 生成，另行制作循环、调整均衡与响度。使用双声道 44.1 kHz Ogg Vorbis 文件。保留原配乐及其署名，专属曲库仍在 `music/snd/`。
- `effects/DungeonMusic.Theme` 的枚举名转为小写后同时用作文件前缀与偏好键的一部分。替换两首曲子时保留这个前缀，分别用 `_a.ogg`、`_b.ogg`。新增首领时传给枚举实际类，并检查它的首次出场、读档和退场方式。枚举顺序也决定双王的优先级。
- 中英文曲名和区域名分别放在 `messages/windows/windows_zh.properties`、`windows.properties` 的 `effects.dungeonmusic.*` 下。首领名复用生物的本地化名称。试听、整组选取与分页在 `windows/WndSoundtrack`。
- `SPDSettings.soundtrack` 按场景记录 0 自动、1 第一首、2 第二首、3 原配乐。自动选曲根据地牢种子、实际楼层或首领编号决定，不消耗战斗随机数。骰子法师自动选曲继续用自己的区域曲库，手选第一首或第二首可替换该场景的专曲。iOS 沿用原有路径，不加载 Ogg。

## 接入和验证

进入游戏场景时解析曲目。等待玩家输入、首领血条变化和切换场景时同步选曲。重犯与 DM-300 封门、天狗转场与无血条的菌核另行判断。双王同场先用大酋长的曲子，若仅余大祭司则改用后者。保留通关和归途终曲。鳄鱼开场先封门后出水，在首次出水时才切换首领曲，包括原配乐。战斗中的再次潜伏和读档延续首领曲，见 `CrocodileRooms` 和 `CrocodileDive`。

关卡的 `playLevelMusic()` 只负责原配乐。封门等直接切曲的事件在渲染线程调用 `DungeonMusic.refresh()`。原有的阶段、胜利和任务淡出通过 `fadeOriginal()` 调度，切场景或试听后过期回调不能覆盖当前曲目。

用 `SoundtrackMenu`、`SoundtrackFlow` 核对双语按钮、切换和曲目映射。`BossOpening`、`ConvictArena`、`MechBattle`、`DragonRush`、`MossRain`、`SoundtrackEncounters` 覆盖关卡内的衔接和原配乐兼容。自动化场景使用模拟音频后端，只能证明曲目选择与播放请求。更换音频文件还要核对成品包的资源、解码结果与循环接点，并在手机上确认播放。
