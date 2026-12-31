package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonPhase implements Scenario {
	public String describe() { return "破鳞预警、五格震退、面板增益、连续破鳞和退场"; }

	private static CaveDragon dragon() { return find(CaveDragon.class); }
	private static int[] rocks() { return Reflect.get(dragon(), "points"); }

	private static void checkArea(H h, int count) {
		CaveDragon d = dragon();
		int[] area = Reflect.get(d, "area");
		boolean[] visible = new boolean[Dungeon.level.length()];
		Dungeon.level.updateFieldOfView(d, visible);
		h.require(pending(d).equals("PHASE") && rocks().length == count
				&& area.length == count + 25 && Arrays.stream(area).distinct().count() == area.length,
				"震退和落石预警不重叠，预计 " + count + "，实测 " + rocks().length);
		h.check(Arrays.stream(rocks()).allMatch(c -> visible[c] && Dungeon.level.distance(c, d.pos) > 2),
				"只在巨龙视野内震落岩石");
		h.check(d.description().contains(Messages.get(d, "warn_phase")) && !d.description().contains(Messages.get(d, "exposed")),
				"不可打断的专用提示，不出现普通石雨的易伤");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONSKL");
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		h.setHeroHP(1000, 1000);
		h.detach(Dungeon.hero, Regeneration.class);
		int c = h.get(() -> dragon().pos);
		int w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(c % w - 6, c / w - 6, c % w + 6, c / w + 6, Terrain.EMPTY);
		move(h, c+1);
		h.world("从苏醒转为破鳞", () -> {
			Dungeon.hero.belongings.armor = null;
			for (Mob mob : Dungeon.level.mobs) if (mob instanceof DragonCore) Reflect.set(mob, "delay", 60);
			CaveDragon d = dragon();
			d.HP = 300;
			hit(d, 1);
			checkArea(h, 30);
			h.check(d.isImmune(Paralysis.class) && d.properties().contains(Char.Property.IMMOVABLE), "免疫麻痹和击退");
			for (int n = 2; n <= 8; n += 2) {
				String bonus = Messages.get(DragonCore.class, "power_" + n);
				h.check(d.description().contains(bonus) && find(DragonCore.class).description().contains(bonus),
						"巨龙与龙核同步显示加成 " + n);
			}
			GameScene.show(new WndInfoMob(d));
		});
		h.frames(5);
		h.screenshot("phase-info");
		h.closeWindows();
		int[] first = h.get(() -> rocks().clone());
		h.world("伤痛难愈限制每颗龙核的回复", () -> {
			Dungeon.challenges |= Challenges.DAMAGE_NO;
			h.check(dragon().description().contains(Messages.get(CaveDragon.class, "cores", 8, 8))
					&& find(DragonCore.class).description().contains(Messages.get(DragonCore.class, "healing", 8, 8)),
					"巨龙与龙核同时显示每回合回复八点生命");
		});
		advance(h, 1);
		h.saveAndReload();
		h.world("读档不重新选点", () -> {
			h.check(Arrays.equals(first, rocks()) && marks() > 0 && dragon().cores() == 8, "恢复原标记，未提前召唤");
			checkArea(h, 30);
			h.check(dragon().HP == 307, "伤痛难愈下由 299 回到 307，实测 " + dragon().HP);
		});
		h.frames(45);
		h.screenshot("phase-warning");
		advance(h, 1);
		h.require(h.get(() -> Dungeon.hero.HP == 1000 && Dungeon.hero.pos == c+1 && marks() > 0), "震退前完整保留两次操作");
		h.check(h.get(() -> dragon().HP == 315), "重载后八核仍只回复八点");
		advance(h, 1);
		h.world("空旷地上的震退", () -> {
			int damage = 1000 - Dungeon.hero.HP;
			h.check(Dungeon.hero.pos == c+6 && Dungeon.level.passable[c+6] && Dungeon.level.findMob(c+6) == null,
					"无障碍时震退五格，落点未被新龙核和岩石占用，实际 " + (Dungeon.hero.pos-c));
			h.check(damage >= 15 && damage <= 30 && Dungeon.hero.buff(Paralysis.class) == null,
					"中心只承受一次震退，不受外围落石和麻痹，实测 " + damage);
			h.check(dragon().cores() == 10 && dragon().properties.contains(Char.Property.ACIDIC) && marks() == 0,
					"震退同时补两核、获得酸属性并撤销预警");
		});
		h.screenshot("phase-push");
		h.fillTerrain(c % w - 6, c / w - 6, c % w + 6, c / w + 6, Terrain.EMPTY);
		h.world("再次破鳞，随后继续跨过最后一个阈值", () -> {
			CaveDragon d = dragon();
			d.HP = 200;
			hit(d, 1);
			checkArea(h, 40);
			int[] previous = rocks().clone();
			d.HP = 100;
			hit(d, 1);
			checkArea(h, 50);
			h.check(Arrays.equals(previous, Arrays.copyOf(rocks(), 40)), "连续破鳞保留已预告的四十处落石");
			h.require(d.cores() == 10, "超过八核，未结算的破鳞不提前补核");
			d.HP = 1;
			hit(d, 1);
			h.check(Badges.filterReplacedBadges(false).contains(Badges.Badge.DRAGON_CORES)
					&& !Badges.isUnlocked(Badges.Badge.DRAGON_CORES), "十核满足条件，固定种子只记本局");
		});
		h.frames(12);
		h.check(h.get(() -> marks() == 0 && !Dungeon.level.locked
				&& Dungeon.level.mobs.stream().noneMatch(m -> m instanceof DragonCore || m instanceof CaveDragon)),
				"蓄力期间击败巨龙会清空预警和龙核");
	}
}
