package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;

/** 与暴风骤雨共用气体扩散，书架在下一次扩散时即能挡住污水。 */
public class Sewage extends Blob {

	@Override
	protected void evolve() {
		super.evolve();
		for (int x = area.left; x < area.right; x++) {
			for (int y = area.top; y < area.bottom; y++) {
				int cell = x + y*Dungeon.level.width();
				if (cur[cell] > 0) {
					Dungeon.level.setCellToWater(true, cell);
					Fire.extinguish(cell);
				}
			}
		}
		for (Char target : Actor.chars()) {
			if (!target.isAlive() || target.pos < 0 || target.pos >= cur.length || cur[target.pos] == 0) continue;
			if (target instanceof DemonWind) continue;
			if (Char.hasProp(target, Char.Property.DEMONIC)) {
				int heal = Math.min(3, target.HT - target.HP);
				if (heal > 0) {
					target.HP += heal;
					if (target.sprite != null && target.sprite.visible) {
						target.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
					}
				}
			} else if (target.buff(Ooze.class) == null) {
				Buff.affect(target, Ooze.class).set(Ooze.DURATION);
			}
		}
	}

	@Override
	public void use(BlobEmitter emitter) {
		super.use(emitter);
		emitter.pour(Speck.factory(Speck.CORROSION), 0.4f);
	}

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}
