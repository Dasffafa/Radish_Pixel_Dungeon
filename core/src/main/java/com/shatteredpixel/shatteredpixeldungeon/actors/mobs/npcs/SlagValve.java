package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.AtmosphericLight;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class SlagValve extends RoomDevice {

	public static final int LENGTH = 5;
	private volatile boolean armed;
	private volatile int warningId;

	{
		spriteClass = ValveSprite.class;
		actPriority = HERO_PRIO + 1;
	}

	@Override public boolean isInvulnerable(Class effect) { return true; }

	@Override
	public String description() {
		return Messages.get(this, armed ? "warning" : "desc");
	}

	@Override
	protected String[] choices() {
		String leave = Messages.get(this, "leave");
		return armed ? new String[]{leave} : new String[]{Messages.get(this, "open"), leave};
	}

	@Override
	protected float select(Hero hero, int index) {
		if (armed) return 0;
		armed = true;
		// 开阀耗一回合，再给一整个回合避开火线。由 Actor 保存剩余时间。
		timeToNow();
		postpone(2 * TICK);
		showWarning();
		hero.spendAndNextConstant(TICK);
		return 0;
	}

	private static boolean onLine(Level level, int cell) {
		return !level.water[cell] && !level.solid[cell];
	}

	private void showWarning() {
		if (!armed || sprite == null || sprite.parent == null) return;
		Level level = Dungeon.level;
		int id = ++warningId;
		for (int i = 0; i < LENGTH; i++) {
			int cell = pos + level.width() + i;
			TargetedCell marker = new TargetedCell(cell, 0xFF6622) {
				@Override public void update() {
					if (!armed || id != warningId || Dungeon.level != level || !SlagValve.this.isActive()) killAndErase();
					else {
						visible = level.heroFOV[cell] && onLine(level, cell);
						if (visible) AtmosphericLight.onTile(this, cell, 0xFF6729, 0.32f);
					}
				}
			};
			marker.visible = false;
			sprite.parent.addToBack(marker);
		}
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		showWarning();
	}

	@Override
	protected boolean act() {
		if (!armed) return super.act();
		armed = false;
		Level level = Dungeon.level;
		int start = pos + level.width();
		for (int cell = start; cell < start + LENGTH; cell++) {
			if (!onLine(level, cell)) continue;
			boolean burning = Blob.volumeAt(cell, Fire.class) > 0;
			Fire fire = Blob.seed(cell, 2, Fire.class);
			GameScene.add(fire);
			fire.igniteBlast(cell, burning);
		}
		level.drop(new EnergyCrystal(2), start + LENGTH).sprite.drop();
		destroy();
		sprite.killAndErase();
		return true;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("armed", armed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		armed = bundle.getBoolean("armed");
	}

	public static class ValveSprite extends DeviceSprite {
		public ValveSprite() { super(ItemSpriteSheet.FIRE_BOMB); }
	}
}
