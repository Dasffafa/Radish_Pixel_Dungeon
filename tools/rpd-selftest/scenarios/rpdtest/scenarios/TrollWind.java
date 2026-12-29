package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall.FeatherBuff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import rpdtest.H;
import rpdtest.Scenario;

public class TrollWind implements Scenario {
	public String describe() { return "掌击预警和落地、妖风穿行、冰冻与返程"; }

	private static DemonWind wind() {
		for (Mob m : Dungeon.level.mobs) if (m instanceof DemonWind) return (DemonWind)m;
		return null;
	}

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.placeHero(TrollArena.c(10,10));
		Rat edge = Arena.dummy(h, TrollArena.c(12,10));
		Rat safe = Arena.dummy(h, TrollArena.c(13,9));
		h.world("掌击选区", () -> {
			TrollArena.hold();
			TrollArena.clock().time = Actor.now();
			Buff.affect(Dungeon.hero, FeatherBuff.class, 20);
			h.require(TrollArena.arena().placeShelf(TrollArena.c(8,8)), "角落有书架");
			Cast slam = TrollArena.prepare(2, Skill.SLAM);
			h.check(slam.turns == 3 && TrollRitual.area(TrollArena.arena(), slam).size() == 25,
					"三回合、五乘五");
		});
		h.frames(8);
		h.screenshot("slam");
		h.rest(2);
		h.require(h.get(() -> TrollArena.pending().size() == 1 && TrollArena.pending().get(0).turns == 1
				&& TrollArena.arena().part(2).away() && Dungeon.hero.HP == 1500 && edge.HP == 500 && safe.HP == 500),
				"第二回合尚未结算");
		h.saveAndReload();
		h.check(h.get(() -> TrollArena.pending().get(0).turns == 1 && Dungeon.hero.buff(FeatherBuff.class) != null),
				"剩余蓄力与羽落保留");
		h.rest(1);
		h.world("落地位置与伤害", () -> {
			Rat hit = (Rat) Actor.findChar(TrollArena.c(15,10));
			h.check(hit != null && hit.HP >= 215 && hit.HP <= 225, "掌缘目标击退三格，摔伤一次");
			h.check(Actor.findChar(TrollArena.c(13,9)).HP == 500, "范围外无伤");
			h.check(Dungeon.hero.pos == TrollArena.c(10,13) && Dungeon.hero.HP >= 1465 && Dungeon.hero.HP <= 1478
					&& Dungeon.hero.buff(FeatherBuff.class) == null && Dungeon.hero.buff(Bleeding.class) == null,
					"中心击退三格，羽落仅免摔伤 " + Dungeon.hero.HP);
			h.check(Dungeon.level.map[TrollArena.c(8,8)] == Terrain.EMPTY && !TrollArena.arena().part(2).away()
					&& !Pushing.pushingExistsForChar(Dungeon.hero), "毁掩体、右手归位、抛起演出已结束");
		});
		winds(h);
	}

	private void winds(H h) {
		Rat target = Arena.dummy(h, TrollArena.c(5,13));
		h.world("妖风从左边穿过两格书架和生物", () -> {
			h.require(TrollArena.arena().placeShelf(TrollArena.c(3,13)), "挡板一");
			h.require(TrollArena.arena().placeShelf(TrollArena.c(4,13)), "挡板二");
			DemonWind.summon(TrollArena.c(1,13), 1);
			DemonWind gust = wind();
			h.require(gust != null && gust.HT == 1 && gust.speed() == 3f, "生命与速度");
			gust.damage(DamageInfo.of(30, DamageType.TRUE, Dungeon.hero, Dungeon.hero));
			h.check(gust.isAlive() && gust.isInvulnerable(Frost.class), "冰冻前无法伤害");
		});
		h.rest(2);
		h.world("穿墙后的风", () -> {
			DemonWind gust = wind();
			h.require(gust != null && gust.pos > target.pos && gust.pos < Dungeon.hero.pos, "风在目标与英雄之间");
			h.check(target.HP == 250 && Actor.findChar(target.pos) == target, "穿过目标不占格，令其坠落一次");
			h.check(Dungeon.level.map[TrollArena.c(3,13)] == Terrain.BOOKSHELF, "不破坏书架");
			Buff.affect(gust, Frost.class, 4);
			h.check(gust.buff(Frost.class) != null && !gust.isInvulnerable(Frost.class), "冻结解除无敌");
		});
		h.frames(4);
		h.screenshot("ice");
		int frozen = h.get(() -> wind().pos);
		h.saveAndReload();
		h.rest(1);
		h.world("解冻后可击破", () -> {
			DemonWind gust = wind();
			h.require(gust != null && gust.pos == frozen && !gust.isInvulnerable(Frost.class), "重载后停止移动且无敌已解除");
			Buff.detach(gust, Frost.class);
			gust.damage(DamageInfo.of(2, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, Dungeon.hero));
			h.check(wind() == null, "解冻后仍可击破");
			DemonWind.summon(TrollArena.c(7,1), 20);
		});
		h.rest(11);
		h.check(h.get(() -> wind() == null && !Pushing.pushingExistsForChar(Dungeon.hero)), "纵向往返一次后消失");
		int before = h.get(() -> Dungeon.hero.HP);
		h.world("风掠过未受保护的英雄", () -> DemonWind.summon(TrollArena.c(1,13), 1));
		h.rest(4);
		h.check(h.get(() -> Dungeon.hero.HP < before && Dungeon.hero.buff(Bleeding.class) != null
				&& Dungeon.hero.pos == TrollArena.c(10,13)), "无羽落者原地摔伤并流血");
	}
}
