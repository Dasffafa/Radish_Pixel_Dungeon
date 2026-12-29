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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.input.GameAction;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;

public class ActionIndicator extends Tag {


	Visual primaryVis;
	Visual secondVis;
	private Image crossB;
	private Image crossM;

	public static volatile Action action;
	private static final java.util.ArrayList<Action> actions = new java.util.ArrayList<>();
	public static ActionIndicator targetingIndicator = null;

	private final int slot;
	private Action displayed;
	private static int revision;
	private int renderedRevision = -1;

	public static synchronized int count() {
		return actions.size();
	}

	private Action current() {
		synchronized (ActionIndicator.class) {
			int index = actions.size() - 1 - slot;
			return index < 0 ? null : actions.get(index);
		}
	}

	public ActionIndicator(int slot) {
		super( 0 );
		this.slot = slot;

		setSize( SIZE, SIZE );
		visible = false;

		crossB = Icons.TARGET.get();
		crossB.visible = false;
		add(crossB);

		crossM = new Image();
		crossM.copy(crossB);
	}
	
	@Override
	public GameAction keyAction() {
		return slot == 0 ? SPDAction.TAG_ACTION : null;
	}
	
	@Override
	public void destroy() {
		super.destroy();
		if (targetingIndicator == this) {
			cancelTargeting();
		}
	}
	
	@Override
	protected synchronized void layout() {
		super.layout();
		
		if (primaryVis != null){
			if (!flipped)   primaryVis.x = x + (SIZE - primaryVis.width()) / 2f + 1;
			else            primaryVis.x = x + width - (SIZE + primaryVis.width()) / 2f - 1;
			primaryVis.y = y + (height - primaryVis.height()) / 2f;
			PixelScene.align(primaryVis);
			if (secondVis != null){
				if (secondVis.width() > 16) secondVis.x = primaryVis.center().x - secondVis.width()/2f;
				else                        secondVis.x = primaryVis.center().x + 8 - secondVis.width();
				if (secondVis instanceof BitmapText){
					//need a special case here for text unfortunately
					secondVis.y = primaryVis.center().y + 8 - ((BitmapText) secondVis).baseLine();
				} else {
					secondVis.y = primaryVis.center().y + 8 - secondVis.height();
				}
				PixelScene.align(secondVis);
			}
		}

		if (crossB != null) {
			crossB.x = x + (width - crossB.width) / 2f;
			crossB.y = y + (height - crossB.height) / 2f;
			PixelScene.align(crossB);
		}
	}
	
	
	@Override
	public void update() {
		super.update();

		synchronized (ActionIndicator.class) {
			Action action = current();
			if (displayed != action && targetingIndicator == this) cancelTargeting();
			if (!visible && action != null) {
				visible = true;
				flash();
			} else {
				visible = action != null;
			}

			if (displayed != action || renderedRevision != revision) {
				if (primaryVis != null) {
					primaryVis.destroy();
					primaryVis.killAndErase();
					primaryVis = null;
				}
				if (secondVis != null) {
					secondVis.destroy();
					secondVis.killAndErase();
					secondVis = null;
				}
				if (action != null) {
					primaryVis = action.primaryVisual();
					add(primaryVis);

					secondVis = action.secondaryVisual();
					if (secondVis != null) {
						add(secondVis);
					}

					setColor(action.indicatorColor());
				}

				layout();
				displayed = action;
				renderedRevision = revision;
			}

			if (!Dungeon.hero.ready) {
				if (primaryVis != null) primaryVis.alpha(0.5f);
				if (secondVis != null) secondVis.alpha(0.5f);
			} else {
				if (primaryVis != null) primaryVis.alpha(1f);
				if (secondVis != null) secondVis.alpha(1f);
			}
		}

		if (targetingIndicator == this && QuickSlotButton.lastTarget != null && QuickSlotButton.lastTarget.sprite != null) {
			crossM.point(QuickSlotButton.lastTarget.sprite.center(crossM));
		}

	}

	@Override
	protected void onClick() {
		super.onClick();
		Action action = current();
		if (action != null && action == displayed && Dungeon.hero.ready && !Muramasa.blocksAction(Dungeon.hero)) {
			if (targetingIndicator == this && QuickSlotButton.lastTarget != null) {
				int cell = QuickSlotButton.autoAim(QuickSlotButton.lastTarget);
				if (cell != -1) {
					GameScene.handleAutoAim(cell);
				} else {
					GameScene.handleCell(QuickSlotButton.lastTarget.pos);
				}
				return;
			}
			QuickSlotButton.cancel();
			InventoryPane.cancelTargeting();
			action.doAction();
			if (action == current() && action.useTargeting()) {
				useTargeting();
			}
		}
	}

	private void useTargeting() {
		Char lastTarget = QuickSlotButton.lastTarget;
		if (lastTarget != null &&
				Actor.chars().contains(lastTarget) &&
				lastTarget.isAlive() &&
				lastTarget.alignment != Char.Alignment.ALLY &&
				Dungeon.level.heroFOV[lastTarget.pos]) {

			targetingIndicator = this;
			CharSprite sprite = lastTarget.sprite;

			if (sprite != null && sprite.parent != null) {
				sprite.parent.addToFront(crossM);
				crossM.point(sprite.center(crossM));
			}

			if (crossB != null) {
				bringToFront(crossB);
				crossB.visible = true;
			}
		} else {
			QuickSlotButton.lastTarget = null;
			if (targetingIndicator == this) {
				cancelTargeting();
			}
		}
	}

	public static void cancelTargeting() {
		if (targetingIndicator != null) {
			if (targetingIndicator.crossB != null) targetingIndicator.crossB.visible = false;
			if (targetingIndicator.crossM != null) targetingIndicator.crossM.remove();
			targetingIndicator = null;
		}
	}

	@Override
	protected String hoverText() {
		Action action = current();
		String text = (action == null ? null : action.actionName());
		if (text != null){
			return Messages.titleCase(text);
		} else {
			return null;
		}
	}

	// 最后激活的动作占主键，其余按钮按逆序取同一份列表。
	public static synchronized void setAction(Action next) {
		if (next == null) {
			clearAction();
			return;
		}
		if (action != next) {
			actions.remove(next);
			actions.add(next);
			action = next;
			GameScene.updateTags = true;
		}
		refresh();
	}

	public static void clearAction() {
		clearAction(null);
	}

	public static synchronized void clearAction(Action removed) {
		if (removed == null) {
			actions.clear();
		} else if (!actions.remove(removed)) {
			return;
		}
		action = actions.isEmpty() ? null : actions.get(actions.size() - 1);
		GameScene.updateTags = true;
		refresh();
	}

	public static synchronized void refresh() {
		revision++;
	}

	public interface Action {

		String actionName();

		default String actionIcon(){
			return HeroIcon.NONE;
		}

		//usually just a static icon, unless overridden
		default Visual primaryVisual(){
			return new HeroIcon(this);
		}

		//a smaller visual on the bottom-right, usually a tiny icon or bitmap text
		default Visual secondaryVisual(){
			return null; //no second visual by default
		}

		int indicatorColor();

		default boolean useTargeting() {
			return false;
		}

		void doAction();

	}




}
