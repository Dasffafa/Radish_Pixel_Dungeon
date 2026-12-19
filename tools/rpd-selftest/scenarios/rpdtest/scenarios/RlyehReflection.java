package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rlyeh;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class RlyehReflection implements Scenario {

	public String describe() { return "拉莱耶文本按防守者当前武器等级反弹物理攻击"; }

	private void hit(H h, Char attacker, Hero hero, boolean reflect, String label) {
		int hp = hero.HP;
		int before = attacker.HP;
		attacker.attack(hero, 1f, 30, Char.INFINITE_ACCURACY);
		h.check(reflect ? hero.HP == hp && attacker.HP < before && attacker.lastAttacker == hero
				: hero.HP < hp && attacker.HP == before,
				label + " 英雄 " + hp + "→" + hero.HP + " 攻击者 " + before + "→" + attacker.HP);
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		h.world("复现群内 +20 及满概率反弹", () -> {
			Hero hero = Dungeon.hero;
			Rlyeh book = new Rlyeh();
			book.identify();
			hero.belongings.setWeapon(book);
			for (int level : new int[]{0, 20, 28, 29, 40}) {
				book.level(level);
				int chance = Math.min(100, 15 + 3 * level);
				h.check(book.desc().contains(chance + "%"), "+" + level + " 说明 " + chance + "%");
				for (int offset : new int[]{-1, 0}) {
					int bucket = chance + offset;
					if (bucket >= 100) continue;
					long seed = 0;
					int roll;
					do {
						Random.pushGenerator(++seed);
						roll = (int)(100 * Random.Float());
						Random.popGenerator();
					} while (roll != bucket && seed < 4096);
					h.require(roll == bucket, "找到分界样本 " + bucket);
					AttackEvent event = new AttackEvent(rat, hero, 8, null, book, null);
					Random.pushGenerator(seed);
					try {
						EventManager.emit(event);
					} finally {
						Random.popGenerator();
					}
					h.check(event.isCancelled() == (bucket < chance), "+" + level + " 判定 " + bucket + " / " + chance);
				}
			}
			hit(h, rat, hero, true, "装备后立即生效");
			int hp = hero.HP, before = rat.HP;
			hero.damage(DamageInfo.magical(8, rat));
			h.check(hero.HP < hp && rat.HP == before, "直接魔法伤害不反弹");
			Buff.affect(hero, LostInventory.class);
			hit(h, rat, hero, false, "遗落行囊停用");
			Buff.detach(hero, LostInventory.class);
			hit(h, rat, hero, true, "找回后立即生效");
			rat.alignment = Char.Alignment.ALLY;
			hit(h, rat, hero, false, "友方不触发反弹");
			rat.alignment = Char.Alignment.ENEMY;
			hp = hero.HP;
			before = rat.HP;
			hero.attack(rat, 1f, 0, Char.INFINITE_ACCURACY);
			h.check(hero.HP == hp && rat.HP < before, "主动攻击不反伤自己");
			Buff.affect(hero, Rlyeh.StateProject.class);
		});
		h.saveAndReload();
		Statue other = new Statue();
		Rlyeh spare = new Rlyeh();
		spare.level(40);
		other.createWeapon(false, spare);
		h.spawn(other, Arena.c(13, 10));
		h.world("读档及换下武器", () -> {
			Hero hero = Dungeon.hero;
			Char enemy = Actor.findChar(Arena.c(11, 10));
			hit(h, enemy, hero, true, "读档后首击");
			Rlyeh.StateProject legacy = hero.buff(Rlyeh.StateProject.class);
			if (legacy != null) legacy.act();
			h.check(hero.buff(Rlyeh.StateProject.class) == null, "旧存档刷新状态安全退场");
			hero.belongings.setWeapon(null);
			hit(h, enemy, hero, false, "场上另一座雕像的文本不能替英雄反伤");
			Rlyeh equipped = new Rlyeh();
			equipped.level(29);
			hero.belongings.setWeapon(equipped);
			int hp = hero.HP;
			enemy.HP = 1;
			enemy.attack(hero, 1f, 30, Char.INFINITE_ACCURACY);
			h.check(!enemy.isAlive() && hero.HP == hp, "反弹可击杀攻击者，英雄不受原伤害");
		});
	}
}
