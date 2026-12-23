package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BranchJournal implements Scenario {
	public String describe() { return "主线与宝库同层号的手册高亮、钥匙和地标归属"; }

	private static void inspect(H h, String shot) {
		h.world("打开探险手册", () -> {
			WndJournal.last_index = 0;
			WndJournal journal = new WndJournal();
			GameScene.show(journal);
			Object notes = Reflect.get(journal, "notesTab");
			ScrollingGridPane grid = Reflect.get(notes, "grid");
			ArrayList<Component> items = Reflect.get(grid, "items");
			String floor = Messages.get(notes, "floor_header", 1);
			String vault = Branches.get(Branches.VAULT).getLocalizedName();
			String header = "";
			int mainItems = 0, vaultItems = 0, current = 0;
			boolean highlighted = false;
			boolean inVault = Branches.VAULT.equals(Dungeon.branchId);
			String mainLabel = "_" + Messages.get(notes, "floor_header", Dungeon.depth) + "_";
			for (Component child : items) {
				if (child instanceof ScrollingGridPane.GridHeader) {
					RenderedTextBlock text = Reflect.get(child, "text");
					header = text.text();
					if (header.equals(mainLabel)) current++;
					if (header.contains(vault)) {
						h.check(text.left() >= 0 && text.right() <= grid.width()+0.5f, "竖屏支线名称在网格内");
					}
					if (header.contains(vault) && header.contains(floor)) {
						highlighted = header.startsWith("_") && header.endsWith("_");
					}
				} else if (child instanceof ScrollingGridPane.GridItem) {
					if (header.equals(floor) || header.equals("_" + floor + "_")) mainItems++;
					if (header.contains(vault)) vaultItems++;
				}
			}
			h.check(highlighted == inVault && current == (inVault ? 0 : 1), "只高亮实际所在楼层");
			h.check(vaultItems >= (inVault ? 2 : 1) && mainItems >= 2,
					"手册中主线和宝库的记录数 " + mainItems + " 和 " + vaultItems);
		});
		h.frames(6);
		h.screenshot(shot);
		h.closeWindows();
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.world("主线第一层的钥匙与炼金房", () -> {
			Notes.add(new IronKey(1));
			Notes.add(Notes.Landmark.ALCHEMY);
		});
		ImpVault.enterFromMain(h, 23);
		h.world("宝库第一层的钥匙与炼金房", () -> {
			Statistics.deepestFloor = 23;
			Bundle legacy = new Bundle();
			new Notes.LandmarkRecord(Notes.Landmark.ALCHEMY, 1).storeInBundle(legacy);
			legacy.remove("branch_id");
			Notes.LandmarkRecord old = new Notes.LandmarkRecord();
			old.restoreFromBundle(legacy);
			h.check(Branches.MAIN.equals(old.branchId()), "无支线字段的旧记录归主线");
			Notes.add(new IronKey(1));
			h.check(!Notes.contains(Notes.Landmark.ALCHEMY), "同层号的主线地标不属于宝库");
			h.check(Notes.add(Notes.Landmark.ALCHEMY), "同名地标可在宝库独立登记");
			h.check(Notes.keyCount(new IronKey(1)) == 1, "宝库只有自己的钥匙");
		});
		inspect(h, "vault-journal");
		h.saveAndReload();
		inspect(h, "vault-journal-reload");
		Languages lang = h.get(Messages::lang);
		try {
			h.world("英文界面", () -> Messages.setup(Languages.ENGLISH));
			inspect(h, "vault-journal-en");
		} finally {
			h.world("恢复语言", () -> Messages.setup(lang));
		}
		h.world("移除宝库地标", () -> {
			h.check(Notes.remove(Notes.Landmark.ALCHEMY) && !Notes.contains(Notes.Landmark.ALCHEMY),
					"移除宝库自己的地标");
			h.check(Notes.getRecords(1).stream().allMatch(r -> Branches.VAULT.equals(r.branchId())),
					"按当前支线查询不混入主线");
		});
		h.give(new DwarfToken().quantity(3));
		ImpVault.leave(h);
		h.saveAndReload();
		h.check(h.get(() -> Notes.getRecords(1).contains(new Notes.LandmarkRecord(Notes.Landmark.ALCHEMY, 1))
				&& Notes.keyCount(new IronKey(1)) == 1),
				"返回主线后原钥匙和炼金房均保留");
		inspect(h, "main-journal");
	}
}
