package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EliteBadge;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ChampionStats implements Scenario {

	public String describe() { return "天佑和成长精英的精准、闪避、投掷武器和读档"; }

	private static int hits(Hero hero, Rat rat) {
		Random.pushGenerator(1024L);
		try {
			int hits = 0;
			for (int i = 0; i < 64; i++) {
				if (Char.hit(hero, rat, false)) hits++;
			}
			return hits;
		} finally {
			Random.popGenerator();
		}
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(13, 10));
		h.world("精英化前后", () -> {
			Hero hero = Dungeon.hero;
			Languages old = Messages.lang();
			try {
				for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
					Messages.setup(lang);
					ChampionHero.Blessed blessed = new ChampionHero.Blessed();
					h.check(ChampionHero.eliteName(4).equals(blessed.name())
							&& ChampionHero.eliteDescription(4).equals(blessed.journalDesc().replace("_", "")),
							lang + " 证章与图鉴使用同一语言和数值");
				}
			} finally {
				Messages.setup(old);
			}
			hero.belongings.setWeapon(null);
			hero.belongings.armor = null;
			Reflect.set(hero, "attackSkill", 20);
			Reflect.set(hero, "defenseSkill", 10);
			rat.defenseSkill = 35;
			Reflect.set(rat, "enemySeen", true);
			rat.aggro(hero);
			int normal = hits(hero, rat);
			h.require(normal > 0 && normal < 64 && hero.currentAccuracy() == 20 && hero.currentEvasion() == 10, "基准命中与闪避");
			Buff.affect(hero, ChampionHero.Blessed.class).set(10);
			h.check(hero.currentAccuracy() == 60 && hero.currentEvasion() == 30,
					"天佑的精准和闪避均为三倍，实际 " + hero.currentAccuracy() + " / " + hero.currentEvasion());
			h.check(hits(hero, rat) > normal, "相同判定序列天佑命中次数更多");
			Buff.prolong(hero, Hex.class, 3f);
			h.check(Math.abs(hero.currentAccuracy() - 56f) < 0.001f && Math.abs(hero.currentEvasion() - 28f) < 0.001f,
					"幻惑与天佑同类修正相加");
			Buff.detach(hero, Hex.class);
			Buff.detach(hero, ChampionHero.Blessed.class);
			EliteBadge badge = new EliteBadge();
			badge.growing_mul = 1.5f;
			hero.belongings.artifact = badge;
			ChampionHero.getElite(hero, 5, 15f, badge);
			ChampionHero.Growing growing = hero.buff(ChampionHero.Growing.class);
			h.check(hero.currentAccuracy() == 30 && hero.currentEvasion() == 15, "成长精英的精准与闪避同步");
			hero.belongings.thrownWeapon = new ThrowingKnife();
			try {
				int damage = AttackBundle.build(hero, rat, 20, false, 1, 1, 0).getDamage();
				h.check(damage == 30, "成长投掷武器伤害为30，实际 " + damage);
			} finally {
				hero.belongings.thrownWeapon = null;
			}
			growing.act();
			growing.act();
			rat.destroy();
		});
		h.saveAndReload();
		h.world("成长精英读档", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.currentAccuracy() == 30 && hero.currentEvasion() == 15, "读档保留且不会叠加");
			ChampionHero.Growing growing = hero.buff(ChampionHero.Growing.class);
			growing.act();
			h.check(Math.abs(growing.multiplier - 1.51f) < 0.0001f, "读档保留两回合成长进度");
			growing.detach();
			EliteBadge badge = (EliteBadge) hero.belongings.artifact;
			h.check(Math.abs(badge.growing_mul - 1.51f) < 0.0001f, "效果结束时向原证章写回成长倍率");
			h.check(hero.currentAccuracy() == 20 && hero.currentEvasion() == 10, "解除后恢复");
			ChampionHero.getElite(hero, 5, 10f);
			hero.buff(ChampionHero.Growing.class).multiplier = 1.8f;
		});
		h.saveAndReload();
		h.world("其他来源的成长", () -> {
			EliteBadge badge = (EliteBadge) Dungeon.hero.belongings.artifact;
			float before = badge.growing_mul;
			Buff.detach(Dungeon.hero, ChampionHero.Growing.class);
			h.check(badge.growing_mul == before, "非证章来源的成长不写入佩戴的证章");
		});
	}
}
