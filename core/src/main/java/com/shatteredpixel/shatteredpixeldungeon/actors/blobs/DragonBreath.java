package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public class DragonBreath extends Blob {

	@Override
	protected void evolve() {
		super.evolve();
		for (int y = area.top; y < area.bottom; y++) {
			for (int x = area.left; x < area.right; x++) {
				int cell = x + y * Dungeon.level.width();
				if (Dungeon.level.water[cell]) {
					// 扩散后的下一帧也要清掉，避免刚泼过水就从邻格重新漫入。
					volume -= off[cell];
					off[cell] = 0;
				} else if (cur[cell] > 0) {
					ignite(Actor.findChar(cell), 5);
				}
			}
		}
	}

	public static void ignite(Char ch, int turns) {
		if (ch == null || !ch.isActive() || Dungeon.level.water[ch.pos]
				|| ch.buff(BlobImmunity.class) != null || ch.isImmune(Burning.class)) return;
		Burning burning = Buff.affect(ch, Burning.class);
		if (burning != null) burning.reignite(ch, turns);
	}

	@Override
	public void use(BlobEmitter emitter) {
		super.use(emitter);
		emitter.pour(FlameParticle.FACTORY, 0.12f);
	}

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}
