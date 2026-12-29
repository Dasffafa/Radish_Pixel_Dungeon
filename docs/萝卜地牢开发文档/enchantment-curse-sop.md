# 创建附魔 / 诅咒 SOP

本文档总结在萝卜地牢中新增武器附魔、武器诅咒、护甲刻印、护甲诅咒的标准流程与注意事项。

---

## 一、武器附魔 / 诅咒

**目录**：`core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/items/weapon/enchantments/`（正面）、`items/weapon/curses/`（诅咒）

**基类**：`Weapon.Enchantment`

### 1. 新建类

```java
public class Xxx extends Weapon.Enchantment {

    private static ItemSprite.Glowing COLOR = new ItemSprite.Glowing(0xRRGGBB);

    @Override
    public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
        int level = Math.max(0, weapon.buffedLvl());   // 武器等级
        float power = procChanceMultiplier(weapon, attacker);  // 只在实际触发时读取一次
        // ... 效果，返回修改后的 damage
        return damage;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return COLOR;
    }

    @Override
    public boolean curse() {   // 仅诅咒需要
        return true;
    }
}
```

### 2. 数值成长规范

- **等级**：`Math.max(0, weapon.buffedLvl())`
- 正面附魔用 `procChance = f(level) * procChanceMultiplier(weapon, attacker)`。传入实际触发附魔的武器。每次判定只取一次倍率，以免重复消耗技能。直接计算伤害或时长用 `damagePower(weapon, owner, false)`。
- 战斗法师的火焰、雷霆、冲击波杖芯和战术投掷分别重写双参方法。近战只读取蓄能打击，投掷只读取战术投掷等级。两者都不借用普通附魔的几率增幅。
- 单件武器的进度存入对应附魔。物品页传 `weaponDesc(weapon)`，在 `describeWeapon` 里按被查看的装备计算，缺少可确认的装备时回退到 `desc()`。图鉴只用 `desc()`。叠放投武时用 `canStackWith` 核对进度，避免合堆覆盖。
- 白帝圣剑在落剑排入队列时取武器的持久标识。待击读档后按标识在随身装备中找回原剑，找不到时沿用已保存的快照。换手和同名武器不能转移收割层数。
- 附魔符石和注魔秘卷作用于选中的整叠投武。只接受可升级、能独立持有附魔的投武。千本、飞镖和从弓弩借用附魔的箭不能直接附魔。验证选物与拆叠用 `ThrownEnchantment`，验证候选池用 `RangedEnchantPool`。
- 汲能以附魔结算时的伤害为准。目标仍存活且伤害为正，达到或超过其剩余生命值就会为一根未满的法杖充能。优先随身法杖，再检查魔杖中的杖芯。通过 `Wand.gainCharge` 保留不足一点的奥术加成，参见 `LampreyShots`。
- 电击附魔和电击元素共用 `Shocking.arc` 搜寻传电目标。每跳先找齐分支，再推进下一跳，避免覆盖共用的距离表。电击附魔只伤害主目标以外的异阵营角色，电击元素近战还能额外电击站在水中的主目标。见 `ShockingChain`。
- 暴雨只在产生新积水时伤害持有者的敌人，覆盖主目标及相邻格。敌对石像持有暴雨武器时，水伤会波及英雄和同伴，避开己方和中立单位。见 `RainstormSides`。
- 暴雨、电击和横扫的范围伤害通过 `applySplashDamage` 结算。英雄在主目标旁被击杀时记录附魔持有者。主目标本身的死亡沿用 `Mob.attackProc`。若水伤先击破旁边的骷髅，英雄因骨爆而死，保留骷髅的记录。见 `EnchantmentDeath`，可选参数 `splash=rain|direct|shock|sweep|bones|blessed`。
- 强度作用于完整的基础几率或时长，包含零级武器的基础值。重击的几率超过 100% 时延长麻痹，狂热的持续时间在乘算后向上取整。用 `ArcanaPower` 对照无戒指、正面戒指和诅咒戒指。固定效果是否获得溢出收益按各自规则判定。

