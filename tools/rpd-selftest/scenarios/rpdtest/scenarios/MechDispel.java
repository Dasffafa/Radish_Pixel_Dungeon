package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility_neutral;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Firebomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechDispel implements Scenario {
	public String describe() { return "机甲起手和发射解除自身隐身与时间气泡，受击者保留原效果"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static void primeBomb(PrimedBomb.Payload type, int cell) {
		PrimedBomb bomb = new PrimedBomb();
		Reflect.set(bomb, "payload", type);
		bomb.pos = cell;
		GameScene.add(bomb, 1);
		bomb.detonate();
	}

	private static void hide(Hero hero) {
		Buff.prolong(hero, Invisibility.class, 8f);
	}

	private static void reset(Hero hero) {
		Buff.detach(hero, Blindness.class);
		Buff.detach(hero, Frost.class);
		Invisibility.dispel(hero);
	}

	private static void grantBubble(H h) {
		DwarfMech boss = mech();
		new Swiftthistle().activate(boss);
		Buff.prolong(boss, Invisibility.class, 6f);
		h.require(boss.invisible > 0 && boss.buff(Swiftthistle.TimeBubble.class) != null, "机甲获得隐身与速行蓟气泡");
	}

	private static boolean unmasked() {
		return mech().invisible == 0 && mech().buff(Swiftthistle.TimeBubble.class) == null;
	}

	private static void prepareGun() {
		Buff.prolong(mech(), DwarfMech.BombCooldown.class, 20f);
		Buff.prolong(mech(), DwarfMech.ShellCooldown.class, 20f);
		Buff.detach(mech(), DwarfMech.GunCooldown.class);
		Reflect.set(Dungeon.hero, "defenseSkill", 0);
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		h.world("投弹前踩速行蓟", () -> grantBubble(h));
		advance(h, 1);
		h.check(h.get(() -> unmasked() && find(PrimedBomb.class).remaining() == 4), "投弹花费一回合，引信独立");
		MechBattle.reenter(h);
		h.world("机枪起手前踩速行蓟", () -> {
			prepareGun();
			grantBubble(h);
		});
		advance(h, 1);
		h.check(h.get(() -> unmasked() && pending(mech()).equals("GUN")
				&& (int) Reflect.get(mech(), "bursts") == 3 && Dungeon.hero.buff(DwarfMech.Shredded.class) == null),
				"起手解除机甲自己的气泡，不跳过机枪预警");
		MechBattle.reenter(h);
		h.world("准备机枪", MechDispel::prepareGun);
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("GUN")), "已瞄准");
		h.world("预警结束前再次获得气泡", () -> {
			MechWeapons.overlap(h, Dungeon.hero.pos);
			grantBubble(h);
		});
		h.saveAndReload();
		h.require(h.get(() -> mech().buff(Swiftthistle.TimeBubble.class) != null), "保存原有气泡");
		advance(h, 1);
		h.check(h.get(() -> unmasked() && pending(mech()).equals("GUN")
				&& (int) Reflect.get(mech(), "bursts") == 2 && mech().buffs(DwarfMech.Calibration.class).size() == 2),
				"开火时解除自己的气泡，双发后交还英雄行动");
		MechBattle.reenter(h);
		h.world("机枪瞄准", MechDispel::prepareGun);
		advance(h, 1);
		h.world("锁定后在双发重叠处隐身", () -> {
			MechWeapons.overlap(h, Dungeon.hero.pos);
			hide(Dungeon.hero);
		});
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.invisible > 0 && mech().buffs(DwarfMech.Calibration.class).size() == 2
				&& pending(mech()).equals("null") && mech().buff(DwarfMech.GunCooldown.class) != null),
				"原位两发仍能命中，不破英雄隐身，不追射");
		h.world("清除英雄上的测试状态", () -> reset(Dungeon.hero));
		MechBattle.reenter(h);
		int from = h.get(() -> mech().pos);
		int w = h.get(() -> Dungeon.level.width());
		int pos = from + 4*w;
		move(h, from+w);
		h.world("近战命中与闪避", () -> {
			Hero hero = Dungeon.hero;
			hide(hero);
			Reflect.set(hero, "defenseSkill", Char.INFINITE_EVASION);
			h.check(!mech().attack(hero) && hero.invisible > 0, "完全躲开不解除隐身");
			Reflect.set(hero, "defenseSkill", 0);
			Buff.prolong(hero, Invisibility_neutral.class, 5f);
			CloakOfShadows.cloakStealth cloak = new CloakOfShadows().new cloakStealth();
			h.require(cloak.attachTo(hero) && hero.invisible == 3, "药水、隐匿斗篷与暗影斗篷共三层");
			Swiftthistle.TimeBubble bubble = Buff.affect(hero, Swiftthistle.TimeBubble.class);
			bubble.reset();
			h.require(mech().attack(hero), "普攻命中");
			h.check(hero.invisible == 3 && hero.buff(CloakOfShadows.cloakStealth.class) == cloak
					&& hero.buff(Swiftthistle.TimeBubble.class) == bubble, "普攻不清除英雄的多层隐身或速行蓟");
			reset(hero);
			TimekeepersHourglass.timeFreeze freeze = new TimekeepersHourglass().new timeFreeze();
			h.require(freeze.attachTo(hero), "沙漏已冻结外界");
			mech().attackProc(hero, 0);
			h.check(hero.buff(TimekeepersHourglass.timeFreeze.class) == freeze, "命中不能解除英雄的时间冻结");
			reset(hero);
			RoundShield.GuardTracker guard = Buff.affect(hero, RoundShield.GuardTracker.class, 2f);
			guard.hasBlocked = true;
			hide(hero);
			mech().attackProc(hero, 0);
			h.check(hero.invisible > 0 && hero.buff(RoundShield.GuardTracker.class) == guard, "不解除无关的圆盾防御");
			reset(hero);
		});
		move(h, pos);
		int beforeShell = h.get(() -> Dungeon.hero.HP);
		h.world("炮弹溅射", () -> {
			mech().aggro(Dungeon.hero);
			hide(Dungeon.hero);
			MechWeapons.shellAt(pos+1);
		});
		advance(h, 2);
		h.world("实际落地", () -> {
			h.check(Dungeon.hero.invisible > 0 && Dungeon.hero.HP < beforeShell && Dungeon.hero.pos == pos-3,
					"击退弹边缘命中并推开三格，不破隐");
			reset(Dungeon.hero);
		});
		h.frames(16);
		MechBattle.reenter(h);
		move(h, pos);
		h.world("预热炸弹的作用范围", () -> {
			Hero hero = Dungeon.hero;
			hide(hero);
			primeBomb(PrimedBomb.Payload.REGROWTH, pos+1);
			h.check(hero.invisible > 0, "再生效果不算攻击");
			new Firebomb().explode(pos+1);
			h.check(hero.invisible > 0, "普通燃烧弹不算机甲攻击");
			primeBomb(PrimedBomb.Payload.FIRE, pos-3);
			h.check(hero.invisible > 0, "预热燃烧弹范围外不受影响");
			primeBomb(PrimedBomb.Payload.FIRE, pos-1);
			h.check(hero.invisible > 0, "预热炸弹直接命中不破隐");
			reset(hero);
			hide(hero);
			primeBomb(PrimedBomb.Payload.FROST, pos-2);
			h.check(hero.buff(Frost.class) != null && hero.invisible > 0, "外围寒霜不破隐");
			reset(hero);
			hide(hero);
			Dungeon.observe();
			h.require(hero.fieldOfView[pos+3], "能看见闪光弹");
			primeBomb(PrimedBomb.Payload.FLASH, pos+3);
			h.check(hero.buff(Blindness.class) != null && hero.invisible > 0, "闪光生效但不破隐");
			reset(hero);
		});
	}
}
