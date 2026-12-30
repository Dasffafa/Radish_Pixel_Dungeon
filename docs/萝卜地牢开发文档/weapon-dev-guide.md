# 萝卜地牢武器开发指南

> 本文档面向在 **Radish Pixel Dungeon（萝卜地牢）** 中开发近战武器的开发者与 AI Agent。
> 代码根目录：`core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/`（下文简写为 `src/`）。
> 本项目已将伤害结算、事件分发与图标加载重构，武器开发请以本文档及当前源码为准。

---

## 0. 最小可编译武器

```java
package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class ExampleSword extends MeleeWeapon {

    {
        image = ItemSpriteSheet.EXAMPLE_SWORD; // 需在 ItemSpriteSheet 注册并放置同名 PNG
        hitSound = Assets.Sounds.HIT_SLASH;
        hitSoundPitch = 1f;

        tier = 3; // 决定默认力量需求 8 + tier * 2 及默认价值
    }

    @Override
    public int min(int lvl) {
        return 3 + lvl;
    }

    @Override
    public int max(int lvl) {
        return 20 + lvl * 4;
    }
}
```

新增一把完整可用的武器至少需要：

1. **继承 `MeleeWeapon`**：设置 `tier`、`image`，按需覆写 `min(int lvl)` / `max(int lvl)`。
2. **贴图（Runtime Atlas）**：在 `core/src/main/assets/sprites/items/` 放入小写 PNG（如 `example_sword.png`），并在 `sprites/ItemSpriteSheet.java` 注册对应大写常量 `EXAMPLE_SWORD`,其值即为文件名。
3. **本地化文本**：在 `core/src/main/assets/messages/items/items_zh.properties` 与 `items.properties` 添加 `name`、`desc`、`stats_desc`（英文缺失会显示 `Ms:...` 或 `NTF`）。
   玩家说明直接显示当前数值，使用与战斗同一计算方法。未鉴定时取基础值，不在说明里列强化公式。伤害范围、力量需求仍由通用面板显示。
   - 对照破碎与萝卜里的同类武器。用 `desc` 写外观或来历，用 `stats_desc` 说明会改变出手选择的条件、收益和代价。普通特性由 `traitsInfo()` 补充，检查最终窗口以免重复。
   - 例如无名写明第一次攻击的距离和命中留痕的条件，飞行、无敌或逆转补伤如何处理留在场景测试里。轮刃始终说明护甲与护盾的代价，只在装备且护甲数值已知时补充转化量。特殊联动若会改变用法，可在生效时简短提示。
   禅杖在命中事件的斩杀阶段之后判断度化，目标离场时保留生命值，避免触发击杀奖励。朽木长枪扎根、外部缠绕和轮椅翻车各自管理持续时间，解除时统一检查剩余来源。
4. **武器类别和物理伤害**　先核对实装图标、武器说明和既有同类，再在 `WeaponFamily` 注册。`category()` 决定详情中的类别及魔武士的剑类加成，字段 `form` 决定物理克制。`of` 优先查具体类，未登记时沿父类查找。圣宣复用长鞭的攻击逻辑，但应单独登记为火枪并保留打击。用 `BladeStyles` 验证偷袭、负面和范围流血，用 `WeaponMatchups` 和 `MagicWarriorGear` 验证类别、克制与魔武士。
5. **掉落注册**：在 `items/Generator.java` 对应 `WEP_Tx` 的 `classes` 与 `probs` 中等长追加（不自然生成可将概率设为 `0`）。

---

## 1. 基础字段与常用属性钩子

| 字段 / 方法                                   | 作用            | 默认值 / 说明                                      |
|-------------------------------------------|---------------|-----------------------------------------------|
| `tier`                                    | 武器阶级          | 无，必须设置（影响默认 `STRReq` 与 `value()`）             |
| `image`                                   | 图标常量          | `ItemSpriteSheet` 字符串常量                       |
| `DLY`                                     | 基础攻击间隔倍率      | `1.0f`，越小越快；会自动体现在 `traitsInfo()`             |
| `RCH`                                     | 基础攻击距离        | `1`                                           |
| `ACC`                                     | 基础命中倍率        | `1.0f`                                        |
| `min(int lvl)` / `max(int lvl)`           | 武器面板与基础掷点上下限  | 默认 `tier + lvl` ~ `5*(tier+1) + lvl*(tier+1)` |
| `STRReq(int lvl)`                         | 力量需求          | 默认 `8 + tier*2` 随等级递减                         |
| `statsInfo()`                             | 武器描述中的特性说明    | 默认 `Messages.get(this, "stats_desc")`         |
| `ignoresDefenseRoll()`                    | 是否无视目标护甲 `DR` | 默认 `false`（如 `CelestialSphere` 覆写为 `true`）    |
| `reachFactor(Char owner)`                 | 动态攻击距离        | 含投射附魔与改装加成，勿直接修改 `RCH` 字段              |
| `accuracyFactor(Char owner, Char target)` | 动态命中倍率        | 含超重惩罚、附魔修正；不要直接改 `ACC` 字段                     |
| `critChanceBonus(attacker, defender, surprise)` | 附加暴击率（百分比） | 默认 `0f`，如 `Seekingspear` / `Bloodblade` / `LongStick` |
| `critDamageBonus(attacker, defender, surprise)` | 附加暴击伤害倍率 | 默认 `0f`，如 `Seekingspear` |
| `forceCritical(attacker, defender, surprise)` | 是否强制必暴 | 默认 `false`，如 `GiantKiller` |

---

## 2. 动态攻击力与动态攻速

### 2.1 动态攻击力

攻击力的计算跨越三个位置，按需选择最合适的钩子：

