# 伤害类型系统设计文档

> 状态：**已实现**。旧调用迁移已完成；本文按当前实现描述。

## 一、概述

本文档描述伤害类型系统的设计与使用，包括核心类、伤害计算流程。

### 设计目标

1. **伤害信息完整封装** — `DamageInfo` 包含伤害值、类型、来源、modifier 等所有信息。
2. **暴击是属性而非类型** — 保留原始伤害类型，暴击作为独立属性。
3. **多阶段 Modifier 系统** — 支持多层伤害修正（加算、叠加乘区、乘算），便于天赋/Buff 扩展。
4. **调试友好** — 可追踪从基础伤害到最终伤害的完整计算过程。

### 影舞者的双重打击

武器命中只执行一次命中判定、武器效果和攻击事件。双重打击作用于结算后的主伤害，按原伤害类型判断护甲，扣除一次后再按 55% 或 65% 分成两段。三级突袭使用 75%。两段合计取整，奇数时首段多 1 点。伤害为 0 的后段不再结算。

两段在同一 `AttackBundle` 中分别结算抗性和护盾，共享首领单击上限。原有附伤独立处理。受击者转用 `withResolvedDamage` 时保留护甲已扣除的目标，避免重复掷防御。定向场景见 `ShadowStrikes`。

### 投牌暴击

手动投出的空白卡、攻击卡和华丽收场命中后通过 AttackBundle.rollCardCritical 判定暴击。保留 Card 作为来源及 PHYSICAL 类型，通过 DamageInfo.setCritical 传入倍率。手中武器的专属暴击、附魔与心眼不参与。命中敌人可以触发追加打击和狙击标记。牌没有投武等级，不借用主手等级延长标记。屏息与投武共用消耗规则，一刀毙命仅在伏击时生效。全局暴击率已由 Hero.critSkill 计入。

追击从主目标暴击前的牌面伤害折算，每个目标独立判定。花式切牌的额外追击沿用空白卡基础伤害和距离加成，不消耗投牌暴击。用 CardCritical、CardLastStand、CardVendetta 和 Feedback_CardCombat 检查。

空转把牌堆顶的 2 至 5 张牌按顺序移到底部，同一张牌只计一次。只要其中有空白卡，整批对视野内的敌人各造成一次无视护甲的物理伤害，数值取含手牌、存储槽的牌组总张数。空转奥秘三级将其减半。每张华丽收场独立触发英雄的武器攻击，花式切牌三级抽到时也会触发。自动抽牌先于英雄刷新视野，出手前须按当前格重新计算。用 GrandFinale、SpinChain、SpinSight 和 PreparedDraw 检查。

## 二、核心架构

### 2.1 DamageInfo = 伤害计算单元

`DamageInfo` 不只是数据容器，而是完整的伤害计算单元：

```
基础伤害 → 应用 Modifiers → 最终伤害 → 传递给目标
```

**核心职责**：存储基础伤害、管理 modifier 列表、计算最终伤害、包装类型/来源/暴击等元信息。

击杀归属需要区分英雄和借用其武器的镜像。手起刀落和画师掉落调用 `DamagePipeline.activeAttacker(source)`。来源本身是角色时直接返回该角色。其他情况只在当前伤害与来源相符时读取攻击者，必要时查找因果链中首个角色。没有可靠归属时返回 `null`，保留各自的旧来源判定。濡湿的额外魔法伤害通过独立的 `DamageInfo` 单独显示，来源仍是附魔本身，以便识别本次攻击的击杀。

### 2.2 Modifier 计算顺序

采用多阶段计算公式（与代码 `DamageInfo.calculateFinalDamage()` 一致）：

```
最终伤害 = max(0, round( (((((基础 + Σ直接加算) × 叠加乘区) × Σ直接乘算) × 暴击倍率 + Σ最终前加算) × Σ最终乘算 + Σ最终加算) ))
```

**计算阶段说明：**

