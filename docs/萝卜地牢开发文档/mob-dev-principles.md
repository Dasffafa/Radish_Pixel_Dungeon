# 生物（Mob）开发原则

> **本文是摘要版**；权威原文（作者 JDSALing，2026-11-08，237 行）见同目录 `PD-生物开发原则.md`，两者冲突时以原文为准。
> 来源：2026-11-04 用户提供的《生物开发原则》长图 + 本仓库两次同类事故复盘。
> 适用于本仓库**所有新增 / 修改的敌对生物**（`actors/mobs/**`）。`Hero.java` 不在此列。

## 1. 父类红线：一切从 `Mob.java` 出发

- 所有生物**必须**以 `core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/actors/mobs/Mob.java`
  为父类，并**复用它的接口**（`act()` / `attack()` / `doAttack()` / `damage()` / `die()` /
  `onAttackComplete()` / `onOperateComplete()` / `heroShouldInteract()` / 存档钩子 …）。
- **严禁**为了「实现某一个效果」直接改 `Mob.java` 来获得效果（唯一的例外是 `Hero.java` 这条另开的继承链）。
  一旦为了单个怪去改父类，等于让**整个游戏所有生物**一起承担这次改动 —— 这是历史事故最多的一类改动。
- 需要的效果**先在现有钩子里找**；找不到才在本类里覆写；确需改父类时，必须说明「为什么非改不可 + 对其它生物的影响」。

## 2. 近战敌对生物

- 直接参考 `actors/mobs/Rat.java`：它对「基础近战」已经是完整实现，通常**只改数值 + 换 Sprite** 就够。
- 除非用户明确要求，**不要**在 `Rat.java` 的基础上再生成一套臆想的多余逻辑（多写一层状态机、自己算命中/闪避、
  自己重写移动与视野等，都会绕开引擎既定的战斗流程）。

## 3. 远程敌对生物：`zap()` 只是「开始」，**回调才是「结束」**

远程攻击 = **一个完整的异步回调链**，不是「在 `act()` 里打一发然后 `return true`」。

### 3.1 正确范式（本仓库已验证）

```java
// Mob 侧：发起动画后必须 return false，把「这一回合什么时候结束」交给回调
@Override
protected boolean doAttack(Char enemy) {
    if (sprite != null && sprite.visible) {
        sprite.zap(enemy.pos);   // 只是播动画
        return false;            // ← 关键：本回合尚未结束
    }
    spend(attackDelay());
    return true;
}

// Sprite 侧：动画播完 → 通知 Mob 收尾
@Override
public void onZapComplete() {
    launchSpear();   // 真正的伤害/弹道结算
    spend(TICK);     // 或 attackDelay()，具体看武器/攻击节奏
    next();          // ← 把回合交还给 actor 线程
}
```

参考实现：

| 参考 | 位置 | 它怎么收尾 |
|---|---|---|
| `Warlock` | `actors/mobs/Warlock.java` | `sprite.zap()` + `onZapComplete()` 里结算并 `next()` |
| `DM100` | `actors/mobs/DM100.java` | `implements Callback`，`public void call() { next(); }` 交给 `MagicMissile.boltFromChar(...)` 的 callback |
| `GoblinRider` | `actors/mobs/RadishEnemy/GoblinRider.java` + `sprites/RadishEnemySprite/GoblinRiderSprite.java` | 修于 `7e5200787`（见 §3.3） |

### 3.2 引擎事实（决定「为什么必须回调」）

- `actors/Actor.java:290` `doNext = acting.act();`
- `actors/Actor.java:314` `if (!doNext) Thread.currentThread().wait();` —— **没人调 `next()` 就永远停在这里**
- `sprites/CharSprite.java:852-874` `onComplete(Animation anim)` **只分发两种动画**：
  `anim == attack → ch.onAttackComplete()`、`anim == operate → ch.onOperateComplete()`。
  **自定义 `zap` 动画不在分发列表里** ⇒ 若你只写了 `zap` 的动画、没有自己接回调，动画播完**什么都不会发生**。

### 3.3 症状与两次事故

**症状**：玩家点不动、回合不走、`hero.ready` 恒为 false；游戏内「Debug」按钮打出的 actor 转储长这样：

```
current actor: class ...actors.mobs.<某远程生物>
trace:
  java.lang.Object.wait(Native Method)
  ...actors.Actor.process(Actor.java:314)
  ...scenes.GameScene$2.run(GameScene.java:82x)
```

**本仓库已发生两次**：

1. `GoblinRider` 远程投矛后卡死 —— `GoblinRider.onZapComplete()` 因 `CharSprite.onComplete` 不认 `zap` 而永不执行。
   修复：`GoblinRiderSprite` 覆写 `onComplete`，`if (anim == zap) { idle(); onZapComplete(); }`。提交 `7e5200787`。投矛现分两段，出手动画结束时发射，投射物抵达固定格后由 `landSpear()` 判定、播放命中或闪避音效，并执行一次 `spend()/next()`。目标消失也要结束回合，出手时已脱离场景则直接结算。
