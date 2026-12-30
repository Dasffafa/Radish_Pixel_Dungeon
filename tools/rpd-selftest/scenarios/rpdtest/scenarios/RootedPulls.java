package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpectralNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LockChain;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RootedPulls implements Scenario {
	public String describe() { return "缠绕固定自身与目标，王冠跳过固定候选，锁链可拉其他目标"; }

	private void cast(H h, Artifact tool, int cell, boolean success) {
		float turn = h.now();
		String charge = h.get(tool::status);
		h.use(tool, tool instanceof MagneticCrown ? MagneticCrown.AC_ACTIVATE : EtherealChains.AC_CAST);
		h.input("选择目标格", () -> GameScene.handleCell(cell));
		h.waitReady();
		h.check(h.now() == turn + (success ? 1 : 0), tool.getClass().getSimpleName() + " 仅成功耗时");
		h.check(h.get(() -> charge.equals(tool.status())) != success, "仅成功扣除充能");
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		int from = hero.pos, dst = from + 2;
		h.setTerrain(Arena.c(12, 9), Terrain.WALL);
		MagneticCrown crown = h.give(new MagneticCrown());
		EtherealChains chains = h.give(new EtherealChains());
		h.useAndWait(crown, EquipableItem.AC_EQUIP);
		h.useAndWait(chains, EquipableItem.AC_EQUIP);
		h.affect(hero, Roots.class, 30f);
		h.require(h.get(() -> hero.rooted && Dungeon.level.visited[dst]
				&& chains.isEquipped(hero) && crown.isEquipped(hero)), "英雄已缠绕，靠墙落点可达");
		cast(h, crown, dst, false);
		cast(h, chains, dst, false);
		h.check(h.heroPos() == from, "两件神器都不能把英雄拖出根系");

		Rat fixed = Arena.dummy(h, from + 3);
		h.affect(fixed, Roots.class, 24f);
		cast(h, crown, dst, false);
		cast(h, chains, from + 3, false);
		h.check(h.get(() -> fixed.pos == from + 3 && fixed.rooted), "目标也不能在缠绕中移动");

		Rat other = Arena.dummy(h, Arena.c(12, 12));
		cast(h, crown, dst, true);
		h.check(h.get(() -> other.pos == dst && fixed.pos == from + 3 && hero.pos == from),
				"王冠跳过更近的缠绕目标和缠绕的英雄，选中可移动者");
		h.world("清除备用目标", other::banish);
		h.detach(fixed, Roots.class);
		cast(h, chains, from + 3, true);
		h.check(h.get(() -> fixed.pos == from + 1 && !fixed.rooted && hero.pos == from && hero.rooted),
				"缠绕者可以拉动已解缠的敌人");
		h.world("清空弹道", fixed::banish);

		Guard guard = h.spawn(new Guard(), from - 3);
		h.world("守卫尝试用锁链", () -> {
			guard.state = guard.PASSIVE;
			Reflect.set(guard, "enemy", hero);
			boolean used = Reflect.call(guard, "chain", new Class<?>[]{int.class}, from);
			h.check(!used && !Reflect.<Boolean>get(guard, "chainsUsed"), "守卫保留锁链");
			h.check(hero.pos == from && hero.buff(Cripple.class) == null, "没有被拉动和残废");
		});

		for (Necromancer necro : new Necromancer[]{new Necromancer(), new SpectralNecromancer()}) {
			h.spawn(necro, Arena.c(10, 13));
			h.world("死灵法师试图推开缠绕者", () -> {
				necro.state = necro.PASSIVE;
				necro.summoning = true;
				necro.summoningPos = from;
				necro.sprite.zap(from);
				necro.summonMinion();
				h.check(hero.pos == from && Actor.findChar(from) == hero, "召唤不挤开已缠绕的英雄");
				necro.banish();
			});
		}

		LockChain weapon = h.give(new LockChain());
		h.useAndWait(weapon, EquipableItem.AC_EQUIP);
		Rat finalRat = Arena.dummy(h, from + 3);
		h.affect(finalRat, Roots.class, 10f);
		float before = h.now();
		h.input("锁镰尝试拉动缠绕者", () -> GameScene.handleCell(finalRat.pos));
		h.waitReady();
		h.check(h.now() == before && h.get(() -> finalRat.pos == from + 3 && finalRat.buff(Cripple.class) == null),
				"锁镰不拉动缠绕者，不耗时也不施加残废");
		h.detach(finalRat, Roots.class);
		h.input("解缠后再用锁镰", () -> GameScene.handleCell(finalRat.pos));
		h.waitReady();
		h.check(h.get(() -> finalRat.pos == from + 1 && finalRat.buff(Cripple.class) != null
				&& hero.pos == from && hero.rooted), "解缠后锁镰仍能拖拽并施加残废");

		h.world("腾出走廊", finalRat::banish);
		Rat stormTarget = Arena.dummy(h, from + 3);
		h.affect(stormTarget, Roots.class, 10f);
		h.world("砸下龙卷风药剂", () -> new PotionOfStormClouds().shatter(dst));
		h.rest(1);
		h.check(h.get(() -> stormTarget.rooted && stormTarget.pos == from + 3), "龙卷风不吸走缠绕者");
		h.detach(stormTarget, Roots.class);
		h.rest(1);
		h.check(h.get(() -> !stormTarget.rooted && stormTarget.pos == dst), "同一股龙卷风在解缠后恢复牵引");
	}
}