| 阶段 | Modifier 类型 | 示例 | 叠加方式 |
|------|--------------|------|----------|
| 1 | `FLAT_ADDITIVE`（直接加算） | 天赋+10伤害 | 累加 |
| 2 | `STACK_MULTIPLICATIVE`（叠加乘区） | 两个+50%叠加 | 百分比累加后一次乘算 |
| 3 | `DIRECT_MULTIPLICATIVE`（直接乘算） | 弱点攻击×2 | **依次乘算** |
| 3 | 暴击倍率 | 独立于 modifier 列表 | 单独处理 |
| 4 | `PRE_FINAL_ADDITIVE`（最终前加算） | 处决固定追加 | 累加 |
| 5 | `FINAL_MULTIPLICATIVE`（最终乘算） | 最终伤害×1.2 | 累乘 |
| 6 | `FINAL_ADDITIVE`（最终加算） | 固定追加+50 | 累加 |

**叠加乘区 vs 直接乘算（重要区别）：**

| 场景 | 计算 | 结果 |
|------|------|------|
| 两个 `addStackMultModifier(1.5f, ...)` | `1 + 0.5 + 0.5` | `×2.0` |
| 两个 `addDirectMultModifier(1.5f, ...)` | `1.5 × 1.5` | `×2.25` |

- 叠加乘区适合「百分比加成」类效果（多个来源互相稀释），避免无限膨胀。
- 直接乘算适合「必须依次叠乘」的场景。

**注意**：`PRE_FINAL_ADDITIVE` 是正式阶段，不得删除或并入 `FINAL_ADDITIVE`。暴击独立于 modifier 列表，便于 UI 与旧 source 兼容。

## 三、核心类

### 3.1 DamageType 枚举

**路径**：`damage/DamageType.java`

```java
public enum DamageType {
    PHYSICAL, PHYSICAL_NO_ARMOR, MAGICAL, HOLY,   // HOLY = 神圣伤害（神圣炸弹/神圣飞镖/新星法杖/神圣安卡）
    FIRE, FROST, LIGHTNING, TOXIC, CORROSIVE,     // 元素
    BLEEDING, POISON, OOZE, BURNING_STATUS, CHILL, // 状态伤害（DoT）
    HUNGER, FALL, CHASM, DEFERRED, CORRUPTION, PICK, WATER, AMULET,
    TRUE,     // 真实伤害，跳过护甲、抗性和护盾
    MIXED,    // 混合伤害（哨兵，由 MixedDamage 携带成分）
    UNKNOWN;
}
```

常用属性方法：`isMagical()`、`ignoresArmor()`、`ignoresShields()`（TRUE/HUNGER 无视护盾）、`isTrueDamage()`、`isPhysical()`、`isElemental()`、`isDoT()`。

真实伤害仍经过目标的受击处理。实现史莱姆、电塔、恶魔血巢这类单次伤害递减时，在递减处检查 `info.ignoresDamageLimits()`。目前仅夺灵附魔的附加真伤豁免。TRUE 带有魔法标记，巨型元素也用该判定排除夺灵附伤，避免重复结算形态抗性和弱点。武器主伤害、其他真伤沿用原有曲线，无敌、首领阶段和受击触发也维持原判定。

直击法术与普通攻击的防御入口不同。死亡凝视和暗影弹等伤害应保留施法者及技能来源。安魂、邪秽在承伤结算末端、护盾吸收前按施法者的亡灵或恶魔属性处理魔法、神圣、水和元素直伤。无主机关、持续掉血、延迟伤害、真伤不走此处。生命联结的分摊和执行模式的群体闪电用 `DamageInfo.indirect` 保留原有的来源追踪。`getDirectAttacker()` 对这两种伤害返回空，避免把分摊前的受害者或已击杀的怪物当成施法者。普通攻击已调用 `defenseProc` 时，`DamageInfo.defenseProcessedFor` 仅对原目标返回真，调整伤害数值时保留标记，避免同一击被两次减免。新建的独立附伤按自身来源结算。见 `ArcanaSpell`。

> 历史兼容方法 `fromSource(Object)` 不应用于新调用；业务代码应显式指定 `DamageType`。