1. **`min(int lvl)` 与 `max(int lvl)`（面板 + 基础掷点范围）**
   - 战斗等级走 `buffedLvl()`（`LevelUse.EFFECT`），力量需求走 `gearLevel(LevelUse.STRENGTH)` 再算 `STRReq(int)` 与装备修正。带有额外等级的武器和主护甲应在 `gearLevel` 中传递用途。降级削弱战斗等级，同时暂停国王之戒的装备等级加成。力量代价仍按未降级时的戒指和装备计算。赐福、神赐之礼和塑形玻璃不会重新启用戒指加成。老魔杖的杖芯独立按法杖规则结算。
   - `MeleeWeapon.info()` 的常规数值和收藏家收录装备都用 `displayDamage(boolean maximum)`。未鉴定时走 `displayMin()` 或 `displayMax()`，默认取 `min(0)` 或 `max(0)`。已鉴定时先算 `augmentedDamage(buffedLvl(), maximum)`，再应用附魔的 `panelDamageMultiplier` 和 `panelFlatBonus`，下限为 0。升级预览对比两个等级的 `augmentedDamage`，不叠加附魔的面板乘区和固定加值。已鉴定的沉重、超轻按保留诅咒显示临时等级。力量需求共用装备的 `itemStrengthModifier()`，角标仍显示永久等级。
   - 说明中的等级用 `visiblyUpgraded()` 或 `buffedVisiblyUpgraded()`。武器未鉴定时标明是基础值或使用概述，武器自身的充能上限也不能暴露等级。装备莫雷洛秘典后，秘法状态和已鉴定法杖显示实际生效的加成与充能上限，法杖自身的鉴定规则不变。实际攻击使用原有的等级计算。已施加给敌人的状态保留实际数值和剩余回合，参见 `Belladonna` 和 `SpellVulnerable`。
   - **弩与弹药**：飞镖以及投矛、标枪、三叉戟通过 `CrossbowAmmo` 查询当前使用者的 `equippedWeapon()`。投掷时 `weapon()` 指向弹药，不能靠静态变量记上一次的弩。弩的有效等级用 `MeleeWeapon.launcherLevel()`，排除只属于主手攻击的武器祝福。未鉴定时面板按未强化的弩估算，实际掷点使用真实等级。赌徒使用 `maxForRoll(owner)` 读取实战上限，不计增幅或超力，也不额外掷点。投武的使用者只在本次掷点期间有效，结束后必须恢复。
   - 长柄改良在出手时对比有无这 1 格加成的实际可达范围，沿用武器、附魔、天赋与障碍判定。只有靠长柄才打得到且成功命中时才扣耐久。目标受击后位移、附魔提前击杀都不影响判定。独立范围技能传入 `Char.AttackRange.FIXED`。巨镰复制本次距离表，只有外圈传入 `Char.AttackRange.LONG_HANDLE`。参见 `EngineerHandle`。
   - 飞镖和复合弩箭触发弩上的正面附魔时，记录实际使用的弩。按这次命中扣一次导能回路耐久，最后一点仍对本击生效。落空、魔免和没有借用回路的诅咒不扣发射器耐久。先结算点金等主伤效果，再触发零件耗尽的动能破片。天赋濡湿与普通附魔同发时也只扣一次。暴雨等附伤先杀目标时也要结束本击。
   - 追寻由弓或投武施加时，标记时长使用附魔来源的强度，追击仍绑定当时的近战主手。背包窗口向 `weaponDesc(weapon)` 传被查看的武器，避免换手后显示其他武器的改装加成。用 `ArcanaSources`、`CrossbowShots` 和 `SeekingBow` 复测。
   - **轮刃示例**：`CircleSword.damageRoll` 用 `rollWeaponRange` 掷出武器本体的伤害，保留极值提示。先对本体应用增幅，再加护甲转化值、树肤等。`augmentedDamage` 也只增幅本体，面板只计入可见的护甲转化值。
   - **避免循环计算**：剑盾骑士通过 `knightArmorFloor` 从主手的 `minBeforeArmor` 计算护甲下限。护甲又会转为轮刃伤害，不能调用包含护甲的 `min` 来计算下限。`Armor.DRMin(int lvl, MeleeWeapon weapon, int weaponLevel)` 的武器为空时按当前主手结算。背包中预览武器时传入待选主手和 `mainHandPreviewLevel()`，黄金萝卜、塑形玻璃和国王之戒等只对主手生效的等级修正也要计入。主手未鉴定时由 `displayMinBlock` 传 0。伯爵礼服等有独立下限公式的护甲仍由各自的覆写方法计算，武器提示和轮刃转化都应使用该结果。主手轮刃会把防御转为伤害，`displayBlock` 对身上已鉴定的护甲显示 0。副手轮刃不改变这项显示。

2. **`damageRoll(Char owner)`（掷点阶段动态修正）**
   - 只影响实际掷点，不影响面板区间（适合“随目标状态/连击/层数浮动的额外伤害”或“固定随机规则”）。
   - 覆写时先调用 `super.damageRoll(owner)`，它会自动处理 `augment.damageFactor`（伤害强化石）和 `MeleeWeapon` 的超重力量加伤。

