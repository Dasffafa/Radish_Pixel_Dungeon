package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

public class EchoStone extends RoomDevice {
	{
		spriteClass = StoneSprite.class;
	}

	@Override
	protected String[] choices() {
		return new String[]{Messages.get(this, "strike"), Messages.get(this, "leave")};
	}

	@Override
	protected float select(Hero hero, int index) {
		Vein rich = null;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof Vein && ((Vein)mob).rich && Dungeon.level.distance(pos, mob.pos) <= 2) rich = (Vein)mob;
		}
		if (rich == null) {
			GLog.i(Messages.get(this, "empty"));
			return 0;
		}
		Sample.INSTANCE.play(Assets.Sounds.MINE);
		if (rich.sprite != null && rich.sprite.visible) new Flare(6, 24).color(0x68CCFF, true).show(rich.sprite, 1.2f);
		GLog.w(Messages.get(this, rich.pos == pos - 2 ? "west" : rich.pos == pos + 2 ? "east" : "north"));
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob.alignment == Alignment.ENEMY && Dungeon.level.distance(pos, mob.pos) <= 8) mob.beckon(pos);
		}
		return TICK;
	}

	public static class Vein extends RoomDevice {
		public boolean rich;

		{
			spriteClass = VeinSprite.class;
		}

		@Override
		protected String[] choices() {
			return new String[]{Messages.get(this, "dig"), Messages.get(EchoStone.class, "leave")};
		}

		@Override
		protected float select(Hero hero, int index) {
			Sample.INSTANCE.play(Assets.Sounds.MINE);
			if (rich) {
				Dungeon.level.drop(new EnergyCrystal(2), pos).sprite.drop();
				for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (mob != this && (mob instanceof EchoStone || mob instanceof Vein)
							&& Dungeon.level.distance(pos, mob.pos) <= 4) {
						mob.destroy();
						mob.sprite.killAndErase();
					}
				}
			} else {
				GLog.i(Messages.get(this, "empty"));
			}
			return 2 * TICK;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("rich", rich);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			rich = bundle.getBoolean("rich");
		}
	}

	public static class StoneSprite extends DeviceSprite {
		public StoneSprite() { super(ItemSpriteSheet.STONE_MARROW); }
	}

	public static class VeinSprite extends DeviceSprite {
		public VeinSprite() { super(ItemSpriteSheet.ORE); }
	}
}