巨龙、龙核与矮人机甲的单次承伤由 `AttackBundle.limitDamage` 在承伤末端计算。仅在 `applyToTarget` 为主目标结算本段时临时关联 `DamageInfo.resolvingHit`，结束时恢复。在攻击处理过程中直接击中主目标的附伤也计入同一额度，保持原结算次序。第一段正伤害锁定全额区间和上限。巨龙和龙核的超额部分走 `AttackBundle.slimeDamage`，额外 1、3、6、10 点分别折为 1、2、3、4 点。机甲只设单次上限，数值为 300 减去已损失生命的整数百分比，满血时承受灵爆最多损失 300 点生命。按累计伤害取整后减去前面已结算的部分，因此拆成多段仍只取一次全额区间。各段的抗性、阶段变化与护盾仍按原顺序结算。慢速近战按常态耗时放宽全额区间，不提高硬上限，不降低快武器的区间，不影响机甲硬上限。只用该击实际武器，与排山倒海共用前摇。独立伤害、其他目标不共享主目标的额度。夺灵不受递减，也不消耗额度。

点金沿用最终伤害事件前计算的实际扣血值。命中处理期间抢先造成的附伤只计入同一攻击者对主目标的伤害。主伤害和排队的附伤按各自关联的命中结算，独立追击与溅射到旁人的伤害不能混算。首领切换阶段时，以锁血后的净损失为上限。若附伤先击杀目标，在跳过主伤害前发放一次金币。普通攻击和风暴追加箭都从各自的 `AttackBundle` 结算，白帝落剑单独按该剑击中时的扣血结算。

### 3.2 OutgoingDamageModifier

**路径**：`damage/OutgoingDamageModifier.java`

表示单个伤害修正项。类型 `Type`：`FLAT_ADDITIVE`、`STACK_MULTIPLICATIVE`、`DIRECT_MULTIPLICATIVE`、`PRE_FINAL_ADDITIVE`、`FINAL_MULTIPLICATIVE`、`FINAL_ADDITIVE`。

携带 `source`（来源描述，用于调试/日志）与可选 `sourceObject`。

### 3.3 DamageInfo（核心）

**路径**：`damage/DamageInfo.java`

`DamageInfo` 是伤害计算单元。关键 modifier 管理（链式调用，均可选传 `Object sourceObject`）：

```java
addFlatModifier(value, source)         // 阶段1 直接加算
addStackMultModifier(value, source)    // 阶段2 叠加乘区
addDirectMultModifier(value, source)   // 阶段3 依次乘算
addPreFinalAddModifier(value, source)  // 阶段4 最终前加算
addFinalMultModifier(value, source)    // 阶段5 最终乘算
addFinalAddModifier(value, source)     // 阶段6 最终加算
setCritical(boolean) / setCritical(boolean, float mult)  // 暴击
```

**工厂方法**：`physical(...)`、`magical(...)`、`fire(...)`、`lightning(...)`、`frost(...)`、`poison(...)`、`bleeding(...)`、`ooze(...)`、`corrosive(...)`、`burningStatus(...)`、`trueDamage(...)`、`hunger(...)`、`fall(...)`、`chasm(...)` 等。

**调试工具**：`getCalculationTrace()`、`copy()`、`withBaseDamage(...)`、`withCritical(...)`。

若受击方按 `info.getDamage()` 计算特殊减免（如史莱姆），用 `super.damage(info.withResolvedDamage(amount))` 继续结算。这样会保留伤害来源、武器、混合成分、暴击标记和跳字，丢弃已结算的修正，并将暴击倍率置为 1。只想改变未计算的基础值时仍用 `withBaseDamage`。新产生的独立伤害要单独构造 `DamageInfo`，避免继承上一次攻击的提示。

### 3.4 DamagePipeline

棱镜护铠在 `Hero.damage` 的受击反应和分摊前判定一次远程法术反射。反射成功时结束这次承伤，等施法者当前行动结束后才对它施加反射伤害，以免中断它自己的动画或多段攻击。失败时再通过 `PrismBuff.finalMultiply` 结算远程减伤。施法者在伤害前独立判定的状态仍由原技能处理。

