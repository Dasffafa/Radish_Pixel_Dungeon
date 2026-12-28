package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BoundSoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoilShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FirmFooting;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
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
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DragonScaleTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

public abstract class AlchemyMaterial extends Item {

	public static final String AC_USE = "USE";
	protected boolean targetsEnemy;

	{
		stackable = true;
		bones = false;
		defaultAction = AC_USE;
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
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		usesTargeting = false;
		if (!executeItemAction(hero, action) || !AC_USE.equals(action)
				|| !hero.belongings.contains(this) || quantity() <= 0) return;
		if (!targetsEnemy) {
			use(hero, hero);
			return;
		}
		usesTargeting = true;
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null || hero != Dungeon.hero || !hero.isAlive()
						|| !hero.belongings.contains(AlchemyMaterial.this)) return;
				Char enemy = Actor.findChar(cell);
				if (!(enemy instanceof Mob) || enemy.alignment != Char.Alignment.ENEMY || !enemy.isActive()
						|| !Dungeon.level.heroFOV[cell] || enemy.invisible > 0 || targetingPos(hero, cell) != cell
						|| enemy.isInvulnerable(AlchemyMaterial.this.getClass())) {
					GLog.w(Messages.get(AlchemyMaterial.class, "no_enemy"));
					return;
				}
				use(hero, enemy);
			}

			@Override
			public String prompt() {
				return Messages.get(AlchemyMaterial.class, "prompt");
			}
		});
	}

	protected abstract boolean apply(Hero hero, Char target);

	private void use(Hero hero, Char target) {
		if (!apply(hero, target)) {
			GLog.w(Messages.get(this, "no_effect"));
			return;
		}
		consumeOne(hero);
		Catalog.countUse(getClass());
		if (target != hero) Invisibility.dispel();
		hero.sprite.operate(target.pos);
		hero.spendAndNext(Actor.TICK);
	}

	public static class LifeDew extends AlchemyMaterial {
		{ image = ItemSpriteSheet.LIFE_DEW; }

		@Override
		public String desc() {
			boolean limited = Dungeon.hero != null && Challenges.limitsHealing(Dungeon.hero);
			return super.desc() + "\n\n" + Messages.get(this, limited ? "limited" : "healing");
		}

		@Override
		protected boolean apply(Hero hero, Char target) {
			boolean bleeding = hero.buff(Bleeding.class) != null;
			if (bleeding) Buff.detach(hero, Bleeding.class);
			int amount = bleeding ? 6 : 2;
			return hero.heal(Challenges.limitsHealing(hero) ? 1 : amount) > 0 || bleeding;
		}
	}

	public static class SoulThread extends AlchemyMaterial {
		{ image = ItemSpriteSheet.SOUL_THREAD; targetsEnemy = true; }

		@Override
		protected boolean apply(Hero hero, Char target) {
			Buff.prolong(target, BoundSoul.class, 6f);
			return target.buff(BoundSoul.class) != null;
		}
	}

	public static class ChargedCoil extends AlchemyMaterial {
		{ image = ItemSpriteSheet.CHARGED_COIL; }

		@Override
		protected boolean apply(Hero hero, Char target) {
			if (!ShieldBuff.canGainShield(hero)) return false;
			CoilShield shield = Buff.affect(hero, CoilShield.class);
			return hero.buff(CoilShield.class) == shield && shield.charge();
		}
	}

	public static class StoneMarrow extends AlchemyMaterial {
		{ image = ItemSpriteSheet.STONE_MARROW; }

		@Override
		protected boolean apply(Hero hero, Char target) {
			if (hero.flying || Dungeon.level.pit[hero.pos]) return false;
			FirmFooting footing = Buff.prolong(hero, FirmFooting.class, 6f);
			if (hero.buff(FirmFooting.class) != footing) return false;
			footing.stand();
			return true;
		}
	}

	public static class DragonBlood extends AlchemyMaterial {
		{ image = ItemSpriteSheet.DRAGON_BLOOD; }

		@Override
		protected boolean apply(Hero hero, Char target) {
			return !hero.flying && DragonScaleTrap.place(hero.pos);
		}
	}

	public static class EmberHeart extends AlchemyMaterial {
		{ image = ItemSpriteSheet.EMBER_HEART; targetsEnemy = true; }

		@Override
		protected boolean apply(Hero hero, Char target) {
			if (target.isImmune(Burning.class)) return false;
			Burning fire = target.buff(Burning.class);
			if (fire == null) {
				Buff.affect(target, Burning.class).reigniteFrom(target, hero);
				return target.buff(Burning.class) != null;
			}
			fire.flashBurn(hero);
			if (target.isActive() && target.buff(Burning.class) == fire) fire.flashBurn(hero);
			return true;
		}
	}

	private enum Source {
		LIFE_DEW(LifeDew.class, 16, GiantWorm.class, Mayfly.class, WoodSpirit.class),
		SOUL_THREAD(SoulThread.class, 10, Grudge.class, HellFiend.class),
		CHARGED_COIL(ChargedCoil.class, 10, DM175.class, MD100.class),
		STONE_MARROW(StoneMarrow.class, 12, StoneSpirit.class, Gorgon.class),
		DRAGON_BLOOD(DragonBlood.class, 8, Drake.class, Wyvern.class),
		EMBER_HEART(EmberHeart.class, 12, Phoenix.class, Deviloon.class, FireCrystalFlower.class);

		final Class<? extends AlchemyMaterial> item;
		final int odds;
		final Class<?>[] monsters;

		Source(Class<? extends AlchemyMaterial> item, int odds, Class<?>... monsters) {
			this.item = item;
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
		if (source == null || mob.alignment != Mob.Alignment.ENEMY) return;
		java.util.Random roll = new java.util.Random(Dungeon.seed ^ (0x9E3779B97F4A7C15L * mob.id()));
		if (roll.nextInt(source.odds) == 0) {
			Dungeon.level.drop(Reflection.newInstance(source.item), mob.pos).sprite.drop();
		}
	}

	// 和普通炸弹共用强化规则，单列材料以免改变引爆器随机生成炸弹的权重。
	public static final LinkedHashMap<Class<? extends AlchemyMaterial>, Class<? extends Bomb>> BOMBS = new LinkedHashMap<>();
	static {
		BOMBS.put(LifeDew.class, RegrowthBomb.class);
		BOMBS.put(ChargedCoil.class, ShockBomb.class);
		BOMBS.put(DragonBlood.class, Firebomb.class);
	}

	public static final List<Formula> FORMULAS = Collections.unmodifiableList(Arrays.asList(
			new Formula(3, LifeDew.class, PotionOfHealing.class, 0, PotionOfShielding.class, 1),
			new Formula(3, SoulThread.class, PotionOfMindVision.class, 0, PotionOfMagicalSight.class, 1),
			new Formula(8, SoulThread.class, ScrollOfTeleportation.class, 6, PhaseShift.class, 6),
			new Formula(7, ChargedCoil.class, PotionOfParalyticGas.class, 6, ShockingBrew.class, 1),
			new Formula(3, StoneMarrow.class, PotionOfParalyticGas.class, 0, PotionOfEarthenArmor.class, 1),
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
	}
}
