package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Calm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CriticalAttack;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Taijutsu;

public class TaijutsuRevive implements Scenario {
	public String describe() { return "大太刀复活、旧档、换手与诅咒卸装"; }

	private static boolean active(Hero hero) {
		return hero.buffs(Calm.class).size() == 1 && hero.buffs(CriticalAttack.class).size() == 1;
	}

	private static boolean inactive(Hero hero) {
		return hero.buff(Calm.class) == null && hero.buff(CriticalAttack.class) == null;
	}

	public void run(H h) {
		Arena.start(h);
		h.world("装备大太刀", () -> h.require(new Taijutsu().doEquip(Dungeon.hero), "主手装备成功"));
		h.waitReady();
		h.require(h.get(() -> active(Dungeon.hero)), "双状态已生效");
		h.world("宝库封存与原装备恢复", () -> {
			EscapeCrystal crystal = new EscapeCrystal();
			crystal.storeHeroBelongings(Dungeon.hero);
			h.check(inactive(Dungeon.hero), "宝库内不保留大太刀状态");
			crystal.restoreHeroBelongings(Dungeon.hero, null);
			h.check(active(Dungeon.hero), "离开宝库时主手大太刀立即恢复双状态");
		});
		h.world("祝福十字架立即复活", () -> {
			Ankh ankh = new Ankh();
			ankh.bless();
			h.require(ankh.collect(), "携带祝福十字架");
			Hero hero = Dungeon.hero;
			hero.damage(DamageInfo.trueDamage(1000, hero));
			h.check(hero.isAlive() && hero.belongings.getItem(Ankh.class) == null, "祝福十字架已消耗");
		});
		h.rest(6);
		h.check(h.get(() -> active(Dungeon.hero)), "祝福十字架保留双状态");
		h.world("普通十字架", () -> {
			h.require(new Ankh().collect(), "携带普通十字架");
			Dungeon.hero.damage(DamageInfo.trueDamage(1000, Dungeon.hero));
		});
		h.frames(8);
		WndResurrect wnd = h.findWindow(WndResurrect.class);
		h.require(wnd != null, "打开保留物品窗口");
		h.screenshot("ankh");
		// 死亡时不能走英雄的普通输入，在渲染线程点击复活窗口的确认按钮。
		h.get(() -> {
			Reflect.call(Reflect.get(wnd, "btnContinue"), "onClick", new Class<?>[0]);
			return null;
		});
		h.waitReady();
		h.frames(5);
		h.require(h.get(() -> Dungeon.hero.buff(LostInventory.class) != null), "丢失背包阶段");
		h.check(h.get(() -> Dungeon.hero.belongings.equippedWeapon() instanceof Taijutsu && active(Dungeon.hero)),
				"保留大太刀普通复活，双状态立即恢复");
		h.screenshot("revived");
		h.world("模拟缺少状态的旧档", () -> {
			Buff.detach(Dungeon.hero, Calm.class);
			Buff.detach(Dungeon.hero, CriticalAttack.class);
		});
		h.saveAndReload();
		h.check(h.get(() -> active(Dungeon.hero)), "旧档补回双状态");
		h.world("换手与丢失背包", () -> {
			Hero hero = Dungeon.hero;
			Taijutsu sword = (Taijutsu)hero.belongings.weapon;
			sword.cursed = true;
			h.check(!sword.doUnequip(hero, false) && active(hero), "诅咒卸装失败不丢状态");
			sword.cursed = false;
			hero.belongings.setWeapon(new WornShortsword());
			h.check(inactive(hero), "切离主手无残留");
			sword.keptThoughLostInvent = false;
			hero.belongings.setWeapon(sword);
			h.check(inactive(hero), "未保留的武器不生效");
			Buff.detach(hero, LostInventory.class);
			h.check(active(hero), "找回背包恢复双状态");
			hero.belongings.setWeapon(sword);
			h.check(active(hero), "重复激活不叠加");
		});
	}
}