**路径**：`damage/DamagePipeline.java`

伤害管线，`apply(Char target, DamageInfo info)` 调用 `Char.applyDamage(DamageInfo)` 作为唯一权威实现，返回 `DamageResult`。

怪物对英雄发起的普通物理攻击（`DamageType.PHYSICAL`）在弱点洞悉下先计算护甲和抗性，再由 `Hero.badPointFloor` 应用各区下限，最后仍能被黏稠、力场或护盾分摊吸收。纯洁者、护胫甲和一级钢铁之胃在进入管线前减伤，原本为正的伤害至少保留一点交给后续计算。原始零伤、二级钢铁之胃和完全免疫均不触发保底。见 `Feedback_Determination`。

普通、召唤、宝库和聚合骷髅的骨片爆炸会掷两次防御。若第一轮已挡完，开启弱点洞悉时仍将对英雄的正伤害保留为 1 进入物理伤害管线，第二轮防御和抗性结算后再应用区域下限。制式警服原本就免疫骨片，坠入深渊不引爆。见 `WeakPointBones`。

测试模式的属性调节器只作用于非首领层的生物。攻击和防御在 `AttackBundle` 的基础伤害及防御掷值阶段应用，命中和闪避通过 `HitCheckEvent` 调整。`AttributeModifier` 通过 `IncomingDamageModifier.onAllCalculationFinished` 调整护盾吸收前的正伤害，跳过完全格挡、免疫及忽略伤害限制的结算。各项先乘后加。重新设置或撤销时，生命按原始上限和当前比例换算。切层后按当前设置同步新旧楼层上的生物。还原会清除设置并关闭效果，锁定则把参数保存在英雄身上，快捷栏和宝库工具也受该锁定约束。定向场景为 `TestAttributeAdjuster`。

### 3.5 DamageResult

**路径**：`damage/DamageResult.java`

```java
public final class DamageResult {
    public final int baseDamage;
    public final int modifiedDamage;
    public final int armorBlocked;
    public final int resistanceBlocked;
    public final int shieldBlocked;
    public final int hpDamage;
    public final boolean immune;
}
```

### 3.6 MixedDamage（混合伤害）

**路径**：`damage/MixedDamage.java`。两个平行列表 `types`（成分类型，禁含 MIXED/UNKNOWN/TRUE）+ `percentages`（占比）。`add(type, pct)`、`validate()`（**占比和必须为 1，否则抛异常**）。`DamageInfo.setMixedDamage(md)` 自动 validate 并置 `type = MIXED`。

混合伤害在 `Char.applyDamage` 中按各成分分别判定免疫和抗性后加权（`Σ pct × damageResistance(comp, src) × 武器克制系数`），免疫成分被挡、全免则 `immuneHit`。

`damageResistance` 以 `resistanceTo(comp) × resist(src)` 为基础。英雄携带魔法羽毛时，元素之戒来源表内的伤害与状态已在 `resist` 中放大一次。表外来源只放大魔法和元素成分，混合伤害中的普通物理成分保持原值。饥饿、流血等不按魔法处理，真实伤害仍跳过抗性。

### 3.7 DamageResistance

**路径**：`damage/DamageResistance.java`。按 `DamageType` 管理抗性/免疫：`setResistance(type, value)`、`setImmunity(type, bool)`、`getResistance(type)`、`isImmune(type)`。真实伤害无视抗性。`merge(other)` 合并（取最大值）。

## 四、使用示例

### 4.1 基本物理伤害

```java
DamageInfo info = DamageInfo.physical(10, hero, sword);
info.addFlatModifier(5, "天赋：猎杀直觉")
    .addDirectMultModifier(1.2f, "弱点攻击");
int finalDamage = info.getDamage();  // (10+5) × 1.2 = 18
enemy.damage(info);
```

### 4.2 叠加乘区 vs 直接乘算

