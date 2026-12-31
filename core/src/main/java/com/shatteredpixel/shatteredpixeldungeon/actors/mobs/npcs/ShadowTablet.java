package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.ShadowDoor;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoor;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class ShadowTablet extends RoomDevice.Mechanism {

	public int gate;
	private volatile int markerId;

	{ spriteClass = TabletSprite.class; }

	private ShadowDoor door() {
		SpecialDoor door = SpecialDoors.get(Dungeon.level, gate);
		return door instanceof ShadowDoor ? (ShadowDoor)door : null;
	}

	@Override
	protected String[] choices() {
		ShadowDoor door = door();
		String leave = Messages.get(this, "leave");
		if (door == null || door.unlocked) return new String[]{leave};
		return new String[]{Messages.get(this, door.shadow < 0 ? "touch" : "reset"), leave};
	}

	@Override
	protected float operate(Hero hero, int index) {
		ShadowDoor door = door();
		if (door != null && !door.unlocked) {
			door.begin(hero.pos);
			GLog.i(Messages.get(this, "following"));
		}
		return 0;
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (sprite == null || sprite.parent == null) return;
		Level level = Dungeon.level;
		ShadowDoor door = door();
		if (door == null) return;
		int id = ++markerId;
		// 影子只作显示，不占格，不算作角色或其它机关的配重。
		Image echo = new Image() {
			@Override public void update() {
				if (id != markerId || level != Dungeon.level || !ShadowTablet.this.isActive()) {
					killAndErase();
					return;
				}
				int cell = door.shadow;
				visible = cell >= 0 && level.heroFOV[cell] && Dungeon.hero.sprite != null;
				if (!visible) return;
				if (texture == null) {
					copy(Dungeon.hero.sprite);
					hardlight(0x8466C2);
					alpha(0.8f);
				}
				point(Dungeon.hero.sprite.worldToCamera(cell));
			}
		};
		echo.visible = false;
		sprite.parent.addToBack(echo);
	}

	@Override public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("gate", gate);
	}

	@Override public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		gate = bundle.getInt("gate");
	}

	public static class TabletSprite extends DeviceSprite {
		public TabletSprite() { super(ItemSpriteSheet.TOMB); }
	}
}
