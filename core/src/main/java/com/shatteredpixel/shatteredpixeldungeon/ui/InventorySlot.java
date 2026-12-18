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
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.challenge.SnakeBiteChallengeManager;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;

public class InventorySlot extends ItemSlot {

	private static final int NORMAL		= 0x9953564D;
	private static final int EQUIPPED	= 0x9991938C;

	private ColorBlock bg;
	private Image halo;
	private ColorBlock lineTop;
	private ColorBlock lineBottom;
	private ColorBlock lineLeft;
	private ColorBlock lineRight;
	private RoundedFrame roundedFrame;

	public InventorySlot( Item item ) {

		super( item );
	}

	@Override
	protected void createChildren() {
		bg = new ColorBlock( 1, 1, NORMAL );
		add( bg );

		halo = new Image() {
			@Override
			public void draw() {
				alpha(sprite.alpha());
				super.draw();
			}
		};
		halo.visible = false;
		add(halo);

		super.createChildren();

		lineTop = new ColorBlock( 1, 1, 0xFF000000 | DiceMageUI.GREY_LINE );
		add( lineTop );
		lineBottom = new ColorBlock( 1, 1, 0xFF000000 | DiceMageUI.GREY_LINE );
		add( lineBottom );
		lineLeft = new ColorBlock( 1, 1, 0xFF000000 | DiceMageUI.GREY_LINE );
		add( lineLeft );
		lineRight = new ColorBlock( 1, 1, 0xFF000000 | DiceMageUI.GREY_LINE );
		add( lineRight );

		roundedFrame = UITheme.roundedFrame(DiceMageUI.BLACK, DiceMageUI.GREY_LINE);
		roundedFrame.visible = false;
		addToBack( roundedFrame );
	}

	@Override
	protected void layout() {
		bg.size(width, height);
		bg.x = x;
		bg.y = y;

		lineTop.x = x;
		lineTop.y = y;
		lineTop.size(width, 1);

		lineBottom.x = x;
		lineBottom.y = y + height - 1;
		lineBottom.size(width, 1);

		lineLeft.x = x;
		lineLeft.y = y;
		lineLeft.size(1, height);

		lineRight.x = x + width - 1;
		lineRight.y = y;
		lineRight.size(1, height);

		roundedFrame.setRect(x, y, width, height);

		super.layout();
		if (halo.visible) {
			halo.scale.set(Math.min(1, Math.min(width, height) / halo.width));
			halo.x = sprite.x + (sprite.width - halo.width()) / 2;
			halo.y = sprite.y + (sprite.height - halo.height()) / 2;
			PixelScene.align(halo);
		}
	}

	private static SmartTexture haloTexture() {
		if (TextureCache.contains(InventorySlot.class)) return TextureCache.get(InventorySlot.class);
		Pixmap pixels = new Pixmap(19, 19, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		for (int y = -9; y <= 9; y++) {
			for (int x = -9; x <= 9; x++) {
				int d = (int)Math.hypot(x, y);
				if (d < 10) pixels.drawPixel(x+9, y+9, 16*(10-d));
			}
		}
		pixels.drawPixel(3, 5, 0x999999B0);
		pixels.drawPixel(14, 14, 0xBBBBBBD0);
		pixels.drawPixel(15, 13, 0x77777780);
		SmartTexture texture = new SmartTexture(pixels, SmartTexture.NEAREST, SmartTexture.CLAMP, false);
		TextureCache.put(InventorySlot.class, texture);
		return texture;
	}

	@Override
	public void alpha(float value) {
		super.alpha(value);
		bg.alpha(value);
		lineTop.alpha(value);
		lineBottom.alpha(value);
		lineLeft.alpha(value);
		lineRight.alpha(value);
		roundedFrame.alpha(value);
	}

	@Override
	public void item( Item item ) {

		ItemSprite.Glowing glow = null;
		boolean enchanted = item instanceof Weapon && ((Weapon)item).enchantment != null
				|| item instanceof Armor && ((Armor)item).glyph != null;
		if (enchanted && !SnakeBiteChallengeManager.shouldReplaceItemSprite(item)) {
			glow = item.glowing();
		}
		halo.visible = glow != null;
		if (glow != null) {
			if (halo.texture == null) halo.texture(haloTexture());
			halo.color(glow.color);
			halo.rm = 1 - halo.ra;
			halo.gm = 1 - halo.ga;
			halo.bm = 1 - halo.ba;
		}
		super.item( item );

		boolean diceMage = UITheme.isDiceMage();
		lineTop.visible = diceMage;
		lineBottom.visible = diceMage;
		lineLeft.visible = diceMage;
		lineRight.visible = diceMage;
		roundedFrame.visible = diceMage;
		bg.visible = !diceMage && !(item instanceof Gold || item instanceof Bag);

		if (item != null) {

			boolean equipped = item.isEquipped(Dungeon.hero) ||
					item == Dungeon.hero.belongings.weapon ||
					item == Dungeon.hero.belongings.armor ||
					item == Dungeon.hero.belongings.artifact ||
					item == Dungeon.hero.belongings.misc ||
					item == Dungeon.hero.belongings.ring ||
					item == Dungeon.hero.belongings.secondWep;

			if (diceMage) {
				int fillColor = equipped ? DiceMageUI.PANEL_ALT : DiceMageUI.BLACK;
				bg.texture( TextureCache.createSolid( fillColor ) );
				bg.resetColor();
				roundedFrame.setFillColor(fillColor);
				roundedFrame.setLineColor(DiceMageUI.itemLineColor(item, equipped));
			} else {
				bg.texture( TextureCache.createSolid( equipped ? EQUIPPED : NORMAL ) );
				bg.resetColor();
			}
			if (item.cursed && item.cursedKnown) {
				if (diceMage) {
					bg.ra = +0.10f;
					bg.ga = -0.05f;
				} else {
					bg.ra = +0.3f;
					bg.ga = -0.15f;
				}
			} else if (!item.isIdentified()) {
				if ((item instanceof EquipableItem || item instanceof Wand) && item.cursedKnown){
					bg.ba = diceMage ? 0.12f : 0.3f;
				} else {
					bg.ra = diceMage ? 0.12f : 0.3f;
					bg.ba = diceMage ? 0.12f : 0.3f;
				}
			}

			if (item.name() == null) {
				enable( false );
			} else if (Dungeon.hero.belongings.lostInventory()
					&& !item.keptThroughLostInventory()){
				enable(false);
			}
		} else {
			bg.texture( TextureCache.createSolid( diceMage ? DiceMageUI.BLACK : NORMAL ) );
			bg.resetColor();
			hardlightLines(DiceMageUI.GREY_LINE);
			roundedFrame.setFillColor(DiceMageUI.BLACK);
			roundedFrame.setLineColor(DiceMageUI.GREY_LINE);
		}
	}

	private void hardlightLines(int color) {
		lineTop.hardlight(color);
		lineBottom.hardlight(color);
		lineLeft.hardlight(color);
		lineRight.hardlight(color);
	}

	public Item item(){
		return item;
	}

	@Override
	protected void onPointerDown() {
		bg.brightness( 1.5f );
		Sample.INSTANCE.play( Assets.Sounds.CLICK, 0.7f, 0.7f, 1.2f );
	}

	protected void onPointerUp() {
		bg.brightness( 1.0f );
	}

}
