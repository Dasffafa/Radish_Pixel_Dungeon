package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.SummoningBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerBeaconWaves implements Scenario {

	@Override
	public String describe() {
		return "折跃信标固定原位、三回合延迟、首批幸存者和读档后的单次增援";
	}

	private static ArrayList<Mob> allies() {
		ArrayList<Mob> result = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.isAlive() && mob.alignment == Char.Alignment.ALLY && EngineerRules.isMechanical(mob)
					&& mob.buff(ScrollOfSirensSong.Enthralled.class) != null) result.add(mob);
		}
		return result;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		KingsCrown crown = h.give(new KingsCrown());
		h.input("选择折跃信标", () -> crown.upgradeArmor(hero, hero.belongings.armor, new SummoningBeacon()));
		h.waitReady();
		ClassArmor armor = h.get(() -> (ClassArmor) hero.belongings.armor);
		int origin = h.heroPos();
		h.world("天网大军和突袭模式", () -> {
			hero.talents.get(3).put(Talent.SKYNET, 4);
			hero.talents.get(3).put(Talent.ASSAULT, 4);
			armor.charge = 100;
		});
		float before = h.get(Actor::now);
		h.useAndWait(armor, armor.defaultAction());
		h.check(h.get(() -> Math.abs(armor.charge - 35) < 1 && Actor.now() == before + 1),
				"信标消耗 65 点能量与一个回合");
		h.check(h.get(() -> allies().isEmpty()), "放置时不立即召唤");
		h.placeHero(origin + 5);
		h.rest(1);
		h.checkFatal(h.get(() -> allies().isEmpty()), "两回合尚无机械");
		h.saveAndReload();
		h.rest(1);
		h.checkFatal(h.get(() -> allies().size() >= 3 && allies().size() <= 4), "第三回合召来三至四台");
		h.check(h.get(() -> allies().stream().allMatch(m -> Dungeon.level.distance(origin, m.pos) <= 1)
				&& allies().stream().map(m -> m.pos).distinct().count() == allies().size()), "在原信标三乘三范围内分别落位");
		h.check(h.get(() -> allies().stream().allMatch(m -> m.buff(Adrenaline.class) != null
				&& Math.abs(m.buff(Adrenaline.class).cooldown() - 20) < 0.01f)), "首批全部获得二十回合激素涌动");
		h.world("第一批只留一名幸存者", () -> {
			ArrayList<Mob> first = allies();
			for (int n = 1; n < first.size(); n++) first.get(n).die(Dungeon.hero);
		});
		h.saveAndReload();
		h.rest(2);
		h.checkFatal(h.get(() -> allies().size() == 1), "读档及等待期间只要有幸存者就不补召");
		h.world("最后一名幸存者阵亡", () -> allies().get(0).die(Dungeon.hero));
		h.rest(1);
		h.checkFatal(h.get(() -> allies().size() >= 1 && allies().size() <= 3), "满级增援一到三台机械");
		h.check(h.get(() -> allies().stream().allMatch(m -> m.buff(Adrenaline.class) != null)),
				"增援也享受突袭模式");
		h.world("清除第二批", () -> {
			for (Mob mob : allies()) mob.die(Dungeon.hero);
		});
		h.saveAndReload();
		h.rest(4);
		h.check(h.get(() -> allies().isEmpty()), "没有第三批援军");
	}
}
