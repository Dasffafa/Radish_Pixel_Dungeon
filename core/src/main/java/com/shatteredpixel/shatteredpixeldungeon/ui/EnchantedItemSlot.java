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

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.challenge.SnakeBiteChallengeManager;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

class EnchantedItemSlot extends ItemSlot {

	private static final int COLUMNS = 10;
	private static final int PIXELS_PER_SECOND = 4;

	// 每种格内尺寸共用一张帧图。每帧沿周长走一个像素，长边和短边的速度相同。
	private static class Border extends SmartTexture {
		final RectF[] frames;

		Border(int w, int h, int length) {
			super(new Pixmap(COLUMNS * w, ((length + COLUMNS - 1) / COLUMNS) * h, Pixmap.Format.RGBA8888));
			frames = new RectF[length];
			bitmap.setBlending(Pixmap.Blending.None);
			// 同一帧里，柔光以格心为圆心，只有三颗光点沿边缘移动。
			float radius = Math.min(10, Math.min(w, h) / 2f);
			float[] glow = new float[w * h];
			for (int y = 1; y < h - 1; y++) {
				for (int x = 1; x < w - 1; x++) {
					double distance = Math.hypot(x - (w - 1) / 2f, y - (h - 1) / 2f);
					if (distance < radius) glow[y * w + x] = (float)(1 - distance / radius);
				}
			}
			// 一圈内取整次明暗变化，避免长方形帧图首尾衔接时亮度跳变。
			int pulses = Math.max(1, Math.round(length / (4f * PIXELS_PER_SECOND)));
			for (int i = 0; i < length; i++) {
				int left = i % COLUMNS * w, top = i / COLUMNS * h;
				frames[i] = uvRectBySize(left, top, w, h);
				bitmap.setColor(0x00000059);
				bitmap.drawRectangle(left, top, w, h);
				double light = 138 + 18 * Math.sin(2 * Math.PI * pulses * i / length);
				for (int y = 1; y < h - 1; y++) {
					for (int x = 1; x < w - 1; x++) {
						int alpha = (int)(light * glow[y * w + x]);
						if (alpha > 0) bitmap.drawPixel(left + x, top + y, alpha);
					}
				}
				for (int point = 0; point < 3; point++) {
					for (int tail = 0; tail < 3; tail++) {
						int p = (i + point * length / 3 - tail + length) % length;
						int color = tail == 0 ? 0x909090FF : tail == 1 ? 0x303030BD : 0x10101085;
						if (p < w) bitmap.drawPixel(left + p, top, color);
						else if (p < w + h - 1) bitmap.drawPixel(left + w - 1, top + p - w + 1, color);
						else if (length - p >= h) bitmap.drawPixel(left + length - p - h + 1, top + h - 1, color);
						else bitmap.drawPixel(left, top + length - p, color);
					}
				}
			}
		}

		static Border get(int w, int h) {
			String key = EnchantedItemSlot.class.getName() + w + "x" + h;
			if (!TextureCache.contains(key)) TextureCache.put(key, new Border(w, h, 2 * (w + h - 2)));
			return (Border)TextureCache.get(key);
		}
	}

	private Image halo;
	private int phase;
	private boolean enchanted;

	EnchantedItemSlot() {
		super();
	}

	EnchantedItemSlot(Item item) {
		super(item);
	}

	@Override
	protected void createChildren() {
		halo = new Image() {
			@Override
			public void draw() {
				if (!sprite.visible) return;
				RectF[] frames = ((Border)texture).frames;
				int index = ((int)(Game.timeTotal * PIXELS_PER_SECOND) + phase) % frames.length;
				if (frame != frames[index]) frame(frames[index]);
				alpha(sprite.alpha());
				super.draw();
			}
		};
		halo.visible = false;
		add(halo);
		super.createChildren();
	}

	@Override
	protected void layout() {
		super.layout();
		layoutHalo();
	}

	private void layoutHalo() {
		int inset = UITheme.isDiceMage() ? 1 : 0;
		int w = (int)width - margin.left - margin.right - 2 * inset;
		int h = (int)height - margin.top - margin.bottom - 2 * inset;
		halo.visible = enchanted && w > 2 && h > 2;
		if (!halo.visible) return;
		if (halo.texture == null || Math.round(halo.width) != w || Math.round(halo.height) != h) {
			Border border = Border.get(w, h);
			halo.texture(border);
			halo.frame(border.frames[0]);
		}
		halo.x = x + margin.left + inset;
		halo.y = y + margin.top + inset;
		PixelScene.align(halo);
	}

	@Override
	public void item(Item item) {
		// 染血矿镐等物品自带颜色，不能用这层颜色判断未知的诅咒。
		boolean cursed = item instanceof Weapon && ((Weapon)item).hasCurseEnchant()
				|| item instanceof Armor && ((Armor)item).hasCurseGlyph();
		boolean good = item instanceof Weapon && ((Weapon)item).hasGoodEnchant()
				|| item instanceof Armor && ((Armor)item).hasGoodGlyph();
		ItemSprite.Glowing glow = null;
		if ((good || cursed && item.cursedKnown) && !SnakeBiteChallengeManager.shouldReplaceItemSprite(item)) {
			glow = item.glowing();
		}
		enchanted = glow != null;
		if (enchanted) {
			phase = System.identityHashCode(item) & 0xFFFF;
			if (halo.flipHorizontal != cursed) {
				halo.flipHorizontal = cursed;
				if (halo.texture != null) halo.frame(halo.frame());
			}
			halo.color(glow.color);
			halo.rm = 1 - halo.ra;
			halo.gm = 1 - halo.ga;
			halo.bm = 1 - halo.ba;
		}
		super.item(item);
		layoutHalo();
	}
}
