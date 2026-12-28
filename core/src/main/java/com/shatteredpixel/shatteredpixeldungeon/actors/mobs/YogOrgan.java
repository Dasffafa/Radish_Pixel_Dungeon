package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.YogOrganSprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public abstract class YogOrgan extends YogFist {

	{
		canRangedInMelee = false;
	}

	@Override
	protected boolean canAttack(Char target) {
		return Dungeon.level.adjacent(pos, target.pos);
	}

	@Override
	protected void zap() {
		// 三种器官只能近战。若外部强制触发远程回调，交还行动权。
		spend(TICK);
	}

	@Override
	public String description() {
		return Messages.get(YogOrgan.class, "link") + "\n\n" + Messages.get(this, "desc");
	}

	public static class Heart extends YogOrgan {
		{
			spriteClass = YogOrganSprite.Heart.class;
			HP = HT = 600;
		}

		@Override
		protected boolean act() {
			if (isActive() && paralysed <= 0) {
				for (Char ally : Actor.chars()) {
					if (ally.alignment != alignment || !ally.isActive() || ally.HP >= ally.HT) continue;
					// 圆形光环按格心距离分圈，自身与最内圈相同。
					int ring = Math.max(1, Math.round(Dungeon.level.trueDistance(pos, ally.pos)));
					if (ring <= 4 && ally.heal(2 << (4 - ring), false) > 0
							&& ally.sprite != null && ally.sprite.visible) {
						ally.sprite.emitter().burst(Speck.factory(Speck.HEALING), 2);
					}
				}
			}
			return super.act();
		}
	}

	public static class Brain extends YogOrgan {
		{
			spriteClass = YogOrganSprite.Brain.class;
		}

		@Override
		public int drRoll() {
			return super.drRoll() + Char.combatRoll(4, 8);
		}

		@Override
		public void damage(DamageInfo info) {
			int before = HP;
			super.damage(info);
			// 只计这次实际扣掉的生命，护盾、免疫与过量伤害都不能多召唤。
			int lost = before - Math.max(0, HP);
			if (lost > 20) summonShadows(1 + (lost - 21) / 40);
		}

		private void summonShadows(int count) {
			Level level = Dungeon.level;
			ArrayList<Integer> cells = new ArrayList<>();
			for (int offset : PathFinder.NEIGHBOURS8) {
				int cell = pos + offset;
				if (level.insideMap(cell) && level.passable[cell] && !level.solid[cell]
						&& Actor.findChar(cell) == null) cells.add(cell);
			}
			Random.shuffle(cells);
			for (int i = 0; i < count && i < cells.size(); i++) {
				int cell = cells.get(i);
				if (Actor.findChar(cell) != null) continue;
				Shadow shadow = new Shadow();
				shadow.pos = cell;
				shadow.alignment = alignment;
				shadow.state = shadow.HUNTING;
				GameScene.add(shadow, 1f);
				Actor.add(new Pushing(shadow, pos, cell));
				level.occupyCell(shadow);
			}
		}
	}

	public static class Shadow extends YogDzewa.Larva {
		{
			spriteClass = YogOrganSprite.Shadow.class;
			HP = HT = 50;
			baseSpeed = 1.5f;
		}
	}

	public static class Teeth extends YogOrgan {
		{
			spriteClass = YogOrganSprite.Teeth.class;
		}

		@Override
		public int damageRoll() {
			return super.damageRoll() + Char.combatRoll(15, 30);
		}

		@Override
		public boolean attack(Char target, float dmgMulti, float dmgBonus, float accMulti) {
			if (target == null) return false;
			int before = target.HP;
			boolean hit = super.attack(target, dmgMulti, dmgBonus, accMulti);
			int lost = before - target.HP;
			if (hit && lost > 0 && target.isActive()) {
				Buff.affect(target, Bleeding.class).inflict(Random.Float(0.5f, 1f) * lost, Teeth.class, this);
			}
			return hit;
		}
	}
}
