package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MoonlightPainter;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Profane;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.Scene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import java.util.HashSet;

public class FireCrystalFlower extends RegionalMob {
	// 警戒范围只管主动发现敌人，受击时仍按独立射程回击。
	private static final int COUNTER_RANGE = 8;

	{
		spriteClass = RegionalSprite.Flower.class;
		HP = HT = 120;
		minDamage = 12;
		maxDamage = 24;
		minArmor = 4;
		maxArmor = 8;
		baseSpeed = 0f;
		viewDistance = 1;
		defenseSkill = 26;
		accuracy = 32;
		EXP = 15;
		maxLvl = 28;
		properties.add(Property.IMMOVABLE);
		properties.add(Property.FIERY);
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
	public boolean add(Buff buff) {
		if (!super.add(buff)) return false;
		if (buff instanceof ChampionEnemy) updateSight();
		return true;
	}

	@Override
	public boolean remove(Buff buff) {
		if (!super.remove(buff)) return false;
		if (buff instanceof ChampionEnemy) updateSight();
		return true;
	}

	private void updateSight() {
		viewDistance = buff(ChampionEnemy.Projecting.class) != null ? 4
				: buff(ChampionEnemy.Giant.class) != null ? 2 : 1;
	}

	private static boolean source(Char ch, Alignment side) {
		return ch instanceof FireCrystalFlower && ch.alignment == side && ch.isActive();
	}

	private static boolean demon(Char ch) {
		return ch instanceof Mob && !(ch instanceof FireCrystalFlower)
				&& ch.alignment != Alignment.NEUTRAL && ch.isActive() && Char.hasProp(ch, Property.DEMONIC);
	}

	private static boolean hasSource(Iterable<Char> chars, Alignment side) {
		for (Char ch : chars) if (source(ch, side)) return true;
		return false;
	}

	// Actor 在 onAdd 之后才把新成员加入 chars，在 onRemove 之前已将其移除。
	public static void refreshPower(Char changed) {
		if (changed instanceof FireCrystalFlower) {
			refreshFlowers(changed);
		} else if (demon(changed) || changed.buff(CrystalPower.class) != null) {
			setPower(changed, hasSource(Actor.chars(), changed.alignment));
		}
	}

	@Override
	protected void onRemove() {
		super.onRemove();
		refreshFlowers(null);
	}

	private static void refreshFlowers(Char incoming) {
		HashSet<Char> chars = Actor.chars();
		boolean enemies = source(incoming, Alignment.ENEMY) || hasSource(chars, Alignment.ENEMY);
		boolean allies = source(incoming, Alignment.ALLY) || hasSource(chars, Alignment.ALLY);
		for (Char ch : chars) {
			if (ch instanceof Mob) setPower(ch, ch.alignment == Alignment.ALLY ? allies : enemies);
		}
	}

	private static void setPower(Char ch, boolean active) {
		CrystalPower power = ch.buff(CrystalPower.class);
		if (active && demon(ch)) {
			if (power == null) Buff.affect(ch, CrystalPower.class);
		} else if (power != null) {
			power.expire();
		}
	}

	public static class CrystalPower extends Buff {
		{ type = buffType.POSITIVE; }

		@Override
		public String icon() {
			return BuffIndicator.IMBUE;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0xFF4938);
		}

		@Override
		public void fx(boolean on) {
			if (on) target.sprite.add(CharSprite.State.CRYSTAL_POWER);
			else target.sprite.remove(CharSprite.State.CRYSTAL_POWER);
		}

		@Override
		public void detach() {
			HashSet<Char> chars = Actor.chars();
			if (chars.contains(target) && demon(target) && hasSource(chars, target.alignment)) return;
			expire();
		}

		private void expire() {
			super.detach();
		}
	}

	private static boolean canIgnite(Char target) {
		return !Dungeon.level.water[target.pos] || target.flying || MoonlightPainter.keepsBurning(target);
	}

	// 每朵花独立尝试一次，附伤不重复掷骰，已有的长燃烧不会被缩短。
	@SubscribeEvent(event = AttackHitEvent.class, priority = -110)
	public static void igniteMelee(AttackHitEvent event) {
		Char attacker = event.getAttacker();
		Char victim = event.getDefender();
		if (!demon(attacker) || !victim.isActive() || victim.alignment == Alignment.NEUTRAL
				|| victim.alignment == attacker.alignment) return;
		AttackBundle attack = AttackBundle.active();
		if (attack == null || attack.getPrimaryDamage() != event.getDamage()
				|| attack.rangedMobAttack || !canIgnite(victim)) return;

		for (Mob mob : Dungeon.level.mobs) {
			if (source(mob, attacker.alignment) && Random.Int(2) == 0) {
				Buff.affect(victim, Burning.class).reigniteAtLeast(victim, 4f, mob);
				return;
			}
		}
	}

