# 分支楼层开发指南

> 状态：**已实现**。本文描述当前项目的分支与楼梯系统。添加新支线时以本文档和当前代码为准，不要恢复旧的 `destType`、`destBranchId`、整数 `branch` 或模糊楼梯匹配逻辑。

## 核心规则

- 一个楼层由 `branchId + depth` 唯一确定，不使用额外的 Floor ID。
- 每个分支的层数独立计算，从 `1` 开始。
- 下楼与坠落的首访提示使用 `Level.newlyGenerated`。首次登记分支和层号时设为真，读档后默认为假。最深层也能重复进入。用 `BranchArrival` 对照主线、支线、存读档和往返。
- 分支各自保存掉落顺序。普通神器整局限出一次，`Generator.randomArtifact()` 遇到别处已生成的类型时跳到本分支的下一件。遗骸也检查其他分支的记录。找种器按全探索路线计算，实际探索顺序不同时，冲突的神器可能顺延。杂散变身仍按职业规则单独抽取。
- 探险手册按分支和层号区分钥匙与地标。当前支线显示在主线楼层上方，其他支线只列有记录的楼层。旧档缺少分支字段的地标沿用主线归属。
- 发现苔藓洞窟或重犯牢房的下行楼梯时，手册在主线入口层记下地标。与献祭之火一样按 `visited` 判定，不要求踩上楼梯。仅地图揭示、单向出口和支线内的返程楼梯不记。
- 主线右上角只显示层数，支线由 `MenuPane.branchPrefix` 在局部层数前加代号。重犯牢房用 C，苔藓洞窟用 M，矿洞用 G（Gnoll，避免与 M 重复），矮人宝库用 V，测试用 T。完整名称仍取自 `levels.branches.branch.<id>`。
- 一条双向楼梯连接的两端使用相同且稳定的 `linkId`。
- `UP` 表示上楼，地形使用 `Terrain.ENTRANCE`。
- `DOWN` 表示下楼，地形使用 `Terrain.EXIT`。
- 连接两端必须方向相反、目标互相指回。
- 同一楼层内，一个 `linkId` 只能出现一次。
- 目标楼层没有生成时，系统会先生成它，再按 `linkId` 查找对应楼梯。
- 找不到、找到多个或反向信息不一致时立即报错，不会回退到其他楼梯。

相关实现：

- `levels/branches/Branch.java`：单个分支配置。
- `levels/branches/Branches.java`：分支注册表。
- `levels/features/LevelTransition.java`：楼梯数据与创建方法。
- `levels/Level.java`：楼梯激活与严格查询。
- `scenes/InterlevelScene.java`：加载、生成、验证和切换目标层。
- `Dungeon.java`：根据分支和层数加载或生成楼层。

### 主线楼层与旧存档

0.9.17 起新局使用 `FloorLayout.EXPANDED`。主存档的 `main_region_size` 记录每区总层数，读档缺少该字段时沿用 `CLASSIC`，包括没有生成过的后续楼层。预览、排名回放、导入和切换槽位不能用另一局的楼层布局推断本局。开局和读档时先确定布局，再解析任务、楼梯与层数上限。

| 布局 | 每区普通楼层 | 首领层 | 护符层 | 重犯入口 | 铁匠任务 | 小恶魔委托 |
| --- | --- | --- | --- | --- | --- | --- |
| 旧档 | 4 | 5、10、15、20、25 | 26 | 8 | 12–14 | 17–19 |
| 新档 | 5 | 6、12、18、24、30 | 31 | 9 | 14–17 | 20–23 |

