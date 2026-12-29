package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Rainstorm;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Sweeping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class EnchantmentDeath implements Scenario {
	public String describe() { return "石像附魔及其引发的骨爆，败绩只记一次"; }

	public void run(H h) {
		h.newGameInArena(HeroClasses.HUNTRESS, "RAINTEST");
		h.setHeroHP(1, 100);
		int p = h.heroPos(), w = h.get(() -> Dungeon.level.width());
		Statue statue = h.spawn(new Statue(), p - 1);
		String which = System.getProperty("rpd.splash", "rain");
		boolean bones = which.equals("bones");
		boolean blessed = which.equals("blessed");
		if (blessed) {
			Ankh ankh = new Ankh();
			ankh.bless();
			h.give(ankh);
		}
		Mob friend = bones ? h.spawn(new Skeleton(), p - w) : h.spawn(new Rat(), p + w);
		Weapon.Enchantment effect = which.equals("shock") ? new Shocking()
				: which.equals("sweep") ? new Sweeping() : new Rainstorm();
		boolean main = bones || which.equals("direct");
		Class<?> killer = bones ? Skeleton.class : Statue.class;

		int count = h.get(() -> {
			Dungeon.challenges &= ~Challenges.TEST_MODE;
			Rankings.INSTANCE.load();
			friend.alignment = Char.Alignment.ALLY;
			friend.HP = friend.HT = bones ? 1 : 4000;
			if (bones) Dungeon.hero.belongings.armor = null;
			statue.createWeapon(false, new Sword());
			statue.weapon().enchant(effect);
			return Rankings.INSTANCE.records.size();
		});

		h.get(() -> {
			Random.pushGenerator(559572L);
			try {
				for (int i = 0; i < 32 && Dungeon.hero.isAlive(); i++) {
					if (blessed && Dungeon.hero.belongings.getItem(Ankh.class) == null) break;
					if (main) {
						// 只走命中附魔，排除武器主伤抢先致死。
						statue.attackProc(Dungeon.hero, 40);
					} else {
						statue.attack(friend, 1, 20, Char.INFINITE_ACCURACY);
					}
				}
			} finally {
				Random.popGenerator();
			}
			return null;
		});
		h.frames(10);
		if (blessed) {
			h.check(h.heroAlive() && h.get(() -> Dungeon.hero.belongings.getItem(Ankh.class) == null),
					"溅射致命时消耗祝福十字架");
			h.check(h.get(() -> Rankings.INSTANCE.records.size() == count), "复活不记败绩");
			return;
		}
		h.check(!h.heroAlive() && h.get(() -> killer.isInstance(Dungeon.hero.lastAttacker)),
				which + " 英雄被预期的攻击者击杀");
		h.note(which + " 排行榜增量 " + h.get(() -> Rankings.INSTANCE.records.size()-count));
		h.check(h.get(() -> Rankings.INSTANCE.records.size() == count + 1
				&& Rankings.INSTANCE.records.get(Rankings.INSTANCE.lastRecord).cause == killer),
				which + " 死因正确且只记一次");
	}
}
