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

package com.shatteredpixel.shatteredpixeldungeon.items.stones;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Identification;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class StoneOfIntuition extends InventoryStone {
	
	{
		image = ItemSpriteSheet.STONE_INTUITION;
	}

	private static final int FINE_GUESSES = 3;

	private static int remainingGuesses() {
		if (Dungeon.hero == null || !Dungeon.hero.hasTalent(Talent.FINE_INTUITION)) return 0;
		IntuitionUseTracker tracker = Dungeon.hero.buff(IntuitionUseTracker.class);
		return tracker == null ? FINE_GUESSES : tracker.usesLeft;
	}

	@Override
	public String desc() {
		int left = remainingGuesses();
		return left > 0 ? Messages.get(this, "desc_fine", left) : super.desc();
	}

	@Override
	protected boolean usableOnItem(Item item) {
		if (item instanceof Ring){
			return !((Ring) item).isKnown();
		} else if (item instanceof Potion){
			return !((Potion) item).isKnown();
		} else if (item instanceof Scroll){
			return !((Scroll) item).isKnown();
		}
		return false;
	}
	
	@Override
	protected void onItemSelected(Item item) {

		GameScene.show( new WndGuess(item));
		
	}

	// 猜测次数由英雄共享，画作是否用过则只跟随这块符石。
	private boolean preservedPainting;

	public boolean preservedPainting() {
		return preservedPainting;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (preservedPainting) bundle.put("preserved_painting", true);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		preservedPainting = bundle.getBoolean("preserved_painting");
	}

	public static class IntuitionUseTracker extends Buff {
		{ revivePersists = true; }

		public int usesLeft = 1;

		private static final String USES_LEFT = "uses_left";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(USES_LEFT, usesLeft);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			usesLeft = bundle.contains(USES_LEFT) ? bundle.getInt(USES_LEFT) : 1;
		}
	};
	
	private void consumeOrPreserve(boolean correct) {
		IntuitionUseTracker tracker = curUser.buff(IntuitionUseTracker.class);
		if (curUser.hasTalent(Talent.FINE_INTUITION)) {
			if (tracker == null) {
				Buff.affect(curUser, IntuitionUseTracker.class).usesLeft = FINE_GUESSES - 1;
				GLog.h(Messages.get(WndGuess.class, "preserved"));
			} else if (tracker.usesLeft > 1) {
				tracker.usesLeft--;
				GLog.h(Messages.get(WndGuess.class, "preserved"));
			} else {
				curItem.detach(curUser.belongings.backpack);
				tracker.detach();
			}
			return;
		}

		if (correct && tracker == null) {
			GLog.h(Messages.get(WndGuess.class, "preserved"));
			Buff.affect(curUser, IntuitionUseTracker.class);
		} else {
			curItem.detach(curUser.belongings.backpack);
			if (tracker != null) {
				tracker.detach();
			}
		}
	}

	private static Class curGuess = null;
	
	public class WndGuess extends Window {
		
		private static final int WIDTH = 120;
		private static final int BTN_SIZE = 20;
		
		public WndGuess(final Item item){
			
			IconTitle titlebar = new IconTitle();
			titlebar.icon( new ItemSprite(ItemSpriteSheet.STONE_INTUITION, null) );
			titlebar.label( Messages.titleCase(Messages.get(StoneOfIntuition.class, "name")) );
			titlebar.setRect( 0, 0, WIDTH, 0 );
			add( titlebar );
			
			RenderedTextBlock text = PixelScene.renderTextBlock(6);
			int guesses = remainingGuesses();
			text.text(guesses > 0 ? Messages.get(this, "text_fine", guesses) : Messages.get(this, "text"));
			text.setPos(0, titlebar.bottom());
			text.maxWidth( WIDTH );
			add(text);
			
			final RedButton guess = new RedButton(""){
				@Override
				protected void onClick() {
					super.onClick();
					if (item.getClass() == curGuess){
						if (item instanceof Ring){
							((Ring) item).setKnown();
						} else {
							item.identify();
						}
						GLog.p( Messages.get(WndGuess.class, "correct") );
						curUser.sprite.parent.add( new Identification( curUser.sprite.center().offset( 0, -16 ) ) );

						consumeOrPreserve(true);
					} else {
						consumeOrPreserve(false);
						GLog.n( Messages.get(WndGuess.class, "incorrect") );
					}
					if (isPainting()) preservedPainting = curUser.belongings.contains(StoneOfIntuition.this);
					useAnimation();
					curGuess = null;
					hide();
				}
			};
			guess.visible = false;
			guess.icon( new ItemSprite(item) );
			guess.enable(false);
			add(guess);

			final ArrayList<Class<?extends Item>> unIDed = new ArrayList<>();
			if (item.isIdentified()){
				hide();
				return;
			} else if (item instanceof Potion){
				if (item instanceof ExoticPotion) {
					for (Class<?extends Item> i : Potion.getUnknown()){
						unIDed.add(ExoticPotion.regToExo.get(i));
					}
				} else {
					unIDed.addAll(Potion.getUnknown());
				}
			} else if (item instanceof Scroll){
				if (item instanceof ExoticScroll) {
					for (Class<?extends Item> i : Scroll.getUnknown()){
						unIDed.add(ExoticScroll.regToExo.get(i));
					}
				} else {
					unIDed.addAll(Scroll.getUnknown());
				}
			} else if (item instanceof Ring) {
				unIDed.addAll(Ring.getUnknown());
			} else {
				hide();
				return;
			}
			
			int capacity = WIDTH / BTN_SIZE;
			int remaining = unIDed.size();
			int rows = remaining <= 5 ? 1 : Math.max(2, (remaining + capacity - 1) / capacity);
			float top = text.bottom() + 5 + (rows == 1 ? BTN_SIZE / 2f : 0);
			float left = 0;
			int rowLeft = 0;
			for (final Class<?extends Item> i : unIDed){
				if (rowLeft == 0) {
					rowLeft = (remaining + rows - 1) / rows;
					left = (WIDTH - BTN_SIZE * rowLeft) / 2f;
					rows--;
				}
				IconButton btn = new IconButton(){
					@Override
					protected void onClick() {
						curGuess = i;
						guess.visible = true;
						guess.text( Messages.titleCase(Messages.get(curGuess, "name")) );
						guess.enable(true);
						super.onClick();
					}
				};
				Image im = ItemSpriteSheet.Icons.image(Reflection.newInstance(i).icon);
				im.scale.set(2f);
				btn.icon(im);
				btn.setRect(left, top, BTN_SIZE, BTN_SIZE);
				add(btn);
				left += BTN_SIZE;
				remaining--;
				if (--rowLeft == 0) top += BTN_SIZE;
			}

			guess.setRect(0, Math.max(80, top + 5), WIDTH, 20);
			resize(WIDTH, (int) Math.ceil(guess.bottom()));
			
		}

	}
}
