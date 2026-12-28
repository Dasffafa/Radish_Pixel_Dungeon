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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.MechStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.ExecuteSpell;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponMatchup;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.DiceMageUI;
import com.shatteredpixel.shatteredpixeldungeon.ui.HealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.RoundedFrame;
import com.shatteredpixel.shatteredpixeldungeon.ui.UITheme;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;

public class WndInfoMob extends Window {

	private static final int WIDTH_MIN    = 120;
	private static final int WIDTH_MAX    = 220;
	private static final int GAP	= 2;
	private static final int DICE_WIDTH_P = 150;
	private static final int DICE_WIDTH_L = 170;
	private static final int DICE_PAD = 3;
	private static final int DICE_PORTRAIT = 38;
	
	public WndInfoMob( Mob mob ) {
		if (UITheme.isDiceMage()) {
			layoutDiceMob(mob);
		} else {
			layoutDefault(mob);
		}
	}

	private static boolean showStats(Mob mob) {
		return mob.alignment == Char.Alignment.ENEMY || mob instanceof MechStatue;
	}

	private void layoutDefault(Mob mob) {
		int limit = Math.min(WIDTH_MAX, PixelScene.uiCamera.width - chrome.marginHor());
		int width = Math.min(showStats(mob) ? 156 : WIDTH_MIN, limit);
		Component titlebar = new MobTitle(mob);
		titlebar.setRect(0, 0, width, 0);
		add(titlebar);

		RenderedTextBlock text = PixelScene.renderTextBlock(6);
		text.text(info(mob), width);
		int extra = showStats(mob) ? MobStats.HEIGHT + GAP : 0;
		while (PixelScene.landscape() && titlebar.bottom() + extra + text.height() > PixelScene.MIN_HEIGHT_L - 10
				&& width < limit) {
			width = Math.min(limit, width + 20);
			titlebar.setRect(0, 0, width, 0);
			text.maxWidth(width);
		}
		float top = addStats(mob, 0, titlebar.bottom() + 2 * GAP, width);
		resize(width, (int)Math.ceil(top + addText(text, 0, top, width, 2)) + 2);
	}

	private float addStats(Mob mob, float left, float top, int width) {
		if (!showStats(mob)) return top;
		MobStats stats = new MobStats(mob);
		add(stats);
		stats.setRect(left, top, width, MobStats.HEIGHT);
		return stats.bottom() + GAP;
	}

	private float addText(RenderedTextBlock text, float left, float top, int width, int padding) {
		float available = Math.max(16, PixelScene.uiCamera.height - top - padding - 20);
		if (text.height() <= available) {
			add(text);
			text.setPos(left, top);
			return text.height();
		}
		Component body = new Component();
		body.add(text);
		body.setSize(width, text.height());
		ScrollPane scroll = new ScrollPane(body);
		add(scroll);
		scroll.setRect(left, top, width, available);
		return available;
	}

	private void layoutDiceMob(Mob mob) {
		int width = Math.min(PixelScene.landscape() ? DICE_WIDTH_L : DICE_WIDTH_P,
				PixelScene.uiCamera.width - chrome.marginHor());
		chrome.hardlight(DiceMageUI.DARK);

		int lineColor = mob.properties().contains(com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS)
				? DiceMageUI.RED : DiceMageUI.PURPLE;
		RoundedFrame portraitFrame = UITheme.roundedFrame(DiceMageUI.BLACK, lineColor);
		portraitFrame.setRect(0, 0, DICE_PORTRAIT, DICE_PORTRAIT);
		add(portraitFrame);

		CharSprite image = mob.sprite();
		image.x = (DICE_PORTRAIT - image.width()) / 2f;
		image.y = (DICE_PORTRAIT - image.height()) / 2f;
		PixelScene.align(image);
		add(image);

		RoundedFrame titleFrame = UITheme.roundedFrame(DiceMageUI.PANEL_ALT, lineColor);
		titleFrame.setRect(DICE_PORTRAIT + DICE_PAD, 0, width - DICE_PORTRAIT - DICE_PAD, DICE_PORTRAIT);
		add(titleFrame);

		RenderedTextBlock name = PixelScene.renderTextBlock("[MONSTER] " + Messages.titleCase(mob.name()), 8);
		name.hardlight(DiceMageUI.GOLD);
		name.maxWidth(width - DICE_PORTRAIT - DICE_PAD * 3);
		name.setPos(DICE_PORTRAIT + DICE_PAD * 2, DICE_PAD);
		add(name);

		DiceMageUI.HealthPips health = new DiceMageUI.HealthPips();
		health.setPos(name.left(), name.bottom() + 1);
		float buffHeight = 8;
		health.fit(width - DICE_PAD - name.left(),
				Math.max(1, titleFrame.bottom() - DICE_PAD - buffHeight - 1 - health.top()));
		health.level(mob);
		add(health);

		BuffIndicator buffs = new BuffIndicator(mob, false);
		buffs.setSize(width - DICE_PORTRAIT - DICE_PAD * 3, buffHeight);
		buffs.setPos(name.left(), health.bottom() + 1);
		add(buffs);

		RenderedTextBlock info = PixelScene.renderTextBlock(info(mob), 6);
		info.hardlight(DiceMageUI.CREAM);
		info.maxWidth(width - DICE_PAD * 4);

		RenderedTextBlock section = PixelScene.renderTextBlock("[INFO]", 8);
		section.hardlight(DiceMageUI.GOLD);
		section.setPos(DICE_PAD * 2, DICE_PORTRAIT + DICE_PAD * 2);
		add(section);

		RoundedFrame body = UITheme.roundedFrame(DiceMageUI.PANEL, lineColor);
		add(body);
		bringToFront(section);
		int inner = width - DICE_PAD * 4;
		float top = addStats(mob, DICE_PAD * 2, section.bottom() + DICE_PAD, inner);
		float bottom = top + addText(info, DICE_PAD * 2, top, inner, DICE_PAD * 3);
		body.setRect(0, DICE_PORTRAIT + DICE_PAD, width, bottom - DICE_PORTRAIT + DICE_PAD);
		resize(width, (int)Math.ceil(body.bottom()) + DICE_PAD);
	}

