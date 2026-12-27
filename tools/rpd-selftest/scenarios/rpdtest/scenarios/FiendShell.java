package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.HellFiend;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ui.Component;
import java.util.Map;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FiendShell implements Scenario {
	@Override public String describe() { return "地狱恶鬼的薄壳图标显示实际层数，可查看，破碎后消失，补回后重现"; }

	@Override public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(9, 10);
		HellFiend fiend = h.spawn(new HellFiend(), cell);
		h.affect(fiend, Bless.class, 20f);
		checkPanel(h, cell, 4);
		h.world("抵挡一次伤害", () -> fiend.damage(DamageInfo.trueDamage(20)));
		h.frames(5);
		h.screenshot("hit");
		h.saveAndReload();
		checkPanel(h, cell, 3);
		HellFiend restored = h.get(() -> (HellFiend)Actor.findChar(cell));
		h.world("耗尽薄壳", () -> {
			for (int i = 0; i < 3; i++) restored.damage(DamageInfo.trueDamage(20));
			h.check(restored.HP == restored.HT, "读档后三次抵挡，不损失生命");
		});
		checkPanel(h, cell, 0);
		h.world("命中带烙印的英雄", () -> {
			Buff.prolong(Dungeon.hero, Deminion.Sigil.class, 5);
			restored.attackProc(Dungeon.hero, 1);
		});
		checkPanel(h, cell, 1);
	}

	private void checkPanel(H h, int cell, int count) {
		h.examine(cell);
		WndInfoMob panel = h.findWindow(WndInfoMob.class);
		h.require(panel != null, "打开恶鬼详情");
		h.frames(4);
		h.screenshot("layers-" + count);
		Component shell = h.get(() -> {
			BuffIndicator bar = AttributeViewerBuffs.indicator(panel);
			Map<Buff, Component> buttons = Reflect.get(bar, "buffButtons");
			HellFiend fiend = (HellFiend)Actor.findChar(cell);
			h.check(buttons.containsKey(fiend.buff(Bless.class)) && bar.allBuffsVisible(), "与普通状态并列显示");
			for (Map.Entry<Buff, Component> entry : buttons.entrySet()) {
				Buff status = entry.getKey();
				if (fiend.buffs().contains(status)) continue;
				Component button = entry.getValue();
				BitmapText text = Reflect.get(button, "text");
				h.check(button.visible && text.visible && Integer.toString(count).equals(text.text())
						&& !Messages.NO_TEXT_FOUND.equals(status.name()) && status.desc().contains(Integer.toString(count)),
						"图标和说明的层数均为 " + count);
				return button;
			}
			return null;
		});
		h.check((shell != null) == (count > 0), "有剩余层数时显示薄壳，层数 " + count);
		if (count == 3 && shell != null) {
			h.input("点击薄壳", () -> Reflect.call(shell, "onClick", new Class[0]));
			h.require(h.findWindow(WndInfoBuff.class) != null, "打开薄壳说明");
			h.frames(4);
			h.screenshot("description");
		}
		h.closeWindows();
	}
}
