package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import com.watabou.noosa.ui.Component;
import java.util.Map;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechShieldStatus implements Scenario {
	public String describe() { return "免疫护盾在血条下显示，开盾起计时、读档、免疫结束和再次就绪"; }

	private DwarfMech mech() { return find(DwarfMech.class); }

	private void check(H h, String label, float left) {
		h.frames(8);
		Component button = h.get(() -> {
			Buff status = mech().passiveStatus();
			DwarfMech.ShieldCooldown timer = mech().buff(DwarfMech.ShieldCooldown.class);
			h.check((left == 0 ? timer == null : timer != null && timer.cooldown() == left)
					&& status.iconFadePercent() == left / 20f, label + " 冷却 " + left);
			h.check(!mech().buffs().contains(status) && status.target == null, label + " 不加入状态池");
			String key = left == 0 ? "name" : "charging";
			String name = Messages.get(status, key);
			String detail = left == 0 ? Messages.get(status, "desc")
					: Messages.get(status, "charging_desc", Messages.decimalFormat("#.##", left));
			h.check(!Messages.NO_TEXT_FOUND.equals(name) && status.name().equals(name)
					&& !Messages.NO_TEXT_FOUND.equals(detail) && status.desc().equals(detail)
					&& (left == 0 || detail.contains(Messages.decimalFormat("#.##", left))),
					label + " " + status.name());
			BuffIndicator[] bars = Reflect.getStatic(BuffIndicator.class, "bossInstances");
			for (BuffIndicator bar : bars) {
				if (bar == null) continue;
				Map<Buff, Component> all = Reflect.get(bar, "buffButtons");
				if (all.containsKey(status)) return all.get(status);
			}
			return null;
		});
		h.require(button != null && button.visible, label + " 血条下的护盾提示可见");
		h.screenshot(label);
		h.input("打开护盾说明", () -> Reflect.call(button, "onClick", new Class[0]));
		h.require(h.findWindow(WndInfoBuff.class) != null, "可查看说明");
		h.frames(4);
		h.screenshot(label + "-text");
		h.closeWindows();
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		check(h, "ready", 0);
		h.world("让机甲暂缓攻击，触发免疫护盾", () -> {
			Reflect.call(mech(), "postpone", new Class[]{float.class}, 30f);
			mech().damage(DamageInfo.of(10, DamageType.BURNING_STATUS, Dungeon.hero, new Burning()));
			h.check(mech().shielding() == 50 && mech().buff(Cleanse.class).cooldown() == 5, "开盾时屏障和净化正常");
		});
		check(h, "start", 20);
		advance(h, 2.25f);
		h.saveAndReload();
		check(h, "reloaded", 17.75f);
		advance(h, 3.75f);
		h.check(h.get(() -> mech().buff(Cleanse.class) == null), "免疫结束不代表护盾就绪");
		h.world("英文", () -> Messages.setup(Languages.ENGLISH));
		check(h, "charging", 14);
		advance(h, 14f);
		check(h, "restored", 0);
		h.world("残余屏障只刷新", () -> {
			for (int before : new int[]{20, 50, 70}) {
				Buff.detach(mech(), Barrier.class);
				Buff.affect(mech(), Barrier.class).setShield(before);
				Reflect.call(mech(), "shield", new Class[0]);
				h.check(mech().shielding() == Math.max(50, before), "原有 " + before + " 点，不叠加或扣除已有屏障");
			}
		});
	}
}
