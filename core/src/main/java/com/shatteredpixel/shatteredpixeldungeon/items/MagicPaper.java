package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSpell;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamagePipeline;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HalfFood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.MagicPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.Brew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.Elixir;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.InventoryStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfDisarming;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;

import java.util.ArrayList;

public class MagicPaper extends Item {

	public static final String AC_PAINT = "PAINT";
	public static final String AC_RATION = "RATION";
	public static final String AC_ERASE = "ERASE";

	{
		image = ItemSpriteSheet.MAGIC_PAPER;
		defaultAction = AC_PAINT;
		stackable = true;
	}

	@Override public boolean isIdentified() { return true; }
	@Override public boolean isUpgradable() { return false; }

	public static void dropOnKill(Hero hero, Char enemy, Object cause) {
		if (!hero.hasSubClass(HeroSubClasses.PAINTER) || !killedBy(hero, cause)) return;
		Hunger hunger = hero.buff(Hunger.class);
		boolean extra = hero.pointsInTalent(Talent.PAINTED_FEAST) >= 2 && hunger != null && hunger.isHungry();
		Dungeon.level.drop(new MagicPaper().quantity(extra ? 2 : 1), enemy.pos).sprite.drop();
	}

	private static boolean killedBy(Hero hero, Object cause) {
		Char attacker = DamagePipeline.activeAttacker(cause);
		if (attacker != null) return attacker == hero;
		return cause instanceof Weapon || cause instanceof Weapon.Enchantment
				|| cause instanceof Wand || cause instanceof DiceMageSpell;
	}

	private static int cost(Hero hero) {
		return hero != null && hero.pointsInTalent(Talent.MASTERSTROKE) >= 3 ? 8 : 10;
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", cost(Dungeon.hero));
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (hero.hasSubClass(HeroSubClasses.PAINTER)) {
			actions.add(AC_PAINT);
			if (hero.pointsInTalent(Talent.PAINTED_FEAST) >= 3) actions.add(AC_RATION);
		}
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_RATION.equals(action)) {
			paint(hero, null);
		} else if (AC_PAINT.equals(action) && ready(hero)) {
			for (Item item : hero.belongings.backpack) {
				if (canPaint(hero, item)) {
					chooseSource(hero);
					return;
				}
			}
			GLog.w(Messages.get(this, "no_source"));
		}
	}

	private void chooseSource(Hero hero) {
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override public String textPrompt() {
				return Messages.get(MagicPaper.class, "prompt", cost(hero));
			}

			@Override public boolean itemSelectable(Item item) {
				return canPaint(hero, item);
			}

			@Override public void onSelect(Item item) {
				if (item != null) paint(hero, item);
			}
		});
	}

	static int recoverable(Hero hero, Item item) {
		if (hero == null || !item.isPainting() || !hero.hasSubClass(HeroSubClasses.PAINTER)) return 0;
		// 直接临摹半份食物仍是新画，吃过一半的画作则不能再换纸。
		if (item instanceof HalfFood && ((HalfFood) item).original().isPainting()) return 0;
		if (item instanceof StoneOfIntuition && ((StoneOfIntuition) item).preservedPainting()) return 0;
		return hero.pointsInTalent(Talent.PAPER_RECOVERY);
	}

	static void erase(Hero hero, Item item) {
		int sheets = recoverable(hero, item);
		if (sheets <= 0 || !hero.belongings.backpack.contains(item)) return;

		item.detachAll(hero.belongings.backpack);
		Item paper = new MagicPaper().quantity(sheets);
		if (!paper.collect(hero.belongings.backpack)) {
			Dungeon.level.drop(paper, hero.pos).sprite.drop();
		}
		updateQuickslot();
		GLog.p(Messages.get(MagicPaper.class, "erased", sheets));
		hero.busy();
		hero.spend(1f);
		hero.sprite.operate(hero.pos);
	}

	static boolean hasPainting(Hero hero, Item except) {
		for (Item item : hero.belongings.backpack) {
			if (item != except && item.isPainting()) return true;
		}
		return false;
	}

	static boolean canThrowPainting(Item item) {
		return item instanceof Potion || item instanceof Plant.Seed || item instanceof StoneOfDisarming
				|| item instanceof Runestone && !(item instanceof InventoryStone)
				|| item instanceof Blandfruit && ((Blandfruit) item).canShatter();
	}

	private boolean ready(Hero hero) {
		if (!hero.hasSubClass(HeroSubClasses.PAINTER) || !hero.belongings.contains(this)) return false;
		if (hasPainting(hero, null)) {
			GLog.w(Messages.get(this, "occupied"));
			return false;
		}
		if (quantity < cost(hero)) {
			GLog.w(Messages.get(this, "missing", cost(hero) - quantity));
			return false;
		}
		return true;
	}

	private static String kind(Item item) {
		if (item instanceof HalfFood) item = ((HalfFood) item).original();
		String kind = item.getClass().getName();
		if (item instanceof Blandfruit && ((Blandfruit) item).potionAttrib != null) {
			return kind + ":" + ((Blandfruit) item).potionAttrib.getClass().getName();
		}
		if (item instanceof MagicPotion) return kind + ":" + ((MagicPotion) item).tier();
		return kind;
	}

	private static boolean canPaint(Hero hero, Item item) {
		if (item == null || item.isPainting() || item.quantity() <= 0 || item instanceof Blueprint
				|| !hero.belongings.contains(item)) return false;
		if (item instanceof MagicPotion && !hero.hasSubClass(HeroSubClasses.DICE_MAGE)) return false;
		int skill = hero.pointsInTalent(Talent.MASTERSTROKE);
		if (skill < 2 && (item instanceof Brew || item instanceof Elixir)) return false;
		if (skill < 1 && (item instanceof ExoticScroll || item instanceof ExoticPotion)) return false;
		if (item.getClass() == Food.class && hero.pointsInTalent(Talent.PAINTED_FEAST) >= 3) return true;
		return (item instanceof Potion || item instanceof MagicPotion || item instanceof Scroll
				|| item instanceof Plant.Seed || item instanceof Runestone || item instanceof Food)
				&& !hero.paintedItems.contains(kind(item));
	}

	private void paint(Hero hero, Item source) {
		if (!ready(hero)) return;
		Item copy;
		if (source == null) {
			if (hero.pointsInTalent(Talent.PAINTED_FEAST) < 3) return;
			copy = new Food();
		} else {
			if (!canPaint(hero, source)) return;
			copy = source.duplicate();
			if (copy == null) return;
		}
		copy.quantity(1);
		copy.painted = true;
		copy.bones = false;

		// 最后一叠纸腾出的格子也能用来放画作。收纳失败时不消耗纸或绘画次数。
		int price = cost(hero);
		boolean last = quantity == price;
		if (last) detachAll(hero.belongings.backpack);
		if (!copy.collect(hero.belongings.backpack)) {
			if (last && !collect(hero.belongings.backpack)) Dungeon.level.drop(this, hero.pos).sprite.drop();
			GLog.w(Messages.get(this, "full"));
			return;
		}
		if (!last) quantity -= price;
		hero.paintedItems.add(kind(copy));
		updateQuickslot();
		GLog.p(Messages.get(this, "painted", copy.name()));
	}
}
