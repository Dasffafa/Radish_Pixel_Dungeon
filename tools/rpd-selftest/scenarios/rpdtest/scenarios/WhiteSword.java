package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reaping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WhiteKingGodSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WhiteKingGodSword.FallingSword;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.noosa.Gizmo;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class WhiteSword implements Scenario {
	public String describe() { return "白帝圣剑同批落在目标头顶，落地时才扣血，时间和攻击次数不变"; }

	private static ArrayList<MissileSprite> falling() {
		ArrayList<Gizmo> group = Reflect.get(Dungeon.hero.sprite.parent, "members");
		ArrayList<MissileSprite> list = new ArrayList<>();
		for (Gizmo g : group) {
			if (g instanceof MissileSprite && g.alive) list.add((MissileSprite)g);
		}
		return list;
	}

	public void run(H h) {
		Arena.start(h);
		Rat left = Arena.dummy(h, Arena.c(8, 10));
		Rat right = Arena.dummy(h, Arena.c(12, 10));
		h.world("两只鼠第一次出现", () -> {
			WhiteKingGodSword sword = new WhiteKingGodSword();
			sword.identify();
			Dungeon.hero.belongings.setWeapon(sword);
			Buff.affect(Dungeon.hero, WhiteKingGodSword.OnlyOneEyeAttack.class);
		});
		float before = h.now();
		h.timeScale(0.12f);
		h.input("等待", () -> Dungeon.hero.rest(false));
		h.require(h.waitUntil(() -> falling().size() == 2, 250), "同时落两剑");
		h.frames(6);
		h.check(h.get(() -> left.HP == 500 && right.HP == 500 && !Dungeon.hero.ready), "剑在空中，尚未扣血或交还操作");
		h.check(h.get(() -> {
			for (Rat mob : new Rat[]{left, right}) {
				boolean found = false;
				for (MissileSprite sword : falling()) {
					if (Math.abs(sword.center().x - mob.sprite.center().x) < 2
							&& sword.center().y < mob.sprite.center().y - 8) found = true;
				}
				if (!found) return false;
			}
			return true;
		}), "两把剑各自在目标正上方");
		h.screenshot("falling");
		h.waitReady();
		h.check(h.get(() -> left.HP < 500 && right.HP < 500 && falling().isEmpty()
				&& left.buff(FallingSword.class) == null && right.buff(FallingSword.class) == null),
				"剑落地后已结算，清除两处待击记录");
		h.check(h.now() == before + 1, "一批落剑共用一个等待回合");
		h.screenshot("landed");
		h.timeScale(2);
		int total = left.HP + right.HP;
		h.rest(2);
		h.check(h.get(() -> left.HP + right.HP == total && left.eyeAttack && right.eyeAttack),
				"同一目标不重复伤害");

		Rat a = Arena.dummy(h, Arena.c(8, 11));
		Rat b = Arena.dummy(h, Arena.c(12, 11));
		h.world("落剑前换上同名武器", () -> {
			WhiteKingGodSword sword = (WhiteKingGodSword) Dungeon.hero.belongings.weapon;
			sword.enchant(new Reaping());
			a.HP = b.HP = 1;
			Dungeon.hero.buff(WhiteKingGodSword.OnlyOneEyeAttack.class).act();
			h.require(a.buff(FallingSword.class) != null && b.buff(FallingSword.class) != null, "同批两道待击");
			WhiteKingGodSword other = new WhiteKingGodSword();
			other.enchant(new Reaping());
			Dungeon.hero.belongings.setWeapon(other);
			h.require(sword.collect(), "原剑放回背包");
		});
		h.saveAndReload();
		h.rest(1);
		h.world("同批待击沿用原剑", () -> {
			int count = 0;
			for (WhiteKingGodSword sword : Dungeon.hero.belongings.getAllItems(WhiteKingGodSword.class)) {
				int stacks = sword.enchantment.panelFlatBonus(sword, Dungeon.hero);
				boolean wielded = sword == Dungeon.hero.belongings.weapon;
				h.check(stacks == (wielded ? 0 : 2), (wielded ? "当前武器" : "原武器") + "收割层数 " + stacks);
				count++;
			}
			h.require(count == 2, "只有两把圣剑");
		});
	}
}