	private String info(Mob mob) {
		String info = mob.info() + WeaponMatchup.of(mob).description();
		if (mob.alignment == Char.Alignment.ENEMY && MobStats.hasNormalAttack(mob)) {
			info += "\n\n" + Messages.get(WndInfoMob.class, "attack_form", WeaponMatchup.attackForm(mob).label());
		}
		if (mob.alignment == Char.Alignment.ENEMY && Dungeon.hero != null
				&& Dungeon.hero.hasSubClass(HeroSubClasses.DICE_MAGE)
				&& Dungeon.hero.pointsInTalent(Talent.SCHOOL_CONJURATION) > 0) {
			String details = Messages.get(WndInfoMob.class, "shield", mob.shielding());
			MagicPoint mp = Dungeon.hero.buff(MagicPoint.class);
			if (mp != null && mp.isLearned(ExecuteSpell.class)) {
				int threshold = ExecuteSpell.threshold(Dungeon.hero);
				details += "  " + Messages.get(WndInfoMob.class, "execute", threshold, Math.max(0, mob.HP - threshold));
			}
			info = details + "\n\n" + info;
		}
		if (!Dungeon.isChallenged(Challenges.REAL_INTELLIGENCE)) return info;

		StringBuilder items = new StringBuilder();
		String separator = Messages.get(WndInfoMob.class, "item_separator");
		for (Item item : mob.mobEquipment.carriedItems()) {
			if (items.length() > 0) items.append(separator);
			items.append(Messages.titleCase(item.title()));
		}
		if (items.length() > 0) {
			info += "\n\n" + Messages.get(WndInfoMob.class, "carried_items", items);
		}
		return info;
	}
	
	private static class MobTitle extends Component {

		private static final int GAP	= 2;
		
		private CharSprite image;
		private RenderedTextBlock name;
		private HealthBar health;
		private BuffIndicator buffs;
		
		public MobTitle( Mob mob ) {
			
			String mobName = Messages.titleCase( mob.name() );
			name = PixelScene.renderTextBlock( mobName, 9 );
			name.hardlight( TITLE_COLOR );
			add( name );
			
			image = mob.sprite();
			add( image );

			health = new HealthBar();
			health.level(mob);
			add( health );

			buffs = new BuffIndicator( mob, false );
			add( buffs );
		}
		
		@Override
		protected void layout() {
			
			image.x = 0;
			image.y = Math.max( 0, name.height() + health.height() - image.height() );

			float w = width - image.width() - GAP;
			int extraBuffSpace = 0;

			//Tries to make space for up to 11 visible buffs
			do {
				name.maxWidth((int)w - extraBuffSpace);
				buffs.setSize(w - name.width() - 8, 8);
				extraBuffSpace += 8;
			} while (extraBuffSpace <= 40 && !buffs.allBuffsVisible());

			name.setPos(x + image.width() + GAP,
					image.height() > name.height() ? y +(image.height() - name.height()) / 2 : y);

			health.setRect(image.width() + GAP, name.bottom() + GAP, w, health.height());

			buffs.setPos(name.right(), name.bottom() - BuffIndicator.SIZE_SMALL-2);

			height = Math.max(image.y + image.height(), health.bottom());
		}
	}
}