3. **`Weapon.modifyDamageInfo(Char attacker, Char defender, DamageInfo info)`（构建期伤害对象改写）**
   - 在 `AttackBundle.build()` 的最后一步调用，此时可拿到 `attacker`、`defender` 与完整的 `DamageInfo`。
   - 适合：修改 `DamageType`、归一化伤害来源 `info.setSource(...)`（如 `CelestialSphere`），或按条件往 `DamageInfo` 追加 modifier（**务必先调用 `super.modifyDamageInfo(attacker, defender, info)`**，否则武器上的附魔如 `Refined`、`Saturation` 的 modifier 会失效）。
   - **参考：`CelestialSphere`**（天球仪将来源归一化为闪电魔法判定，并覆写 `ignoresDefenseRoll()` 无视物理护甲）：
     ```java
     @Override
     public void modifyDamageInfo(Char attacker, Char defender, DamageInfo info) {
         super.modifyDamageInfo(attacker, defender, info);
         info.setSource(new DM100.LightningBolt());
     }
     ```

#### 2.1.1 `DamageInfo` Modifier 详细用法（`OutgoingDamageModifier`）

`DamageInfo` 在 `getDamage()` 时严格按以下 6 个阶段顺序结算，最终取 `Math.max(0, Math.round(result))`：

```text
result = baseDamage
  → 阶段1 直接加算 (addFlatModifier):         result += Σ value
  → 阶段2 叠加乘区 (addStackMultModifier):    result *= (1 + Σ(value - 1))   // 如 1.5 与 1.5 叠成 ×2.0
  → 阶段3 直接乘算 (addDirectMultModifier):   result *= Π value
          暴击倍率 (critical):                if (critical) result *= criticalMultiplier
  → 阶段4 最终前加算 (addPreFinalAddModifier): result += Σ value
  → 阶段5 最终乘算 (addFinalMultModifier):    result *= Π value              // 累乘，如 ×1.5 × ×1.2 = ×1.8
  → 阶段6 最终加算 (addFinalAddModifier):     result += Σ value
```

- **常用方法签名**（均支持链式调用，并有带 `Object sourceObject` 的重载用于追踪来源）：
  - `info.addFlatModifier(float value, String source)`：加在基础伤害上的固定值（吃后续所有乘区与暴击）。
  - `info.addStackMultModifier(float value, String source)`：百分比累加乘区（`value` 传倍率，如 `1.25f` 表示 `+25%`），适合多个同类增伤线性叠加而不膨胀。
  - `info.addDirectMultModifier(float value, String source)`：直接累乘（如攻击倍率 `dmgMulti`）。
  - `info.addPreFinalAddModifier(float value, String source)`：在暴击与正向乘区之后、最终乘区之前加固定值（如额外攻击附加值 `dmgBonus`）。
  - `info.addFinalMultModifier(float value, String source)`：独立累乘倍率（附魔如 `Refined`、`Saturation` 均使用此阶段）。
  - `info.addFinalAddModifier(float value, String source)`：最终固定加伤（不吃前面任何乘区）。
- **武器内两种典型写法**：
  1. **普通攻击附加修正**（覆写 `modifyDamageInfo`）：
     ```java
     @Override
     public void modifyDamageInfo(Char attacker, Char defender, DamageInfo info) {
         super.modifyDamageInfo(attacker, defender, info); // 保留附魔修正
         if (defender.buff(SomeDebuff.class) != null) {
             info.addFinalMultModifier(1.3f, "example_bonus", this);
         }
     }
     ```
  2. **武器额外伤害 / AOE 伤害**（主动构造 `DamageInfo` 并链式添加 modifier）：
     ```java
     DamageInfo extra = new DamageInfo(damageRoll(attacker), DamageType.MAGICAL, attacker, this, this)
             .addFinalMultModifier(1.2f, "example_aoe", this);
     target.damage(extra);
     ```

### 2.2 动态攻速

攻击延迟的计算链路为：

```text
Hero.attackDelay()
  └─ belongings.attackingWeapon().delayFactor(owner)
       └─ baseDelay(owner) * ModEffects.weaponDelay(this) / speedMultiplier(owner)   // 再叠加 Temporal 诅咒等
```

