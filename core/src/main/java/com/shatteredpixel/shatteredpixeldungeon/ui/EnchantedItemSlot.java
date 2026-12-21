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

	private static final int COLUMNS = 20;
	private static final int PIXELS_PER_SECOND = 16;
	private static final int GLOW_RATE = 10;
	private static final int STEPS = 12;

	// 三颗光点等距，走过三分之一圈后图案重复。步数取三的倍数，长方形也能无缝循环。
	private static class Border extends SmartTexture {
		final RectF[] frames;
		final RectF glow;

		Border(int w, int h, int length) {
			this(w, h, length, length * STEPS / 3);
		}

		private Border(int w, int h, int length, int count) {
			super(new Pixmap(COLUMNS * w, ((count + COLUMNS) / COLUMNS) * h, Pixmap.Format.RGBA8888));
			frames = new RectF[count];
			bitmap.setBlending(Pixmap.Blending.None);
			// 柔光单独占最后一格，呼吸节奏不随边缘光点加速。
			int gx = count % COLUMNS * w, gy = count / COLUMNS * h;
			glow = uvRectBySize(gx, gy, w, h);
			float radius = Math.min(10, Math.min(w, h) / 2f);
			for (int y = 1; y < h - 1; y++) {
				for (int x = 1; x < w - 1; x++) {
					double distance = Math.hypot(x - (w - 1) / 2f, y - (h - 1) / 2f);
					if (distance < radius) bitmap.drawPixel(gx + x, gy + y, (int)(156 * (1 - distance / radius)));
				}
			}
			// 队头、两级拖尾和边框之间按预乘后的亮度过渡，避免半格时忽明忽暗。
			int[] stops = {0x00000059, 0x909090FF, 0x303030BD, 0x10101085, 0x00000059};
			int[] shades = new int[4 * STEPS];
			for (int i = 0; i < shades.length; i++) {
				int from = stops[i / STEPS], to = stops[i / STEPS + 1];
				int a = (from & 255) * (STEPS - i % STEPS);
				int b = (to & 255) * (i % STEPS);
				int grey = ((from >>> 24) * a + (to >>> 24) * b + (a + b) / 2) / (a + b);
				shades[i] = grey * 0x01010100 | (a + b + STEPS / 2) / STEPS;
			}
			for (int i = 0; i < count; i++) {
				int left = i % COLUMNS * w, top = i / COLUMNS * h;
				frames[i] = uvRectBySize(left, top, w, h);
				bitmap.setColor(0x00000059);
				bitmap.drawRectangle(left, top, w, h);
				for (int point = 0; point < 3; point++) {
					int position = i + point * count;
					for (int tail = 0; tail < 4; tail++) {
						int p = (position / STEPS + 1 - tail + length) % length;
						int color = shades[tail * STEPS + position % STEPS];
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

	private static float glowAlpha(float time, int phase, int count) {
		double cycle = ((double)time * GLOW_RATE * STEPS + phase) / count;
		return (float)((138 + 18 * Math.sin(2 * Math.PI * cycle)) / 156);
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
				Border border = (Border)texture;
				RectF[] frames = border.frames;
				frame(border.glow);
				alpha(sprite.alpha() * glowAlpha(Game.timeTotal, phase, frames.length));
				super.draw();

				int index = ((int)(Game.timeTotal * (PIXELS_PER_SECOND * STEPS)) + phase) % frames.length;
				frame(frames[index]);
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
