package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Drake;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import rpdtest.H;
import rpdtest.Scenario;

public class DrakeTurns implements Scenario {
	public String describe() { return "受击或减益出土不跳过英雄回合，主动触碰亚龙只消耗一回合"; }

	private void passive(H h, boolean hit) {
		String name = hit ? "攻击" : "减益";
		Drake drake = h.spawn(new Drake(), h.heroPos() + (hit ? 3 : -3));
		float before = h.get(() -> Dungeon.hero.time);
		h.world(name + "触发", () -> {
			if (hit) drake.damage(DamageInfo.of(3, DamageType.MAGICAL, Dungeon.hero));
			else Buff.affect(drake, Cripple.class, 3);
		});
		h.require(h.waitUntil(() -> drake.cooldown() > 0, 150), name + "出土动画和亚龙自身耗时");
		h.frames(10);
		h.waitReady();
		h.world(name + "结算", () -> {
			h.check(drake.alignment == Char.Alignment.ENEMY, name + "触发出土");
			h.check(Dungeon.hero.ready && Dungeon.hero.time == before, name + "不额外扣英雄回合，时间差 "
					+ (Dungeon.hero.time - before));
			drake.state = drake.PASSIVE;
		});
	}

	private void touch(H h, boolean hidden) {
		String name = hidden ? "隐身触碰" : "普通触碰";
		int pos = h.heroPos();
		Drake drake = h.spawn(new Drake(), pos + Arena.W * (hidden ? 1 : -1));
		if (hidden) h.world("隐身", () -> Dungeon.hero.invisible++);
		float before = h.get(() -> Dungeon.hero.time);
		h.tap(drake.pos);
		h.frames(35);
		h.waitReady();
		h.world(name, () -> {
			float elapsed = Dungeon.hero.time - before;
			h.check(elapsed == 1 && Dungeon.hero.ready, name + "只花一回合，实际 " + elapsed);
			h.check(drake.alignment == Char.Alignment.ENEMY && Dungeon.hero.pos != pos, name + "保留出土击退");
			if (hidden) Dungeon.hero.invisible--;
			drake.state = drake.PASSIVE;
		});
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("双语出土说明", () -> {
			for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
				Messages.setup(language);
				String desc = Messages.get(Drake.class, "desc");
				boolean zh = language == Languages.CHINESE;
				h.check(EnchantmentText.readable(desc, zh) && desc.contains(zh ? "埋在地底睡觉" : "sleep buried underground")
						&& desc.contains(zh ? "起床气" : "foul temper") && !desc.contains("\\n"),
						language + " 亚龙保留潜伏线索与起床气的原文");
			}
		});
		int start = h.heroPos();
		Drake target = h.spawn(new Drake(), start - 2 * Arena.W);
		WandOfMagicMissile wand = h.give(new WandOfMagicMissile());
		float before = h.get(() -> Dungeon.hero.time);
		h.useOn(wand, Wand.AC_ZAP, target.pos);
		h.frames(20);
		h.waitReady();
		h.world("真实施法出土", () -> {
			h.check(target.alignment == Char.Alignment.ENEMY && target.HP < target.HT, "魔弹命中潜伏的亚龙");
			h.check(Dungeon.hero.time == before + 1 && Dungeon.hero.ready,
					"魔弹只扣施法的一回合，实际 " + (Dungeon.hero.time - before));
			h.check(Dungeon.hero.pos == start + 2 * Arena.W && !Pushing.pushingExistsForChar(Dungeon.hero),
					"下一次行动前已被土石击退两格");
			h.check(!h.gameLogContains("被地底亚龙的钻地击退了"), "钻地不逐个播报击退");
			target.state = target.PASSIVE;
		});
		passive(h, true);
		passive(h, false);
		touch(h, false);
		touch(h, true);
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.ready), "后续回合可以行动");
	}
}