#### 触发几率超过 100% 时

用 `procOverflow` 将超过 100% 的部分限制在 0 到 1。沿用本次触发的随机数。检视时只按已鉴定装备给出提示。用 `ArcanaOverflow` 复测边界和未溢出时的原效果。

| 附魔 | 超过 100% 的收益 | 保留的限制 |
| --- | --- | --- |
| 扭曲 | 按溢出几率多持续 1 回合 | 最多 6 回合 |
| 流光 | 极速按比例延长，最多延长半回合 | 仍需满足原触发条件 |
| 无瑕 | 生命不足 75% 时有机会多驱散一种负面效果 | 高生命时仍全部驱散，保留遗落行囊及友方控制效果 |
| 连击 | 首次追击从普通攻击的 50% 提高至最多 75% | 后续追击仍为 50%，继续追击的几率逐次减半 |
| 暴雨 | 水伤从本击的 15% 提高到最多 22.5% | 必须有新积水 |

#### 层数、上限和时长

`limitedPower` 只取强度相对原值变化的四分之一，最多为 1.5 倍。魔免单独判断。正面和诅咒戒指都要测到，摘下戒指后确认层数和已施加的效果没有被重复换算。

- 收割仍存 10 层，按现有层数计算额外伤害后统一取整，最多 15 点。心眼按实际层数算暴击率，单层最多 7.5%，总上限 60%，不改变暴击倍率。波动只提高上限。见 `ArcanaStacks`。
- 覆写只延长印记，从 20 回合延至最多 30 回合。流星的坠落和结束悬浮走同一入口，最多持续 7.5 回合，增伤仍为 50%。明灯基础增加 3 格视野，武器每满 3 级再加 1 格，负等级按 0 级计算。附魔强度每多一倍另加 1 格，最多额外 2 格。见 `ArcanaTiming`。
- 弩、复合弩箭、追寻灵能弓、战术投掷和延迟落剑用 `ArcanaSources` 检查附魔来源和回路耐久。

### 3. 注册（必做）

| 位置 | 操作 |
|---|---|
| `Weapon.Enchantment.common/uncommon/rare` | 正面附魔加入对应稀有度数组 |
| `Weapon.Enchantment.curses` | 诅咒加入数组 |
| `ElementalStrike.effectTypes` | 仅当该附魔参与元素打击效果映射时添加；新增前检查未映射类型的处理路径 |
| `CustomWeapon.enchPrio` | 自定义武器的勾选项和结算优先级，自动追加各池中未单列的类型 |
| `TestMelee`、`SpawnWeapon` | 两种测试生成器按池列出选项，罕见附魔按类名恢复上次选择 |

逆转、求生、嫉妒已从武器罕见附魔池和自定义武器选项移除。图鉴、手册和测试生成器随池更新。护甲的求生刻印仍正常出现。保留旧武器的附魔类、文本、事件和结算，读档时不重抽。自定义武器优先读 `ench_classes`，仅有 `ench_on` 时按冻结的 `LEGACY_BITS` 还原。编辑其余选项会保留旧附魔，主动清空或重置才移除。测试生成器的旧预选项按 `RareEnchantSelection` 迁移，已退役的选项回到无附魔。用 `RetiredEnchants` 和 `RangedEnchantPool` 检查兼容性与新候选。

### 4. 本地化

`core/src/main/assets/messages/items/items.properties` 与 `items_zh.properties`：

```
items.weapon.enchantments.xxx.name=xxx %s
items.weapon.enchantments.xxx.desc=...
items.weapon.enchantments.xxx.elestrike_desc=...
```

诅咒使用 `items.weapon.curses.xxx.*`。key = 类全名去掉包名前缀后小写；内部类用 `$`，如 `items.weapon.curses.xxx$buff.name`。

