package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponDamageTypes;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DimensionalRipper;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class TenguRift implements Scenario {

	public String describe() { return "绝命天狗被次元撕裂者传送，丢失视野后不再四处走动"; }

	private boolean warp(Char ch) {
		return Reflect.call(new DimensionalRipper(), "warp", new Class<?>[]{Char.class}, ch);
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "FLOCKNINE");
		h.setHeroHP(500, 500);
		h.world("打开绝命头目", () -> Dungeon.challenges |= Challenges.STRONGER_BOSSES);
		h.gotoLevel(12, PrisonBossLevel.class);
		PrisonBossLevel room = (PrisonBossLevel) Dungeon.level;
		int center = room.pointToCell(Reflect.<Point>getStatic(PrisonBossLevel.class, "tenguCellCenter"));
		h.placeHero(center - 3 * room.width());
		h.world("武器将追击中的天狗传走", () -> {
			room.occupyCell(Dungeon.hero);
			Tengu boss = (Tengu) Actor.findChar(center);
			h.require(boss != null && boss.HT == 250 && boss.state == boss.HUNTING, "250 血天狗开战");
			boss.HP = 225;
			boss.aggro(Dungeon.hero);
			Reflect.set(boss, "target", Dungeon.hero.pos);
			Random.pushGenerator(5110);
			try {
				h.require(warp(boss) && boss.pos != center, "保留武器本身的传送");
			} finally {
				Random.popGenerator();
			}
			DimensionalRipper sword = new DimensionalRipper();
			boss.damage(new DamageInfo(1, WeaponDamageTypes.CORROSION, Dungeon.hero, sword, sword));
			h.check(boss.HP == 224 && boss.state == boss.HUNTING, "附伤后 224 血，不转成游荡");
			Buff.prolong(Dungeon.hero, Invisibility.class, 15f);
		});
		Tengu boss = h.get(() -> Reflect.get(room, "tengu"));
		int pos = boss.pos;
		h.rest(2);
		h.check(boss.HP == 224 && boss.pos == pos, "失去目标的两个回合停留原地 " + pos + " -> " + boss.pos);
		h.world("模拟旧档中的游荡状态", () -> boss.state = boss.WANDERING);
		h.saveAndReload();
		Tengu restored = h.get(() -> Reflect.get(Dungeon.level, "tengu"));
		int old = restored.pos;
		h.rest(2);
		h.check(restored.pos == old && restored.state == restored.HUNTING, "旧档恢复战斗状态");
		h.world("正常跨血线仍会跳跃", () -> {
			Buff.detach(Dungeon.hero, Invisibility.class);
			restored.HP = 7 * (restored.HT / 8);
			restored.aggro(Dungeon.hero);
			restored.damage(DamageInfo.trueDamage(1, Dungeon.hero));
		});
		int before = restored.pos;
		h.rest(1);
		h.check(restored.pos != before, "217 到 216 仍会跳跃");
		Rat rat = Arena.dummy(h, restored.pos == center ? center + 1 : center);
		h.world("普通怪仍会被甩开", () -> {
			rat.state = rat.HUNTING;
			h.check(warp(rat) && rat.state == rat.WANDERING, "普通怪失去追击状态");
		});
	}
}