- `Dungeon.depth` 是当前分支的真实层号。文件名、分支往返、传送、钥匙、地标和记录都用真实层号。支线仍从 1 开始。
- 用 `Dungeon.layout.at(原层号)` 定位单次事件、商店等固定节点。区序号 `region(depth)` 从 0 起，区内层数 `floor(depth)` 从 1 起，首领用 `boss(depth)`，终点用 `last`。
- 用 `Dungeon.ruleDepth()` 查沿用原进度的数值表。主线新增普通楼层和本区第 4 层共享旧表的一行，因此按此值判断单次事件会重复发放。这个方法仍返回支线的局部层号。
- 固定陷阱、普通召唤物和按层结算的技能使用 `Dungeon.floorScalingDepth()`。重犯牢房取原第 8 层。铁匠矿洞和小恶魔宝库取本局入口，再按布局折回原进度。旧档缺少入口时保留局部层号。登顶后需要提高强度的毒气、燃烧、蜜蜂等使用 `Dungeon.scalingDepth()`，挑战期间为 26。用 `ConvictBees`、`MiningScaling`、`ImpVaultFloor` 和 `ImpVaultEffects` 对照进门前、进门后和读档后的表现。
- 德鲁伊的自然能量上限采用本局主线最深层的折算进度，施法窗口与实际储量共用同一公式。平时击败敌人按当前层强度回能，登顶挑战固定按 25 层。只在击败敌人或将其转化为友军时结算一次，经验药剂、额外经验不重复触发。见 `DruidReserve`。
- 扩展主线普通层按区域基础房间数与首批怪物数生成。首层先放 8 只，经验不够升到 2 级才补第 9 只。特殊房间的守卫不计入这项保证。经典布局和支线保留原配额。见 `FloorBudget`。
- 力量药水、升级卷轴和奥术刻笔按区计数，新增普通楼层参与分配。分支随机种子步距在旧档中保留 30，新档为 32，避免主线终点与其他分支的索引重叠。
- 改动后至少运行 `MainFloorRoute`、`MainFloorState`、`MainFloorChallenge`，并交替载入没有布局字段的旧档和包含布局字段的新档，验证跨区、支线返回和重载。

### 首领变体与巨龙矿区

- 本局传闻在幽灵交付奖励、主动向店主打听、铁匠给镐时写入探险手册，以打听地点为记录层，同一首领层只记一次。店主普通交谈免费，监狱、洞穴、都城和大厅首次打听分别需 20、30、40、50 金币。进过主线首领前一层或已听过该传闻便可免费打听。幽灵和铁匠始终免费。仅限未抵达目标层的主线，回程和支线不追加。传闻按语言键保存，不写入跨局文档。
- `BossHint` 优先读取已确定的指路结果，否则按楼层种子与已锁定的首领标记推算。经典下水道在绘制房间时抽取，未确定路线时只给通用提示。矿洞可能出现巨龙时同时说明带镐条件和另一条路线。调整 `Dungeon.newLevel` 的首领抽选时，对照两个布局的实际关卡，检查询问不会改变随机序列、生成记录或强制标记。相关场景见 `BossHints` 和 `BossHintTalk`。

