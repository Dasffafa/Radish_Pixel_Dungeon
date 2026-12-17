package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing.GnollGuardShadow;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class TwinGuardDart implements Scenario {
	public String describe() { return "双王隔格攻击、塑矢等待与矛尖提示"; }

	private boolean canShoot(GnollGuardShadow guard) {
		return Reflect.call(guard, "canAttack", new Class[]{Char.class}, Dungeon.hero);
	}

	public void run(H h) {
		Arena.start(h);
		Rat block = Arena.dummy(h, Arena.c(9, 10));
		h.world("隔格攻击", () -> {
			GnollKing king = new GnollKing();
			for (int offset : new int[]{-1, 1, -Arena.W, Arena.W}) {
				king.pos = Dungeon.hero.pos + 2 * offset;
				int between = Dungeon.hero.pos + offset;
				block.pos = between;
				h.check(!king.canAttack(Dungeon.hero), "实体阻挡 " + offset);
				block.pos = Arena.c(3, 3);
				h.check(king.canAttack(Dungeon.hero), "通道畅通 " + offset);
				Level.set(between, Terrain.WALL);
				h.check(!king.canAttack(Dungeon.hero), "墙体阻挡 " + offset);
				Level.set(between, Terrain.EMPTY);
			}
			king.pos = Arena.c(11, 11);
			h.check(king.canAttack(Dungeon.hero), "对角贴身攻击不变");
			block.sprite.place(block.pos);
		});
		GnollGuardShadow initial = h.spawn(new GnollGuardShadow(), Arena.c(6, 10));
		int id = h.get(initial::id);
		h.world("获得飞镖", () -> {
			initial.state = initial.PASSIVE;
			h.check(initial.grantDart() && !initial.grantDart(), "重复授予不叠加");
			GnollKing.EnergyDart dart = initial.buff(GnollKing.EnergyDart.class);
			h.check(dart.icon().equals(BuffIndicator.PINCUSHION) && dart.type == Buff.buffType.POSITIVE
					&& dart.iconTextDisplay().equals("5") && dart.desc().contains("5"), "绿色五回合中矢图标与描述");
			h.check(!initial.dartReady() && !canShoot(initial), "当回合不能射击");
		});
		h.saveAndReload();
		GnollGuardShadow guard = h.get(() -> (GnollGuardShadow) Actor.findById(id));
		h.check(h.get(() -> !guard.dartReady()), "读档不跳过等待");
		h.rest(1);
		h.world("射击和长矛分开结算", () -> {
			h.require(guard.dartReady() && canShoot(guard), "下一回合可射击");
			Reflect.set(guard, "enemy", Dungeon.hero);
			for (int i = 0; i < 20; i++) h.check(guard.damageRoll() <= 12, "飞镖不吃矛尖加伤");
			int[] warnings = {0};
			Signal.Listener<String> listener = line -> {
				if (line.contains(Messages.get(GnollGuard.class, "spear_warn"))) warnings[0]++;
				return false;
			};
			GLog.update.add(listener);
			try {
				guard.attackProc(Dungeon.hero, 20);
				h.check(warnings[0] == 0, "飞镖不提示矛尖");
				guard.attack(Dungeon.hero, 1f, 0f, Char.INFINITE_ACCURACY);
				h.check(!guard.dartReady() && !canShoot(guard), "只射一次");
				guard.pos = Arena.c(8, 10);
				guard.sprite.place(guard.pos);
				h.check(guard.damageRoll() >= 16, "长矛仍有距离加伤");
				guard.attackProc(Dungeon.hero, 20);
				h.check(warnings[0] == 1, "长矛保留提示");
			} finally {
				GLog.update.remove(listener);
			}
			guard.grantDart();
			Bundle legacy = new Bundle();
			new GnollGuardShadow().storeInBundle(legacy);
			legacy.put("REACH_ATTACK", true);
			GnollGuardShadow restored = new GnollGuardShadow();
			restored.restoreFromBundle(legacy);
			h.check(restored.dartReady(), "旧档已有飞镖可用");
		});
		h.rest(4);
		h.check(h.get(guard::dartReady), "第四回合仍可射击");
		h.rest(2);
		h.check(h.get(() -> guard.buff(GnollKing.EnergyDart.class) == null && canShoot(guard)),
				"到期后恢复两格长矛");
	}
}
