package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech.Exposed;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech.ShieldCooldown;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Map;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechControl implements Scenario {
	private static void checkOrder(H h) {
		h.frames(6);
		h.check(h.get(() -> {
			for (BuffIndicator bar : Reflect.<BuffIndicator[]>getStatic(BuffIndicator.class, "bossInstances")) {
				if (bar == null) continue;
				Map<Buff, ?> buttons = Reflect.get(bar, "buffButtons");
				if (!buttons.containsKey(mech().passiveStatus())) continue;
				ArrayList<Buff> order = new ArrayList<>(buttons.keySet());
				return order.size() > 2 && order.get(0) == mech().passiveStatus()
						&& order.get(1) == mech().buff(DwarfMech.Overdrive.class);
			}
			return false;
		}), "已有屏障时也先显示护盾准备中、狂暴，再显示防护状态");
	}

	public String describe() { return "机甲受击、停机计时暂停、被动护盾与狂暴顺序"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static float left() { return mech().buff(Exposed.class).visualcooldown() - 1f; }

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		h.world("承伤上限按当前生命结算", () -> {
			DwarfMech m = mech();
			DamageInfo normal = DamageInfo.of(999, DamageType.TRUE, Dungeon.hero, Dungeon.hero);
			int[] hp = {1000, 999, 990, 750, 500, 250, 1};
			int[] limits = {300, 300, 299, 275, 250, 225, 201};
			for (int i = 0; i < hp.length; i++) {
				m.HP = hp[i];
				h.check(m.onAllCalculationFinished(999, normal) == limits[i], "剩余 " + hp[i] + " 时限伤 " + limits[i]);
			}
			m.HP = m.HT;
			h.check(m.onAllCalculationFinished(999, DamageInfo.of(999, DamageType.TRUE, Dungeon.hero, new SoulRend())) == 999,
					"夺灵附伤保留豁免");
			hit(m, 5000);
			h.check(m.HP == 700 && m.exposed() && !m.raging() && m.shielding() == 0, "满血实伤300，停机自身不触发护盾");
			Buff.affect(m, ShieldCooldown.class, 4f);
		});
		advance(h, 0.75f);
		h.world("在停机期间叠加冻结与麻痹", () -> {
			h.check(left() == 2.25f, "停机保留不足一回合的部分");
			Buff.affect(mech(), Frost.class, 1.5f);
			Buff.affect(mech(), Paralysis.class, 8f);
			h.check(mech().paralysed == 3 && left() == 2.25f, "三种停机来源分别计数");
		});
		advance(h, 2f);
		h.check(h.get(() -> mech().buff(Frost.class) == null && mech().buff(Paralysis.class) != null
				&& mech().paralysed == 2 && left() == 2.25f && mech().sprite.paused), "解冻后仍有麻痹，停机计时不恢复");
		h.saveAndReload();
		h.check(h.get(() -> mech().paralysed == 2 && left() == 2.25f && mech().sprite.paused), "读档不丢暂停状态和剩余时长");
		advance(h, 1f);
		h.check(h.get(() -> left() == 2.25f && !mech().raging() && mech().shielding() == 0), "原停机时间已过，护盾未就绪，仍不狂暴");
		h.screenshot("paused");
		advance(h, 0.5f);
		h.check(h.get(() -> left() == 2f && mech().paralysed == 1 && mech().shielding() > 0
				&& mech().buff(Cleanse.class) != null && !mech().raging()), "护盾一转好即解控，本次只恢复暴露计时");
		h.check(h.get(() -> !mech().sprite.paused), "解控后操作员继续检修动画");
		advance(h, 2f);
		h.check(h.get(() -> mech().exposed() && !mech().raging()), "停机最后同刻仍让玩家先行动");
		ArrayList<String> log = new ArrayList<>();
		Signal.Listener<String> listener = line -> {
			if (line.startsWith(GLog.WARNING)) log.add(line);
			return false;
		};
		h.get(() -> { GLog.update.add(listener); return null; });
		try {
			advance(h, 0.25f);
		} finally {
			h.get(() -> { GLog.update.remove(listener); return null; });
		}
		int rage = log.indexOf(GLog.WARNING + Messages.get(DwarfMech.class, "enraged"));
		int shield = log.indexOf(GLog.WARNING + Messages.get(DwarfMech.class, "shield"));
		h.check(rage >= 0 && shield > rage, "先报狂暴，后报开盾");
		h.check(h.get(() -> !mech().exposed() && mech().paralysed == 0 && mech().raging()
				&& mech().buff(DwarfMech.Overdrive.class).cooldown() == 9.75f), "完整停机结束后再狂暴");
		h.check(h.get(() -> {
			DwarfMech.Overdrive overdrive = mech().buff(DwarfMech.Overdrive.class);
			return overdrive.desc().equals(Messages.get(overdrive, "desc", Messages.decimalFormat("#.##", 9.75f)))
					&& overdrive.iconTextDisplay().equals("10");
		}), "狂暴说明显示实际剩余 9.75 回合，图标显示 10");
		h.check(h.get(() -> !mech().sprite.paused), "重启后可正常播放攻击动画");
		h.check(h.get(() -> mech().buff(Cleanse.class).cooldown() == 4.75f
				&& mech().buff(BlobImmunity.class).cooldown() == 4.75f
				&& mech().shielding() >= 49 && mech().shielding() <= 50),
				"狂暴开盾只刷新到 50 点，净化与气体免疫只刷新到五回合");
		h.screenshot("restart");
		checkOrder(h);
		h.saveAndReload();
		checkOrder(h);
		MechBattle.reenter(h);
		h.world("就绪时中魔法睡眠", () -> {
			Buff.affect(mech(), MagicalSleep.class);
			h.check(mech().paralysed == 1 && mech().state == mech().SLEEPING, "魔法睡眠完整施加");
		});
		advance(h, 0.25f);
		h.check(h.get(() -> mech().buff(MagicalSleep.class) == null && mech().paralysed == 0
				&& mech().state != mech().SLEEPING && mech().shielding() == 49 && !mech().raging()), "护盾清除魔法睡眠并唤醒，首跳正常衰减一点");
		h.world("净化期间不能再次催眠", () -> h.check(!new MagicalSleep().attachTo(mech())
				&& mech().paralysed == 0, "免疫期间拒绝魔法睡眠"));
	}
}