- 前四区可以在完成当地委托时换取指路。幽灵和制杖大师从原两件奖励中随机交付一件。巨魔铁匠收取 500 人情，不改任务分数。小恶魔在进入宝库前把六件装备的实际等级各降一级，不改变种类、镜子、任务评分或商店。关闭、取消和支付失败不改变奖励。第五区与首领战利品不参与。
- `BossRoute` 在本局任务数据中按区段保存指路结果，旧档缺字段时照常抽选。只在主线本区、尚未抵达或生成首领层时开放，强制关卡与已锁定结果优先。经典布局不追加扩层独有的首领。选路同步更正已有传闻。龙窟要求选路与初次入层时持有实体镐，失镐则退还人情并按实际生成的首领改写传闻。重建已经生成的龙窟不再要求镐子。见 `GuidedBoss`、`GuideRewards`、`GuideVault` 和 `BossRoutes`。
- 0.9.22 只给六层一区主线增加首领变体。初次建图从当前楼层种子加 3 的独立随机序列抽取，保留原有强制选择和测试升降器的优先级。6 层在粘咕、大蛇和鳄鱼中等概率选择。18 层有实体镐且未确定旧首领时有三分之一机会生成 `DragonBossLevel`，其余沿用原矿机与双王的抽取。24 层在矮人王与机甲中等概率选择。
- 区域徽章按本局布局折回原进度。大蛇在下水道、典狱长在监狱、双王在最后一位倒下时调用 `Badges.validateBossSlain`。监狱基础分为 2000。洞穴的三条路线都记录通关，职业进度与信物判定分开。普通击杀不直接发放其他首领的挑战徽章。`BossBadges` 同时检查旧档中已齐全的八项转职记录。
- 关卡的具体类保存选择。正常读档和回访不重抽。无祝福十字架在封门后重建当前变体，早期扩层存档里的大蛇沿用原标志。龙窟复活时靠地面保留物品与丢失的背包恢复补给，不额外发第二套。
- 巨龙矿区是主线首领层，有独立上下楼梯。0.9.44 起用矿洞的双环布局和洞室涂绘，生成 21～23 处暗金矿石，不生成铁匠任务怪或支线楼梯。巨龙藏在一间大洞室的 5×5 岩巢内，八颗龙核分布在其他洞室。旧存档沿用已生成的场地。
- 新场地入口散落一颗巨龙宝珠、两枚明示符石、八瓶水爆魔药和一瓶净化药剂。旧档已生成的水爆晶核保留。挖掘复用矿洞交互。回访时已交还镐子，`Pickaxe.miningTool` 仅允许在龙窟开凿，不生成可带走的镐子。击败首领之前，挖到出口也不能下楼。
- 0.9.46 起，`DragonBreath.FireWater` 单独记录火焰水下方可恢复的地形。地图上的液面使用 `CUSTOM_DECO_EMPTY`，新旧地图入场时安装同一套矿洞水纹图层。`DragonBossLevel.setCellToWater` 铺水前先清除自定义液面，以免地块保护阻止扑灭。龙息冲掉的陷阱不会随液面消失而恢复。
- 机甲前厅有两列红毯，0.9.37 起新场地将两端门内的可走宽度从七格扩到十一格，恢复王座左右各三、四格处的四座雕像，保留两道门和小恶魔商店的位置。0.9.40 起，新机甲房去掉王座，中央铺满九格红毯。`city_boss.png` 顶行第 7、8 格补齐王座下方的毯面。旧机甲房和矮人王沿用原王座图块。0.9.43 起，机甲房改用普通地面。读档只替换九格红毯周围原有的菱形碎石，不改动战斗中形成的其他地形、门、台座或旧王座。
- 龙核被摧毁时记录声源，视野外只调查当时的位置。声源改变不会移动已预警的落点。冲刺撞岩时开凿路径，再次接近要重查新地形。开凿和落石都必须保留地图边框、楼梯与地面物品。
- 用 `MapRoutes`、`MechSafety` 检查矿区开凿通路和初始补给、门内两步闪避、投弹边界、商店资格、战后上下楼与旧王座复原。
- 用 `BossRoutes` 检查不同种子、镐子条件、旧档和封门复活。`DragonLair` 另查实体镐保护、实际凿墙和入口道具。

### 苔藓洞穴

新局在初始化时用独立的种子序列，从主线第 2、3、4 层中等概率选取一层作为入口，出口落点在入口的下一层。`Dungeon.mossRoute` 同时提供进出的主线层号与两个配对编号。主存档和排名记录保存 `moss_entrance_depth`。经典档和缺少这个字段的扩层旧档仍然是第 2 层进、第 3 层出。

洞内第 1 层的上楼梯可以退回入口所在层。第 2 层的出口在确认后才切换楼层，取消不消耗回合。主线出口只作落点，读档后也不能从这里反向进入。保留专用地面与陷阱、草、水保护。见 `MossRouteCase`、`MossLanding`、`MossRain` 和 `BranchArt`。

### 铁匠矿洞