- **狂怒之戒与剑舞**　持武器时由武器的 `speedMultiplier` 统一计算，投掷和射箭也会直接调用 `delayFactor`。空手时才由 `Hero.attackDelay` 补算这两项。自定义固定基础间隔的武器也应保留这一步，例如十手。双诅咒 +0 狂怒戒指使攻速剩 20%，基础耗时 0.5 回合的手套变为 2.5 回合。
- **橡木智者**　极速只负责移动，光环另给英雄 25% 攻速。近战和徒手从 `Hero.attackDelayBeforeKill` 读取，短弓及常规投武走 `MissileWeapon.castDelay`。两条路径各取一次 `OakAura.attackSpeedMultiplier`，不能再把它叠到武器基础延迟上。见 `OakTiming`。
- **收藏家近战**　`CardDrawer.limitsMelee(hero)` 同时检查转职和可用的抽卡器。持有时，普通近战用基础徒手伤害，近战武器和武力之戒的伤害贡献显示为 0。放下后恢复正常，宝库内外相同。投掷和收录装备沿用原数值。不要将零值写回装备。没有抽卡器时不能抽牌、出牌或收录，保留牌序和手牌。空转大师的转化冷却仍按实际经过回合计算，进入宝库时主线冷却暂停。塑形玻璃不能在命中后把徒手掷值换回武器值。普通十字架复活时，随身抽卡器始终保留，地面上的不会补发。参见 `CollectorDrawer`、`CollectorThrows` 和 `CardResurrection`。
- **魔剑吞噬**　阿波菲斯每次打开背包只接受一次选择。已装备武器先按常规卸装，失败不结算。背包武器只移除一次。当前形态与增长后的负面效果时长随魔剑存档，缺少时长的旧档沿用原有 6 回合。参见 `LegacyDevour`。
- **戏卡者投牌**　手动投出的空白卡、攻击卡和华丽收场只按出手时的狂怒之戒倍率折算耗时。不要调用英雄或主手的攻击间隔，否则武器、剑舞和击杀减免也会介入。投空照常计时，免费攻击卡仍为零回合。
- **投掷时序**　预估耗时只读状态。决斗之舞在投武或法杖确实结算时按实际冷却切换方向，瞄准和取消不能消耗加速。老魔杖的武器链从每叠可用投武各取一件，走各自的投射和耐久逻辑，最后一件落地后才统一结算一次行动。炼金武器链则仅处理包内的物品，在同一落点拆分结算，不能重新调用整次投掷。
- **特殊投武**　千本属于二阶，破坏球属于五阶。旧档保留原来各阶牌组的槽位和剩余次数。千本和打飞的破坏球只采样普通攻击伤害，不触发武器的攻击消耗。对地面破坏球的操作应绑定点中的球，收回或碎裂时同时清除其占位。新放下的球有 20 点生命，每级另加 5 点。放大镜只查看，长按或直接交互可打飞。天狗换场清除破坏球实体时，将仍有耐久的原物品暂存到战后发还。普通十字架重置封锁楼层时，场内与暂存的破坏球都随地面物品保留，见 `BallBoss`。
- **手起刀落**　命中和伤害查询保留击杀减免。近战在距离、改装等倍率生效后，以实际耗时调用一次 `Hero.applyLethalMomentum`，投掷、千本整束、投石索和两种狙击齐射同样只在结算时调用一次。镜像、暗影映像和面板查询使用 `Hero.attackDelayBeforeKill`，不消耗英雄的减免。
- **静态攻速**：直接设置字段 `DLY = 0.5f;` 或 `DLY = 1.3f;`（如 `HeadCleaver` 设置 `DLY = 1.3f`），`traitsInfo()` 会自动生成快/慢武器词条。
- **攻速倍率加成**：覆写 `protected float speedMultiplier(Char owner)`，先 `float multi = super.speedMultiplier(owner);`（保留狂怒之戒、剑舞等加成）再叠加。
- **属性页命中与闪避**　`Hero.currentAccuracy()` 取主手无特定目标时的近战命中，先按实战顺序取整，再由 `Char.modifiedAccuracy()` 计入祝福、幻惑和恍惚。`accuracyFactor(owner, null)` 不能掷骰、触发武技、消耗精准打击或改写下次攻击的距离与增伤。次要护甲每缺一点力量减两点闪避，最低为零。特殊能力失效，格挡保留。参见 `HeroAccuracy`、`HeroEvasion`、`SecondaryArmorEffects`。
- **次甲保底**　扩层主线前两区检查可领取的次甲。英雄已有次甲，或普通物品堆出过次甲，就不再额外生成。商店、隐藏物品和水晶宝箱不计。缺少时在第二区最后一层普通楼另放一件，不挤占原掉落。参见 `SecondaryGuarantee`。
- **护甲成长与换装**　次要护甲每升一级，一至三阶只增 1 点格挡上限，四阶上下限各增 1 点，五阶下限增 1 点、上限增 2 点。装备说明和升级预览都按实际生效等级计算格挡。次甲的基础力量需求由各件装备单独指定，和主甲、武器一样在 +1、+3、+6、+10 等级减重。国王之戒增加的临时等级提高格挡，力量负担单独叠加，不抵作永久强化。未鉴定时只展示基础值。主、次护甲穿脱各 1 回合，换装合计 2 回合，不乘移速。参见 `SecondaryArmorKing`、`ArmorTiming`。
- **动态攻击间隔**　近战武器覆写 `delayFactor(Char owner, boolean preview)`，调用同参数的父类实现。单参数入口仍用于实战，传入 `false`。属性页查询传入 `true`，按常态耗时计算排山倒海，不能预先掷时速。
  - **参考：`DarkShadowSword`**（视野内每有一个敌人缩短 20%+5%/级 攻击间隔，下限 0.25 倍）：
    ```java
    @Override
    public float delayFactor(Char user, boolean preview) {
        float delay = super.delayFactor(user, preview);
        if (Dungeon.level == null) return delay;
        boolean[] fov = user.fieldOfView != null ? user.fieldOfView : Dungeon.level.heroFOV;
        if (fov == null) return delay;
        int visibleMobs = 0;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (fov[mob.pos] && mob.alignment == Char.Alignment.ENEMY) {
                visibleMobs++;
            }
        }
        float speedBonus = (0.2f + 0.05f * level()) * visibleMobs;
        return delay * Math.max(0.25f, 1 - speedBonus);
    }
    ```

---

## 3. 攻击流程与伤害管线 Hook 全景

一次英雄普通攻击从按下攻击到回合结束，完整经过以下阶段与 Hook：

### 阶段 A：攻击前拦截 — `actAttack` & `PreAttackEvent`

