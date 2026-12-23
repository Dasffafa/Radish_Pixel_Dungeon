package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BarkskinToyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.BurstSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.VineSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBenediction;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ShieldSpellTargets implements Scenario {
	public String describe() { return "树肤阻止对自己加盾，不消耗施法资源，友军和摘下树肤后的增量提示正常"; }

	private void cast(H h, DiceMageSpell spell, Char target, boolean blocked) {
		Hero hero = Dungeon.hero;
		MagicPoint mp = hero.buff(MagicPoint.class);
		h.world("准备施法", () -> {
			Reflect.set(mp, "turnsToClear", 20f);
			Reflect.set(mp, "turnsToRegen", 20f);
			Buff.detach(target, Barrier.class);
		});
		int points = mp.getIntPoints();
		float time = h.get(() -> Statistics.duration + Actor.now());
		ArrayList<String> logs = new ArrayList<>();
		int[] atCast = new int[1];
		Signal.Listener<String> monitor = line -> {
			if (line.startsWith(GLog.POSITIVE)) atCast[0] = target.shielding();
			logs.add(line);
			return false;
		};
		h.input("施法", () -> {
			h.require(spell.canCast(), "法术可用");
			GLog.update.add(monitor);
			try {
				spell.cast();
				GameScene.handleCell(target.pos);
			} finally {
				GLog.update.remove(monitor);
			}
		});
		h.waitReady();
		String label = spell.getClass().getSimpleName();
		h.world("核对消耗和反馈", () -> {
			if (blocked) {
				h.check(points == mp.getIntPoints() && Statistics.duration + Actor.now() == time, label + " 无消耗");
				h.check(target.buff(Barrier.class) == null && logs.contains(GLog.WARNING + Messages.get(DiceMageSpell.class, "no_shield")),
						label + " 没有空护盾并给出提示 " + logs);
			} else {
				int gain = atCast[0];
				h.check(gain > 0 && points - mp.getIntPoints() == spell.mpCost(), label + " 加盾并扣费一次");
				h.check(logs.contains(GLog.POSITIVE + Messages.get(spell, "shield", gain)),
						label + " 按实际增量 " + gain + " 提示 " + logs);
			}
		});
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		Hero hero = Dungeon.hero;
		Rat ally = Arena.dummy(h, Arena.c(12, 10));
		h.world("树肤与祝福之戒", () -> {
			ally.alignment = Char.Alignment.ALLY;
			hero.subClass = HeroSubClasses.DICE_MAGE;
			Talent.initSubclassTalents(hero);
			MagicPoint mp = Buff.affect(hero, MagicPoint.class);
			mp.learnSpell(VineSpell.class);
			mp.addPoints(15);
			RingOfBenediction ring = new RingOfBenediction();
			ring.level(6);
			hero.belongings.ring = ring;
			ring.activate(hero);
			Buff.affect(hero, BarkskinToyBuff.class);
			Barrier denied = Buff.affect(hero, Barrier.class);
			h.check(denied.incShieldAndShow(7) == 0 && hero.buff(Barrier.class) == null
					&& Reflect.get(hero.sprite, "shield") == null, "禁盾不挂空状态、不亮光环");
		});
		cast(h, new VineSpell(), hero, true);
		cast(h, new BurstSpell(), hero, true);
		cast(h, new VineSpell(), ally, false);
		cast(h, new BurstSpell(), ally, false);
		h.world("卸下树肤", () -> Buff.detach(hero, BarkskinToyBuff.class));
		cast(h, new VineSpell(), hero, false);
		cast(h, new BurstSpell(), hero, false);
		int existing = h.get(() -> {
			Buff.affect(hero, BarkskinToyBuff.class);
			return hero.shielding();
		});
		h.saveAndReload();
		h.world("读档检查旧盾", () -> {
			Hero loaded = Dungeon.hero;
			h.check(existing > 0 && loaded.shielding() == existing && loaded.buff(BarkskinToyBuff.class) != null,
					"树肤和装备前已有的护盾均可重载");
			h.check(Buff.affect(loaded, Barrier.class).incShieldAndShow(4) == 0 && loaded.shielding() == existing,
					"读档后仍然拒绝新盾");
		});
	}
}