```java
// 叠加乘区：两个 +50% → ×2.0
info.addStackMultModifier(1.5f, "A").addStackMultModifier(1.5f, "B");

// 直接乘算：两个 ×1.5 → ×2.25
info.addDirectMultModifier(1.5f, "A").addDirectMultModifier(1.5f, "B");
```

### 4.3 完整六阶段

```java
DamageInfo info = DamageInfo.physical(20, hero, legendarySword);
info.addFlatModifier(10, "砥砺锋芒")           // 阶段1 +10
    .addStackMultModifier(1.3f, "增伤")        // 阶段2 ×(1+0.3)
    .addDirectMultModifier(1.3f, "弱点攻击")   // 阶段3 ×1.3
    .setCritical(true, 2.0f)                    // 阶段3 暴击 ×2.0
    .addPreFinalAddModifier(15, "处决加成")     // 阶段4 +15
    .addFinalMultModifier(1.25f, "最终加成")    // 阶段5 ×1.25
    .addFinalAddModifier(50, "固定追加");        // 阶段6 +50
int damage = info.getDamage();
```

### 4.4 混合伤害

```java
MixedDamage md = new MixedDamage();
md.add(DamageType.FIRE, 0.5f).add(DamageType.PHYSICAL, 0.5f).validate();
DamageInfo dmg = new DamageInfo(x, DamageType.MIXED, ...);
dmg.setMixedDamage(md);   // 自动 validate + 置 MIXED
target.damage(dmg);
```

### 4.5 持续伤害（DoT）

```java
public void act() {
    int base = damageRoll();
    DamageInfo info = DamageInfo.burningStatus(base, this);
    if (target.buff(Vulnerable.class) != null) {
        info.addDirectMultModifier(1.33f, "易伤");
    }
    target.damage(info);
}
```

## 五、Char.java 集成

用 `DamageInfo` 显式携带类型和来源，调用 `target.damage(info)`。由角色自己的受伤逻辑进入 `DamagePipeline`。外部命中直接调用管线会跳过首领的阶段锁血、延迟扣血与背水一战。破坏球碰撞保留独立的物理伤害来源，见 `BallBoss`。

## 六、与事件系统的配合

伤害在 `Char.applyDamage(DamageInfo)` 中发布两套事件：
- **`CharUnprocedDamageEvent`**：减免前，携带原始伤害 `dmg`。
- **`CharFinalDamageEvent`**：减免后，携带实际 HP 扣减 `dealt`，`dealt>0` 才发。

订阅方据此在合适的阶段修改或响应伤害（事件订阅用法见 `event-system-usage.md`）。

## 七、文件结构

```
core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/damage/
├── DamageType.java               # 伤害类型枚举
├── DamageInfo.java               # 伤害计算单元（核心）
├── OutgoingDamageModifier.java   # 出伤 Modifier 表示类
├── IncomingDamageModifier.java   # 承伤修正接口
├── DamageResistance.java         # 抗性/免疫管理
├── DamagePipeline.java           # 伤害管线
├── DamageResult.java             # 伤害结果
├── DamageSource.java             # 兼容工具类
├── DamageCauseFormatter.java     # 伤害来源链格式化
├── MixedDamage.java              # 混合伤害
└── AttackBundle.java             # 单次普通攻击构建与伤害包集合（主包 + 附加包）
```

## 八、实现状态与迁移

| 组件 | 状态 |
|------|------|
| DamageType | ✅ 已实现 |
| DamageInfo 六阶段 modifier | ✅ 已实现（含 STACK_MULTIPLICATIVE） |
| OutgoingDamageModifier | ✅ 已实现 |
| IncomingDamageModifier | ✅ 已实现 |
| DamageResistance / 类型化抗性层 | ✅ 已实现 |
| DamagePipeline → Char.applyDamage | ✅ 已实现（权威路径） |
| DamageResult | ✅ 已实现 |
| MixedDamage / 来源链 | ✅ 已实现 |
| `fromSource` 业务调用迁移 | ✅ 已完成；保留的兼容符号不应用于新代码 |

新代码应显式指定伤害类型。