1. **`KindOfWeapon.actAttack(Hero attacker, Char defender, HeroAction.Attack action)`**
   - **调用时机**：`Hero.actAttack()` 最早阶段（紧随魅惑判定之后，播放攻击动画与消耗回合之前）。
   - **用途**：决定“本次是否允许直接攻击”，返回 `true` 正常攻击，返回 `false` 拦截攻击并由武器自行处理等待/蓄力/特殊位移。
   - **参考：`KillBoatSword`（斩舰刀）**：
     ```java
     @Override
     public boolean actAttack(Hero attacker, Char defender, HeroAction.Attack action) {
         if (attacker.buff(KillBoatSwordWaitBuff.class) == null) {
             attacker.rest(false); // 触发休息一回合，在 Hero.rest() 中挂上 KillBoatSwordWaitBuff
             attacker.sprite.operate(attacker.pos);
             attacker.interrupt();
             return false;
         }
         return true;
     }
     ```
     当英雄真正发起攻击后，`Hero.actAttack()` 会移除 `KillBoatSwordWaitBuff`。

   - 怪物的普通武器攻击走 `Mob.windUpWeapon()`。持斩舰刀时先在原地举刀一回合，下一次挥刀按正常攻速耗时。空挥也消耗准备状态。举刀中换刀、移动或缴械会打断，读档保留同格、同刀的准备状态。命中时只播放刀光。英雄斩杀时的全屏演出仍由 `SceneCutEffect` 单独处理。见 `MobWindup`。
   - 圣宣的出手间隔按与实际目标的距离计算，贴身为 0.25 回合，2～4 格为 0.5 回合，5～8 格为 1 回合，再叠加持有者的速度修正。怪物和英雄分别取自己的目标，见 `HolyDecreeRange`。
- 镜像与玫瑰幽灵通过 `Mob.borrowedWeapon()` 提供前摇和特效所需的武器。保留各自的伤害与附魔处理，圣宣按持枪者的位置计算距离。见 `MirrorWeapons` 和 `RoseWeaponProc`。

2. **`PreAttackEvent`（`Char.attack()` 开头）**
   - 优先级约定：替换/取消 `+1000`，伤害乘区 `+500`。
   - 调用 `event.cancel()` 可取消本次攻击（`Char.attack()` 直接返回 `true`）；也可读写 `dmgMulti`、`dmgBonus`、`accMulti`。

### 阶段 B：命中判定 — `HitCheckEvent` & `AttackMissEvent`

1. **`HitCheckEvent`**（`Char.hit()` 内部）
   - 可修改 `accuracy` / `evasion`，或调用 `forceHit()` / `forceMiss()`（先写者胜，能覆盖偷袭必中）。
2. **`AttackMissEvent`**（未命中分支开头）
   - 在 `defenseVerb` 文字与未命中音效前触发，不可改判为命中（改判用 `HitCheckEvent`）。
   - **幻影雾剑**让持剑者闪避时获得 1 回合隐身。英雄由 `Hero.defenseVerb()` 统一处理，涵盖单独进行命中判定的法术和勾爪。其余持剑者通过事件触发。同一次闪避只能结算一次。详见 `FogSwordTrail`。
     ```java
     @SubscribeEvent(event = AttackMissEvent.class, priority = 0)
     public static void onAttackMiss(AttackMissEvent event) {
         if (!(event.getDefender() instanceof Hero) && event.getDefenderWeapon() instanceof FogSword) {
             Buff.affect(event.getDefender(), Invisibility.class, 1f);
         }
     }
     ```

### 阶段 C：伤害构建与攻击中事件 — `AttackBundle` & `AttackEvent` & `proc`

1. **`AttackBundle.rollBaseDamage()` → `rollCritical()` → `build()`**
   - 英雄基础暴击率为 5%，每升一级增加 0.5 个百分点。集中之戒按当前有效等级动态计算，魔免期间暂时失效。读旧档时丢弃曾混入戒指加成的暴击率缓存，面板与战斗共用计算结果。见 `HeroCritical`。
   - 暗色长剑在 `proc` 中按不同种类的负面效果和偷袭计层，合计最多两层。每层加 8 点，每级再加 2 点。加值不参与本次暴击，但能计入魔武士的附伤基数。没有层数时改为施加虚弱。见 `BladeStyles`。
   - 真实智能与巧匠能让怪物持有武器，基础掷点会改走武器。需要保留自身保底、成长等效果的怪物可实现 `AttackBundle.WeaponRoller`。食人兔取当前武器的掷点上限，木灵在正常掷点后加上成长值。
   - 最高和最低伤害箭头取自武器的实际掷点区间。使用 `rollWeaponRange` 或 `rollNormalRange`，特殊规则已掷出结果时用 `recordWeaponRoll(low, high, roll)` 记录，无须再掷。潜行准备取最高值，塑形玻璃取最低值。两者嵌套时保留最终选中那次的标记，同值保留第一次，固定伤害不标箭头。
   - 在武器的 `damageRoll` 中计算候选值时，先读取连击或蓄力。把消耗蓄力、叠加连击和更新上次伤害记录合在一次 `onRollSelected` 调用中，避免每个候选值都触发。参见 `Flail` 和 `ReplacePoint`。
   - `WndInfoMob` 的攻击类型说明只用于会普通攻击的敌人。`MobStats.hasNormalAttack` 排除龙核、预热炸弹等无普攻目标，不改受击倍率和护盾信息。不要根据暂时的被动状态或基础伤害为零推断其不能攻击。
   - 界面设置里的“伤害极值”控制跳字上的最高和最低伤害箭头，“克制提示”独立控制弱点、抵抗和普通标记。两项分别继承旧版合并开关，初次安装默认开启。攻击类型、穿甲、暴击和元素图标、属性面板与伤害结算均不受这两个开关影响。
   - 掷基础伤害（潜行时走 `Preparation` 公式）→ 暴击判定 → 构建 `DamageInfo`（出伤各类 modifier）→ `Weapon.modifyDamageInfo()`。
2. **`AttackEvent`**（命中通过、伤害构建完成、`foldPostProcessing` 前）
   - 调用 `event.cancel()` 可取消本次攻击（如 `Rlyeh` 的反弹机制），取消后播放命中音效并返回 `true`。
   - 猎头蟹的箭、哥布林的石块和骑手的投矛有独立命中流程，命中后在防御处理前调用 `Rlyeh.reflect` 一次。走 `Char.attack` 的攻击由订阅者处理，不能在受伤时再掷一次。反弹伤害沿用这次攻击的伤害值，仍由攻击者自身的防御结算。
