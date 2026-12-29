package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;

public abstract class DruidPlant extends Mob {

	{
		alignment = Alignment.ALLY;
		state = WANDERING;
		properties.add(Property.IMMOVABLE);
	}

	@Override
	protected boolean getCloser(int target) {
		return false;
	}

	@Override
	protected boolean getFurther(int target) {
		return false;
	}

	@Override
	protected void throwItems() {
		// 可以主动让植物枯萎，保留脚下的道具，避免种植时把道具抛过障碍。
	}

	@Override
	public boolean canInteract(Char ch) {
		return ch == Dungeon.hero && ch != null && ch.isAlive() && isActive()
				&& alignment == Alignment.ALLY && heroShouldInteract()
				&& Dungeon.level != null && Dungeon.level.mobs.contains(this)
				&& Dungeon.level.heroFOV[pos];
	}

	@Override
	public boolean interact(Char ch) {
		Game.runOnRenderThread(() -> {
			if (!canInteract(ch)) return;
			GameScene.show(new WndOptions(Messages.titleCase(name()),
					Messages.get(DruidPlant.class, "dismiss", name()),
					Messages.get(DruidPlant.class, "wither"), Messages.get(DruidPlant.class, "keep")) {
				@Override
				protected void onSelect(int index) {
					if (index == 0 && DruidPlant.this.canInteract(ch)) banish();
				}
			});
		});
		return false;
	}
}
