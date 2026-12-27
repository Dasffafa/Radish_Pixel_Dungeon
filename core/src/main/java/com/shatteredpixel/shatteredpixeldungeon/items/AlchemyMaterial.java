package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon.LimitedDrops;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.*;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Firebomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ShockBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.PhaseShift;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

public abstract class AlchemyMaterial extends Item {
	{
		stackable = true;
		bones = false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int value() {
		return 15 * quantity;
	}

	@Override
	public int energyVal() {
		return 3 * quantity;
	}

	@Override
	public String desc() {
		StringBuilder text = new StringBuilder(super.desc());
		for (Formula formula : FORMULAS) {
			if (formula.inputs[0] == getClass()) text.append("\n\n").append(formula.hint());
		}
		if (BOMBS.containsKey(getClass())) {
			int energy = new Bomb.EnhanceBomb().energyCost(new ArrayList<>(Arrays.asList(this, new Bomb())));
			text.append("\n\n").append(hint(Bomb.class, energy, BOMBS.get(getClass()), 1));
		}
		return text.toString();
	}

	public static class LifeDew extends AlchemyMaterial {
		{ image = ItemSpriteSheet.LIFE_DEW; }
	}

	public static class SoulThread extends AlchemyMaterial {
		{ image = ItemSpriteSheet.SOUL_THREAD; }
	}

	public static class ChargedCoil extends AlchemyMaterial {
		{ image = ItemSpriteSheet.CHARGED_COIL; }
	}

	public static class StoneMarrow extends AlchemyMaterial {
		{ image = ItemSpriteSheet.STONE_MARROW; }
	}

	public static class DragonBlood extends AlchemyMaterial {
		{ image = ItemSpriteSheet.DRAGON_BLOOD; }
	}

	public static class EmberHeart extends AlchemyMaterial {
		{ image = ItemSpriteSheet.EMBER_HEART; }
	}

	private enum Source {
		LIFE_DEW(LifeDew.class, LimitedDrops.MATERIAL_LIFE_DEW, 16, GiantWorm.class, Mayfly.class, WoodSpirit.class),
		SOUL_THREAD(SoulThread.class, LimitedDrops.MATERIAL_SOUL_THREAD, 10, Grudge.class, HellFiend.class),
		CHARGED_COIL(ChargedCoil.class, LimitedDrops.MATERIAL_CHARGED_COIL, 10, DM175.class, MD100.class),
		STONE_MARROW(StoneMarrow.class, LimitedDrops.MATERIAL_STONE_MARROW, 12, StoneSpirit.class, Gorgon.class),
		DRAGON_BLOOD(DragonBlood.class, LimitedDrops.MATERIAL_DRAGON_BLOOD, 8, Drake.class, Wyvern.class),
		EMBER_HEART(EmberHeart.class, LimitedDrops.MATERIAL_EMBER_HEART, 12, Phoenix.class, Deviloon.class, FireCrystalFlower.class);

		final Class<? extends AlchemyMaterial> item;
		final LimitedDrops limit;
		final int odds;
		final Class<?>[] monsters;

		Source(Class<? extends AlchemyMaterial> item, LimitedDrops limit, int odds, Class<?>... monsters) {
			this.item = item;
			this.limit = limit;
			this.odds = odds;
			this.monsters = monsters;
		}
	}

	private static final HashMap<Class<?>, Source> SOURCES = new HashMap<>();
	static {
		for (Source source : Source.values()) {
			for (Class<?> monster : source.monsters) SOURCES.put(monster, source);
		}
	}

	public static boolean hasSource(Mob mob) {
		return SOURCES.containsKey(mob.getClass());
	}

	// 每只自然生成的怪物单独掷一次。使用独立的随机序列，不挪动原掉落和财富之戒的掷骰。
	public static void drop(Mob mob) {
		Source source = SOURCES.get(mob.getClass());
		if (source == null || source.limit.dropped() || mob.alignment != Mob.Alignment.ENEMY) return;
		java.util.Random roll = new java.util.Random(Dungeon.seed ^ (0x9E3779B97F4A7C15L * mob.id()));
		if (roll.nextInt(source.odds) == 0) {
			source.limit.drop();
			Dungeon.level.drop(Reflection.newInstance(source.item), mob.pos).sprite.drop();
		}
	}

	private static String hint(Class<?> other, int energy, Class<?> result, int amount) {
		String product = Messages.get(result, "name");
		if (amount > 1) product += " ×" + amount;
		return Messages.get(AlchemyMaterial.class, "recipe", Messages.get(other, "name"), energy, product);
	}

	// 和普通炸弹共用强化规则，单列材料以免改变引爆器随机生成炸弹的权重。
	public static final LinkedHashMap<Class<? extends AlchemyMaterial>, Class<? extends Bomb>> BOMBS = new LinkedHashMap<>();
	static {
		BOMBS.put(LifeDew.class, RegrowthBomb.class);
		BOMBS.put(ChargedCoil.class, ShockBomb.class);
		BOMBS.put(DragonBlood.class, Firebomb.class);
	}

	public static final List<Formula> FORMULAS = Collections.unmodifiableList(Arrays.asList(
			new Formula(3, LifeDew.class, PotionOfHealing.class, 2, PotionOfShielding.class, 1),
			new Formula(3, SoulThread.class, PotionOfMindVision.class, 2, PotionOfMagicalSight.class, 1),
			new Formula(8, SoulThread.class, ScrollOfTeleportation.class, 6, PhaseShift.class, 6),
			new Formula(7, ChargedCoil.class, PotionOfParalyticGas.class, 6, ShockingBrew.class, 1),
			new Formula(3, StoneMarrow.class, PotionOfParalyticGas.class, 2, PotionOfEarthenArmor.class, 1),
			new Formula(1, StoneMarrow.class, ThrowingStone.class, 4, StoneOfBlast.class, 1),
			new Formula(7, DragonBlood.class, PotionOfLiquidFlame.class, 8, ElixirOfDragonsBlood.class, 1),
			new Formula(7, EmberHeart.class, PotionOfLiquidFlame.class, 6, InfernalBrew.class, 1),
			new Formula(7, EmberHeart.class, PotionOfFrost.class, 8, AquaBrew.class, 8)
	));

	public static final class Formula extends Recipe.SimpleRecipe {
		public final int guidePage;

		private Formula(int page, Class<? extends AlchemyMaterial> material, Class<? extends Item> other,
						int energy, Class<? extends Item> result, int amount) {
			guidePage = page;
			inputs = new Class[]{material, other};
			inQuantity = new int[]{1, 1};
			cost = energy;
			output = result;
			outQuantity = amount;
		}

		private String hint() {
			return AlchemyMaterial.hint(inputs[1], energyCost(null), output, outQuantity);
		}
	}
}