3. **`AttackBundle.foldPostProcessing()` → `Weapon.proc(AttackBundle bundle, int damage)`（透传 `proc(Char, Char, int)`）**
   - 依次执行：守方 `defenseProc` → 攻击方 `attackProc`（优先调用当前武器的 `wep.proc(bundle, damage)`，默认透传到三参 `proc(attacker, defender, damage)`，既有武器无需改动）。
   - **`proc()` 返回的 `int` 会写回主 `DamageInfo` 参与后续管线**，最后务必 `return super.proc(bundle, damage);`（或三参 `super.proc(attacker, defender, damage)`，父类负责触发附魔与武器自动鉴定进度）。
   - **附带额外伤害包（一击多包）**：若武器/附魔要在命中时追加独立伤害类型（如真伤、魔法伤、元素伤），**不要在 `proc()` 内直接调用 `defender.damage(...)`**（否则会在主伤害包之前结算），而应覆写 `proc(AttackBundle bundle, int damage)` 调用 `bundle.addExtra(defender, extraInfo)`（附魔等三/四参位置可调用 `AttackBundle.enqueue(defender, extraInfo)`），它会在主 `primaryDamage` 结算完毕后按顺序结算，并统一计入本次攻击的击杀与 `AttackHitEvent`：
     ```java
     @Override
     public int proc(AttackBundle bundle, int damage) {
         bundle.addExtra(bundle.defender,
                 new DamageInfo(extraDmg, DamageType.TRUE, bundle.attacker, this, this));
         return super.proc(bundle, damage);
     }
     ```
   - **参考 1：`Belladonna`（颠茄）**——概率施加自定义负面状态 `SpellVulnerable`（法术易伤），并在 `statsInfo()` 中动态格式化百分比与持续回合：
     ```java
     @Override
     public int proc(Char attacker, Char defender, int damage) {
         if (Random.Float() < procChance(buffedLvl())) {
             SpellVulnerable sv = Buff.affect(defender, SpellVulnerable.class, procDuration(buffedLvl()));
             sv.setFactor(procFactor(buffedLvl()));
         }
         return super.proc(attacker, defender, damage);
     }
     ```
   - **参考 2：`FogSword`（幻影雾剑）**——`damage > 0` 时给攻击者施加增益并清除怪物标记：
     ```java
     @Override
     public int proc(Char attacker, Char defender, int damage) {
         if (damage > 0) {
             Buff.affect(attacker, ActBless.class, 2 + buffedLvl());
             if (defender instanceof Mob) {
                 Mob ks = (Mob) defender;
                 if (ks.onlyActDown) ks.onlyActDown = false;
             }
         }
         return super.proc(attacker, defender, damage);
     }
     ```
   - **参考 3：`HeadCleaver`（斩首者）**——区分目标是否为英雄：非英雄即时扣除护盾并追加斩首伤害；若目标为英雄，则挂上标记 `headCleaverTracker`，延迟到伤害管线末尾的 `CharFinalDamageEvent` 结算处决/留 1 血，避免绕过护盾或重复触发死亡结算。

### 阶段 D：统一承伤管线 — `DamagePipeline.apply()` / `Char.applyDamage(DamageInfo)`

`enemy.damage(attackDamage)` 经由 `DamagePipeline.apply(target, info)` 进入 `Char.applyDamage(info)`，阶段严格按顺序执行：

| 顺序 | 管线阶段 | Hook / 事件 / 接口 | 说明 |
|---|---|---|---|
| 1 | 原始伤害入管线 | `CharUnprocedDamageEvent` | 减免前发布，只读，携带原始 `dmg` 与 `DamageType` |
| 2 | 物理护甲减免 | `AttackBundle.rollDefenseReduction()` | 仅 `DamageType.PHYSICAL` 且非 `ignoresDefenseRoll()` 触发，DR 折入原始桶固定项 |
| 3 | 原始阶段修正（抗性前） | `IncomingDamageModifier.rawAddFlat / rawAddPercent / rawMultiply` | 由目标身上的 `Buff` 实现 `IncomingDamageModifier` 接口 |
| 4 | 伤害分摊 | `LifeLink.shareDamage()` | 灵魂链接均摊 |
| 5 | 伤害类型免疫与抗性 | `Char.isImmuneTo / resistanceTo` | 支持 `MIXED` 混合伤害按比例加权 |
| 6 | 最终阶段修正（抗性后、护盾前） | `IncomingDamageModifier.finalAddFlat / finalAddPercent / finalMultiply` | 抗性倍率并入该阶段乘区 |
| 7 | 全部数值计算完成后 | `IncomingDamageModifier.onAllCalculationFinished(dmg, info)` | 护甲 DR、抗性与最终修正全算完后，护盾前可改写最终 `dmg`（如 `Viscosity`） |
| 8 | 护盾前反应 | `Buff.onPreShieldDamage(dmg, HP, info)` | 只读，携带护盾前伤害与受击前 HP |
| 9 | 吸收层 | `ShieldBuff`（触发 `ShieldBreakEvent`）→ `VitaeBuff` | 护盾被打空时发布破盾事件 |
| 10 | 实际扣血与终伤事件 | `CharFinalDamageEvent` | **仅实际扣血 `dealt > 0` 时发布**，携带 `hpBefore`、`hpAfter`（未 clamp，致命时为负） |
| 11 | 受击反应与表现 | `Buff.onDamageTaken(dealt, info)` | 钩子内可 `detach`；随后弹跳字、判定死亡 |

