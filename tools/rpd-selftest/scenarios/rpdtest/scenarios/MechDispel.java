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
	public String describe() { return "机甲实际命中解除隐身和时间冻结，未命中、再生和普通炸弹不触发"; }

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

	@Override
	public void run(H h) {
		MechBattle.enter(h);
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
			h.check(hero.invisible == 0 && hero.buff(CloakOfShadows.cloakStealth.class) == null
					&& hero.buff(Swiftthistle.TimeBubble.class) == null, "普攻同时解除各层隐身和时间气泡");
			reset(hero);
			TimekeepersHourglass.timeFreeze freeze = new TimekeepersHourglass().new timeFreeze();
			h.require(freeze.attachTo(hero), "沙漏已冻结外界");
			mech().attackProc(hero, 0);
			h.check(hero.buff(TimekeepersHourglass.timeFreeze.class) == null, "被护甲完全抵消的命中也能解除时间冻结");
			reset(hero);
			RoundShield.GuardTracker guard = Buff.affect(hero, RoundShield.GuardTracker.class, 2f);
			guard.hasBlocked = true;
			hide(hero);
			mech().attackProc(hero, 0);
			h.check(hero.invisible == 0 && hero.buff(RoundShield.GuardTracker.class) == guard, "不解除无关的圆盾防御");
			reset(hero);
		});
		move(h, pos);
		h.world("炮弹溅射", () -> {
			hide(Dungeon.hero);
			MechWeapons.shellAt(pos+1);
			Reflect.call(mech(), "shell", new Class[0]);
			h.check(Dungeon.hero.invisible == 0, "击退弹边缘命中解除隐身");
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
			h.check(hero.invisible == 0, "预热炸弹直接命中能破隐");
			reset(hero);
			hide(hero);
			primeBomb(PrimedBomb.Payload.FROST, pos-2);
			h.check(hero.buff(Frost.class) != null && hero.invisible == 0, "外围寒霜也能破隐");
			reset(hero);
			hide(hero);
			Dungeon.observe();
			h.require(hero.fieldOfView[pos+3], "能看见闪光弹");
			primeBomb(PrimedBomb.Payload.FLASH, pos+3);
			h.check(hero.buff(Blindness.class) != null && hero.invisible == 0, "闪光波及位置也能破隐");
			reset(hero);
		});
	}
}
