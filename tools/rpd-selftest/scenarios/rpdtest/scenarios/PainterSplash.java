package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HalfFood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.Arena.c;
import static rpdtest.scenarios.PainterDrawing.*;

public class PainterSplash implements Scenario {
	public String describe() { return "喝药、读卷、符石、种子与两顿画饼泼墨，首次入水仍可侵蚀"; }

	private boolean blind(Char target) {
		return target.buff(Blindness.class) != null;
	}

	private void reset(H h) {
		h.world("清除失明", () -> Dungeon.level.mobs.forEach(m -> Buff.detach(m, Blindness.class)));
	}

	private WndBag.ItemSelector read(H h, Item scroll) {
		h.use(scroll, Scroll.AC_READ);
		h.frames(3);
		WndBag window = h.findWindow(WndBag.class);
		h.require(window != null, "读画出的鉴定卷轴进入选择");
		return h.get(() -> Reflect.get(window, "selector"));
	}

	public void run(H h) {
		PainterImp.begin(h);
		Hero hero = h.get(() -> Dungeon.hero);
		MagicPaper supply = paper(h, 56);
		PotionOfHealing potion = h.give(new PotionOfHealing());
		h.give(new PotionOfHealing());
		ScrollOfIdentify scroll = h.give(new ScrollOfIdentify());
		StoneOfAggression stone = h.give(new StoneOfAggression());
		Sungrass.Seed seed = h.give(new Sungrass.Seed());
		Rat diagonal = Arena.dummy(h, c(12, 12));
		Rat nearest = Arena.dummy(h, c(12, 10));
		Rat ally = Arena.dummy(h, c(9, 10));
		Rat hidden = Arena.dummy(h, c(11, 10));
		h.world("隐身与友军", () -> {
			ally.alignment = Char.Alignment.ALLY;
			Buff.prolong(hidden, Invisibility.class, 100f);
			hero.talents.get(2).put(Talent.INK_EROSION, 2);
		});
		h.useAndWait(potion, Potion.AC_DRINK);
		h.check(h.get(() -> !blind(nearest) && !blind(diagonal)), "原件喝掉不触发泼墨");
		draw(h, supply, potion);
		h.check(h.get(() -> !blind(nearest)), "绘画本身不泼墨");
		h.useAndWait(h.get(PainterDrawing::painting), Potion.AC_DRINK);
		h.check(h.get(() -> blind(nearest) && !blind(diagonal) && !blind(ally) && !blind(hidden)
				&& !nearest.inkTriggered), "只击中直线距离最近的可见敌人，不抢入水次数");
		h.setTerrain(c(12, 9), Terrain.WATER);
		h.world("失明时首次入水", () -> {
			Blindness ink = nearest.buff(Blindness.class);
			h.require(ink != null, "泼墨仍在");
			float before = ink.cooldown();
			nearest.move(c(12, 9), true);
			h.check(nearest.inkTriggered && ink.cooldown() == before + 2,
					"墨滴侵蚀 +2 可再延长失明两回合，入水前剩余 " + before);
		});
		reset(h);
		draw(h, supply, scroll);
		Item picture = h.get(PainterDrawing::painting);
		select(h, read(h, picture), null);
		h.check(h.get(() -> painting() == picture && !blind(nearest)), "取消读卷时画作仍在，没有泼墨");
		LeatherArmor armor = new LeatherArmor();
		h.world("未鉴定护甲", () -> h.require(armor.collect() && !armor.isIdentified(), "取得未鉴定护甲"));
		select(h, read(h, picture), armor);
		h.waitReady();
		h.check(h.get(() -> armor.isIdentified() && painting() == null && blind(nearest)), "确认鉴定才泼墨");
		reset(h);
		draw(h, supply, stone);
		Item projectile = h.get(PainterDrawing::painting);
		h.throwAt(projectile, c(10, 8));
		h.waitReady();
		h.check(h.get(() -> painting() == projectile && !blind(nearest)), "敌意符石投空收回，不泼墨");
		h.throwAt(projectile, diagonal.pos);
		h.waitReady();
		h.check(h.get(() -> painting() == null && blind(nearest) && !blind(diagonal)), "命中后只泼最近敌人，不随投掷目标");
		reset(h);
		draw(h, supply, seed);
		h.throwAt(h.get(PainterDrawing::painting), c(10, 8));
		h.waitReady();
		h.check(h.get(() -> painting() == null && blind(nearest)), "画出的种子成功落地后泼墨");
		reset(h);
		h.world("分两次进食", () -> hero.talents.get(1).put(Talent.MEAL_UTILIZATION, 2));
		h.use(supply, MagicPaper.AC_RATION);
		h.useAndWait(h.get(PainterDrawing::painting), Food.AC_EAT);
		h.check(h.get(() -> painting() instanceof HalfFood && !blind(nearest)), "第一顿吃完还剩半份，不泼墨");
		h.saveAndReload();
		Item left = h.get(PainterDrawing::painting);
		Rat enemy = h.get(() -> (Rat) Actor.findChar(c(12, 9)));
		h.require(h.get(() -> Actor.findChar(c(9, 10)).alignment == Char.Alignment.ALLY
				&& Actor.findChar(c(11, 10)).invisible > 0), "重载保留友军和真实隐身状态");
		h.world("读档后尝试洗掉半份", () -> {
			int count = Dungeon.hero.belongings.getItem(MagicPaper.class).quantity();
			left.execute(Dungeon.hero, MagicPaper.AC_ERASE);
			h.check(!left.actions(Dungeon.hero).contains(MagicPaper.AC_ERASE) && left == painting()
					&& Dungeon.hero.belongings.getItem(MagicPaper.class).quantity() == count && !blind(enemy),
					"剩下的半份不能洗稿，直接调用也不返纸、不泼墨");
		});
		h.useAndWait(left, Food.AC_EAT);
		h.check(h.get(() -> painting() == null && blind(enemy)), "第二顿用完画作才泼墨");
	}
}
