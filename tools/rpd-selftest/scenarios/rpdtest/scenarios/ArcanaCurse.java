package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MagicWarrior.StormAssaultTracker;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Stubbornness;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import rpdtest.H;
import rpdtest.Scenario;

/** 顽疾逐次按当前戒指判定。换戒和堆叠不应丢失物品的祛邪进度。 */
public class ArcanaCurse implements Scenario {
	public String describe() { return "顽疾的两次与三次祛邪、临界等级、摘戒、堆叠和重载"; }

	private static <T extends Weapon> T cursed(T weapon) {
		weapon.enchant(new Stubbornness());
		weapon.cursed = true;
		weapon.identify();
		return weapon;
	}

	private void cleanse(H h, Hero hero, Sword sword, int attempts) {
		for (int i = 1; i <= attempts; i++) {
			h.require(ScrollOfRemoveCurse.uncurse(hero, sword), "祛邪有效");
			h.check(!sword.cursed && sword.hasCurseEnchant() == (i < attempts),
					"祛邪进度 " + i + "/" + attempts);
		}
		h.check(!ScrollOfRemoveCurse.uncurse(hero, sword), "完全清除后再次祛邪无收益");
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("按戒指等级祛邪", () -> {
			Hero hero = Dungeon.hero;
			cleanse(h, hero, cursed(new Sword()), 2);
			RingOfArcana ring = new RingOfArcana();
			ring.level(3);
			hero.belongings.ring = ring;
			ring.activate(hero);
			cleanse(h, hero, cursed(new Sword()), 2);
			ring.level(4);
			Sword sword = cursed(new Sword());
			String base = sword.enchantment.desc();
			h.check(base.equals(sword.enchantment.weaponDesc(sword)), "未知戒指不提前透露强度");
			ring.identify();
			h.check(!base.equals(sword.enchantment.weaponDesc(sword)), "已知强化显示当前次数");
			cleanse(h, hero, sword, 3);
			ring.level(30);
			cleanse(h, hero, cursed(new Sword()), 3);
			cleanse(h, null, cursed(new Sword()), 2);
			Buff.affect(hero, MagicImmune.class, 5);
			cleanse(h, hero, cursed(new Sword()), 2);
			Buff.detach(hero, MagicImmune.class);
			Sword first = cursed(new Sword());
			ScrollOfRemoveCurse.uncurse(hero, first);
			ring.onLoss(hero);
			hero.belongings.ring = null;
			h.check(first.hasCurseEnchant() && ScrollOfRemoveCurse.uncurse(hero, first) && !first.hasCurseEnchant(),
					"摘戒不自动驱邪，再祛邪一次便可清除");
			hero.belongings.ring = ring;
			ring.activate(hero);
			ThrowingKnife left = cursed(new ThrowingKnife());
			ThrowingKnife right = cursed(new ThrowingKnife());
			ScrollOfRemoveCurse.uncurse(hero, left);
			ScrollOfRemoveCurse.uncurse(hero, right);
			h.check(left.isSimilar(right), "同进度的投武能合并");
			ScrollOfRemoveCurse.uncurse(hero, left);
			h.check(!left.isSimilar(right) && !right.isSimilar(left), "不同进度的投武不跨堆");
			Sword saved = cursed(new Sword());
			hero.belongings.weapon = saved;
			ScrollOfRemoveCurse.uncurse(hero, saved);
			ScrollOfRemoveCurse.uncurse(hero, saved);
			h.check(saved.hasCurseEnchant(), "保存前还差一次");
			ring.onLoss(hero);
			hero.belongings.ring = null;
			h.check(saved.info().contains(Messages.get(saved.enchantment, "last")),
					"两次祛邪后摘戒，仍明确提示只需再祛邪一次");
			hero.belongings.ring = ring;
			ring.activate(hero);
		});
		h.saveAndReload();
		h.world("恢复两次进度", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = (Sword)hero.belongings.weapon;
			h.check(sword.hasCurseEnchant() && ScrollOfRemoveCurse.uncurse(hero, sword) && !sword.hasCurseEnchant(),
					"重载后再祛邪一次完成");
			hero.belongings.ring.onLoss(hero);
			hero.belongings.ring = null;
			hero.subClass = HeroSubClasses.MAGIC_WARRIOR;
			hero.talents.get(2).put(Talent.STORM_ASSAULT, 2);
			StormAssaultTracker tracker = Buff.affect(hero, StormAssaultTracker.class);
			for (int n = 0; n < 5; n++) tracker.onHit();
			Sword storm = cursed(new Sword());
			h.check(storm.info().contains(Messages.get(storm.enchantment, "active_desc", 3)),
					"骤雨攻势单独达到两倍也能强化顽疾");
			cleanse(h, hero, storm, 3);
		});
	}
}
