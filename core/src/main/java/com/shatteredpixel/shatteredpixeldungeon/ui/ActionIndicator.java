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
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.input.GameAction;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;

public class ActionIndicator extends Tag {

	private boolean needsLayout = false;

	Image icon;
	Visual primaryVis;
	Visual secondVis;
	private Image crossB;
	private Image crossM;

	public static Action action;
	public static final java.util.ArrayList<Action> actions = new java.util.ArrayList<>();
	public static ActionIndicator instance;
	public static ActionIndicator targetingIndicator = null;

	public Action boundAction;

	public ActionIndicator() {
		super( 0 );

		instance = this;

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
		return SPDAction.TAG_ACTION;
	}
	
	@Override
	public void destroy() {
		super.destroy();
		if (targetingIndicator == this) {
			cancelTargeting();
		}
		instance = null;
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
	
	private boolean needsRefresh = false;
	
	@Override
	public void update() {
		super.update();

		synchronized (ActionIndicator.class) {
			if (!visible && action != null) {
				visible = true;
				needsRefresh = true;
				flash();
			} else {
				visible = action != null;
			}

			if (needsRefresh) {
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
				needsRefresh = false;
			}

			if (!Dungeon.hero.ready) {
				if (primaryVis != null) primaryVis.alpha(0.5f);
				if (secondVis != null) secondVis.alpha(0.5f);
			} else {
				if (primaryVis != null) primaryVis.alpha(1f);
				if (secondVis != null) secondVis.alpha(1f);
			}
		}

		if (needsLayout){
			layout();
			needsLayout = false;
		}

		if (targetingIndicator == this && QuickSlotButton.lastTarget != null && QuickSlotButton.lastTarget.sprite != null) {
			crossM.point(QuickSlotButton.lastTarget.sprite.center(crossM));
		}

	}

	@Override
	protected void onClick() {
		super.onClick();
		if (action != null && Dungeon.hero.ready) {
			if (targetingIndicator == this && QuickSlotButton.lastTarget != null) {
				int cell = QuickSlotButton.autoAim(QuickSlotButton.lastTarget);
				if (cell != -1) {
					GameScene.handleCell(cell);
				} else {
					GameScene.handleCell(QuickSlotButton.lastTarget.pos);
				}
				return;
			}
			QuickSlotButton.cancel();
			InventoryPane.cancelTargeting();
			// doAction 可能当场结束这个状态并收走按钮（手持卡牌打出后 held 变 null、buff 自然结束），
			// 静态 action 这时已经是 null 或换成了别的状态：再读字段会闪退，也可能让别人的动作莫名进入瞄准模式
			Action act = action;
			act.doAction();
			if (action == act && act.useTargeting()) {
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
		String text = (action == null ? null : action.actionName());
		if (text != null){
			return Messages.titleCase(text);
		} else {
			return null;
		}
	}

	public static void setAction(Action action){
		synchronized (ActionIndicator.class) {
			if (action != null && !actions.contains(action)) {
				actions.add(action);
			}
			ActionIndicator.action = action;
			refresh();
		}
	}

	public static void clearAction(){
		clearAction(null);
	}

//	public static void updateIcon(){
//		if (instance != null){
//			synchronized (instance) {
//				if (instance.icon != null) {
//					instance.icon.killAndErase();
//					instance.icon = null;
//				}
//				if (action != null) {
//					instance.icon = action.actionIcon();
//					instance.needsLayout = true;
//				}
//			}
//		}
//	}

	public static void clearAction(Action action){
		synchronized (ActionIndicator.class) {
			if (action == null) {
				actions.clear();
				ActionIndicator.action = null;
			} else {
				actions.remove(action);
				if (ActionIndicator.action == action) {
					ActionIndicator.action = actions.isEmpty() ? null : actions.get(actions.size() - 1);
				}
			}
		}
	}

	public static void refresh(){
		synchronized (ActionIndicator.class) {
			if (instance != null) {
				instance.needsRefresh = true;
			}
		}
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
