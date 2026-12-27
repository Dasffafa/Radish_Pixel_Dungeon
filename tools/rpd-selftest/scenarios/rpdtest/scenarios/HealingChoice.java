package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;
import rpdtest.Reflect;

public class HealingChoice implements Scenario {
	public String describe() { return "禁疗下的法术成本、目标、预存回复与独立护盾"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		Hero hero = Dungeon.hero;
		Rat ally = Arena.dummy(h, Arena.c(12, 10));
		Rat sealed = Arena.dummy(h, Arena.c(10, 12));
		h.world("准备禁疗中的骰子法师和两名友军", () -> {
			hero.HP = ally.HP = sealed.HP = 12;
			ally.alignment = sealed.alignment = Char.Alignment.ALLY;
			hero.subClass = HeroSubClasses.DICE_MAGE;
			Talent.initSubclassTalents(hero);
			MagicPoint mp = Buff.affect(hero, MagicPoint.class);
			for (DiceMageSpell spell : spells()) mp.learnSpell(spell.getClass());
			mp.addPoints(20);
			Reflect.set(mp, "turnsToRegen", 20f);
			Reflect.set(mp, "turnsToClear", 20f);
			Buff.detach(hero, Regeneration.class);
			HealingBlocked.block(hero, 25);
			HealingBlocked.block(sealed, 25);
		});
		MagicPoint mp = hero.buff(MagicPoint.class);
		int points = mp.getIntPoints(), mend = mp.healValue(), refresh = mp.refreshValue();
		float time = h.now();
		for (DiceMageSpell spell : spells()) {
			if (spell instanceof BandageSpell || spell instanceof SootheSpell) continue;
			h.input("尝试紧急治疗或献祭", () -> {
				h.require(spell.canCast(), "法术已学会且魔力足够");
				spell.cast();
			});
			h.waitReady();
			h.check(hero.HP == 12 && points == mp.getIntPoints() && time == h.now()
					&& mp.offCooldown(spell.getClass()) && mend == mp.healValue() && refresh == mp.refreshValue(),
					spell.getClass().getSimpleName() + " 禁疗时不花魔力、回合、冷却或递减治疗值");
		}
		h.check(ally.isAlive() && ally.HP == 12, "未牺牲友军");
		h.screenshot("rejected");
		h.world("保持原血量与魔力以独立检查群体治疗", () -> {
			hero.HP = 12;
			mp.addPoints(10);
		});
		h.input("群体绷带", () -> new BandageSpell().cast());
		h.waitReady();
		h.check(hero.HP == 12 && sealed.HP == 12 && ally.HP >= 17 && ally.HP <= 21, "禁疗逐目标生效，绷带仍治愈另一名友军");
		h.check(hero.shielding() > 0 && ally.shielding() > 0 && sealed.shielding() > 0, "三者都能获得独立的护盾");
		int prev = ally.HP;
		h.input("群体抚慰", () -> {
			h.require(new SootheSpell().canCast(), "抚慰已学会，魔力足够");
			new SootheSpell().cast();
		});
		h.waitReady();
		h.world("持续回复与治疗禁令", () -> {
			h.check(hero.HP == 12 && sealed.HP == 12 && ally.HP > prev, "抚慰的即时回复逐目标生效");
			MagicSootheRegen regen = hero.buff(MagicSootheRegen.class);
			h.require(regen != null, "保留有固定时长的回复状态");
			int old = hero.HP;
			for (int i = 0; i < 7; i++) regen.act();
			h.check(hero.HP == old && Integer.parseInt(regen.iconTextDisplay()) <= 493, "禁疗期间效果时间照走，不积攒治疗");
			Buff.detach(hero, HealingBlocked.class);
			for (int i = 0; i < 4; i++) regen.act();
			h.check(hero.HP == old, "解除后不补发禁疗期间的回复");
			regen.act();
			h.check(hero.HP == old + 1, "解除后第五回合恢复一点");
			regen.detach();
			hero.HP = 12;
		});
		int available = mp.getIntPoints();
		h.input("解除后重新施法", () -> new MendSpell().cast());
		h.waitReady();
		h.check(hero.HP == mend && available - mp.getIntPoints() == new MendSpell().mpCost()
				&& !mp.offCooldown(MendSpell.class) && mp.healValue() == mend - 3, "解除后可正常愈合，消耗一次");
		h.input("先选择汲取，再在选格期间附加禁疗", () -> {
			new DrainSpell().cast();
			HealingBlocked.block(hero, 10);
			GameScene.handleCell(ally.pos);
		});
		h.waitReady();
		h.check(ally.isAlive() && hero.HP == mend, "选格时重查，友军存活");

		PrismaticImage guard = h.spawn(new PrismaticImage(), Arena.c(9, 10));
		h.world("虹卫已进入消散倒计时", () -> {
			Buff.detach(hero, HealingBlocked.class);
			guard.duplicate(hero, 0);
			guard.die(this);
			h.require(guard.isActive() && !guard.isAlive(), "尚可被治疗的倒地虹卫");
		});
		int mana = mp.getIntPoints();
		float before = h.now();
		h.input("汲取已倒地的虹卫", () -> {
			new DrainSpell().cast();
			GameScene.handleCell(guard.pos);
		});
		h.waitReady();
		h.check(hero.HP == mend && mana == mp.getIntPoints() && h.now() == before,
				"倒地虹卫不可重复献祭，当前生命 " + hero.HP + " 魔力 " + mp.getIntPoints() + " 经过 " + (h.now() - before));
		h.world("虹卫仍可救治", () -> h.check(guard.heal(5) == 5 && guard.isAlive(), "拒绝献祭不影响治疗"));
		int hp = hero.HP;
		h.input("正常汲取存活目标", () -> {
			new DrainSpell().cast();
			GameScene.handleCell(ally.pos);
		});
		h.waitReady();
		h.check(!ally.isAlive() && hero.HP >= hp + 19 && hero.HP <= hp + 38 && mp.getIntPoints() == mana - 1,
				"有效献祭仍消耗一点魔力并恢复十九至三十八点生命");
	}

	private DiceMageSpell[] spells() {
		return new DiceMageSpell[]{new MendSpell(), new RefreshSpell(), new DrainSpell(), new BandageSpell(), new SootheSpell()};
	}
}
