package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Beecomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import rpdtest.H;
import rpdtest.Scenario;

public class ConvictBees implements Scenario {
	@Override
	public String describe() {
		return "重犯副本沿用主线入口的战斗强度，副本层号独立，登顶挑战仍优先";
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.setHeroHP(300, 300);
		h.gotoLevel(9, null);
		h.closeWindows();
		shatter(h, "主线入口层", 8);
		travel(h, Branches.CONVICT, 1);
		h.require(h.get(() -> Dungeon.level instanceof ConvictLevel), "进入实际的重犯竞技场");
		h.check(h.get(() -> InterlevelScene.lastRegion == 2), "重犯副本使用监狱过场");
		h.world("重犯牢房", () -> MiningScaling.checkHazards(h, 8));
		shatter(h, "副本", 8);
		h.saveAndReload();
		h.check(h.get(() -> InterlevelScene.lastRegion == 2), "读档仍使用监狱过场");
		h.check(h.get(() -> Dungeon.depth == 1 && Dungeon.ruleDepth() == 1 && Dungeon.scalingDepth() == 8
				&& Branches.CONVICT.equals(Dungeon.branchId)
				&& Dungeon.level.mobs.stream().anyMatch(m -> m instanceof Bee && m.HT == 40)),
				"重读副本第一层，战斗强度按原第八层，蜜蜂仍有 40 生命上限");
		h.world("重读重犯牢房", () -> MiningScaling.checkHazards(h, 8));
		shatter(h, "重新读档", 8);
		Beecomb comb = new Beecomb();
		h.world("装备已充能的蜂巢", () -> {
			Dungeon.hero.belongings.weapon = comb;
			comb.bee_charge = 100;
		});
		h.useAndWait(comb, Beecomb.AC_SUMMON);
		h.check(h.get(() -> comb.bee_charge == 0 && Dungeon.level.mobs.stream().anyMatch(m ->
				m instanceof Bee && m.alignment == Char.Alignment.ALLY && m.HT == 40 && m.defenseSkill == 17)),
				"蜂巢召唤的友方蜜蜂也按原第八层的强度计算");
		h.affect(Dungeon.hero, AscensionChallenge.class);
		shatter(h, "副本中的登顶挑战", 26);
		h.detach(Dungeon.hero, AscensionChallenge.class);
		travel(h, Branches.MAIN, 9);
		h.check(h.get(() -> InterlevelScene.lastRegion == 2), "回到主线第九层仍按主线地域过场");
		shatter(h, "返回主线", 8);
	}

	private void travel(H h, String branch, int depth) {
		int stair = h.get(() -> {
			for (LevelTransition t : Dungeon.level.transitions) {
				if (branch.equals(t.destBranch) && t.destDepth == depth && "convict:main-9".equals(t.linkId)) return t.cell();
			}
			return -1;
		});
		h.require(stair >= 0, "找到重犯副本配对楼梯");
		h.placeHero(stair);
		h.tap(stair);
		h.waitReady();
		h.closeWindows();
		h.checkFatal(h.get(() -> branch.equals(Dungeon.branchId) && Dungeon.depth == depth), "到达 " + branch + "/" + depth);
	}

	private void shatter(H h, String label, int depth) {
		h.world(label + "打碎蜜罐", () -> {
			for (int cell = 0; cell < Dungeon.level.length(); cell++) {
				if (Dungeon.level.distance(cell, Dungeon.hero.pos) > 4 || !Dungeon.level.insideMap(cell)
						|| !Dungeon.level.passable[cell] || Dungeon.level.pit[cell]
						|| Dungeon.level.getTransition(cell) != null || Actor.findChar(cell) != null) continue;
				new Honeypot().shatter(null, cell);
				Bee bee = (Bee) Actor.findChar(cell);
				h.check(bee != null && bee.HP == bee.HT && bee.HT == (2 + depth) * 4 && bee.defenseSkill == 9 + depth,
						label + "的新蜜蜂按第 " + depth + " 层获得生命与防御");
				return;
			}
			h.require(false, "蜜罐附近存在空地");
		});
	}
}
