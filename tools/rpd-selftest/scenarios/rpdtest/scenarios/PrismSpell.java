package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismArmor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class PrismSpell implements Scenario {
	public String describe() { return "棱镜护铠成功反射免伤，术士的独立降级仍生效"; }

	public static class Caster extends Warlock {
		@Override public int attackSkill(Char target) { return INFINITE_ACCURACY; }

		void cast(Hero target) {
			enemy = target;
			zap();
		}
	}

	public void run(H h) {
		Arena.start(h);
		PrismArmor armor = new PrismArmor();
		Caster caster = h.spawn(new Caster(), Arena.c(14, 10));
		h.world("远程暗影弹", () -> {
			Hero hero = Dungeon.hero;
			caster.state = caster.PASSIVE;
			caster.HT = caster.HP = 500;
			hero.belongings.armor = armor;
			armor.activate(hero);
			armor.level(13);
			h.check(armor.statsInfo().contains("10%") && !armor.statsInfo().contains("100%"), "未知等级只显示基础概率");
			armor.identify();
			armor.level(12);
			h.check(armor.statsInfo().contains("94%"), "临界前保留真实概率");
			armor.level(13);
			h.check(armor.statsInfo().contains("100%") && !armor.statsInfo().contains("101%"), "满概率显示上限");
			Buff.affect(hero, Barrier.class).setShield(8);
			int before = hero.HP + hero.shielding();
			hero.damage(DamageInfo.of(20, DamageType.MAGICAL, caster, new Warlock.DarkBolt()));
			h.check(before == hero.HP + hero.shielding() && caster.HP == 500,
					"成功反射不扣生命和护盾，施法途中不立即伤及施法者");
			Buff.detach(hero, Barrier.class);
			armor.level(-2);
			int hp = hero.HP;
			hero.damage(DamageInfo.of(20, DamageType.MAGICAL, caster, new Warlock.DarkBolt()));
			h.check(hp - hero.HP == 15, "未反射的法术仍减伤四分之一");
			armor.level(13);
			hp = hero.HP;
			hero.damage(DamageInfo.of(20, DamageType.MAGICAL, hero, new Warlock.DarkBolt()));
			h.check(hp - hero.HP == 20, "不反射自身的法术");
		});
		h.rest(1);
		h.world("术士降级", () -> {
			Hero hero = Dungeon.hero;
			h.check(caster.HP == 480, "施法结算后只反射一次，术士损血 " + (500 - caster.HP));
			Random.pushGenerator(97);
			try {
				for (int i = 0; i < 12 && hero.buff(Degrade.class) == null; i++) {
					hero.HP = hero.HT;
					caster.cast(hero);
				}
			} finally {
				Random.popGenerator();
			}
			h.require(hero.buff(Degrade.class) != null && hero.isAlive(), "满反射也会中降级");
			h.check(armor.buffedLvl() == 6 && armor.statsInfo().contains("52%"), "降级后按有效等级显示");
			Buff.detach(hero, Degrade.class);
			h.check(armor.statsInfo().contains("100%"), "降级结束后恢复");
		});
		for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			h.world("查看棱镜护铠", () -> {
				Messages.setup(language);
				h.check(armor.statsInfo().contains("25%") && armor.statsInfo().contains("100%"), "两处百分比均正确");
				GameScene.show(new WndInfoItem(armor));
			});
			h.frames(6);
			h.screenshot("prism-" + language.name());
			h.closeInfoWindows();
		}
	}
}