2. `WardenPrototype` 同类卡死（2026-11-04 用户提供的 dump）。

**自查：提交前必须能回答「谁在哪个回调里调了 `next()`」** —— 答不出来就是 §3.3 的事故。

## 4. `com.watabou.utils` 在生物里只用四个

`Callback` / `Bundlable` / `Bundle` / `Random`。其它工具类在生物上几乎用不到，**除非用户明确指定，不要引**。

## 5. 覆写 `Mob.act()` 的三条附加要求

1. **先让控制状态回到父类**：麻痹 / `Amok` / `Terror` / `Dread` 等状态下直接
   `return super.act();`，否则自定义战术会静默绕过控制效果（先例：`674d6893f`）。
2. **每个 `return false` 都要有对应的回调出口**（§3）。
3. **不要把「每 N 回合」的计时挂在 `Mob.act()` 里**：`act()` 的调用次数随速度变化（同伴追赶时会被加倍调用），
   节拍应挂在 `Buff.act()`（一游戏回合一次）。

### 主线区域怪物

0.9.17 的十种区域怪物继承 `RegionalMob`，共用基础面板与技能伤害结算。普通攻击走原有命中、护甲、伤害和死亡流程。主动伤害技能使用单独的伤害来源，反射和死亡爆炸触发后要复查后续目标与攻击者是否仍存活。MD-100 的扫射由 `Sweep` 计时，方向写入存档，重载时避免重复挂载。

自然生成只加入扩展主线的普通怪物池。名册同时检查 `Bestiary`、`MobBestiary`、`MobPlacer`、`MobStats`、`WeaponMatchup`、`AscensionChallenge` 和中英文说明。保留原有放置器索引。使用 `RegionalRoster` 核对主线和旧档的生成范围、图鉴与竖屏面板。

怪物介绍和死因优先保留原稿。首领描述提示招式、转阶段的征兆和反击机会，具体数值留给属性栏和战斗状态。木灵保留高生命、低初攻，基础伤害为 4–12，存档只记录踩草成长量。

苔藓洞窟第二层补放骑手时，建图尚未把新怪登记到 Actor，必须检查本层 mobs。读档只迁移与其他怪重叠的骑手，避开英雄与出入口，不消耗随机数。用 MossRiderSpawn 检查随机种子、旧档和选格失败。

普通主线的跨区稀有怪在首领前一层每生成一组怪物判定一次，概率为 2.5%。蛇咬挑战另有独立的跨区规则。先按实际层号判断下一层是否为首领，再查旧怪物表。经典档对应 4、9、14、19 层，扩层档对应 5、11、17、23 层。用 RareMobFloors 对照同一随机序列。

### 主线首领

`RegionBoss` 负责开战、血条、计分和结算。每个首领实现 `finishFight` 处理自己的奖励和清场。鳄鱼仍掉本层骷髅钥匙。死亡翻滚按实际累计失血每 30 点蓄一层，余量与层数分开存档。蓄力只提高移动速度，沿用普通近战寻路；命中后在 attackProc 消耗层数并追加流血，动画结束不单独结算伤害。巨龙掉落金属碎片。机甲保留矮人王冠、出入口和小恶魔商店。王座区域的无武器挑战共用直接攻击判定，溅射与闪电链的次级目标不失格。

`ChargingBoss` 保存目标、落点、范围和蓄力回合。预警跟随该次蓄力并在读档后重建。首次瞄准时若英雄正在完成长动作，最早与英雄同时就绪，后续倒计时按正常回合推进。恐惧、睡眠和被强制清空目标会中断蓄力。可见施法在 `animateSkill` 的回调中结算并调用一次 `next()`，勾爪等待铁链接触目标，其他招式默认使用 `zap`。没有动画时直接结算。施法完成与中断蓄力分开处理，避免机枪每一轮都重启冷却。蓄力和操作员暴露时的易伤使用承伤修正，不能改写出伤包。

巨龙苏醒或阶段麻痹结束后优先近身。直线扑近要满足巨型生物通行条件，移动后不在同一动作内攻击。扑击意图与上次石雨记录随档保存。预警按落点显示，`DragonEffects` 的出招动画只负责表现，不接管技能结算。

龙核共用 `CaveDragon.Heartbeat`，每个完整游戏回合结算回复，八核每 10 回合增加 30 点可自然衰减的护盾。

#### 矮人机甲

