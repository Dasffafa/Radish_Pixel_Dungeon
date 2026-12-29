package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GoblinRider;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.effects.KillBoatSlashEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

/** 检查持刀角色的实际行动，不用面板攻速代替攻击回调。 */
public class MobWindup implements Scenario {
	public String describe() { return "持斩舰刀的生物每刀前举刀一回合，移动、缴械和换刀打断"; }

	private int slashes() {
		int count = 0;
		for (Gizmo g : Reflect.<List<Gizmo>>get(Dungeon.hero.sprite.parent, "members")) {
			if (g instanceof KillBoatSlashEffect && g.alive) count++;
		}
		return count;
	}

	private boolean strike(Mob carrier, boolean visible) {
		Hero hero = Dungeon.hero;
		carrier.aggro(hero);
		boolean seen = carrier.sprite.visible, shown = hero.sprite.visible;
		try {
			carrier.sprite.visible = hero.sprite.visible = visible;
			return Reflect.call(carrier, "doAttack", new Class<?>[]{Char.class}, hero);
		} finally {
			carrier.sprite.visible = seen;
			hero.sprite.visible = shown;
		}
	}

	private void raise(H h, Mob mob, boolean visible) {
		float before = mob.time;
		int hp = Dungeon.hero.HP;
		boolean synchronous = strike(mob, visible);
		h.check(synchronous && Math.abs(mob.time - before - 1f) < 0.001f && Dungeon.hero.HP == hp,
				mob.name() + " 举刀只消耗一回合，不命中");
	}

	private void swing(H h, Mob mob) {
		int hp = Dungeon.hero.HP;
		float before = mob.time;
		float cost = mob.attackDelay();
		h.check(strike(mob, false) && Dungeon.hero.HP < hp && Math.abs(mob.time - before - cost) < 0.001f,
				mob.name() + " 挥刀造成伤害并按武器耗时");
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.placeHero(Arena.c(10, 11));
		h.setHeroHP(1800, 1800);
		int pos = Arena.c(11, 11);
		RoyalGuard guard = h.spawn(new RoyalGuard(), pos);
		h.world("可见卫兵准备攻击", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.armor = null;
			hero.belongings.setWeapon(null);
			Reflect.set(hero, "defenseSkill", 0);
			guard.state = guard.PASSIVE;
			guard.mobEquipment.weapon = new KillBoatSword();
			raise(h, guard, true);
		});
		h.frames(4);
		h.screenshot("windup");
		h.check(h.get(this::slashes) == 0, "蓄力不播放命中刀光");
		h.saveAndReload();
		RoyalGuard loaded = h.get(() -> (RoyalGuard) Actor.findChar(pos));
		h.require(loaded != null && loaded.equipment() instanceof KillBoatSword, "读档后仍持斩舰刀");
		int hp = h.get(() -> Dungeon.hero.HP);
		h.timeScale(1f);
		h.world("读档后继续", () -> {
			Reflect.set(Dungeon.hero, "defenseSkill", 0);
			h.check(loaded.info().contains(Messages.get(KillBoatSword.class, "mob_ready")), "读档仍显示举刀状态");
			h.check(!strike(loaded, true), "可见挥刀等待攻击动画回调");
		});
		h.require(h.waitUntil(() -> Dungeon.hero.HP < hp, 120), "动画完成后扣血");
		h.frames(20);
		h.check(h.get(this::slashes) == 1, "卫兵命中只出现一次斩舰刀光");
		h.screenshot("strike");
		h.frames(80);
		h.check(h.get(this::slashes) == 0, "命中表现完成后回收");
		h.world("再次举刀、位移、换刀和缴械", () -> {
			h.check(!loaded.info().contains(Messages.get(KillBoatSword.class, "mob_ready")), "挥刀消耗准备状态");
			raise(h, loaded, false);
			loaded.move(Arena.c(11, 12));
			loaded.move(pos);
			raise(h, loaded, false);
			loaded.mobEquipment.weapon = new KillBoatSword();
			raise(h, loaded, false);
			DisarmingTrap trap = new DisarmingTrap();
			trap.set(pos);
			trap.activate();
			h.require(loaded.equipment() == null, "缴械移走正在蓄力的刀");
			h.check(!loaded.info().contains(Messages.get(KillBoatSword.class, "mob_ready")), "缴械清除提示");
			swing(h, loaded);
			loaded.mobEquipment.weapon = new Sword();
			swing(h, loaded);
		});
		for (Mob other : new Mob[]{new Statue(), new Rat(), new GoblinRider()}) {
			other.state = other.PASSIVE;
			other.mobEquipment.weapon = new KillBoatSword();
			h.spawn(other, Arena.c(9, other instanceof Rat ? 10 : other instanceof Statue ? 11 : 12));
			h.world("其他持刀生物", () -> {
				raise(h, other, false);
				swing(h, other);
				raise(h, other, false);
			});
		}
		h.frames(4);
		h.check(h.get(this::slashes) == 0, "双方不可见时不播放刀光");
	}
}
