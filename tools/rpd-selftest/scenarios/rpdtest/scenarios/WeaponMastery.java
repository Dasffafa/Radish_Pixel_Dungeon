package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.talents.moonlight.WeaponMasteryTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.talents.moonlight.WeaponMasteryTalent.MasteryTracker;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroActEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.noosa.MovieClip;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class WeaponMastery implements Scenario {
	public String describe() { return "月华主手掌握的计时、满层外观、切换武器与宝库封存读档"; }

	private static MasteryTracker tracker() {
		return Dungeon.hero.buff(MasteryTracker.class);
	}

	private static boolean fullRow() {
		MovieClip.Animation idle = Reflect.get(Dungeon.hero.sprite, "idle");
		return idle.frames[0].top == HeroSprite.tiers(Dungeon.hero.heroClass.spritesheet()).get(2).top;
	}

	private static void waitTurn(H h) {
		h.input("原地等待一回合", () -> Dungeon.hero.rest(false));
		h.waitReady();
	}

	private static void checkPaused(H h, int saved) {
		MasteryTracker buff = tracker();
		String empty = Messages.get(buff, "desc_no_weapon");
		h.check(Dungeon.hero.belongings.equippedWeapon() == null && buff.turnCount == saved
				&& buff.getStacks() == 0 && buff.getBonusDamage() == 0 && !fullRow()
				&& !empty.equals(Messages.NO_TEXT_FOUND) && buff.desc().equals(empty), "空手暂停、撤下外观并提示未装备");
	}

	private static int damage(KindOfWeapon source) {
		DamageInfo hit = new DamageInfo(10);
		hit.setSourceItem(source);
		tracker().modifyPreFinalOutgoingAttackDamage(Dungeon.hero, null, hit);
		return hit.getDamage();
	}

	public void run(H h) {
		h.newGame(HeroClasses.MOONLIGHT, "RPDTEST");
		h.world("旧档有计数但从未记录武器", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 5;
			KindOfWeapon starter = hero.belongings.equippedWeapon();
			hero.belongings.setWeapon(null);
			h.check(tracker() == null, "未点天赋时换装不挂状态");
			hero.upgradeTalent(Talent.WEAPON_MASTERY);
			MasteryTracker old = new MasteryTracker();
			Bundle saved = new Bundle();
			saved.put("turn_count", 625);
			saved.put("time", 0f);
			saved.put("id", old.id());
			old.restoreFromBundle(saved);
			h.require(old.attachTo(hero), "旧档状态挂回英雄");
			checkPaused(h, 625);
			hero.belongings.setWeapon(starter);
			h.check(old.turnCount == 0 && old.getStacks() == 0, "不能把旧档的空手计数送给首件武器");
			old.turnCount = 500;
			((HeroSprite)hero.sprite).updateArmor();
			h.check(old.getStacks() == 4 && !fullRow(), "一级500回合只有4层");
			old.turnCount = 624;
		});
		waitTurn(h);
		h.world("投掷、卸下和同类重装", () -> {
			Hero hero = Dungeon.hero;
			MasteryTracker buff = tracker();
			h.check(buff.turnCount == 625 && buff.getStacks() == 5 && fullRow(), "一级625回合自动切换满层外观");
			KindOfWeapon sword = hero.belongings.equippedWeapon();
			Shuriken missile = new Shuriken();
			Random.pushGenerator(3951L);
			try {
				hero.belongings.thrownWeapon = missile;
				WeaponMasteryTalent.onHeroAct(new HeroActEvent(hero));
				h.check(buff.turnCount == 625 && buff.getStacks() == 5 && damage(missile) == 10, "临时投掷不重置也不加伤");
				hero.belongings.thrownWeapon = null;
				int min = 20, max = 0;
				for (int i = 0; i < 128; i++) {
					int hit = damage(sword);
					min = Math.min(min, hit);
					max = Math.max(max, hit);
				}
				h.check(min == 10 && max == 15, "满层主手额外伤害为0至5");
			} finally {
				hero.belongings.thrownWeapon = null;
				Random.popGenerator();
			}
			LostInventory lost = Buff.affect(hero, LostInventory.class);
			WeaponMasteryTalent.onHeroAct(new HeroActEvent(hero));
			checkPaused(h, 625);
			lost.detach();
			WeaponMasteryTalent.onHeroAct(new HeroActEvent(hero));
			h.check(buff.isFull() && fullRow(), "临时失物后恢复原武器和层数");
			hero.belongings.setWeapon(null);
			checkPaused(h, 625);
		});
		waitTurn(h);
		h.world("同类续算，不同类立即清空", () -> {
			Hero hero = Dungeon.hero;
			checkPaused(h, 625);
			hero.belongings.setWeapon(new WornShortsword());
			h.check(tracker().turnCount == 625 && tracker().isFull() && fullRow(), "换同类武器保留进度");
			hero.belongings.setWeapon(new Dagger());
			hero.belongings.setWeapon(new WornShortsword());
			h.check(tracker().turnCount == 0 && !fullRow(), "换异类后不耗时切回也已清空");
			hero.upgradeTalent(Talent.WEAPON_MASTERY);
			tracker().turnCount = 499;
			h.check(tracker().getStacks() == 4 && !fullRow(), "二级499回合还差1回合");
		});
		waitTurn(h);
		h.check(h.get(() -> tracker().turnCount == 500 && tracker().isFull() && fullRow()), "二级500回合满层");
		ImpVault.openEntrance(h, 23);
		int saved = h.get(() -> tracker().turnCount);
		h.check(saved >= 500 && h.get(() -> tracker().isFull()), "换层与主线读档不丢进度");
		ImpVault.confirmEntrance(h);
		h.world("宝库没收武器", () -> checkPaused(h, saved));
		h.saveAndReload();
		h.world("宝库内重载", () -> checkPaused(h, saved));
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.check(h.get(() -> Dungeon.hero.belongings.equippedWeapon() instanceof WornShortsword
				&& tracker().turnCount >= saved && tracker().isFull() && fullRow()), "出库取回同类主手，恢复进度与外观");
	}
}
