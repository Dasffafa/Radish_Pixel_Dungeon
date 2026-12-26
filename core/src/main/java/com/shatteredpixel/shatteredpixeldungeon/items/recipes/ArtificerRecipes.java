package com.shatteredpixel.shatteredpixeldungeon.items.recipes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionPack;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingChain;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class ArtificerRecipes {

	private ArtificerRecipes() {
	}

	private abstract static class Packing<T extends Item, P extends Item> extends Recipe {
		private final Class<T> type;

		Packing(Class<T> type) {
			this.type = type;
		}

		abstract P emptyPack();
		abstract void add(P pack, T unit);

		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (Dungeon.hero == null || !Dungeon.hero.hasSubClass(HeroSubClasses.ARTIFICER)
					|| ingredients.isEmpty() || ingredients.size() > 3) return false;
			for (int i = 0; i < ingredients.size(); i++) {
				Item item = ingredients.get(i);
				if (!type.isInstance(item) || !item.isIdentified() || item.quantity() < 1
						|| ingredients.indexOf(item) != i) return false;
			}
			return ingredients.size() > 1 || ingredients.get(0).quantity() >= 2;
		}

		// 炼金界面每格放一件。单独传入一叠时，才从同一叠取两到三件。
		private int perSlot(ArrayList<Item> ingredients) {
			return ingredients.size() == 1 ? Math.min(3, ingredients.get(0).quantity()) : 1;
		}

		@Override
		public int cost(ArrayList<Item> ingredients) {
			return ingredients.size() * perSlot(ingredients);
		}

		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			P pack = emptyPack();
			int amount = perSlot(ingredients);
			// 破坏球等物品的构造器会随机选取属性，预览不能消耗本局的随机数。
			Random.pushGenerator(0);
			try {
				for (Item item : ingredients) {
					Item stack = item.duplicate();
					if (stack == null) return null;
					for (int n = 0; n < amount; n++) {
						// 在副本上按背包规则拆分，只有这一叠的最后一件继承已有磨损。
						Item unit = stack.quantity() == 1 ? stack : stack.split(1);
						if (unit == null) return null;
						add(pack, type.cast(unit));
					}
				}
				return pack;
			} finally {
				Random.popGenerator();
			}
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Item pack = sampleOutput(ingredients);
			if (pack == null) return null;
			int amount = perSlot(ingredients);
			for (Item item : ingredients) {
				if (item.quantity() == amount) item.quantity(0);
				else item.split(amount);
			}
			return pack;
		}
	}

	public static class MissileCombine extends Packing<MissileWeapon, ThrowingChain> {
		public MissileCombine() {
			super(MissileWeapon.class);
		}

		@Override
		ThrowingChain emptyPack() {
			return new ThrowingChain();
		}

		@Override
		void add(ThrowingChain pack, MissileWeapon unit) {
			pack.add(unit);
		}
	}

	public static class PotionCombine extends Packing<Potion, PotionPack> {
		public PotionCombine() {
			super(Potion.class);
		}

		@Override
		PotionPack emptyPack() {
			return new PotionPack();
		}

		@Override
		void add(PotionPack pack, Potion unit) {
			pack.add(unit);
		}
	}
}
