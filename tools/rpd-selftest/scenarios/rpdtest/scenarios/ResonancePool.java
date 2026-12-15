package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DuelistArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Resonance;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.Arrays;
import java.util.Collections;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ResonancePool implements Scenario {

	@Override
	public String describe() {
		return "武器共鸣进入普通附魔池、图鉴和测试生成器，仅与共鸣护甲配对时生效";
	}

	@Override
	@SuppressWarnings("unchecked")
	public void run(H h) {
		Arena.start(h);
		h.world("核对附魔来源和配对条件", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = new Sword();
			DuelistArmor armor = new DuelistArmor();
			hero.belongings.weapon = sword;
			hero.belongings.armor = armor;
			h.check(Collections.frequency(Arrays.asList(Enchantment.common), Resonance.class) == 1
					&& Catalog.ENCHANTMENTS.items().contains(Resonance.class)
					&& !Catalog.ENCHANTMENTS.items().contains(Blocking.class), "只补共鸣，未恢复招架");
			Class<? extends Enchantment>[] others = Arrays.stream(Enchantment.common)
					.filter(c -> c != Resonance.class).toArray(Class[]::new);
			h.check(Enchantment.randomCommon(sword, others) instanceof Resonance, "普通附魔实际可抽到共鸣");
			Resonance resonance = new Resonance();
			sword.enchant(resonance);
			h.check(resonance.proc(sword, hero, null, 20) == 20, "只有武器时不增伤");
			armor.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Resonance());
			h.check(resonance.proc(sword, hero, null, 20) == 30
					&& com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Resonance.isResonanceActive(hero),
					"成对装备时两侧激活，原有增伤仍为五成");
		});
		h.world("持共鸣武器释放元素打击", () -> {
			Hero hero = Dungeon.hero;
			ElementalStrike strike = new ElementalStrike();
			h.check(!strike.desc().contains(Messages.NO_TEXT_FOUND), "元素打击能读到共鸣说明");
			Reflect.call(strike, "activate",
					new Class<?>[]{ClassArmor.class, Hero.class, Integer.class}, hero.belongings.armor, hero, hero.pos + 2);
		});
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.ready), "共鸣没有专属锥形特效时也能完成施法");
	}
}