	private boolean engaged() {
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isActive() || ch.invisible > 0 || isCharmedBy(ch)) continue;
			if (ch.alignment == Alignment.NEUTRAL || (ch.alignment == alignment
					&& buff(Amok.class) == null && ch.buff(StoneOfAggression.Aggression.class) == null)) continue;
			if (distance(ch) <= viewDistance && canAttack(ch) && Dungeon.level.canSeeNow(this, ch.pos)
					&& (ch != Dungeon.hero || !Profane.hides(this, Dungeon.hero))) return true;
		}
		return false;
	}

	boolean canCounter(Char attacker) {
		return isActive() && paralysed == 0 && attacker != this && attacker.isActive()
				&& !isInvulnerable(attacker.getClass()) && !isCharmedBy(attacker)
				&& !canAttack(attacker) && !engaged();
	}

	boolean canFireAt(Char target) {
		return target != this && target.isActive() && !isCharmedBy(target)
				&& distance(target) <= COUNTER_RANGE
				&& new Ballistica(pos, target.pos, Ballistica.PROJECTILE).collisionPos == target.pos;
	}

	private Char counterTarget(Char attacker) {
		Char best = null;
		float nearest = Float.MAX_VALUE;
		int tied = 0;
		for (Char ch : Actor.chars()) {
			if (ch.buff(Deminion.Sigil.class) == null || !canFireAt(ch)) continue;
			float distance = Dungeon.level.trueDistance(pos, ch.pos);
			if (distance < nearest) {
				best = ch;
				nearest = distance;
				tied = 1;
			} else if (distance == nearest && Random.Int(++tied) == 0) {
				best = ch;
			}
		}
		// 引导只选可达的烙印。普通回击即使射不够远或途中有遮挡也要发射。
		return best != null ? best : attacker;
	}

	@Override
	public void damage(DamageInfo info) {
		if (!isActive()) return;
		Char attacker = info.getAttacker();
		AttackBundle attack = AttackBundle.active();
		Object src = info.getSource();
		if (attacker == null && src instanceof DiceMageSpell) attacker = Dungeon.hero;
		// 一次命中的附伤不重复触发。受击解除麻痹时，本次仍不能反击。
		boolean counter = attacker != null && !(src instanceof ReflectedFireball)
				&& !(src instanceof ScrollOfRetribution) && !(src instanceof ScrollOfPsionicBlast)
				&& !(src instanceof Deminion.DeminionCritClass)
				&& (attack != null ? attack.getPrimaryDamage() == info
					: !info.isDoT() && !(src instanceof Buff) && !(src instanceof Blob)
						&& (info.isPhysical() || info.isMagical() || src == attacker))
				&& canCounter(attacker);
		super.damage(info);
		if (counter) fireAt(counterTarget(attacker));
	}

	private void fireAt(Char aim) {
		Level level = Dungeon.level;
		Ballistica shot = new Ballistica(pos, aim.pos, Ballistica.PROJECTILE);
		int end = shot.path.get(Math.min(COUNTER_RANGE, shot.dist));
		boolean grass = false;
		for (int i = 1; i <= Math.min(COUNTER_RANGE, shot.dist); i++) {
			int cell = shot.path.get(i);
			int terrain = level.map[cell];
			if (terrain == Terrain.HIGH_GRASS || terrain == Terrain.FURROWED_GRASS) {
				end = cell;
				grass = true;
				break;
			}
		}
		int landing = end;
		Char target = grass || end == pos ? null : Actor.findChar(end);
		ReflectedFireball fireball = new ReflectedFireball();
		if (target == null && !level.water[end]) {
			Fire fire = Fire.aimFireball(landing);
			fireball.onImpact(() -> {
				if (fire.landFireball(level, landing)) {
					GameScene.updateMap(landing);
					Dungeon.observe();
				}
			});
		} else if (target != null && hit(this, target, false)) {
			// 保留反伤和死亡的先后顺序。例如震爆方石可能先被反杀，再轮到自伤。
			int damage = Math.round(Char.combatRoll(4, 8) * spawnPower());
			if (level.water[target.pos] && !target.flying) damage = Math.round(damage / 2f);
			else Buff.affect(target, Burning.class).reigniteFrom(target, this);
			strike(target, damage, DamageType.FIRE, fireball);
		} else if (target != null && target.sprite != null) {
			CharSprite victim = target.sprite;
			// 武僧的格挡等效果也在这里结算，不能等动画或因视野外而跳过。
			String verb = target.defenseVerb();
			if (victim.visible) {
				fireball.onImpact(() -> {
					if (target.sprite == victim && victim.ch == target) victim.showStatus(CharSprite.NEUTRAL, verb);
				});
			}
		}
		Flight flight = new Flight(level, fireball.feedback);
		fireball.feedback = null;
		if (end != pos && sprite != null && sprite.parent != null && (sprite.visible || level.heroFOV[end])) {
			Actor.add(flight);
			MagicMissile.boltFromChar(sprite.parent, MagicMissile.FIRE, sprite, end, flight);
			Sample.INSTANCE.play(Assets.Sounds.ZAP);
		} else {
			flight.call();
		}
	}

	// 射弹从受击时开始飞行。若原动作尚未完成时就已落地，不再等待第二次回调。
	private static class Flight extends Actor implements Callback {
		private final Level level;
		private final Scene scene = Game.scene();
		private Runnable feedback;
		private boolean waiting, landed;

		Flight(Level level, Runnable feedback) {
			actPriority = VFX_PRIO;
			this.level = level;
			this.feedback = feedback;
		}

		@Override
		protected synchronized boolean act() {
			// 旧场景销毁时不会再收到它的射弹回调。同层重建后由这个行动完成落点。
			if (!landed && Game.scene() == scene) {
				waiting = true;
				return false;
			}
			if (!landed) land();
			Actor.remove(this);
			return true;
		}

		private void land() {
			landed = true;
			Runnable impact = feedback;
			feedback = null;
			if (level == Dungeon.level && impact != null) impact.run();
		}

		@Override
		public synchronized void call() {
			if (landed || Game.scene() != scene) return;
			try {
				land();
			} finally {
				if (waiting) next();
			}
		}
	}

	public static class ReflectedFireball implements DamageInfo.DelayedImpact {
		private Runnable feedback;

		@Override
		public void onImpact(Runnable show) {
			feedback = show;
		}
	}
}
