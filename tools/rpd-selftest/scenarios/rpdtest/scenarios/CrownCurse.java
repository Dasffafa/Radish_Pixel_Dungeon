package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class CrownCurse implements Scenario {
	public String describe() { return "诅咒王冠计时、反魔法、视野、时停、读档与解除"; }

	private static Bundle saved(MagneticCrown crown) {
		Bundle b = new Bundle();
		crown.storeInBundle(b);
		return b;
	}

	private static int elapsed(MagneticCrown crown) {
		return saved(crown).getInt("curse_turns");
	}

	public void run(H h) {
		Arena.start(h);
		MagneticCrown crown = h.give(new MagneticCrown());
		h.useAndWait(crown, EquipableItem.AC_EQUIP);
		h.world("佩戴后受诅咒", () -> {
			crown.cursed = true;
			h.check(elapsed(crown) == 0 && !crown.actions(Dungeon.hero).contains(MagneticCrown.AC_ACTIVATE),
					"正常佩戴不计时，诅咒后禁用主动");
			h.check(crown.desc().contains("30"), "说明标明触发间隔");
			GameScene.show(new WndInfoItem(crown));
		});
		h.frames(6);
		h.screenshot("curse");
		h.closeWindows();
		h.rest(7);
		h.check(h.get(() -> elapsed(crown) == 7), "每过一回合计时一次");
		h.affect(Dungeon.hero, MagicImmune.class, 6f);
		h.rest(2);
		h.check(h.get(() -> elapsed(crown) == 7), "反魔法暂停计时");
		h.world("恢复神器效果", () -> Buff.detach(Dungeon.hero, MagicImmune.class));
		h.saveAndReload();
		Hero hero = Dungeon.hero;
		MagneticCrown restored = h.get(() -> hero.belongings.getItem(MagneticCrown.class));
		h.require(restored != null && restored.cursed && elapsed(restored) == 7, "重载后沿用剩余时间");
		int cell = h.heroPos() + 1;
		CrownLanding.Counter hidden = h.get(() -> CrownLanding.install(cell));
		CrownLanding.Counter known = h.get(() -> {
			CrownLanding.Counter t = CrownLanding.install(cell + 1);
			Dungeon.level.discover(t.pos);
			return t;
		});
		CrownLanding.Counter spent = h.get(() -> {
			CrownLanding.Counter t = CrownLanding.install(cell + 2);
			t.disarm();
			return t;
		});
		CrownLanding.Counter outside = h.get(() -> CrownLanding.install(Arena.c(1, 1)));
		h.rest(22);
		h.check(h.get(() -> elapsed(restored) == 29 && hidden.hits == 0 && known.hits == 0
				&& !Dungeon.level.heroFOV[outside.pos]), "第29回合未提前触发");
		h.rest(1);
		h.check(h.get(() -> hidden.hits == 1 && known.hits == 1 && !hidden.active && !known.active
				&& outside.hits == 0 && spent.hits == 0), "只触发视野内有效的明暗陷阱");
		h.check(h.get(() -> elapsed(restored) == 0 && !hidden.mcOnlyUpgrade && saved(restored).getInt("charge") == 3 && saved(restored).getInt("exp") == 0),
				"周期复位，不扣充能或使用主动经验标记");
		h.world("时停延迟与解除诅咒", () -> {
			MagneticCrown.Recharge buff = hero.buff(MagneticCrown.Recharge.class);
			CrownLanding.Counter delayed = CrownLanding.install(cell);
			Swiftthistle.TimeBubble bubble = Buff.affect(hero, Swiftthistle.TimeBubble.class);
			bubble.reset();
			for (int i = 0; i < 30; i++) buff.act();
			h.check(delayed.visible && delayed.hits == 0, "时停时延迟陷阱");
			bubble.triggerPresses();
			h.check(delayed.hits == 1, "延迟陷阱只触发一次");
			buff.act();
			restored.cursed = false;
			buff.act();
			h.check(elapsed(restored) == 0 && restored.actions(hero).contains(MagneticCrown.AC_ACTIVATE),
					"解除诅咒后清除计时并恢复主动");
		});
	}
}