名称中的 `%s` 用于填入武器名或“附魔”“诅咒”，中文写作 `xxx%s`，英文按语序保留占位符。只有元素打击有专属效果时才写 `elestrike_desc`，其余类型沿用 `Weapon.Enchantment` 的通用说明。效果映射以 `ElementalStrike` 为准。

测试手册的附魔、刻印和诅咒分类由 `Dict.description` 读取随机池和各自的名称、效果文本。条目顺序随数组变化。调整分组权重时同步修改 `custom.properties` 和 `custom_zh.properties` 的分组简介。手册直接用类名查表，避免构造附魔时消耗随机数。

状态说明里的百分号要按调用方式书写。`Buff.desc()` 原样读取，写 `50%`。`FlavourBuff.desc()` 会传入剩余回合，写 `50%%` 和 `%s`。重写 `desc()` 时按实际传给 `Messages.get` 的参数核对。

### 5. 高级钩子

- 攻速：改 `Weapon.delayFactor()`
- 命中：改 `Weapon.accuracyFactor()`
- 持续状态：静态内部 `Buff`，实现 `storeInBundle/restoreFromBundle`
- 临时等级 / 力量需求：实现 `ITempLevelCurse`，在 `buffedLvl()` / `STRReq()` 中生效

---

## 二、护甲刻印 / 诅咒

**目录**：`core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/items/armor/glyphs/`（正面）、`items/armor/curses/`（诅咒）

**基类**：`Armor.Glyph`

### 1. 新建类

```java
public class Xxx extends Armor.Glyph {

    private static ItemSprite.Glowing COLOR = new ItemSprite.Glowing(0xRRGGBB);

    @Override
    public int proc(Armor armor, Char attacker, Char defender, int damage) {
        int level = Math.max(0, armor.procLvl());       // 含纹章 +1
        float power = procChanceMultiplier(defender);
        return damage;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return COLOR;
    }

    @Override
    public boolean curse() {   // 仅诅咒需要
        return true;
    }
}
```

### 2. 注册（必做）

| 位置 | 操作 |
|---|---|
| `Armor.Glyph.common/uncommon/rare` | 正面刻印加入数组 |
| `Armor.Glyph.curses` | 诅咒加入数组（自动进图鉴 / 随机池） |

### 3. 本地化

```
items.armor.glyphs.xxx.name=%s of xxx      # 中文：xxx%s
items.armor.glyphs.xxx.desc=...
```

诅咒使用 `items.armor.curses.xxx.*`；内部 Buff 用 `xxx$buffname.*`。

### 4. 高级钩子

