package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import rpdtest.H;
import rpdtest.Scenario;

public class TrollGuard implements Scenario {

	public String describe() { return "巨魔神分部位递减、合击与血巢恢复"; }

	private static DamageInfo hit(int amount) {
		return DamageInfo.of(amount, DamageType.TRUE, Dungeon.hero, Dungeon.hero);
	}

	public void run(H h) {
		TrollArena.start(h);
		h.world("同一击的额度与两种阈值", () -> {
			TrollArena.hold();
			TrollArena.clock().time = Actor.now();
			TrollGodLevel arena = TrollArena.arena();
			TrollGod body = arena.part(0), left = arena.part(1), right = arena.part(2);
			body.damage(hit(210));
			h.check(body.HP == body.HT - 204, "身躯前 200 点全额，额外 10 点取 4，实际 " + (body.HT-body.HP));
			AttackBundle bundle = new AttackBundle(Dungeon.hero, left, hit(90), null, null, null, null);
			bundle.addExtra(left, hit(66));
			h.check(bundle.applyToTarget() == 128 && bundle.getPrimaryDealt() == 90 && left.HP == left.HT - 128,
					"左手前 120 点全额，附伤与主伤共享阈值");
			right.damage(hit(156));
			h.check(right.HP == right.HT - 128, "右手与左手相同");
			right.damage(DamageInfo.of(180, DamageType.TRUE, Dungeon.hero, new SoulRend()));
			h.check(right.HP == right.HT - 308, "夺灵附伤不参与递减");
			body.HP = body.HT - 3;
			left.HP = 400;
			right.HP = 300;
			Statistics.spawnersAlive = 2;
		});
		h.rest(1);
		h.check(h.get(() -> TrollArena.arena().part(0).HP == 1200 && TrollArena.arena().part(1).HP == 406
				&& TrollArena.arena().part(2).HP == 306), "两座存活血巢为每处回复六点，不溢出");
		h.saveAndReload();
		h.world("清空血巢", () -> {
			Statistics.spawnersAlive = 0;
			TrollArena.hold();
		});
		h.rest(2);
		h.check(h.get(() -> TrollArena.arena().part(1).HP == 406 && TrollArena.arena().part(2).HP == 306), "零血巢不恢复");
	}
}