> [!TIP]
> 在 `CharFinalDamageEvent` 中可通过 `DamagePipeline.activeInfo()` 获取当前正在执行的 `DamageInfo`（例如修改跳字显示数值 `info.setFloatingTextAmount(...)`），但不能在此修改已经扣除的伤害——要改伤请回到上游 `PreAttackEvent`、`DamageInfo` modifier 或 `IncomingDamageModifier`。

**参考：`HeadCleaver`（斩首者）的 `CharFinalDamageEvent` 结算**：
```java
@SubscribeEvent(event = CharFinalDamageEvent.class, priority = 0)
public static void onHeroCleave(CharFinalDamageEvent event) {
    if (Dungeon.hero == null) return;
    Char defender = event.getTarget();
    if (defender != Dungeon.hero) return;
    if (defender.buff(headCleaverTracker.class) == null) return;

    Buff.detach(defender, headCleaverTracker.class);

    DamageInfo info = DamagePipeline.activeInfo();
    if (info != null) {
        info.setFloatingTextAmount(Math.max(defender.HT, event.getDamage()));
    }

    if (defender.HP < defender.HT * 0.3f) {
        defender.HP = 0; // 由后续死亡流程正常判定，避免在管线中途重复提交 Dungeon.fail
        GLog.n(Messages.get(HeadCleaver.headCleaverTracker.class, "ondeath"));
    } else {
        defender.HP = 1;
    }
}
```

### 阶段 E：攻击命中后与攻击完成后 — `AttackHitEvent` & `onAttackComplete`

1. **`AttackHitEvent`**（`Char.attack()` 中 `enemy.damage()` 之后、血花特效之前）
   - 伤害已生效且不可取消，携带 `effectiveDamage`、`DamageInfo`、`attackerWeapon`、`defenderArmor`、`preparation`。
   - 优先级约定：命中后 debuff `-100` → 控制 `-200` → 斩杀 `-300` → 处决/暗杀 `-400`。
   - **清理单次攻击标记**：如果某种效果只在“触发它的那一击”有效（如 `HeadCleaver.onCleaveHitEnd`），必须在 `AttackHitEvent` 兜底清除标记，防止伤害被完全减免未触发 `CharFinalDamageEvent` 时标记残留到下一击。
2. **`Hero.onAttackComplete()`**（`Char.attack()` 返回后）
   - 该动作不是武器的，而是攻击者的。这个事件的语义更像是攻击后英雄应该怎样，而不关注武器具体是什么。
   - 负责：破隐（`Invisibility.dispel()`）、按 `attackDelay()` 消耗回合时间（`spend(delay)`）、调用子职业 `onAttackComplete(hero, enemy, hit, wasEnemy)`、击杀触发天赋/玩具效果等。

---

## 4. 事件订阅规范（`@SubscribeEvent`）

武器联动推荐优先使用事件系统解耦，避免把武器特判硬编码进 `Char.java` 或 `Hero.java`。完整规则见 [event-system-usage.md](event-system-usage.md)。

- **方法签名**：必须是 `public static void xxx(XxxEvent event)`，用 `@SubscribeEvent(event = XxxEvent.class, priority = 0)` 注解。
- **自动发现**：编译期注解处理器会自动扫描生成索引，无需手动注册。
- **防御性检查**：
  - 始终判空 `Dungeon.hero`、`Dungeon.level`（尤其是伤害类事件）。
  - 区分是**攻击方武器**还是**防御方武器**（如 `FogSword` 检查 `event.getDefenderWeapon() instanceof FogSword`）。
  - `priority` 数字越大越先执行；避免在订阅器内直接再发布同类事件造成死循环。

常用战斗相关事件速查：
- `PreAttackEvent`（攻击前，可取消/改乘区）
- `HitCheckEvent`（命中率/闪避率/强制定结果）
- `AttackBlockedEvent`（目标无敌时，出手已发生，未进入命中判定，不触发闪避附魔）
- `AttackMissEvent`（未命中时，若需记录原目标和位置，须早于逆转的补伤）
- `AttackEvent`（命中后、结算前，可取消）
- `AttackHitEvent`（伤害结算后、血花前）。`WeaponHitEffect` 按本次攻击的 `WeaponFamily` 播放命中效果。已有族的新武器在 `WeaponFamily` 登记即可。新增武器族时在 `drawFrame` 核对轨迹，避免在 `proc` 里重复播放。英雄的斩舰刀由 `SceneCutEffect` 单独处理。
- `CharUnprocedDamageEvent` / `CharFinalDamageEvent`（承伤管线前/后）
- `ShieldBreakEvent`（护盾被击破时）

---

## 5. Buff 编写与存档

### 5.1 本项目 `Buff.icon()` 的写法

> [!IMPORTANT]
> 本项目的 `Buff.icon()` 返回 **`String`**（`BuffIndicator` 字符串常量），**不是 `int`**。

```java
public static class ActBless extends FlavourBuff {
    public static final float DURATION = 6f;

    {
        type = buffType.POSITIVE;
        announced = true;
    }

    @Override
    public String icon() {
        return BuffIndicator.FOG_ROAD;
    }

    @Override
    public String desc() {
        return Messages.get(this, "desc", dispTurns());
    }
}
```

- 隐藏计数 Buff 不覆写 `icon()`（默认 `BuffIndicator.NONE`），并保持 `announced = false`。
- `Buff.affect(target, MyBuff.class, duration)` 会累加时间；刷新到固定时长使用 `Buff.prolong(...)`。
- 若 Buff 需要参与承伤修正，可实现 `IncomingDamageModifier`（见 `damage/IncomingDamageModifier.java`）。

### 5.2 存档规则