- 进入前仍要接取任务并携带实体镐子。交还前，`Pickaxe.neededForQuest` 防止收录、魔剑吞噬、嬗变（含整包）、砥砺锋芒、十手转换和即用改装消耗镐子。闪晶不能用于可能被降级摧毁的零级任务镐子。矿洞内快捷操作同样禁止丢弃和投掷。
- 若旧档在矿洞中已经失去实体镐子，`Pickaxe.miningTool` 只为开凿和两种首领交互提供基础镐子的效果。它不会放入背包、掉在地上或计入铁匠回购。
- 离开时仍需确认，暗金和首领照常结算。`Blacksmith.Quest.complete` 只收回实际持有的镐子。没有实物时保留原有攻击卡，不额外补发装备。

### 小恶魔宝库

小恶魔委托房间在新局主线第 20 至 23 层之一生成，旧档仍在第 17 至 19 层。入口和返回点共享 `vault:main-<入口层数>`，宝库本身固定为 `vault:1`。入口层数由 `Imp.Quest.entranceDepth` 保存。烈焰、毒气、固定陷阱、惩戒、藤蔓反伤、投掷中毒与流血等通过 `Dungeon.floorScalingDepth()` 按入口对应的原进度计算，登顶挑战的动态效果仍由 `Dungeon.scalingDepth()` 优先返回 26。存档、楼梯和楼层显示继续使用支线的局部层数。宝库内的返回点供传送定位，离开时使用逃脱棱晶，以便先完成选物、恢复原装备与快捷栏。

