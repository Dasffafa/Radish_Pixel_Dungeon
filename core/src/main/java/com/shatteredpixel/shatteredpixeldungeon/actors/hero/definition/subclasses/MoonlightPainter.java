package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroEatFoodEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.ItemUseEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.ReadScrollEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HalfFood;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.utils.Random;

public class MoonlightPainter extends HeroSubClass {

	public MoonlightPainter() {
		super("PAINTER", HeroIcon.PAINTER);
	}

	@Override public Talent[] subclassT3() {
		return new Talent[]{ Talent.MASTERSTROKE, Talent.PAINTED_FEAST, Talent.INK_EROSION };
	}

	@Override public Talent[] subclassT4() {
		return new Talent[]{ Talent.PAPER_RECOVERY, Talent.INK_SPLASH };
	}

	@SubscribeEvent(event = ItemUseEvent.class)
	public static void onUse(ItemUseEvent event) {
		splash(event.getUser(), event.getItem());
	}

	@SubscribeEvent(event = ReadScrollEvent.class)
	public static void onRead(ReadScrollEvent event) {
		splash(event.getUser(), event.getScroll());
	}

	@SubscribeEvent(event = HeroEatFoodEvent.class)
	public static void onEat(HeroEatFoodEvent event) {
		Item food = event.getFoodSource();
		// 蜜糖治疗等药剂另有消耗事件。利用一餐会在首口结算后留下半份画作。
		if (food instanceof Plant.Seed || food instanceof Food && (food instanceof HalfFood
				|| !event.getHero().hasTalent(Talent.MEAL_UTILIZATION))) {
			splash(event.getHero(), food);
		}
	}

	private static void splash(Char user, Item item) {
		Hero hero = Dungeon.hero;
		if (hero == null || hero != user || item == null || !item.isPainting() || !hero.isAlive()
				|| !hero.hasSubClass(HeroSubClasses.PAINTER) || Dungeon.level == null) return;
		// 直觉猜对保留与嬗变失败退卷也会播放使用动画。升级卷轴则在动画后才出包。
		if ((item instanceof StoneOfIntuition || item instanceof ScrollOfTransmutation)
				&& hero.belongings.contains(item)) return;
		int rank = hero.pointsInTalent(Talent.INK_SPLASH);
		if (rank <= 0) return;
		Mob nearest = null;
		float distance = Float.POSITIVE_INFINITY;
		for (Mob enemy : Dungeon.level.mobs) {
			if (enemy.alignment != Char.Alignment.ENEMY || !enemy.isAlive()
					|| enemy.invisible > 0 || !Dungeon.level.heroFOV[enemy.pos]) continue;
			float d = Dungeon.level.trueDistance(hero.pos, enemy.pos);
			if (nearest == null || d < distance || d == distance && enemy.pos < nearest.pos) {
				nearest = enemy;
				distance = d;
			}
		}
		if (nearest != null) Buff.prolong(nearest, Blindness.class, rank);
	}

	private static int inkRank(Char target) {
		if (target.alignment != Char.Alignment.ENEMY || Dungeon.hero == null
				|| !Dungeon.hero.hasSubClass(HeroSubClasses.PAINTER)) return 0;
		return Dungeon.hero.pointsInTalent(Talent.INK_EROSION);
	}

	public static boolean keepsBurning(Char target) {
		return inkRank(target) >= 3;
	}

	public static void enterWater(Mob enemy) {
		if (enemy.inkTriggered || !enemy.isAlive()) return;
		int rank = inkRank(enemy);
		if (rank <= 0) return;
		enemy.inkTriggered = true;

		// 先延长旧状态，避免本次新施加的负面也被延长。
		if (rank >= 2) {
			for (Buff effect : enemy.buffs()) {
				if (effect.type == Buff.buffType.NEGATIVE) effect.extendDuration(2);
			}
		}
		switch (Random.Int(3)) {
			case 0: Buff.prolong(enemy, Blindness.class, 2f); break;
			case 1: Buff.prolong(enemy, Cripple.class, 2f); break;
			case 2: Buff.prolong(enemy, Paralysis.class, 2f); break;
		}
	}
}