0.9.40 起，勾爪、炮弹、机枪开战时分别冷却 10、5、8 回合。按投弹、开炮、扫射、勾爪的顺序尝试出招。机枪与火炮起手只看地形，沿途有单位不影响瞄准。
同一时刻先结算机甲技能，再推进预热炸弹引信，最后执行机甲普攻或移动。只有普通行动需要让出顺序，恢复时从 `Mob.actAfterTerrain()` 重新检查视野、控制与目标，避免再次触发圣地。

- 投弹时按四回合引信预留三步内能走出的退路。在场和即将投放的炸弹都参与计算，推拉或阻路会改变实际路线。
- 升空前选定落点和炉色。用独立精灵沿英勇之跃的轨迹同时抛出，每枚落地才占格并开始计时。视野外直接落地。最后一枚可见炸弹落地时由 `BombVolley` 恢复一次行动队列。中途读档只重放尚未落地的炸弹。炸弹只把超过 75 的单次伤害部分减免 80%，火伤另计，夺灵附伤沿用限伤豁免。预热再生弹不生成露珠草或种子荚。
- 炮弹从目标九格内没有障碍且能直射的格子中等权抽取，排除机甲本格。中心伤害 18–36，周围 12–28。先压草、伤害并击退，等整组 `Pushing` 落地才引爆范围内的预热炸弹、点燃的地面炸弹和附着鞭炮。机甲自身可以受伤但不被推开。
- 机枪最多扫射三轮，四个阶段每轮分别 2、2、3、4 发，单发基础伤害 6–12。每轮有 70% 概率留一发瞄准目标，其余落点从周围八格无放回抽取，重叠预警加深。按行从左到右逐发检查弹道，曳光指向实际落点。英雄不会在途中挡枪，仍会受到弹着点和十字范围内的攻击。地形障碍和其他角色（含镜像、预热炸弹）能拦下子弹，被拦下的子弹不产生溅射。已瞄准的照常结算。原目标不可见或直射受阻时放弃追射，结束或中断后冷却 12 回合，首次狂暴后为 9 回合。旧档没有弹着点时沿用原十字。
- 勾爪只在距离大于 3 格且射线能直接碰到英雄时准备。地形或角色挡路不消耗冷却，旁边的炸弹不影响起手。一回合后朝可见英雄或上次看见的位置重新发射，对首个角色判定命中并拉近，遇到地形则把机甲拉到障碍前。勾爪与扫射击中预热炸弹不获得校准。
- 喝治疗药剂只清除常规病症，保留机甲造成的闪避削减。魔皇草、冻肉触发的净化等仍走 `PotionOfHealing.cure`。升级和净化药剂也能解除削减。
- 普通炸弹与预热炸弹的爆炸直伤不触发免疫护盾，在操作员暴露期间也不翻倍。后续燃烧等持续伤害仍按环境或负面状态伤害处理。冻结等硬控可独立触发护盾。
- 操作员暴露期间，冻结、麻痹、睡眠等控制暂停停机计时。单独保存剩余时长，最后一种控制解除后继续。被动护盾在硬控期间照常冷却并可提前解控。狂暴开盾时护盾值按原规则增加，净化和气体免疫各刷新至五回合，时长不累加。开舱时操作员可以被斩首者按首领的 1% 概率斩首。停机结束后才恢复非生物和无头属性并开始狂暴。

`CrocodileRoll`、`DragonPowers`、`DragonRush`、`BossInterruptions` 检查翻滚、石雨与吐息、状态中断。`MechBattle`、`MechWeapons`、`MechTactics`、`MechSafety` 覆盖机甲整场战斗、装备挑战与退路。`MechControl`、`MechInterception`、`MechGrapple`、`MechShell` 检查控制、逐发挡枪、铁链时序与引爆顺序。`MechTiming` 检查同刻技能、爆炸与普通行动的先后、圣地生效次数和开舱斩首。`MechBombFlight` 检查飞行占格、分批落地和中途读档。另见 `branch_system.md` 中的楼层与复活检查。

## 6. 新增敌对生物自检清单

- [ ] 继承 `Mob`，只覆写必要钩子；**没有**改动 `Mob.java` 等公共基类；
- [ ] 近战：数值 + Sprite，无自定义状态机；远程：`zap` + 回调 + `next()`，并写出「谁调 next」；
- [ ] `act()` 的所有 `return false` 路径都有回调出口；
- [ ] 覆写 `act()` 时先放行麻痹/恐惧/`Amok`/`Dread`；
- [ ] 存档字段走 `Bundle`，新字段对旧档缺失做防御；
- [ ] 文本键 = 全限定类名去包前缀后全小写（例 `actors.mobs.radishenemy.goblinrider.name`），zh/en 双侧齐全；
- [ ] 精灵帧网格能整除 PNG 尺寸（见 `sprite-frame-shader-guide.md`），帧索引写注释；
- [ ] 实机跑一轮：出生 → 移动 → 攻击（近战与远程各一次）→ 死亡 → 读档。
