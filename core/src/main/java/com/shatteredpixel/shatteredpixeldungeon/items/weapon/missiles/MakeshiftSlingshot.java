/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;

import java.util.ArrayList;

/**
 * 简易投石索 (Makeshift Slingshot)
 * 哥布林10%概率掉落
 * 使用时消耗一颗石头，伤害提升4倍，石头以更快的速度发射，投石索和石头一并摧毁
 */
public class MakeshiftSlingshot extends Item {

	public static final String AC_USE = "USE";
	private ThrowingStone aimedStone;

	{
		defaultAction = AC_USE;
		usesTargeting = true;

		image = ItemSpriteSheet.MAKESHIFT_SLINGSHOT;
		stackable = true;
		levelKnown = true;
		cursedKnown = true;

		bones = true;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (!action.equals(AC_USE)) return;

		ArrayList<ThrowingStone> stones = new ArrayList<>();
		for (ThrowingStone stone : hero.belongings.getAllItems(ThrowingStone.class)) {
			if (hero.belongings.backpack.contains(stone)) stones.add(stone);
		}
		usesTargeting = stones.size() == 1;
		if (stones.isEmpty()) {
			GLog.w(Messages.get(this, "no_stone"));
		} else if (stones.size() == 1) {
			aim(hero, stones.get(0));
		} else {
			GameScene.selectItem(new WndBag.ItemSelector() {
				@Override public String textPrompt() {
					return Messages.get(MakeshiftSlingshot.class, "choose_stone");
				}

				@Override public Class<? extends Bag> preferredBag() {
					return MagicalHolster.class;
				}

				@Override public boolean itemSelectable(Item item) {
					return stones.contains(item);
				}

				@Override public void onSelect(Item item) {
					if (itemSelectable(item)) aim(hero, (ThrowingStone) item);
				}
			});
		}
	}

	private void aim(Hero user, ThrowingStone stone) {
		GameScene.selectCell(new CellSelector.Listener() {
			@Override public void onSelect(Integer target) {
				aimedStone = null;
				if (target == null) return;
				if (target == user.pos) {
					GLog.w(Messages.get(Wand.class, "self_target"));
					return;
				}

				Bag bag = user.belongings.backpack;
				if (!bag.contains(MakeshiftSlingshot.this) || !bag.contains(stone)
						|| quantity() <= 0 || stone.quantity() <= 0) return;
				int cell = stone.throwPos(user, target);
				ThrowingStone shot = (ThrowingStone) stone.detach(bag);
				if (shot == null) return;
				detach(bag);
				user.busy();
				MissileSprite missile = (MissileSprite) user.sprite.parent.recycle(MissileSprite.class);
				missile.reset(user.sprite, cell, shot, () -> {
					try {
						Char enemy = Actor.findChar(cell);
						if (enemy != null && enemy != user) shot.shootFromSling(user, enemy);
					} finally {
						user.spendAndNext(user.applyLethalMomentum(1f));
					}
				}, 2f);
			}

			@Override public String prompt() {
				return Messages.get(MakeshiftSlingshot.class, "prompt");
			}
		});
		// selectCell 会先取消之前的选择，需等旧回调清理完才能记录本次石子。
		aimedStone = stone;
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		return aimedStone == null ? super.targetingPos(user, dst) : aimedStone.throwPos(user, dst);
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc");
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int value() {
		return 25;
	}
}