- 移动 / 闪避 / 潜行：改 `Armor.speedFactor()` / `evasionFactor()` / `stealthFactor()`
- 持续状态：静态内部 `FlavourBuff`
- 踩踏等事件：静态方法加 `@SubscribeEvent(event = XxxEvent.class)`，注解处理器自动注册
- 燃烧时长等外部交互：改对应类（如 `Burning.reignite()`）
- 精巧纹章二级只增强当前纹章上的正面刻印。`Glyph.procChanceMultiplier` 已包含这项加成。独立结算强度时按刻印类型取 `sealGlyphMultiplier`，按等级成长时取 `Armor.procLvl()`。同种刻印只触发一次。用 `SealGlyphPower` 和 `SealGlyphEdges` 检查异种、同种、卸下与读档。
- 共鸣武器与主甲或其纹章上的共鸣刻印配对。武器增伤和主甲额外格挡分别按 50% 乘对应的附魔或刻印强度。先扣主甲力量惩罚，再按正格挡计算。次甲、树肤和武器格挡不参与。魔免阻断配对，精巧纹章只强化格挡。检视时只统计已鉴定的奥术之戒。见 `ArcanaPair`、`ResonancePool`。
- 交锋、精制、饱和、协调、脉冲、日蚀和夺灵只放大附魔贡献的部分。饱和先按力量算到原上限，协调先扣除等级差与力量需求差。交锋留给敌人的下一击加成仍为 50%。脉冲每 5 回合强化 1 回合，每升 2 级缩短 1 回合间隔，最短 2 回合。只增幅伤害，精准仍加 25%。换武器时清除旧蓄力和强化，魔免暂停蓄力。见 `ArcanaDamage`、`ArcanaPulse`。
- 水晶用触发倍率算概率，易伤另按施加时的附魔强度计算，重载不重算。炽炎的基础长度为 3 格，每多一倍强度延长 1 格，四舍五入，最多 5 格。追寻标记从 20 回合起，每多一倍强度增加 5 回合，四舍五入，最多 30 回合。每次命中刷新本次上限。见 `ArcanaReach`、`SeekingBow`。
- 点金按同一次命中对主目标实际扣除的生命计算。先乘以（武器等级 + 1）/（武器等级 + 3）及附魔强度，统一取整，每击最多 50 枚。不同攻击不能共享待结算的目标或金额，见 `ArcanaGold`、`ArcanaProcs`。
- 预览取被检视的武器和已鉴定的戒指。未知主甲用零级力量需求估算协调，结晶状态隐藏尚未鉴定的增幅。不要为生成说明或面板调用会消耗技能的触发倍率。
- 邪秽、安魂对亡灵和恶魔的基础减伤为 30%。刻印强度超过 5 时，将超过的部分 x 折算为 4 × ln(1 + x / 4)。单戴 +15 奥术时单枚约减免八成。每枚分别计算承伤比例 0.7 / (0.7 + 0.3 × 折算后强度)，每步四舍五入，正伤害至少保留 1 点，零伤害保持为零。死亡凝视、暗影弹等直击法术有明确施法者时也生效，不覆盖无主机关、生命联结分摊、执行模式群伤、持续掉血或真伤。走过 defenseProc 的攻击不能重复减免。邪秽的察觉距离仍为两格，安魂仍免疫怨灵的攻击。已穿戴且等级已知的主甲和生效中的纹章按已知增幅预览。见 `ArcanaPower`、`ArcanaSpell`。
- 乘风保留原本的落地减免与免残废效果，剩余冲击伤害和流血乘以 max(0, 1 − (强度 − 1) / 4)。五倍强度起免摔，不添加流血。羽落优先消耗。见 `ArcanaWind`。
- 推进在攻击命中或落空时记录主手武器和附魔强度，先于导能回路消耗。弩与复合弩的射击按本次攻击记录的发射器强度结算，耗尽回路后下一击不再增强。突进前重新检查持有的武器、魔免、目标和落点。成功后补至向上取整的 4 × (强度 − 1) 点护盾，限定在 0 至 5 点，不叠加，不替换已有的更高护盾。见 `ArcanaRush`。
- 顽疾通常需两次祛邪，当次奥术倍率达到两倍时需三次，包括骤雨攻势提供的增幅。摘戒不自动清除，已完成的次数随物品存档，旧档读取 removed_once。祛邪进度不同的投武不能合并。月华的委托奖励直接清除诅咒。见 `ArcanaCurse`、`MoonlightTrade` 和 `PriestThreshold`。
- 狱火受到点燃时，两个点燃入口统一调用 `Brimstone.onIgnition`。每额外 50% 强度平均获得 1 点屏障，单次增加受剩余容量限制，已有更高屏障时不倒扣。参见 `BrimstonePower`。
- 临时等级 / 力量需求：实现 `ITempLevelCurse`，检查护甲刻印与生效中的纹章刻印。护甲本身优先，同类修正只算一次。对照地面、背包和穿戴三种状态，检查格挡、力量和已鉴定的升级预览。

---

## 三、通用检查清单

- [ ] `curse()` 诅咒返回 `true`，正面附魔不重写
- [ ] `glowing()` 返回颜色（诅咒一般 `0x000000`）
- [ ] 等级 + 奥术倍率都参与成长（本项目规范）
- [ ] 加入对应随机池数组
- [ ] 如需参与 ElementalStrike 效果映射，再核对并更新 `ElementalStrike`
- [ ] 中英文 key / desc 齐全，竖屏运行 `EnchantmentText`、`DictionaryText` 和 `OtherText` 检查物品名、手册和状态说明
- [ ] 触发概率用 `procChanceMultiplier`；`MagicImmune` 由 `hasEnchant` / `hasGlyph` 统一处理
- [ ] 按项目配置的 JDK 编译：`./gradlew :core:compileJava --offline`

