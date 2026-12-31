package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class VentWheel extends RoomDevice.Mechanism {

	public int dir, controllerId;
	private int pause;
	private int delay;
	private boolean far;

	{ spriteClass = WheelSprite.class; }

	private VentWheel controller() {
		if (controllerId == 0) return this;
		Actor actor = Actor.findById(controllerId);
		return actor instanceof VentWheel ? (VentWheel)actor : null;
	}

	@Override public String description() {
		VentWheel source = controller();
		String desc = Messages.get(this, "desc");
		if (source != null && source.pause > 0) desc += "\n\n" + Messages.get(this, "quiet", source.pause);
		return desc;
	}

	@Override protected String[] choices() {
		return new String[]{Messages.get(this, "drain"), Messages.get(this, "leave")};
	}

	@Override protected float operate(Hero hero, int index) {
		VentWheel source = controller();
		if (source == null) return 0;
		source.drain();
		GLog.i(Messages.get(this, "cleared"));
		return TICK;
	}

	// 两个风门共用入口的时钟。仅排出本室内的毒气，不影响其他房间或不同种类的气体。
	private void drain() {
		Level level = Dungeon.level;
		Blob gas = level.blobs.get(ToxicGas.class);
		if (gas != null && gas.volume > 0) {
			for (int y = -2; y <= 2; y++) {
				for (int x = -1; x <= 9; x++) gas.clearAfterEvolve(pos + x*dir + y*level.width());
			}
		}
		timeToNow();
		postpone(TICK);
		pause = 15;
		delay = 0;
	}

	@Override protected boolean act() {
		if (controllerId != 0) return super.act();
		if (pause > 0) {
			pause--;
		} else if (delay > 0) {
			delay--;
		} else {
			int cell = pos + (far ? 5 : 3) * dir;
			if (!Dungeon.level.solid[cell]) GameScene.add(Blob.seed(cell, 18, ToxicGas.class));
			far = !far;
			delay = 1;
		}
		spend(TICK);
		return true;
	}

	@Override public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("dir", dir);
		bundle.put("controller", controllerId);
		bundle.put("pause", pause);
		bundle.put("delay", delay);
		bundle.put("far", far);
	}

	@Override public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		dir = bundle.getInt("dir");
		controllerId = bundle.getInt("controller");
		pause = bundle.getInt("pause");
		delay = bundle.getInt("delay");
		far = bundle.getBoolean("far");
	}

	public static class WheelSprite extends DeviceSprite {
		public WheelSprite() { super(ItemSpriteSheet.WATERWHEEL); }
	}
}
