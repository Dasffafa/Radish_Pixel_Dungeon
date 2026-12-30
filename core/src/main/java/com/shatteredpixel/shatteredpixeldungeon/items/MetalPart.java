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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.GrenadierBombs;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

/**
 * 金属零件：工程师制作改装部件的材料与改装入口。
 */
public class MetalPart extends Item {

	private static final String AC_MODIFY = "modify";

	{
		defaultAction = AC_MODIFY;
		image = ItemSpriteSheet.METAL_PART;
		stackable = true;
		bones = false;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_MODIFY);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (action.equals(AC_MODIFY)) {
			GameScene.selectItem(itemSelector);
		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public String desc() {
		String text = super.desc();
		if (GrenadierBombs.active(Dungeon.hero)) text += "\n\n" + Messages.get(this, "modify_bomb");
		return text;
	}

	@Override
	public int value() {
		return 10 * quantity;
	}

	public boolean spendParts(Hero hero, int count) {
		if (count < 1 || quantity() < count || !hero.belongings.contains(this)) return false;
		if (quantity() == count) detachAll(hero.belongings.backpack);
		else quantity(quantity() - count);
		updateQuickslot();
		return true;
	}

	private final WndBag.ItemSelector itemSelector = new WndBag.ItemSelector() {

		@Override
		public String textPrompt() {
			return Messages.get(MetalPart.class, "modify");
		}

		@Override
		public boolean itemSelectable(Item item) {
			return ModState.canModify(Dungeon.hero, item)
					|| item == MetalPart.this && GrenadierBombs.active(Dungeon.hero)
					|| item instanceof Bomb && GrenadierBombs.canUpgrade(Dungeon.hero, (Bomb) item);
		}

		@Override
		public void onSelect(Item item) {
			if (item == null) return;
			if (item == MetalPart.this) GrenadierBombs.offerCraft(Dungeon.hero, MetalPart.this);
			else if (item instanceof Bomb) GrenadierBombs.offerUpgrade(Dungeon.hero, (Bomb) item, MetalPart.this);
			else GameScene.show(new WndModify(item, MetalPart.this));
		}
	};

	public static class WndModify extends Window {

		private static final int WIDTH = 120;
		private static final int MARGIN = 2;

		public WndModify(Item target, MetalPart part) {
			IconTitle titlebar = new IconTitle(target);
			titlebar.setRect(0, 0, WIDTH, 0);
			add(titlebar);

			float pos = titlebar.bottom() + MARGIN;
			Hero hero = Dungeon.hero;
			for (ModType type : ModType.values()) {
				if (!type.fits(target)) continue;
				if (type.craftsmanOnly && !hero.hasSubClass(HeroSubClasses.CRAFTSMAN)) continue;
				String label = type.title() + " (" + type.parts + (type.energy > 0 ? "+" + type.energy + "E" : "") + ")";
				RedButton btn = new RedButton(label) {
					@Override
					protected void onClick() {
						confirm(hero, target, type, part);
					}
				};
				btn.setRect(0, pos, WIDTH, 18);
				add(btn);
				pos = btn.bottom() + MARGIN;
			}

			RenderedTextBlock hint = PixelScene.renderTextBlock(
					Messages.get(MetalPart.class, "cost_hint", part.quantity(), EngineerEnergy.available(hero)), 6);
			hint.maxWidth(WIDTH);
			hint.setPos(0, pos + MARGIN);
			add(hint);
			pos = hint.bottom() + MARGIN;

			resize(WIDTH, (int) pos);
		}

		private void confirm(Hero hero, Item target, ModType type, MetalPart part) {
			String problem = ModState.installProblem(hero, target, type, part);
			String text = type.desc() + "\n\n" + Messages.get(MetalPart.class, "build_cost",
					type.parts, type.energy, ModState.lifespan(hero, type))
					+ EngineerEnergy.paymentHint(hero, type.energy);
			int count = problem == null ? ModState.replacementCount(hero, target, type) : 0;
			ArrayList<ModState.Entry[]> choices = new ArrayList<>();
			ArrayList<String> labels = new ArrayList<>();
			if (count == 0) {
				if (problem != null) text += "\n\n" + Messages.get(MetalPart.class, problem);
				choices.add(new ModState.Entry[0]);
				labels.add(Messages.get(MetalPart.class, "install"));
			} else {
				text += "\n\n" + Messages.get(MetalPart.class, "replace_warning");
				ModState state = ModState.of(target);
				for (ModState.Entry entry : state.entries()) {
					text += "\n" + Messages.get(MetalPart.class, "condition", entry.type.title(), entry.left, entry.max);
					if (count == 1) {
						choices.add(new ModState.Entry[]{entry});
						labels.add(Messages.get(MetalPart.class, "replace", entry.type.title()));
					}
				}
				if (count > 1) {
					choices.add(state.entries().toArray(new ModState.Entry[0]));
					labels.add(Messages.get(MetalPart.class, "replace_all"));
				}
			}
			labels.add(Messages.get(MetalPart.class, "cancel"));
			GameScene.show(new WndOptions(type.title(), text, labels.toArray(new String[0])) {
				@Override
				protected boolean enabled(int index) {
					return problem == null || index == choices.size();
				}

				@Override
				protected void onSelect(int index) {
					if (index < 0 || index >= choices.size() || problem != null
							|| !ModState.install(hero, target, type, part, choices.get(index))) return;
					WndModify.this.hide();
					hero.busy();
					hero.spend(1f);
					hero.sprite.operate(hero.pos);
					Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
				}
			});
		}
	}
}
