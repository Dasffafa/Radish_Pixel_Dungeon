package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.SummoningBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DM175;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerBeacon implements Scenario {
	@Override
	public String describe() {
		return "折跃信标在密室、窄道、开阔地按空位召唤，验证满级天网大军与突袭模式";
	}

	private static int allies() {
		return (int) Dungeon.level.mobs.stream().filter(m -> m.buff(ScrollOfSirensSong.Enthralled.class) != null)
				.map(m -> m.pos).distinct().count();
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		KingsCrown crown = h.give(new KingsCrown());
		h.input("选择折跃信标", () -> crown.upgradeArmor(hero, hero.belongings.armor, new SummoningBeacon()));
		h.waitReady();
		ClassArmor armor = h.get(() -> (ClassArmor) hero.belongings.armor);
		int pos = h.heroPos();
		h.world("封闭周围所有地块", () -> {
			hero.talents.get(3).put(Talent.SKYNET, 4);
			hero.talents.get(3).put(Talent.ASSAULT, 4);
			armor.charge = 100;
			for (int offset : PathFinder.NEIGHBOURS8) Level.set(pos + offset, Terrain.WALL);
			Level.set(pos + 2, Terrain.WALL);
		});
		h.useAndWait(armor, armor.defaultAction());
		h.rest(2);
		h.check(h.get(() -> allies() == 0), "不会在密室墙内生成机械");
		h.setTerrain(pos + 1, Terrain.EMPTY);
		h.world("恢复信标能量", () -> armor.charge = 100);
		h.checkFatal(h.get(() -> !Dungeon.level.openSpace[pos + 1]), "窄道只能容纳小型机械");
		h.useAndWait(armor, armor.defaultAction());
		h.rest(1);
		Rat blocker = Arena.dummy(h, pos + 1);
		h.rest(1);
		h.check(h.get(() -> allies() == 0 && Dungeon.level.findMob(pos + 1) == blocker
				&& hero.buff(SummoningBeacon.Beacon.class) == null), "倒计时中途被占位时不叠放机械");
		h.world("让出窄道", () -> {
			blocker.destroy();
			blocker.sprite.killAndErase();
			armor.charge = 100;
		});
		h.useAndWait(armor, armor.defaultAction());
		h.rest(2);
		h.check(h.get(() -> allies() == 1 && (Dungeon.level.findMob(pos + 1) instanceof DM100
				|| Dungeon.level.findMob(pos + 1) instanceof DM175)
				&& Dungeon.level.findMob(pos + 1).buff(Adrenaline.class) != null), "单个狭窄空位只生成一台带激素涌动的小型机械");
		h.world("恢复开阔地", () -> {
			for (int offset : PathFinder.NEIGHBOURS8) Level.set(pos + offset, Terrain.EMPTY);
			Level.set(pos + 2, Terrain.EMPTY);
			armor.charge = 100;
		});
		h.useAndWait(armor, armor.defaultAction());
		h.rest(2);
		int count = h.get(EngineerBeacon::allies);
		h.check(count >= 4 && count <= 5, "满级天网大军在开阔地新增三到四台机械");
		h.saveAndReload();
		h.check(h.get(() -> allies() == count), "读档后机械数量与沉沦归属不变");
	}
}
