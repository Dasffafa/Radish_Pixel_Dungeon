package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBoar;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidSunflower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidVines;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidWolf;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDruidSkills;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTalent;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

import static rpdtest.scenarios.Arena.c;

public class DruidImp implements Scenario {
	public String describe() { return "恶魔之力·德鲁伊召回动物、施法护盾与存读"; }

	private RedButton open(H h) {
		h.input("打开自然法术书", () -> Dungeon.hero.buff(Druid.DruidEnergy.class).doAction());
		WndDruidSkills book = h.findWindow(WndDruidSkills.class);
		for (Object child : Reflect.<List<?>>get(book, "members")) {
			if (child instanceof RedButton) return (RedButton) child;
		}
		return null;
	}

	private void click(H h, RedButton recall, String method) {
		h.input(method, () -> Reflect.call(recall, method, new Class<?>[0]));
		h.frames(4);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.world("德鲁伊获得恶魔之力", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DRUID;
			hero.lvl = 30;
			hero.powerOfImp = true;
			Talent.initSubclassTalents(hero);
			Talent.initT4Talents(hero);
			Druid.gainEnergy(hero, 0);
			h.check(hero.talentPointsAvailable(4) == 12 && hero.talents.get(3).size() == 4
					&& hero.talents.get(3).containsKey(Talent.REGROUP)
					&& hero.talents.get(3).containsKey(Talent.GUARDING_ROOTS), "两项专属不再与女猎手通用天赋重复");
		});
		h.check(open(h) == null, "未点归队时不增加按钮");
		h.closeWindows();
		h.world("点满归队", () -> Dungeon.hero.talents.get(3).put(Talent.REGROUP, 4));
		float before = h.now();
		RedButton recall = open(h);
		h.require(recall != null, "有归队时法术书增加按钮");
		h.screenshot("book");
		click(h, recall, "onLongClick");
		h.check(h.findWindow(WndInfoTalent.class) != null, "长按只打开归队说明");
		h.closeWindows();
		click(h, open(h), "onClick");
		h.check(h.now() == before && h.get(() -> Dungeon.hero.buff(Talent.RegroupCooldown.class) == null),
				"没有可召回的动物不耗时、不冷却");
		DruidBear bear = h.spawn(new DruidBear(), c(4, 10));
		DruidWolf wolf = h.spawn(new DruidWolf(), c(13, 10));
		DruidBoar boar = h.spawn(new DruidBoar(), c(10, 9));
		DruidSunflower flower = h.spawn(new DruidSunflower(), c(12, 12));
		Arena.dummy(h, c(9, 9));
		h.world("动物保持受伤和护盾", () -> {
			for (Mob m : new Mob[]{bear, wolf, boar, flower}) {
				m.state = m.PASSIVE;
				m.HT = m.HP = 100;
			}
			bear.HP = 33;
			Buff.affect(bear, Barrier.class).setShield(6);
		});
		for (int d : PathFinder.NEIGHBOURS8) {
			int pos = c(10, 10) + d;
			if (h.get(() -> Actor.findChar(pos) == null)) h.setTerrain(pos, Terrain.WALL);
		}
		click(h, open(h), "onClick");
		h.check(h.now() == before && h.get(() -> Dungeon.hero.buff(Talent.RegroupCooldown.class) == null),
				"四周堵死不耗时、不冷却");
		h.setTerrain(c(9, 10), Terrain.EMPTY);
		click(h, open(h), "onClick");
		h.waitReady();
		h.check(h.now() == before + 1 && h.get(() -> Druid.energy(Dungeon.hero) == 0), "召回消耗一回合，无需能量");
		h.check(h.get(() -> Actor.findChar(c(9, 10)) == bear && bear.HP == 33 && bear.shielding() == 6),
				"一个空位优先给远处的熊，保留原来的生命和护盾");
		h.check(h.get(() -> wolf.pos == c(13, 10) && boar.pos == c(10, 9) && flower.pos == c(12, 12)),
				"已在身边的、无处落脚的和植物均不移动");
		recall = open(h);
		h.screenshot("cooldown");
		click(h, recall, "onClick");
		h.check(h.findWindow(WndInfoTalent.class) != null && h.now() == before + 1, "冷却中的按钮只能查看说明");
		h.closeWindows();
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.buff(Talent.RegroupCooldown.class).cooldown() == 9
				&& Actor.findChar(c(9, 10)) instanceof DruidBear), "存读保留九回合冷却和新位置");
		h.rest(8);
		h.input("经过半回合", () -> Dungeon.hero.spendAndNext(0.5f));
		h.waitReady();
		h.check(h.get(() -> {
			Talent.RegroupCooldown cd = Dungeon.hero.buff(Talent.RegroupCooldown.class);
			return cd != null && cd.cooldown() == 0.5f && "1".equals(cd.iconTextDisplay());
		}), "尚余半回合，按钮和图标不提前显示0");
		h.input("再经过半回合", () -> Dungeon.hero.spendAndNext(0.5f));
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.buff(Talent.RegroupCooldown.class) == null), "第十回合准时可用");
		for (int d : PathFinder.NEIGHBOURS8) h.setTerrain(c(10, 10) + d, Terrain.EMPTY);
		h.world("再次召回多个动物", () -> {
			Hero hero = Dungeon.hero;
			Mob w = (Mob) Actor.findChar(c(13, 10));
			Mob b = (Mob) Actor.findChar(c(9, 10));
			Mob s = (Mob) Actor.findChar(c(12, 12));
			b.move(c(5, 10), false);
			b.sprite.place(b.pos);
			hero.talents.get(3).put(Talent.REGROUP, 1);
			h.check(Druid.regroup(hero) && hero.distance(w) == 1 && hero.distance(b) == 1 && w.pos != b.pos
					&& hero.buff(Talent.RegroupCooldown.class).cooldown() == 36, "同时唤回熊与狼，一级冷却36回合");
			Buff.detach(b, Barrier.class);
			Dungeon.observe();
			b.HP = 30;
			b.HT = 100;
			s.HP = 2;
			s.HT = 4;
			hero.talents.get(3).put(Talent.GUARDING_ROOTS, 3);
			hero.talents.get(2).put(Talent.ELEMENTAL_MASTERY, 3);
			h.check(!Druid.castThundercloud(hero, c(12, 10)) && b.shielding() == 0, "施放失败不给护盾");
			hero.talents.get(2).put(Talent.ANIMAL_COMPANION, 3);
			Druid.gainEnergy(hero, 16);
			h.check(Druid.summonBoar(hero) && b.shielding() == 0, "重新召唤动物不触发护根");
			Druid.gainEnergy(hero, 40);
			h.check(Druid.castThundercloud(hero, c(12, 10)) && b.shielding() == 6 && s.shielding() == 0,
					"按生命比例选择三成血的熊，强化雷云仍只给6点");
			hero.talents.get(3).put(Talent.GUARDING_ROOTS, 1);
			h.check(Druid.castEnchantArrow(hero) && b.shielding() == 6, "较低护盾不会覆盖已有护盾");
			s.HP = 1;
			h.check(Druid.castFirestorm(hero, c(13, 10)) && s.shielding() == 2, "剩余比例更低的太阳花获得护盾");
			hero.talents.get(3).put(Talent.GUARDING_ROOTS, 4);
			Druid.gainEnergy(hero, 40);
			h.check(Druid.castCataclysm(hero, c(13, 10)) && s.shielding() == 8, "再次施法取较大值，不累加");
			Buff.detach(s, Barrier.class);
			Buff.detach(b, Barrier.class);
		});
		h.rest(1);
		h.check(h.get(() -> {
			for (Mob m : Dungeon.level.mobs) if (m.shielding() > 0) return false;
			return true;
		}), "持续法术后续回合不重复给盾");
		DruidVines vines = h.spawn(new DruidVines(), c(10, 13));
		h.world("不选视野外的伙伴", () -> {
			Hero hero = Dungeon.hero;
			vines.HP = 1;
			vines.HT = 40;
			Dungeon.observe();
			Dungeon.level.heroFOV[vines.pos] = false;
			Druid.gainEnergy(hero, 10);
			h.check(Druid.castEnchantArrow(hero) && vines.shielding() == 0, "视野外的藤蔓不参与选择");
			Dungeon.observe();
			hero.talents.get(3).put(Talent.GUARDING_ROOTS, 2);
			h.check(Druid.castEnchantArrow(hero) && vines.shielding() == 4, "视野内的藤蔓可获得护盾");
		});
	}
}
