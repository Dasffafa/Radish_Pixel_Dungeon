/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * Radish Pixel Dungeon
 * Copyright (C) 2026 TheCatist
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.bombs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpaceFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.function.BooleanSupplier;

/**
 * 爆破手的炸弹规则：用零件造炸弹、给炸弹升级、对爆炸伤害的减免。
 */
public class GrenadierBombs {

	public static boolean active(Hero hero) {
		return hero != null && hero.hasSubClass(HeroSubClasses.GRENADIER);
	}

	private static boolean owns(Hero hero, Item item) {
		return hero == Dungeon.hero && active(hero) && hero.isAlive() && item != null
				&& item.quantity() > 0 && hero.belongings.contains(item);
	}

	private static void give(Hero hero, Bomb bomb) {
		if (!bomb.collect(hero.belongings.backpack)) Dungeon.level.drop(bomb, hero.pos).sprite.drop();
		Item.updateQuickslot();
	}

	private static int startingLevel(Hero hero) {
		return hero.pointsInTalent(Talent.ADDED_POWDER) >= 3 ? 1 : 0;
	}

	private static void confirm(Hero hero, String text, BooleanSupplier action) {
		GameScene.show(new WndOptions(Messages.get(GrenadierBombs.class, "title"), text,
				Messages.get(GrenadierBombs.class, "yes"), Messages.get(GrenadierBombs.class, "no")) {
			@Override
			protected void onSelect(int index) {
				if (index != 0) return;
				if (!action.getAsBoolean()) {
					GLog.w(Messages.get(GrenadierBombs.class, "unavailable"));
					return;
				}
				if (hero.hasTalent(Talent.URGENT_DEMOLITION)) {
					hero.playAnimationNoTime(() -> hero.sprite.operate(hero.pos, hero::finishAnimationNoTime));
				} else {
					hero.busy();
					hero.spend(1f);
					hero.sprite.operate(hero.pos);
				}
			}
		});
	}

	public static void offerCraft(Hero hero, MetalPart part) {
		confirm(hero, Messages.get(GrenadierBombs.class, "craft") + EngineerEnergy.paymentHint(hero, 2),
				() -> craftBomb(hero, part));
	}

	public static boolean craftBomb(Hero hero, MetalPart part) {
		if (!owns(hero, part) || !EngineerEnergy.pay(hero, 2, part, 3)) return false;
		Bomb bomb = new Bomb();
		bomb.setStrength(startingLevel(hero));
		give(hero, bomb);
		return true;
	}

	public static boolean canUpgrade(Hero hero, Bomb bomb) {
		int rank = hero.pointsInTalent(Talent.ADDED_POWDER);
		return active(hero) && rank > 0 && bomb.fuse == null && !bomb.temporary()
				&& bomb.level() < (rank == 1 ? 1 : 3);
	}

	public static void offerUpgrade(Hero hero, Bomb bomb, MetalPart part) {
		confirm(hero, Messages.get(GrenadierBombs.class, "upgrade", bomb.name(), bomb.level() + 1),
				() -> upgradeBomb(hero, bomb, part));
	}

	public static boolean upgradeBomb(Hero hero, Bomb bomb, MetalPart part) {
		if (!owns(hero, bomb) || !canUpgrade(hero, bomb) || !owns(hero, part)) return false;
		if (!part.spendParts(hero, 1)) return false;
		Bomb single = (Bomb) bomb.detach(hero.belongings.backpack);
		single.setStrength(single.level() + 1);
		give(hero, single);
		return true;
	}

	public static boolean canEnhance(Hero hero, Bomb bomb) {
		return active(hero) && bomb.getClass() == Bomb.class && !bomb.temporary() && bomb.fuse == null;
	}

