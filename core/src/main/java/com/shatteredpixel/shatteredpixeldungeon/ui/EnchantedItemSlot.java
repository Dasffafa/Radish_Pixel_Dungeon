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

	private static final int SIZE = 20;
	private static final int COLUMNS = 12;
	private static final int FPS = 8;
	private static final RectF[] FRAMES = new RectF[12 * FPS];

	private Image halo;
	private int phase;
	private boolean cursed;

	EnchantedItemSlot() {
		super();
	}

	EnchantedItemSlot(Item item) {
		super(item);
	}

	@Override
	protected void createChildren() {
		halo = new Image() {
			private int lastFrame = -1;

			@Override
			public void draw() {
				if (!sprite.visible) return;
				int index = ((int)(Game.timeTotal * FPS) + phase) % FRAMES.length;
				if (cursed) index = FRAMES.length - 1 - index;
				if (index != lastFrame) {
					frame(FRAMES[index]);
					lastFrame = index;
				}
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
		if (!halo.visible) return;
		int inset = UITheme.isDiceMage() ? 1 : 0;
		float size = Math.max(0, Math.min(SIZE, Math.min(width, height) - 2 * inset));
		halo.scale.set(size / SIZE);
		halo.x = Math.max(x + inset, Math.min(right() - inset - size, sprite.x + (sprite.width() - size) / 2));
		halo.y = Math.max(y + inset, Math.min(bottom() - inset - size, sprite.y + (sprite.height() - size) / 2));
		PixelScene.align(halo);
	}

	private static SmartTexture haloTexture() {
		if (TextureCache.contains(EnchantedItemSlot.class)) return TextureCache.get(EnchantedItemSlot.class);
		// 背光和三颗光点共用帧图，刷新快捷格时不重置动画，也不消耗游戏随机数。
		Pixmap pixels = new Pixmap(COLUMNS * SIZE, (FRAMES.length / COLUMNS) * SIZE, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		float center = (SIZE - 1) / 2f;
		for (int i = 0; i < FRAMES.length; i++) {
			int left = (i % COLUMNS) * SIZE, top = (i / COLUMNS) * SIZE;
			double t = i / (double)FRAMES.length;
			double light = 138 + 18 * Math.sin(6 * Math.PI * t);
			for (int y = 0; y < SIZE; y++) {
				for (int x = 0; x < SIZE; x++) {
					double falloff = 1 - Math.hypot(x - center, y - center) / (SIZE / 2f);
					if (falloff > 0) pixels.drawPixel(left + x, top + y, (int)(falloff * light));
				}
			}
			for (int point = 0; point < 3; point++) {
				double age = (2 * t + point / 3d) % 1;
				double angle = 2 * Math.PI * (t + point / 3d);
				double radius = 5.5 + 3.5 * age;
				int x = left + (int)Math.round(center + radius * Math.cos(angle));
				int y = top + (int)Math.round(center + radius * Math.sin(angle));
				int alpha = (int)(248 * Math.sin(Math.PI * age));
				if (alpha < 64) continue;
				pixels.drawPixel(x, y, 0xADADAD00 | alpha);
				int dx = (int)Math.round(Math.sin(angle)), dy = -(int)Math.round(Math.cos(angle));
				pixels.drawPixel(x + dx, y + dy, 0x30303000 | alpha / 2);
			}
		}
		SmartTexture texture = new SmartTexture(pixels, SmartTexture.NEAREST, SmartTexture.CLAMP, false);
		for (int i = 0; i < FRAMES.length; i++) {
			FRAMES[i] = texture.uvRectBySize((i % COLUMNS) * SIZE, (i / COLUMNS) * SIZE, SIZE, SIZE);
		}
		TextureCache.put(EnchantedItemSlot.class, texture);
		return texture;
	}

	@Override
	public void item(Item item) {
		ItemSprite.Glowing glow = null;
		// 染血矿镐等物品自带颜色，不能用这层颜色判断未知的诅咒。
		cursed = item instanceof Weapon && ((Weapon)item).hasCurseEnchant()
				|| item instanceof Armor && ((Armor)item).hasCurseGlyph();
		boolean enchanted = item instanceof Weapon && ((Weapon)item).hasGoodEnchant()
				|| item instanceof Armor && ((Armor)item).hasGoodGlyph();
		if ((enchanted || cursed && item.cursedKnown) && !SnakeBiteChallengeManager.shouldReplaceItemSprite(item)) {
			glow = item.glowing();
		}
		halo.visible = glow != null;
		if (glow != null) {
			if (halo.texture == null) {
				halo.texture(haloTexture());
				halo.frame(FRAMES[0]);
			}
			phase = (System.identityHashCode(item) & Integer.MAX_VALUE) % FRAMES.length;
			halo.color(glow.color);
			halo.rm = 1 - halo.ra;
			halo.gm = 1 - halo.ga;
			halo.bm = 1 - halo.ba;
		}
		super.item(item);
		layoutHalo();
	}
}
