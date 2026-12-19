package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.GateTester;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournalItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.EnchantmentText.readable;

public class JournalText implements Scenario {
	public String describe() { return "活化石像的日志记录与门类型测试器的详情不能残留占位符"; }

	private void check(H h, Languages language) {
		Messages.setup(language);
		boolean zh = language == Languages.CHINESE;
		Notes.LandmarkRecord rec = new Notes.LandmarkRecord(Notes.Landmark.STATUE, 1);
		h.check(readable(rec.title(), zh) && readable(rec.desc(), zh), language + " 石像地标 " + rec.desc());
		Statue statue = new Statue();
		statue.createWeapon(false, new Sword());
		h.check(readable(statue.description(), zh) && statue.description().contains(statue.weapon().name()),
				language + " 现场调查仍显示实际武器名");
		GateTester tester = new GateTester();
		h.check(readable(tester.info(), zh), language + " 门类型测试器 " + tester.info());
		h.check(tester.info().contains(zh ? "楼梯" : "stair"), language + " 可以直接选取楼梯");
		for (String mode : new String[]{"normal", "one-way", "single-use", "blast", "conditional",
				"cycle", "conditional-door", "conditional-wall"}) {
			String result = Reflect.call(tester, "switched", new Class<?>[]{String.class}, mode);
			String label = Messages.get(tester, "mode_" + mode.replace('-', '_'));
			h.check(readable(label, zh) && readable(result, zh) && result.contains(label),
					language + " 切换后显示本地化类型 " + mode);
		}
		if (zh) GameScene.show(new WndJournalItem(rec.icon(), rec.title(), rec.desc()));
	}

	public void run(H h) {
		Arena.start(h);
		h.world("按日志和背包读取实际说明", () -> {
			check(h, Languages.ENGLISH);
			check(h, Languages.CHINESE);
		});
		h.frames(24);
		h.screenshot("statue");
		h.closeWindows();
		h.world("查看门类型测试器", () -> GameScene.show(new WndInfoItem(new GateTester())));
		h.frames(24);
		h.screenshot("gate");
		h.closeWindows();
	}
}
