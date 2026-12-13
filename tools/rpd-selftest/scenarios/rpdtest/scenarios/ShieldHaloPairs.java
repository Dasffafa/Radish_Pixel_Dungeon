package rpdtest.scenarios;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeferredShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.ForceField;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.ImmortalShieldAffecter;
import com.shatteredpixel.shatteredpixeldungeon.effects.ShieldHalo;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.EnergyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ShieldHaloPairs implements Scenario {
	@Override
	public String describe() {
		return "同时生效的两种护盾共用光环，最后一个来源消失时熄灭";
	}

	private static boolean lit() {
		ShieldHalo halo = Reflect.get(Dungeon.hero.sprite, "shield");
		return halo != null && halo.alive && (float) Reflect.get(halo, "phase") == 1f;
	}

	private void pair(H h, Buff lasting, Buff expiring) {
		String label = lasting.getClass().getSimpleName() + " 与 " + expiring.getClass().getSimpleName();
		h.world("叠加 " + label, () -> {
			h.require(lasting.attachTo(Dungeon.hero) && expiring.attachTo(Dungeon.hero), "成功附加两种状态");
			for (Buff b : new Buff[]{lasting, expiring}) {
				if (b instanceof ShieldBuff) ((ShieldBuff) b).setShield(8);
			}
		});
		h.frames(3);
		h.require(h.get(ShieldHaloPairs::lit), "开始时有护盾光环");
		h.world("移除第二个来源", expiring::detach);
		h.frames(5);
		h.check(h.get(() -> Dungeon.hero.buffs().contains(lasting) && lit()), label + " 先失去后者仍有光环");
		h.world("移除最后的来源", lasting::detach);
		h.frames(5);
		h.check(!h.get(ShieldHaloPairs::lit), label + " 最后一个来源消失后熄灭");
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.ENGINEER);
		pair(h, new Barrier(), new Blocking.BlockBuff());
		pair(h, new Blocking.BlockBuff(), new Barrier());
		pair(h, new ForceField.Field(), new Barrier());
		pair(h, new ForceField.Field(), new Blocking.BlockBuff());
		pair(h, new Barrier(), new ForceField.Field());
		pair(h, new Blocking.BlockBuff(), new ForceField.Field());
		pair(h, new Barrier(), new DeferredShield.instantBarrier());
		pair(h, new EnergyArmor.myShield(), new Barrier());
		pair(h, new Barrier(), new EnergyArmor.myShield());
		pair(h, new ImmortalShieldAffecter.ImmortalShield(), new Barrier());
		checkReload(h);
	}

	private void checkReload(H h) {
		h.affect(Dungeon.hero, ForceField.Field.class, 10f);
		h.world("力场期间获得护盾", () -> Buff.affect(Dungeon.hero, Barrier.class).setShield(8));
		h.saveAndReload();
		h.check(h.get(() -> lit() && Dungeon.hero.shielding() == 8), "读档恢复特效及原有护盾值");
		h.detach(Dungeon.hero, Barrier.class);
		h.frames(8);
		h.check(h.get(() -> lit() && Dungeon.hero.shielding() == 0 && Dungeon.hero.buff(ForceField.Field.class) != null),
				"护盾值已归零，力场光环仍在");
		h.detach(Dungeon.hero, ForceField.Field.class);
		h.frames(40);
		h.check(h.get(() -> !Reflect.<ShieldHalo>get(Dungeon.hero.sprite, "shield").alive), "光环淡出后已回收");
	}
}