---

## 四、易踩的坑

1. **`ElementalStrike` 映射**：新增武器附魔时，检查 `effectTypes` 对该类型的处理；只有需要相应效果时才增加映射，不要假定所有未映射类型都会导致崩溃。
2. **`delayFactor` 一次攻击被多次调用**（Strongman 伤害计算），随机 roll 会多次触发；攻击时间以最后一次为准。
3. **`buffedLvl()` 分支多**：`MeleeWeapon` / `Armor` 有 GoldRadish、RiverCrystal、GIFT 等分支，改等级相关逻辑时要逐个覆盖。
4. **内部类消息 key** 用 `$`：`items.armor.curses.swamp$waterlogged.name`。
5. **力量需求修正**放在现有计算之后（`req += curseStrReqMod()`），避免打乱国王之戒等加成。
6. **远程附魔来源**。灵能箭与弩箭等弹药可通过 `Weapon.enchantmentSource(shooter)` 取得发射武器。触发前先核对弹药的 `proc` 是否已委托给发射武器，避免重复结算。暴击、伤害修正和落空回调使用同一附魔来源，伤害来源仍保留弹药。用 `BowDamage`、`BowInsight` 和 `EnchantedShots` 检查命中、落空、魔法免疫和存读档。
7. **远程候选池**。不适合某类武器时，在附魔或诅咒中重写 `canEnchant(Weapon)`。传入实际武器调用 `Enchantment.random(weapon)`、`randomCurseFor(weapon)` 或三选一的 `choices(weapon)`。排除后没有候选会返回 `null`，不能回退到未筛选的池子，也不能把诅咒改抽成正面附魔。旧档已有的附魔继续保留。
8. **追寻标记**。弓、盒装粉笔与联动附魔命中时，使用 `Belongings.equippedWeapon()` 取主手，不能把临时投出的弹药当成追击武器。新标记按武器实例的持久标识恢复，旧档缺少标识时才按旧类名回退。用 `SeekingBow` 和 `RangedEnchantPool` 覆盖换装、读档和各档候选池。
9. **联动附魔**。`MissileWeapon.resolveShot` 在命中判定前选定要借用的弓。命中、暴击、伤害和落空都使用同一次判定，结束时恢复原来的弹药与联动来源。检查某种实际生效的附魔时调用 `activeEnchantmentSource(owner, type)`。投掷武器保留自身附魔，同名附魔只生效一次。飞镖配已附魔的弩时不借用短弓。新增效果时用 `SharedBow` 对照有无联动和魔免。
10. **存档兼容需逐项判断**：新增持久化字段、改动 Bundle key 或旧状态含义时，应检查现有存档读取兼容性；不可由通用规则推断无需迁移。

---

## 五、参考实现

| 类型 | 示例 |
|---|---|
| 武器诅咒（概率 proc） | `items/weapon/curses/Sacrificial.java`、`Annoying.java` |
| 武器诅咒（改攻速 + 等级/奥术成长） | `items/weapon/curses/Temporal.java` + `Weapon.delayFactor()` |
| 武器诅咒（改伤害 + 自伤） | `items/weapon/curses/DoubleEdged.java` |
| 武器 / 护甲诅咒（临时等级 + 力量需求） | `items/curses/ITempLevelCurse`、`CurseTempLevels`、`Heavy` / `Ultralight` |
| 护甲诅咒（速度 + 事件 buff + 燃烧交互） | `items/armor/curses/Swamp.java` |
| 护甲刻印（带内部 Buff） | `items/armor/glyphs/Viscosity.java` |
| 事件订阅 | `items/artifacts/Wheelchair.java`、`items/armor/curses/Swamp.java` |
