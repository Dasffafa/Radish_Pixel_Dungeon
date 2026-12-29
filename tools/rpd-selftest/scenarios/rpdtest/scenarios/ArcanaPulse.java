package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Pulse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Pulse.PulseTracker;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Pulse.PulseBoost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaPulse implements Scenario {

	public String describe() { return "脉冲的节奏、存读档、魔免、换武器及奥术预览"; }

	private static PulseTracker tracker() { return Dungeon.hero.buff(PulseTracker.class); }
	private static PulseBoost boost() { return Dungeon.hero.buff(PulseBoost.class); }
	private static Sword held() { return (Sword) Dungeon.hero.belongings.equippedWeapon(); }

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("装备零级脉冲武器", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 22;
			Sword sword = new Sword();
			sword.identify();
			sword.enchant(new Pulse());
			hero.belongings.setWeapon(sword);
			Pulse.onHeroReady(hero);
		});
		h.rest(3);
		h.checkFatal(h.get(() -> tracker().turns == 3 && boost() == null), "前三回合蓄力");
		h.saveAndReload();
		h.check(h.get(() -> tracker().turns == 3 && tracker().interval == 5), "保留未满的蓄力");
		h.rest(2);
		h.checkFatal(h.get(() -> boost() != null && tracker().turns == 0), "总计五回合触发");
		h.world("基础数值、戒指预览和魔免", () -> {
			Hero hero = Dungeon.hero;
			Sword w = held();
			Rat rat = new Rat();
			h.check(w.proc(hero, rat, 100) == 125 && w.accuracyFactor(hero, rat) == 1.25f, "无戒指伤害与精准各加四分之一");
			int plainPanel = w.displayDamage(true);
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(w.proc(hero, rat, 100) == 156 && w.accuracyFactor(hero, rat) == 1.25f, "奥术只增幅脉冲伤害");
			h.check(w.displayDamage(true) == plainPanel && w.enchantment.weaponDesc().contains("25%")
					&& !boost().desc().contains("55.99"), "未鉴定戒指不显示增幅");
			ring.identify();
			h.check(w.displayDamage(true) > plainPanel && w.enchantment.weaponDesc().contains("55.99")
					&& boost().desc().contains("55.99"), "已鉴定后面板、附魔、状态显示实际增伤");
			Buff.affect(hero, MagicImmune.class, 4f);
			h.check(w.proc(hero, rat, 100) == 100 && w.accuracyFactor(hero, rat) == 1f
					&& w.displayDamage(true) < plainPanel, "魔免同时停用增伤、精准和面板");
			Buff.detach(hero, MagicImmune.class);
		});
		h.rest(1);
		h.check(h.get(() -> boost() == null), "强化只持续一回合");
		h.world("升级到六级，间隔缩至两回合", () -> {
			held().level(6);
			Pulse.onHeroReady(Dungeon.hero);
		});
		h.rest(1);
		h.check(h.get(() -> boost() != null && tracker().interval == 2), "升级后沿用已蓄回合");
		h.saveAndReload();
		h.world("强化期读档并更换同名武器", () -> {
			Hero hero = Dungeon.hero;
			Sword previous = held();
			h.check(boost() != null && tracker().interval == 2 && previous.proc(hero, new Rat(), 100) == 156,
					"强化期重载继续生效");
			Sword other = new Sword();
			other.identify();
			other.enchant(new Pulse());
			h.check(other.enchantment.panelDamageMultiplier(other, hero, true) == 1f, "背包里同类武器不借强化");
			hero.belongings.setWeapon(other);
			Pulse.onHeroReady(hero);
			h.check(boost() == null && tracker().turns == 0 && held().accuracyFactor(hero, null) == 1f,
					"换另一把脉冲武器不继承强化");
			Buff.prolong(hero, PulseBoost.class, 1f);
			other.onLoss(hero);
			h.check(boost() == null && tracker() == null, "失去附魔时清掉蓄力和强化");
			Pulse.onHeroReady(hero);
			tracker().turns = 3;
			Buff.prolong(hero, PulseBoost.class, 1f);
			hero.belongings.secondWep = other;
			hero.belongings.setWeapon(previous);
		});
		h.saveAndReload();
		h.world("零耗时换手之后立即退出读档", () -> {
			h.check(boost() == null && tracker().turns == 0 && held().accuracyFactor(Dungeon.hero, null) == 1f,
					"读档不能把副手积蓄和强化转给主手");
		});
	}
}
