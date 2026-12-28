package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSchools;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.*;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.BuffScanner;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.EarthGuardian;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth.Lotus;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import java.util.regex.Pattern;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class JournalDescriptions implements Scenario {
	private static final Pattern RAW = Pattern.compile("%(?:%|(?:[0-9]+\\$)?[-+0-9.]*[sdf])|\\n{3,}");

	public String describe() { return "图鉴保留通用介绍，当前装备、层数和时间只在实战中显示"; }

	private boolean readable(String value) {
		return value != null && !value.trim().isEmpty() && !value.contains(Messages.NO_TEXT_FOUND)
				&& !RAW.matcher(value).find() && !value.contains("剩余时间：0回合");
	}

	private void entries(H h, boolean zh) {
		ArrayList<String> errors = new ArrayList<>();
		int visible = 0;
		for (Class<? extends Buff> type : BuffScanner.getAllBuffClasses()) {
			Buff buff;
			try {
				buff = type.getDeclaredConstructor().newInstance();
			} catch (ReflectiveOperationException e) {
				continue;
			}
			if (BuffIndicator.NONE.equals(buff.icon())) continue;
			visible++;
			if (!readable(buff.name()) || !readable(buff.journalDesc())) errors.add(type.getSimpleName());
		}
		h.check(visible > 0 && errors.isEmpty(), Messages.lang() + " 可见状态 " + visible + "，异常 " + errors);
		String arrows = new PinCushion().journalDesc();
		h.check(!arrows.endsWith(zh ? "：" : ":"), "图鉴不显示空的投掷物清单");
		for (Class<? extends DiceMageSpell> type : DiceMageSchools.allSpells()) {
			DiceMageSpell spell = Reflection.newInstance(type);
			String cost = spell.mpCost() + (zh ? "魔力点" : " MP");
			String text = spell.desc();
			if (!readable(text) || !(text.contains(cost) || zh && text.contains("蓝耗" + spell.mpCost()))) {
				errors.add(type.getSimpleName());
			}
		}
		h.check(errors.isEmpty(), Messages.lang() + " 法术说明及消耗 " + errors);
	}

	public void run(H h) {
		Arena.start(h);
		EarthGuardian earth = h.spawn(new EarthGuardian(), Arena.c(11, 10));
		SpiritHawk.HawkAlly hawk = h.spawn(new SpiritHawk.HawkAlly(), Arena.c(12, 11));
		h.world("对照两种语言的图鉴与场上介绍", () -> {
			Languages old = Messages.lang();
			try {
				earth.setInfo(Dungeon.hero, 3, 40);
				for (Languages l : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
					Messages.setup(l);
					boolean zh = l == Languages.CHINESE;
					entries(h, zh);
					h.check(!earth.journalDesc().matches("(?s).*\\d.*") && earth.description().contains(zh ? "3~12" : "3-12"),
							"守护者不会在图鉴中显示负护甲，场上显示实际范围");
					String time = hawk.description();
					h.check(time.contains("100") && time.indexOf("100") == time.lastIndexOf("100")
							&& !new SpiritHawk.HawkAlly().journalDesc().contains("100"), "飞鹰只显示一处倒计时");
					Lotus lotus = new Lotus();
					Reflect.call(lotus, "setLevel", new Class<?>[]{int.class}, 5);
					h.check(!lotus.journalDesc().contains("%") && lotus.description().contains("60%"), "黄金莲按实际等级显示概率");
					Ward ward = new Ward();
					h.check(readable(ward.journalDesc()) && !ward.journalDesc().equals(ward.description()), "哨卫不写死等级");
					PrimedBomb bomb = new PrimedBomb();
					RoyalGuard guard = new RoyalGuard();
					HellFiend fiend = new HellFiend();
					h.check(bomb.description().contains("4") && !bomb.journalDesc().contains("4"), "预热炸弹只在场上显示引信");
					h.check(guard.description().contains(guard.equipment().name())
							&& !guard.journalDesc().contains(guard.equipment().name()), "不把卫兵手上的随机武器写进图鉴");
					h.check(fiend.description().contains("4") && !fiend.journalDesc().contains("4")
							&& fiend.journalDesc().contains(zh ? "犀利恶鬼" : "spiteful"), "恶鬼图鉴保留风味，场上可见剩余次数");
					h.check(new Deminion().journalDesc().contains(zh ? "红色油脂" : "red grease")
							&& new FireCrystalFlower().journalDesc().contains(zh ? "多刺的藤蔓" : "thorny vines"),
							"印刻者、火晶花使用新稿");
					String imprint = new Deminion().journalDesc();
					String mark = zh ? "_烙印_" : "_brand_";
					h.check(imprint.contains(mark) && imprint.indexOf(mark) == imprint.lastIndexOf(mark)
							&& new FireCrystalFlower().journalDesc().contains(zh ? "_使与它同阵营的所有恶魔受益_" : "_lend strength to every demon on its side_"),
							"只标出首个烙印，花的说明标出同阵营限制");
				}
			} finally {
				Messages.setup(old);
			}
		});
		h.input("查看守护者", () -> GameScene.show(new WndInfoMob(earth)));
		h.screenshot("guardian");
		h.closeWindows();
	}
}