任务和房间生成基于 [Shattered Pixel Dungeon v4.0.3](https://github.com/00-Evan/shattered-pixel-dungeon/tree/0fbf411d7e785c4cd99e2459d5361e2c534d65f6)，沿用上游 GPL 许可。旧存档中已生成小恶魔且没有 `old_quest` 字段时继续使用代币任务。

存档缺少整个小恶魔任务节点时，先清除上一局任务状态。若存档位置在宝库内，只有唯一的主线返程楼梯、链接编号和已生成的入口层一致时，才补回接取状态与入口层号。缺失的镜像使用标记和机关豁免次数沿用任务初始值。返程链接重复、方向错误或与已有任务记录冲突时，加载阶段提示存档不兼容，不进入撤离流程。

- 进入宝库时，月华已装备的轮椅留在原神器栏或杂项栏，保留轮椅的快捷操作。需要轮椅却未装备时在封存前拦下。宝库内不能卸下、丢弃、嬗变或把轮椅选作战利品。返程恢复主线装备和快捷栏，保留轮椅在宝库中的行程、等级和充能。旧档优先取回原先装备的轮椅。若月华没有强壮肉体且轮椅被封存在主背包，读档或蜕变失去该天赋时只取出这把轮椅代步，不覆盖宝库已有的快捷键。返程时轮椅回到主背包，黑镜给予的独立镜像不覆盖原件。若无轮椅可用，允许用棱晶确认空手撤离，无需先走出初始房间。
- 封存状态以逃脱棱晶中的背包记录为准。读档时分支编号晚于英雄恢复，返程时装备早于主线恢复。封存期间延后职业专属物品的天赋发放和登记。返程落地后按主线背包与原发放记录核对，避免把临时镜像算作主线已领取的物品。
- 戏卡者的手牌和牌堆留在英雄存档中。未持有镜像抽卡器时，暂停手动和自动抽牌、出牌、空转、卷轴额外抽牌及口粮转卡。满包掉地不开放手牌。实际拾取后以 20 张空白卡起步，按天赋面板顺序逐级补发卡片。只沿用剩余的删卡和清洗次数，不复制手牌、存储槽、装备卡或免费抽牌次数。收藏家拾取黑镜抽卡器后，可以用空白卡收录已鉴定、非诅咒的近战武器或护甲。打开背包和确认收录时都要核对手牌和临时牌组。装备消耗，卡牌随临时牌组留在库内。
- 首次拾取镜像抽卡器时将原牌序、手牌、次数、上一次出牌和空转转化剩余冷却存入棱晶。再次拾取和读档沿用当前临时牌组，不能刷牌或次数。抽卡器本身不能作为宝库奖励带走。永久天赋加点同时更新快照，出库时恢复主线牌组和快捷键。临时管理的槽位共用倒计时，续存刷新时限。普通复活与宝库重整均沿用剩余时间。已到期的主线存储卡在返程时归底，旧档没有计时的存牌在读取时归底。取到手中的卡保留，但不能再回到过期的槽位。旧档中误补发的普通抽卡器及其发放记录在宝库加载时清理，已取得的镜像保留。
- 巨型元素的火球、冰锥与集束闪电预警跟随施法状态，玩家思考时不淡出。只有活着、未隐身且在当前视野内的目标能被新瞄准。失去视野不取消已锁定的攻击或场地技能。闪电和冰锥锁定瞄准时的施法起点，被击退也不改变弹道。按存档中的起点、目标格、闪电方向和冰锥波次重建，旧档缺少起点时使用载入时的首领位置。长动作中被锁定时，蓄力至少持续到英雄当前动作结束。投掷卡在命中、形态克制和反击判定中按投掷武器处理。
- 主线和支线都把挑战数、层号放在对应图标下方。支线前缀与两位挑战数需要分列预留文字和点击范围。
- 宝库按探索、徽记、开门和首领已损失的生命比例计分。拿到雕像得 4000 分。机关扣分只影响排行，商店依据扣分前的分数判断，至少需要 1000 分。
- 带回雕像时，任务暂存选定物品。与原楼层的小恶魔交谈后，交还雕像可获得物品并开启商店。已专精且没有护甲技能的英雄还可选择杀死小恶魔，直接获得恶魔之力，失去物品和商店。暂缓决定时保留待选状态。满包交还时，物品会落在小恶魔原本的位置。投掷武器带出整组，药剂等消耗品只带出一件。
- 黑镜给战士纹章、法师魔杖、盗贼暗影斗篷、女猎手灵能短弓、牧师羽翼之戒、工程师脉冲法杖、戏卡者抽卡器。月华已带轮椅时领取一整管备用充能，跳跃先扣备用，出库不保留。未带轮椅时领取独立镜像。旧档已生成的附魔巨剑保留。羽翼之戒的章节临时生命只在主线新章节触发，支线首领不重置领取状态。
- 杂散生成黑镜时随机选一次可用的专属物品，之后跟随变身。没有生效中的信仰或没有牌组时分别排除羽翼之戒或抽卡器。镜像本身不能带走。纹章附着护甲、魔杖灌注法杖后沿用原有的棱晶结算规则。
- 定向回归场景为 `ImpVault`、`ImpVaultMoonlight`、`ImpVaultReward`、`ImpVaultLegacy`、`ImpVaultPartial`、`ImpVaultMirror`、`ImpVaultRetreat`、`ImpVaultFullPack`、`ImpVaultStacks`、`ImpVaultFloor`、`ImpVaultEffects`、`ImpVaultBestiary`。
- 黑镜、牌组和巨型元素另测 `CollectorDrawer`、`ImpVaultMirrorCards`、`ImpVaultMirrorEngineer`、`ImpVaultMirrorRector`、`ImpVaultMirrorJumble`、`ImpVaultMirrorRequirements`、`ImpVaultMirrorTalent`、`ImpVaultMirrorLayout`、`ImpVaultCards`、`ImpVaultCardTalent`、`ImpVaultWarning` 和 `ElementalCards`。

## 1. 注册新分支

假设添加一个两层的花园支线。

首先在 `Branches.java` 定义稳定 ID：

```java
public static final String GARDEN = "garden";
```

然后注册分支：

```java
public static void init() {
    registry.clear();
    register(createMainBranch());
    register(createMossBranch());
    register(createMiningBranch());
    register(createGardenBranch());
}
```

为每个局部层数指定 Level 类：

```java
private static Branch createGardenBranch() {
    @SuppressWarnings("unchecked")
    Class<? extends Level>[] levels = new Class[3];
    levels[1] = GardenLevel.class;
    levels[2] = GardenBossLevel.class;
    return new Branch(GARDEN, 2, "branch_garden", levels);
}
```

注意：

- 数组索引就是支线内部深度。
- `maxDepth` 必须与最大有效索引一致。
- 不要把来源主线层数当作支线层数。进入花园支线第一层时目标永远是 `garden:1`。
- 非法分支或非法层数会直接报错，不再生成 `DeadEndLevel` 掩盖配置错误。

根据项目消息文件的现有命名方式，为新分支补充本地化名称。

## 2. 规划连接 ID

每一对物理楼梯使用一个唯一 `linkId`。推荐格式：

```text
<支线>:<来源分支>-<来源层数>
```

例如主线第 7 层连接花园第一层：

```text
garden:main-7
```

如果同一对楼层间有多个独立入口，增加稳定后缀：

```text
garden:main-7:a
garden:main-7:b
```

不要用随机数、对象哈希或生成顺序构造 `linkId`。保存并重新加载后，它必须保持不变。

## 3. 创建主线端下楼梯

在主线入口房间的 `paint()` 中创建通往支线的端点：

```java
String linkId = "garden:main-7";
LevelTransition transition = LevelTransition.branchDown(
        level,
        cell,
        linkId,
        Branches.GARDEN,
        1
);
level.transitions.add(transition);
Painter.set(level, cell, Terrain.EXIT);
```

`branchDown()` 表示这个端点向下，并把类型设为 `BRANCH_EXIT`。目标由 `Branches.GARDEN + 1` 唯一确定。

如果入口只应在特定主线层生成，必须在主线生成逻辑中限制房间出现条件。

## 4. 创建支线端上楼梯

目标层生成时必须主动创建同一个 `linkId` 的另一端。系统不会自动决定房间或格子位置。

```java
String linkId = "garden:main-7";
LevelTransition transition = LevelTransition.branchUp(
        level,
        cell,
        linkId,
        Branches.MAIN,
        7
);
level.transitions.add(transition);
Painter.set(level, cell, Terrain.ENTRANCE);
```

两端的完整关系必须是：

```text
main:7   DOWN  garden:main-7  -> garden:1
garden:1 UP    garden:main-7  -> main:7
```

玩家第一次进入时，`InterlevelScene` 会：

1. 保存当前层。
2. 加载 `garden:1`；如果不存在则调用其正常地图生成逻辑。
3. 在生成后的目标层严格查找 `garden:main-7`。
4. 验证目标端指回 `main:7`，并且方向为 `UP`。
5. 验证成功后将英雄放到目标端点。

因此，目标 `Level` 的首次生成路径必须包含该上楼梯。遗漏它会得到明确的 `Missing transition` 错误。

## 5. 支线内部普通楼梯

支线相邻层之间使用普通楼梯辅助方法，不需要手写 `linkId`：

```java
// 当前层的上楼梯
LevelTransition up = LevelTransition.regularEntrance(level, entranceCell);
level.transitions.add(up);
Painter.set(level, entranceCell, Terrain.ENTRANCE);

// 当前层的下楼梯
LevelTransition down = LevelTransition.regularExit(level, exitCell);
level.transitions.add(down);
Painter.set(level, exitCell, Terrain.EXIT);
```

系统会生成类似 `garden:1-2` 的稳定 ID：

```text
garden:1 DOWN garden:1-2 -> garden:2
garden:2 UP   garden:1-2 -> garden:1
```

支线第一层返回主线的楼梯不是普通入口，必须使用 `branchUp()` 和支线连接的 `linkId`。

最后一层不要创建超出 `Branch.maxDepth` 的普通出口。

### 支线入口和出口的显示

普通楼层和重犯牢房在建图、读档恢复过渡点后调用 `BranchStairsVisual.rebuild(level)`。只按该楼层的 `BRANCH_ENTRANCE` 和 `BRANCH_EXIT` 重建标记，不改变方向、配对或地形。自定义楼层如果自行实现建图和恢复入口，也要在两个路径各调用一次。

`environment/dungeon_stairs.png` 从左到右依次为上行楼梯、下行楼梯、上行角标和下行角标，每格 16×16。与另一个专用出入口贴图中心重合时只画角标，保留矿梯、井口和传送阵。`GameScene` 在其他地块之后创建方向标记，避免受集合遍历顺序影响。

## 6. 多个入口

一个支线楼层可以有多个入口，但每一对楼梯必须使用不同的 `linkId`。

例如两个主线入口都连接 `garden:1`：

```text
main:7   DOWN garden:main-7 -> garden:1
garden:1 UP   garden:main-7 -> main:7

main:9   DOWN garden:main-9 -> garden:1
garden:1 UP   garden:main-9 -> main:9
```

`garden:1` 的生成逻辑必须放置两个上楼端点。它们可以位于不同房间，但不能共用 `linkId`。

不要在玩家第一次进入后临时挑选一个未配对楼梯。动态配对会让生成顺序影响连接关系，并增加额外存档状态。

## 7. 动态来源层

如果入口可能出现在多个主线层，但每局只出现一次，应在入口确定时保存来源层数。Mining 分支就是参考实现：

```java
entranceDepth = Dungeon.depth;
```

主线端和支线端使用同一保存值：

```java
String linkId = "mining:main-" + entranceDepth;
```

主线端目标仍然是 `mining:1`，采矿端再指回实际的 `main:entranceDepth`。这个来源层数必须随任务或地牢状态保存，不能从当前支线深度推测。

## 8. 方向、类型和地形

三者必须一致：

| 创建方法 | 方向 | 类型 | 地形 |
|---|---|---|---|
| `regularEntrance()` | `UP` | `REGULAR_ENTRANCE` | `Terrain.ENTRANCE` |
| `regularExit()` | `DOWN` | `REGULAR_EXIT` | `Terrain.EXIT` |
| `branchUp()` | `UP` | `BRANCH_ENTRANCE` | `Terrain.ENTRANCE` |
| `branchDown()` | `DOWN` | `BRANCH_EXIT` | `Terrain.EXIT` |

类名中的 Entrance 通常表示“玩家进入本层的位置”，所以从该位置离开时是上楼。不要把 Entrance 理解为向下进入支线。

## 9. 不属于楼梯的移动

定点传送、测试传送器、复活和法术返回不应伪造成一对物理楼梯。它们使用 `InterlevelScene.Mode.RETURN` 或各自的专用流程，并提供明确的目标分支、层数和格子。

坠落使用专用 `FALL` 流程，目标由当前分支和层数规则决定，不通过楼梯 `linkId` 配对。新增分支若要支持坠落，必须核对并实现合法目标层，不能假定所有分支都可直接沿用主线的深度递增规则。不要为这些行为创建假的 `linkId` 或绕过双向校验。

## 10. 添加完成后的检查清单

- 新 `branchId` 已在 `Branches.init()` 注册。
- 分支层数从 `1` 开始，`maxDepth` 与 Level 数组一致。
- 所有目标 `branchId + depth` 都合法。
- 一对楼梯使用完全相同的稳定 `linkId`。
- 每端的目标都准确指向另一端所在楼层。
- 两端方向相反。
- `UP` 使用 `Terrain.ENTRANCE`，`DOWN` 使用 `Terrain.EXIT`。
- 目标层首次生成时一定会创建对应端点。
- 同一楼层没有重复 `linkId`。
- 多个入口各自使用不同 ID。
- 动态来源层已经持久化，不能从支线局部深度猜测。
- 没有调用模糊匹配作为跨层到达位置。
- 没有重新引入整数分支或旧存档迁移字段。

修改楼层、楼梯或分支逻辑后，按改动范围运行相关编译/测试，并检查静态搜索结果与 `git diff --check`。
