package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.AtmosphericLight;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class Lodestone extends RoomDevice.Mechanism {

	{ spriteClass = CrystalSprite.class; }

	@Override protected String[] choices() { return new String[]{Messages.get(this, "leave")}; }
	@Override protected float operate(Hero hero, int index) { return 0; }

	@Override protected boolean act() {
		Level level = Dungeon.level;
		// 等投掷、命中、附着、掉落都结束后只处理地面上的投武。内圈已经抵达，不反复压格。
		int w = level.width();
		for (int y = -2; y <= 2; y++) {
			for (int x = -2; x <= 2; x++) {
				if (Math.max(Math.abs(x), Math.abs(y)) == 1) continue;
				int from = pos + x + y*w;
				Heap pile = level.heaps.get(from);
				if (pile == null || pile.hidden || pile.type != Heap.Type.HEAP) continue;
				int to = from == pos ? pos + w : pos + Integer.signum(x) + Integer.signum(y)*w;
				Heap dest = level.heaps.get(to);
				if (!level.passable[to] || level.solid[to] || level.pit[to] || level.traps.get(to) != null
						|| level.plants.get(to) != null || (dest != null && (dest.type != Heap.Type.HEAP || dest.hidden))) continue;
				for (Item item : pile.items.toArray(new Item[0])) {
					if (item instanceof MissileWeapon && pile.pickUp(item) != null) {
						Heap landed = level.drop(item, to);
						if (landed.sprite != null && level.heaps.get(to) == landed && level.heroFOV[from]) landed.sprite.drop(from);
					}
				}
			}
		}
		spend(TICK);
		return true;
	}

	public static class Handle extends RoomDevice {
		public int magnetId;

		{ spriteClass = HandleSprite.class; }

		@Override public boolean isInvulnerable(Class effect) { return true; }

		@Override protected String[] choices() {
			return new String[]{Messages.get(this, "release"), Messages.get(Lodestone.class, "leave")};
		}

		@Override protected float select(Hero hero, int index) {
			Actor actor = Actor.findById(magnetId);
			if (!(actor instanceof Lodestone)) return 0;
			Lodestone stone = (Lodestone)actor;
			stone.destroy();
			stone.sprite.killAndErase();
			GLog.i(Messages.get(this, "released"));
			return TICK;
		}

		@Override public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("magnet", magnetId);
		}

		@Override public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			magnetId = bundle.getInt("magnet");
		}
	}

	public static class CrystalSprite extends DeviceSprite {
		public CrystalSprite() {
			super(ItemSpriteSheet.EXOTIC_CRYSTALS);
			tint(0xBE60FF, 0.65f);
		}

		@Override public void update() {
			super.update();
			if (ch instanceof Lodestone && visible) AtmosphericLight.onTile(this, ch.pos, 0xBE60FF, 0.65f);
		}
	}

	public static class HandleSprite extends DeviceSprite {
		public HandleSprite() { super(ItemSpriteSheet.METAL_PART); }
	}
}
