package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.DragonEffects;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.function.BooleanSupplier;

public class DragonCore extends Mob {

	private int delay = 3;
	private int aim = -1;
	private int[] targets = new int[0];
	private volatile int warningId;
	private boolean shattered;

	{
		spriteClass = BossSprite.Core.class;
		HP = HT = 50;
		viewDistance = 8;
		defenseSkill = 0;
		EXP = 0;
		maxLvl = -2;
		PASSIVE = new Watch();
		state = PASSIVE;
		properties.add(Property.MINIBOSS);
		properties.add(Property.IMMOVABLE);
		properties.add(Property.STATIC);
	}

	private class Watch extends Passive {
		@Override
		public boolean act(boolean seen, boolean justAlerted) {
			enemySeen = seen;
			if (aim != -1) {
				for (int cell : targets) {
					if (!Dungeon.level.water[cell] && !Dungeon.level.solid[cell]) GameScene.add(Blob.seed(cell, 3, Fire.class));
				}
				aim = -1;
				targets = new int[0];
				warningId++;
			}
			if (delay > 0) delay--;
			if (delay == 0 && seen && !isCharmedBy(enemy)) {
				aim = enemy.pos;
				// 预警后被挖开的地格不应凭空起火。泼水仍能扑灭预警区内的火焰。
				ArrayList<Integer> cells = ChargingBoss.square(aim, 1);
				cells.removeIf(c -> Dungeon.level.water[c]);
				targets = ChargingBoss.cells(cells);
				delay = 3;
				showWarning();
				if (cells.contains(Dungeon.hero.pos)) {
					GLog.w(Messages.get(DragonCore.this, "warn"));
					Dungeon.hero.interrupt();
				}
			}
			spendConstant(TICK);
			if (aim != -1) postpone(Dungeon.hero.cooldown());
			return true;
		}
	}

	private void showWarning() {
		final int id = ++warningId;
		final Level level = Dungeon.level;
		if (aim == -1 || level == null || sprite == null || sprite.parent == null) return;
		BooleanSupplier valid = () -> warningId == id && isActive() && Dungeon.level == level && level.mobs.contains(this);
		for (int cell : targets) {
			TargetedCell marker = DragonEffects.warning(cell, () -> valid.getAsBoolean()
					&& !level.water[cell] && !level.solid[cell], DragonEffects.Sign.FLAME, pos, aim);
			marker.visible = level.heroFOV[cell];
			sprite.parent.addToBack(marker);
		}
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		showWarning();
	}

	private CaveDragon dragon() {
		if (Dungeon.level == null) return null;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof CaveDragon && mob.isActive()) return (CaveDragon) mob;
		}
		return null;
	}

	@Override
	public void die(Object cause) {
		// 解除死亡标记时可能再次调用死亡处理，碎裂与掉落只结算一次。
		if (shattered || !Dungeon.level.mobs.contains(this)) return;
		shattered = true;
		warningId++;
		CaveDragon dragon = dragon();
		super.die(cause);
		if (dragon != null && dragon.isActive()) dragon.coreDied(lastAttacker, pos);
	}

	@Override
	public String description() {
		String text = super.description();
		CaveDragon dragon = dragon();
		if (dragon == null || !Dungeon.level.mobs.contains(this)) return text;
		int count = dragon.cores();
		text += "\n\n" + Messages.get(this, "healing", count, count * 3);
		for (int n = 2; n <= Math.min(8, count); n += 2) text += "\n" + Messages.get(this, "power_" + n);
		return text;
	}

	@Override
	public void beckon(int cell) {
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("fire_delay", delay);
		bundle.put("fire_aim", aim);
		if (aim != -1) bundle.put("fire_cells", targets);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains("fire_delay")) {
			delay = bundle.getInt("fire_delay");
			aim = bundle.getInt("fire_aim");
			if (aim != -1) targets = bundle.getIntArray("fire_cells");
		} else if (HT == 100) {
			// 旧档按剩余生命比例换算，移除旧版自带的定命。
			HT = 50;
			HP = (HP + 1) / 2;
			Buff.detach(this, Doom.class);
		}
	}
}
