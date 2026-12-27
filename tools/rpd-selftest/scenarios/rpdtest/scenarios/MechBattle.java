package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroLevelUpEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Flashbang;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechBattle implements Scenario {
	public String describe() { return "王座封门、预热倒计时、破甲停机、净化狂暴与奖励"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static int bottom() { return Reflect.getStatic(CityBossLevel.class, "bottomDoor"); }
	private static int top() { return Reflect.getStatic(CityBossLevel.class, "topDoor"); }

	private static void hazard(int damage) {
		mech().damage(DamageInfo.of(damage, DamageType.BURNING_STATUS, Dungeon.hero, new Burning()));
	}

	// 多次真实攻击推进阶段，保留每次护盾扣减与跨阶段回调。
	static void strikeTo(int hp) {
		DwarfMech boss = mech();
		for (int i = 0; i < 8 && boss.isActive() && boss.HP > hp; i++) {
			hit(boss, boss.HP + boss.shielding() - hp);
		}
	}

	static void enter(H h) {
		h.newGame(HeroClasses.WARRIOR, "MECHARENA");
		h.setHeroHP(2000, 2000);
		reenter(h);
	}

	static void reenter(H h) {
		h.gotoLevel(24, CityBossLevel.Mech.class);
		h.check(h.get(() -> ((CityBossLevel.Mech) Dungeon.level).awaitingEntry()), "门外预告机甲");
		h.screenshot("mech-approach");
		move(h, bottom());
		h.world("走入王座厅", () -> {
			Dungeon.hero.move(bottom() - Dungeon.level.width());
			h.check(Dungeon.level.locked && Dungeon.level.map[bottom()] == Terrain.LOCKED_DOOR
					&& Dungeon.level.map[top()] == Terrain.LOCKED_DOOR, "两扇门关闭");
			h.check(mech().HP == 1000 && mech().properties().contains(Char.Property.INORGANIC)
					&& mech().properties().contains(Char.Property.HEADLESS)
					&& BossHealthBar.isAssigned(mech()), "机甲生命、非生物与首领血条");
		});
		h.check(h.get(() -> mech().buff(DwarfMech.HookCooldown.class).cooldown() == 10f
				&& mech().buff(DwarfMech.ShellCooldown.class).cooldown() == 5f
				&& mech().buff(DwarfMech.GunCooldown.class).cooldown() == 8f), "开战勾爪、炮弹、机枪分别冷却10、5、8回合");
		move(h, h.get(() -> mech().pos + Dungeon.level.width()*2));
	}

	@Override
	public void run(H h) {
		enter(h);
		h.check(h.get(() -> DungeonMusic.current() == Theme.MECH), "机甲封门改用战斗曲");
		h.examine(h.get(() -> mech().pos));
		h.screenshot("mech-info");
		h.closeWindows();
		advance(h, 1);
		h.check(h.get(() -> find(PrimedBomb.class).remaining() == 4), "投弹当回合不减少引信");
		h.world("提前转好机枪", () -> Buff.detach(mech(), DwarfMech.GunCooldown.class));
		advance(h, 1);
		h.check(h.get(() -> find(PrimedBomb.class).remaining() == 3 && pending(mech()).equals("GUN")
				&& marks() > 0), "第二回合锁定十字");
		h.screenshot("gun");
		h.saveAndReload();
		h.frames(15);
		h.check(h.get(() -> DungeonMusic.current() == Theme.MECH), "读档恢复机甲战斗曲");
		h.check(h.get(() -> find(PrimedBomb.class).remaining() == 3 && pending(mech()).equals("GUN")
				&& marks() > 0 && mech().buff(DwarfMech.GunCooldown.class) == null), "蓄力、倒计时读档，机枪尚未进入冷却");
		h.world("处理炸弹并检测护盾", () -> {
			PrimedBomb bomb = find(PrimedBomb.class);
			DamageInfo normal = DamageInfo.of(100, DamageType.TRUE, Dungeon.hero, Dungeon.hero);
			DamageInfo special = DamageInfo.of(100, DamageType.TRUE, Dungeon.hero, new SoulRend());
			h.check(bomb.HT == 35 && bomb.HP == 35 && bomb.finalMultiply(100, normal) == 1f
					&& bomb.finalMultiply(100, special) == 1f, "预热炸弹生命35，普通攻击与夺灵均不限伤");
			Reflect.set(bomb, "payload", PrimedBomb.Payload.REGROWTH);
			hit(bomb, 15);
			h.check(bomb.HP == 20 && bomb.remaining() == 3, "普通攻击不改变引信");
			bomb.damage(DamageInfo.of(10, DamageType.FIRE, Dungeon.hero, Dungeon.hero));
			h.check(!bomb.isAlive() && bomb.remaining() == 0 && !Dungeon.level.mobs.contains(bomb),
					"火伤翻倍，击破立即引爆并离场");
			hit(mech(), 40);
			h.check(mech().shielding() == 0, "普通攻击不会触发免疫护盾");
			mech().damage(DamageInfo.of(10, DamageType.PHYSICAL_NO_ARMOR, null, new Flashbang()));
			h.check(mech().HP == 950 && mech().shielding() == 0 && mech().buff(DwarfMech.ShieldCooldown.class) == null,
					"炸弹直伤正常扣血，不触发护盾或冷却");
			hazard(10);
			h.check(mech().HP == 940 && mech().shielding() == 50 && mech().buff(BlobImmunity.class) != null
					&& mech().buff(PotionOfCleansing.Cleanse.class) != null, "环境伤害后护盾、净化和气体免疫");
			// 单击550折为250点，先扣50点护盾。
			hit(mech(), 550);
			h.check(mech().exposed() && !mech().properties().contains(Char.Property.INORGANIC)
					&& pending(mech()).equals("null") && mech().buff(DwarfMech.BombCooldown.class) == null, "跨入破损阶段打断机枪，刷新投弹");
			h.check(mech().buff(DwarfMech.GunCooldown.class).cooldown() == 12f, "首次停机打断扫射仍按狂暴前冷却");
			int before = mech().HP;
			mech().damage(DamageInfo.of(10, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, new Bomb()));
			h.check(mech().HP == before - 10 && mech().shielding() == 0, "操作员暴露时炸弹直伤不翻倍");
			before = mech().HP;
			DamageInfo burn = DamageInfo.of(6, DamageType.BURNING_STATUS, Dungeon.hero, new Burning());
			mech().damage(burn.addFinalAddModifier(4, "bonus"));
			h.check(mech().HP == before - 20 && mech().shielding() == 0, "操作员承受双倍环境伤害");
		});
		h.frames(5);
		h.check(h.get(RegionBossSupport::marks) == 0, "中断后锁定区域消失");
		h.screenshot("exposed");
		h.saveAndReload();
		h.frames(18);
		h.check(h.get(() -> mech().exposed() && !mech().properties().contains(Char.Property.INORGANIC)
				&& !mech().properties().contains(Char.Property.HEADLESS)), "读档后操作员仍在，斩首判定开放");
		h.screenshot("exposed-loaded");
		for (int phase = 1; phase <= 3; phase++) {
			final int n = phase;
			if (phase > 1) {
				h.world("打进下一阶段", () -> {
					// 上一阶段结束时会立即投弹。隔离寒霜爆炸造成的额外等待，单独核对三次停机时长。
					for (PrimedBomb bomb : Dungeon.level.mobs.stream().filter(PrimedBomb.class::isInstance)
							.toArray(PrimedBomb[]::new)) bomb.banish();
					strikeTo(1000 - n * 250 - 5);
					h.check(mech().exposed() && !mech().raging(), "第" + n + "次露出");
				});
			}
			advance(h, 3);
			h.check(h.get(() -> mech().exposed() && !mech().raging() && mech().buff(DwarfMech.BombCooldown.class) == null), "三回合内不行动");
			advance(h, 0.25f);
			h.world("计时到期", () -> {
				h.check(!mech().exposed() && mech().raging() && mech().properties().contains(Char.Property.INORGANIC)
						&& mech().properties().contains(Char.Property.HEADLESS), "机甲重启后恢复非生物和斩首免疫");
				h.check(mech().shielding() >= 49 && mech().buff(BlobImmunity.class) != null, "无视技能冷却重启护盾 " + mech().shielding());
				h.check(mech().speed() == 1.5f && mech().attackDelay() == 0.5f && mech().attackSkill(Dungeon.hero) == 10, "狂暴属性");
				DwarfMech.Overdrive rage = mech().buff(DwarfMech.Overdrive.class);
				h.check(rage != null && rage.cooldown() == (n+1)*5 - 0.25f, "狂暴持续 " + (rage == null ? "无" : rage.cooldown()));
				mech().attackProc(Dungeon.hero, 1);
				DwarfMech.Shredded loss = Dungeon.hero.buff(DwarfMech.Shredded.class);
				h.require(loss != null, "闪避削减生效");
				int amount = Math.min(3, 1+n);
				h.check(loss.iconTextDisplay().equals("-"+amount), "阶段减闪叠层 " + loss.iconTextDisplay());
				HitCheckEvent hit = new HitCheckEvent(mech(), Dungeon.hero, false, null, null, 10, 10);
				EventManager.emit(hit);
				h.check(hit.getEvasion() == 10 - amount && mech().baseCritSkill() == 0f && mech().baseCritDamage() == 1.7f, "真实事件减闪，暴伤提高20个百分点");
				hit = new HitCheckEvent(mech(), Dungeon.hero, false, null, null, 10, amount);
				EventManager.emit(hit);
				h.check(hit.getEvasion() == 0 && mech().baseCritSkill() == 100f, "闪避归零后必定暴击");
				EventManager.emit(new HeroLevelUpEvent(Dungeon.hero, 1, 2));
				h.check(Dungeon.hero.buff(DwarfMech.Shredded.class) == null, "升级清除");
			});
			if (phase == 1) h.screenshot("overdrive");
		}
		h.world("攻击、净化和击败", () -> {
			mech().attack(Dungeon.hero, 1, 0, 0);
			Blob gas = Dungeon.level.blobs.get(ToxicGas.class);
			h.check(gas != null && gas.volume == 100 && (!Dungeon.level.solid[mech().pos] || gas.cur[mech().pos] == 0), "落空同样喷出100量毒气，避开实心王座");
			mech().attackProc(Dungeon.hero, 0);
			DwarfMech.Shredded loss = Dungeon.hero.buff(DwarfMech.Shredded.class);
			h.require(loss != null, "喝药前已有闪避削减");
			String stacks = loss.iconTextDisplay();
			Buff.prolong(Dungeon.hero, Weakness.class, 4f);
			new PotionOfHealing().apply(Dungeon.hero);
			h.check(Dungeon.hero.buff(DwarfMech.Shredded.class) == loss && stacks.equals(loss.iconTextDisplay()),
					"治疗药剂保留全部闪避削减");
			h.check(Dungeon.hero.buff(Healing.class) != null && Dungeon.hero.buff(Weakness.class) == null,
					"治疗药剂仍会回血并解除虚弱");
			new Mageroyal().activate(Dungeon.hero);
			h.check(Dungeon.hero.buff(DwarfMech.Shredded.class) == null, "魔皇草解除削减");
			mech().attackProc(Dungeon.hero, 0);
			Random.pushGenerator(10L); // 冻肉的净化分支
			try {
				FrozenCarpaccio.effect(Dungeon.hero);
			} finally {
				Random.popGenerator();
			}
			h.check(Dungeon.hero.buff(DwarfMech.Shredded.class) == null, "冻肉的净化解除削减");
			mech().attackProc(Dungeon.hero, 0);
			PotionOfCleansing.cleanse(Dungeon.hero);
			h.check(Dungeon.hero.buff(DwarfMech.Shredded.class) == null, "净化解除削减");
			Dungeon.level.drop(new Dart(), CityBossLevel.throne);
		});
		advance(h,1);
		h.world("确认气体扩散和迟到的掉落", () -> {
			h.check(Dungeon.level.blobs.get(ToxicGas.class).volume > 0, "下一回合毒气仍存在");
			strikeTo(0);
			Dungeon.level.drop(new Dart(), CityBossLevel.throne);
			h.check(items(Dart.class) == 2 && Dungeon.level.heaps.get(CityBossLevel.throne) != null, "两枚飞镖均能落在可通行的地毯上");
			h.check(items(KingsCrown.class) == 1, "王冠发放一次");
			h.check(!Dungeon.level.locked && Dungeon.level.map[bottom()] == Terrain.DOOR
					&& Dungeon.level.map[top()] == Terrain.DOOR, "击败后上下门同时打开");
		});
		h.frames(3);
		h.check(h.get(() -> DungeonMusic.current() == Theme.CITY), "击败机甲恢复都市曲");
		h.saveAndReload();
		h.check(h.get(() -> !Dungeon.level.locked && items(KingsCrown.class) == 1 && Dungeon.level.mobs.stream().noneMatch(m ->
				m instanceof DwarfMech || m instanceof PrimedBomb)), "重载后机甲与炸弹已清理，王冠不重复");
	}
}