	public static void chooseReagent(Hero hero, Bomb bomb) {
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override
			public String textPrompt() {
				return Messages.get(GrenadierBombs.class, "reagent");
			}

			@Override
			public boolean itemSelectable(Item item) {
				return item != null && item.isIdentified() && Bomb.EnhanceBomb.validIngredients.containsKey(item.getClass());
			}

			@Override
			public void onSelect(Item item) {
				if (!itemSelectable(item)) return;
				Bomb.EnhanceBomb recipe = new Bomb.EnhanceBomb();
				ArrayList<Item> inputs = inputs(bomb, item);
				confirm(hero, Messages.get(GrenadierBombs.class, "enhance", item.name(),
						recipe.cost(inputs), recipe.sampleOutput(inputs).name())
						+ EngineerEnergy.paymentHint(hero, recipe.cost(inputs)), () -> enhance(hero, bomb, item));
			}
		});
	}

	private static ArrayList<Item> inputs(Bomb bomb, Item item) {
		ArrayList<Item> inputs = new ArrayList<>();
		inputs.add(bomb);
		inputs.add(item);
		return inputs;
	}

	public static boolean enhance(Hero hero, Bomb bomb, Item item) {
		if (!owns(hero, bomb) || !owns(hero, item) || !canEnhance(hero, bomb)) return false;
		Bomb.EnhanceBomb recipe = new Bomb.EnhanceBomb();
		ArrayList<Item> inputs = inputs(bomb, item);
		if (!recipe.testIngredients(inputs)) return false;
		Bomb result = (Bomb) recipe.sampleOutput(inputs);
		if (result == null) return false;
		result.setStrength(Math.max(bomb.level(), startingLevel(hero)));
		if (!EngineerEnergy.pay(hero, recipe.cost(inputs), null, 0)) return false;
		bomb.detach(hero.belongings.backpack);
		item.detach(hero.belongings.backpack);
		give(hero, result);
		return true;
	}

	public static class PushCooldown extends FlavourBuff { }

	public static int pushBeforeThrow(Hero hero, int cell) {
		int rank = hero.pointsInTalent(Talent.CRITICAL_OPERATION);
		if (rank == 0 || !Dungeon.level.adjacent(hero.pos, cell) || hero.buff(PushCooldown.class) != null) return cell;
		Char target = Actor.findChar(cell);
		if (target == null || target.alignment != Char.Alignment.ENEMY || target.rooted
				|| Char.hasProp(target, Char.Property.IMMOVABLE) || SpaceFragment.blocksPassiveDisplacement(target)) return cell;
		int dest = cell, delta = cell - hero.pos;
		for (int i = 0; i < (rank >= 3 ? 2 : 1); i++) {
			int step = dest + delta;
			if (!Dungeon.level.insideMap(step) || !Dungeon.level.passable[step]
					|| Dungeon.level.solid[step] || Actor.findChar(step) != null
					|| Char.hasProp(target, Char.Property.LARGE) && !Dungeon.level.openSpace[step]) break;
			dest = step;
		}
		if (dest == cell) return cell;
		target.move(dest, false);
		target.sprite.place(target.pos);
		Buff.affect(hero, PushCooldown.class, rank >= 3 ? 10f : 15f);
		return dest;
	}

	public static void shockwave(Hero hero, Bomb bomb, int center) {
		int rank = hero.pointsInTalent(Talent.SHOCKWAVE);
		if (rank == 0) return;
		for (int offset : PathFinder.NEIGHBOURS9) {
			Char ch = Actor.findChar(center + offset);
			if (ch == null || !ch.isAlive()) continue;
			int source = offset == 0 ? hero.pos : center;
			if (source == ch.pos) continue;
			Ballistica ray = new Ballistica(source, ch.pos, Ballistica.STOP_TARGET);
			if (ray.dist + 1 >= ray.path.size()) continue;
			int next = ray.path.get(ray.dist + 1);
			if (!Dungeon.level.insideMap(next)) continue;
			Ballistica line = new Ballistica(ch.pos, next, Ballistica.MAGIC_BOLT);
			WandOfBlastWave.throwChar(ch, line, (1 + rank) * (offset == 0 ? 2 : 1), false, false, bomb);
		}
	}

	public static int explosionDamage(Hero hero, Char target, int damage, boolean own, boolean thrown, int level) {
		if (level > 0) damage = Math.round(damage * (1f + 0.25f * level));
		if (thrown || (own && active(hero))) damage = Math.round(damage * 1.5f);
		if (hero != null && target == hero) {
			int rank = hero.pointsInTalent(Talent.EXPLOSION_PROOF);
			float factor = (rank >= 3 || own && rank > 0) ? 0.5f : 1f;
			if (hero.pointsInTalent(Talent.CRITICAL_OPERATION) >= 2) factor *= 0.5f;
			damage = Math.round(damage * factor);
		}
		return damage;
	}

	public static void onKill(Hero hero) {
		int rank = hero.pointsInTalent(Talent.URGENT_DEMOLITION);
		if (rank >= 2) Buff.prolong(hero, Haste.class, 3f);
		if (rank >= 4) {
			Bomb reward = new Bomb();
			reward.setStrength(startingLevel(hero));
			reward.makeTemporary();
			give(hero, reward);
			Buff.affect(hero, TemporaryTimer.class);
		}
	}

	public static void resumeTemporaryItems(Hero hero) {
		if (clearExpired(hero)) Buff.affect(hero, TemporaryTimer.class);
	}

	private static boolean clearExpired(Hero hero) {
		boolean pending = false;
		// 复活时背包暂不可用，过期时间仍在推进。先遍历再移除，避免收纳袋整理改变迭代顺序。
		ArrayList<Item> expired = new ArrayList<>();
		for (Item item : hero.belongings) {
			if (!(item instanceof Bomb) || !((Bomb) item).temporary()) continue;
			if (((Bomb) item).expired()) expired.add(item);
			else pending = true;
		}
		for (Item item : expired) item.detachAll(hero.belongings.backpack);
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			expired.clear();
			for (Item item : heap.items) {
				if (!(item instanceof Bomb) || !((Bomb) item).temporary()) continue;
				if (((Bomb) item).expired()) expired.add(item);
				else pending = true;
			}
			for (Item item : expired) heap.remove(item);
		}
		return pending;
	}

	public static class TemporaryTimer extends Buff {
		{
			actPriority = HERO_PRIO + 1;
			revivePersists = true;
		}

		@Override
		public boolean act() {
			if (clearExpired((Hero) target)) spend(TICK);
			else detach();
			return true;
		}
	}

	@SubscribeEvent(event = AttackHitEvent.class)
	public static void onHit(AttackHitEvent event) {
		if (!(event.getAttacker() instanceof Hero) || event.getAttackerWeapon() instanceof MissileWeapon) return;
		Hero hero = (Hero) event.getAttacker();
		if (hero.pointsInTalent(Talent.CRITICAL_OPERATION) < 4 || Random.Int(4) != 0) return;
		Bomb bomb = new Bomb();
		bomb.setStrength(startingLevel(hero));
		bomb.detonate(hero, event.getDefender().pos, false);
	}
}