- 需要持久化状态时覆写 `storeInBundle(Bundle)` 与 `restoreFromBundle(Bundle)`。
- **严禁**把武器或角色对象直接存进 Buff 的 `Bundle`（读档后会变成独立副本，导致状态不同步或复制物品）；只存数值/标记，使用时从 `hero.belongings.weapon()` 重新获取。

---

## 6. 本地化与常见坑

### 6.1 武器信息展示与 `info()` 覆写

给武器设置快捷栏动作时，背包菜单仍由 actions 提供。骨矛用 quickslotActions 单独限制为发射，未装备或没有充能时只提示，选定目标后也要复查。参见 BoneSpearShortcut。

`MeleeWeapon.info()` 的完整拼接顺序如下：

```text
super.info() (desc() + 剑盾骑士天赋加成提示)
  + 数值面板 (stats_known / stats_unknown，含 tier / min / max / STRReq / 附魔面板加成)
  + statsInfo()      // 武器效果说明（默认读取 stats_desc）
  + traitsInfo()     // 自动根据 DLY / RCH / ACC / STRReq(0) 生成特性词条
  + 强化石 / 附魔 / 诅咒状态
```

按需选择最精确的覆写入口，避免不必要的整段重写，本项目中有不少武器和护甲因为覆写info导致部分描述缺失至今未修：

1. **覆写 `desc()`**：仅需在主描述文本中插入动态数值（如 `DarkShadowSword`）。
2. **覆写 `statsInfo()`**：仅需修改效果说明或区分未鉴定/已鉴定文本（如 `Belladonna`、`RottenLance`）：
   ```java
   @Override
   public String statsInfo() {
       if (isIdentified()) {
           return Messages.get(this, "stats_desc", 1 + buffedLvl());
       }
       return Messages.get(this, "typical_stats_desc", 1);
   }
   ```
3. **覆写 `traitsInfo()`**：需要自定义或增减武器特性词条（快/慢、长柄、精准等）。
4. **覆写 `info()`**：需要在进入 `super.info()` 前同步武器模式，或在完整面板末尾追加实时状态（如当前充能、形态切换状态）：
   - **进入前同步状态（参考 `RottenLance`）**：
     ```java
     @Override
     public String info() {
         syncMode(isEquipped(Dungeon.hero) ? Dungeon.hero : null);
         return super.info();
     }
     ```
   - **面板末尾追加状态（参考 `BoneSpear`）**：
     ```java
     @Override
     public String info() {
         String info = super.info();
         if (isEquipped(Dungeon.hero)) {
             Charger charger = Dungeon.hero.buff(Charger.class);
             info += "\n\n" + Messages.get(this, "charge_info",
                     charger != null ? charger.charges : 0, maxCharges());
         }
         return info;
     }
     ```

> [!WARNING]
> 图鉴、未开局或地面预览时也会调用 `info()` / `statsInfo()` / `desc()`。覆写时**必须对 `Dungeon.hero`、`Dungeon.level` 和 `Buff` 判空**，且在 `!isIdentified()` / `!levelKnown` 时不要把 `buffedLvl()` 直接暴露给玩家。

### 6.2 本地化键名

- 键名规则：`items.weapon.melee.<类名全小写>.<键名>`，内部类用 `$` 连接（如 `items.weapon.melee.headcleaver$headcleavertracker.ondeath`）。
- 中英文文件：`core/src/main/assets/messages/items/items_zh.properties` 与 `items.properties`。
- 格式化陷阱：
  - `Messages.get(this, "key")` **无参数**时不走 `String.format`，百分号写 `%`。
  - `Messages.get(this, "key", arg...)` **有参数**时走 `String.format`，百分号必须写 `%%`。
  - `_文字_` 会渲染为高亮色，换行使用 `\n`。

### 6.3 常见坑对照表

| 常见错误 | 正确做法 |
|---|---|
| `Buff.icon()` 写成返回 `int` | 本项目 `Buff.icon()` 返回 `String`（`BuffIndicator` 常量） |
| 直接修改 `RCH` / `ACC` / `DLY` 字段 | 分别覆写 `reachFactor` / `accuracyFactor` / `delayFactor` 动态计算 |
| 覆写 `min/max` 却没覆写 `damageRoll`（或反之） | 动态范围武器需同步覆写 `min`、`max` 与 `damageRoll`，避免面板与实际伤害不一致 |
| 伤害计算里直接改 `HP` 跳过管线 | 使用 `new DamageInfo(...)` + `target.damage(info)` 走 `DamagePipeline` |
| `statsInfo()` 对 `Dungeon.hero` 未判空 | 在图鉴/未开局查看物品时 `Dungeon.hero` 可能为 `null`，务必判空提供默认显示 |
| 仅在 `CharFinalDamageEvent` 清单次攻击标记 | 若伤害被完全减免不会触发 `CharFinalDamageEvent`，需在 `AttackHitEvent` 兜底清理 |
| 在 `ItemSpriteSheet` 硬编码网格坐标 | 本项目使用 Runtime Atlas，放入 `sprites/items/*.png` 并注册字符串常量 |

---

## 7. 自检清单

1. `./gradlew :core:compileJava` 编译通过（事件注解处理器会同步校验 `@SubscribeEvent`）。
2. 若新增了图标 PNG，运行 `./gradlew generateRuntimeAtlasManifests` 校验资源清单。
3. 中英文 `items_zh.properties` / `items.properties` 均已补全，游戏内无 `Ms:` 或 `NTF`。
4. `Generator` 已注册且 `classes` 与 `probs` 长度一致。
5. 存档/读档后武器等级与自定义 Buff 状态正常保留。
