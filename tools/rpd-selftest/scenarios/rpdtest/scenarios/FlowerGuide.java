package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.CharFinalDamageEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlowerGuide implements Scenario {
	@Override public String describe() { return "印刻者借花绕过阻挡，核对两段弹道、视野、阵营和回调"; }

	public static class Caster extends Deminion {
		int callbacks;
		boolean canAim() { return canAttack(Dungeon.hero); }
		boolean shoot() { return doAttack(Dungeon.hero); }
		@Override public void onZapComplete() {
			callbacks++;
			super.onZapComplete();
		}
	}

	private static int fireballs, direct, burning;

	private static void record(CharFinalDamageEvent event) {
		if (event.getTarget() != Dungeon.hero) return;
		if (event.getSource() instanceof FireCrystalFlower.ReflectedFireball) {
			fireballs++;
			direct += event.getDamage();
		} else if (event.getType() == DamageType.BURNING_STATUS) {
			burning += event.getDamage();
		}
	}

	private static void aim(HitCheckEvent event) {
		if (event.getAttacker() instanceof Caster || event.getAttacker() instanceof FireCrystalFlower) event.forceHit();
	}

	@Override public void run(H h) {
		Arena.start(h);
		Caster caster = h.spawn(new Caster(), Arena.c(14, 10));
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(12, 12));
		Rat block = Arena.dummy(h, Arena.c(12, 10));
		Char hero = Dungeon.hero;
		h.world("隔着怪物射击", () -> {
			flower.state = flower.PASSIVE;
			caster.aggro(hero);
			caster.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(caster, caster.fieldOfView);
			h.require(!caster.canAim(), "未烙印时不能隔怪射击");
			Buff.prolong(hero, Deminion.Sigil.class, 9f);
			h.require(caster.canAim(), "双方都看见花，能绕过挡路的怪物");
			for (int cell : new int[]{Arena.c(13, 11), Arena.c(11, 11)}) {
				Level.set(cell, Terrain.WALL);
				h.check(!caster.canAim(), "墙能拦住任一段弹道 " + cell);
				Level.set(cell, Terrain.EMPTY);
			}
			caster.fieldOfView[flower.pos] = false;
			h.check(!caster.canAim(), "印刻者看不见花");
			caster.fieldOfView[flower.pos] = true;
			Dungeon.level.heroFOV[flower.pos] = false;
			h.check(!caster.canAim(), "英雄看不见花");
			Dungeon.level.heroFOV[flower.pos] = true;
			hero.invisible++;
			h.check(!caster.canAim(), "不绕过英雄隐身");
			hero.invisible--;
			Buff.affect(flower, Paralysis.class, 4f);
			h.check(!caster.canAim(), "花被麻痹");
			Buff.detach(flower, Paralysis.class);
			Buff.affect(flower, Challenge.SpectatorFreeze.class, 3f);
			h.check(!caster.canAim(), "不能借用决斗中的旁观者");
			Buff.detach(flower, Challenge.SpectatorFreeze.class);
			Buff.affect(flower, Charm.class, 4f).object = hero.id();
			h.check(!caster.canAim(), "花被英雄魅惑");
			Buff.detach(flower, Charm.class);
			Buff.affect(flower, StoneOfAggression.Aggression.class, 4f);
			h.check(!caster.canAim(), "敌意符石阻止借花");
			Buff.detach(flower, StoneOfAggression.Aggression.class);
			Buff.affect(caster, Amok.class, 4f);
			h.check(!caster.canAim(), "狂乱后不能借花");
			Buff.detach(caster, Amok.class);
			caster.alignment = Char.Alignment.ALLY;
			h.check(!caster.canAim(), "友方印刻者不参与");
			caster.alignment = Char.Alignment.ENEMY;
			flower.alignment = Char.Alignment.ALLY;
			h.check(caster.canAim(), "不限花的阵营");
			flower.alignment = Char.Alignment.ENEMY;
			caster.aggro(hero);
			h.require(caster.canAim() && caster.sprite.visible && flower.sprite.visible, "可见时走动画回调");
			caster.time = Actor.now();
			fireballs = direct = burning = 0;
			EventManager.registerSubscriber(CharFinalDamageEvent.class, FlowerGuide.class, "record", 0);
			EventManager.registerSubscriber(HitCheckEvent.class, FlowerGuide.class, "aim", 0);
		});
		try {
			h.rest(1);
			h.world("一次法术只引出一枚火球", () -> {
				int loss = hero.HT - hero.HP;
				// 英雄取回行动权前可能已结算第一次燃烧，不能把整回合失血当成火球直伤。
				h.check(fireballs == 1 && direct >= 4 && direct <= 8 && hero.buff(Burning.class) != null,
						"英雄收到 " + fireballs + " 枚火球，直伤 " + direct);
				h.check(loss == direct + burning, "本回合总失血 " + loss + "，其中燃烧 " + burning);
				h.check(caster.callbacks == 1 && caster.HP == caster.HT && caster.buff(Burning.class) == null,
						"动画回调一次，印刻者未被回击，次数 " + caster.callbacks);
				h.check(flower.HP == flower.HT - 1 && flower.buff(Deminion.Sigil.class) == null, "花实际受到法术，不附烙印");
				h.check(block.HP == block.HT && hero.buff(Deminion.Sigil.class).cooldown() < 9f, "不误伤途中的怪，也不续烙印");
				h.check(Reflect.get(caster, "pendingFlower") == null, "结算后清理目标");
				// 动画尚未落地时，花被移出场景也不应改为直击。
				Reflect.set(caster, "pendingFlower", flower);
				flower.banish();
				int before = hero.HP;
				float start = caster.time;
				Reflect.call(caster, "zap", new Class<?>[0]);
				h.check(hero.HP == before && caster.time == start + 1 && Reflect.get(caster, "pendingFlower") == null,
						"目标消失只花去这一回合");
				block.banish();
				Buff.detach(hero, Burning.class);
				caster.sprite.visible = false;
				hero.sprite.visible = false;
				int hp = hero.HP;
				float time = caster.time;
				h.require(caster.shoot(), "不可见时同步完成直击");
				h.check(caster.time == time + 1 && hero.HP == hp - 9 && hero.buff(Burning.class) == null,
						"能直射时照旧打出一次法术和烙印真伤，扣血 " + (hp - hero.HP));
			});
		} finally {
			EventManager.unregister(FlowerGuide.class);
		}
	}
}
