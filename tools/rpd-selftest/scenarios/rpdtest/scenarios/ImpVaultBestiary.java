package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultLaser;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultSentry;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultDM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultDM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultGhoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultGolem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultShaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.journal.MobBestiary;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournalItem;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.List;

public class ImpVaultBestiary implements Scenario {
	public String describe() { return "宝库任务图鉴、独立计数及共用条目"; }

	private void alias(H h, Class<?> variant, Class<?> base) {
		int before = MobBestiary.encounterCount(base);
		MobBestiary.countEncounter(variant);
		h.check(MobBestiary.encounterCount(base) == before + 1
				&& !MobBestiary.QUEST.entities().contains(variant), variant.getSimpleName() + " 计入原型");
	}

	private int near(H h, Class<? extends Mob> type) {
		return h.get(() -> {
			for (Mob mob : Dungeon.level.mobs) {
				if (!type.isInstance(mob)) continue;
				for (int offset : PathFinder.NEIGHBOURS8) {
					int cell = mob.pos + offset;
					if (Dungeon.level.passable[cell] && Actor.findChar(cell) == null) return cell;
				}
			}
			return -1;
		});
	}

	private boolean discovered(Class<?> type) {
		Bundle saved = new Bundle();
		MobBestiary.store(saved);
		Class<?>[] classes = saved.getClassArray("MobBestiary_classes");
		boolean[] seen = saved.getBooleanArray("MobBestiary_seen");
		for (int i = 0; i < classes.length; i++) {
			if (classes[i] == type) return seen[i];
		}
		return false;
	}

	private void observe(H h, Class<? extends Mob> type) {
		int cell = near(h, type);
		h.require(cell >= 0, "生成 " + type.getSimpleName());
		h.placeHero(cell);
		h.rest(1);
		h.check(h.get(() -> discovered(type) && MobBestiary.encounterCount(type) == 0),
				type.getSimpleName() + " 看见即登记，不增加击杀数");
	}

	public void run(H h) {
		ImpVault.enter(h, "RPDTEST");
		h.setHeroHP(300, 300);
		h.check(h.get(() -> !discovered(VaultSentry.class) && !discovered(VaultLaser.class)), "未见哨卫不增加进度");
		observe(h, VaultSentry.class);
		observe(h, VaultLaser.class);
		int nearGuard = near(h, VaultSkeleton.class);
		h.require(nearGuard >= 0, "找到实际生成的矮人骷髅");
		h.placeHero(nearGuard);
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.level.mobs.stream().anyMatch(m -> m instanceof VaultSkeleton
				&& Dungeon.level.heroFOV[m.pos])), "读档后仍可在宝库中看到矮人骷髅");
		h.frames(30);
		h.screenshot("vault-guard");
		List<Class<?>> entries = new ArrayList<>();
		h.world("核对宝库图鉴和计数", () -> {
			Mob[] mobs = {new VaultSkeleton(), new VaultDM100(), new VaultShaman(), new VaultDM200(),
					new VaultSentry(), new VaultLaser(), new VaultBossElemental()};
			for (Mob mob : mobs) {
				Class<?> type = mob.getClass();
				h.check(MobBestiary.QUEST.entities().contains(type), type.getSimpleName() + " 收录在任务图鉴");
				h.check(!mob.name().contains(Messages.NO_TEXT_FOUND) && !mob.description().contains(Messages.NO_TEXT_FOUND),
						type.getSimpleName() + " 名称和说明完整");
				entries.add(type);
			}
			Class<?>[] normal = {Skeleton.class, DM100.class, Shaman.RedShaman.class, DM200.class};
			for (int i = 0; i < normal.length; i++) {
				Class<?> type = entries.get(i);
				int before = MobBestiary.encounterCount(normal[i]);
				MobBestiary.countEncounters(type, 2);
				h.check(MobBestiary.encounterCount(type) == 2 && MobBestiary.encounterCount(normal[i]) == before,
						type.getSimpleName() + " 与主线分开计数");
			}
			alias(h, VaultGhoul.class, Ghoul.class);
			alias(h, VaultElemental.Fire.class, Elemental.FireElemental.class);
			alias(h, VaultElemental.Frost.class, Elemental.FrostElemental.class);
			alias(h, VaultElemental.Shock.class, Elemental.ShockElemental.class);
			alias(h, VaultGolem.class, Golem.class);
			Bundle saved = new Bundle();
			MobBestiary.store(saved);
			MobBestiary.countEncounter(VaultSkeleton.class);
			MobBestiary.restore(saved);
			h.check(MobBestiary.encounterCount(VaultSkeleton.class) == 2, "读档恢复矮人骷髅计数");
		});

		h.input("展开生物图鉴", () -> {
			WndJournal.last_index = 3;
			WndJournal.CatalogTab.currentItemIdx = Reflect.getStatic(WndJournal.CatalogTab.class, "BESTIARY_IDX");
			GameScene.show(new WndJournal());
		});
		h.frames(3);
		WndJournal window = h.findWindow(WndJournal.class);
		h.require(window != null, "图鉴正常打开");
		WndJournal.CatalogTab tab = Reflect.get(window, "catalogTab");
		ScrollingGridPane grid = Reflect.get(tab, "grid");
		List<Component> items = Reflect.get(grid, "items");
		List<Class<?>> all = new ArrayList<>();
		for (MobBestiary category : MobBestiary.values()) all.addAll(category.entities());
		List<ScrollingGridPane.GridItem> icons = new ArrayList<>();
		for (Component item : items) {
			if (item instanceof ScrollingGridPane.GridItem) icons.add((ScrollingGridPane.GridItem)item);
		}
		h.require(icons.size() == all.size(), "图鉴每个条目都有图标");
		for (Class<?> entry : entries) {
			if (!all.contains(entry)) continue;
			ScrollingGridPane.GridItem icon = icons.get(all.indexOf(entry));
			h.input("点击 " + entry.getSimpleName(), () -> icon.onClick(icon.centerX(), icon.centerY()));
			h.frames(2);
			WndJournalItem detail = h.findWindow(WndJournalItem.class);
			h.require(detail != null, entry.getSimpleName() + " 可打开详情");
			if (entry == VaultBossElemental.class) h.screenshot("vault-boss-entry");
			h.input("收起详情", detail::hide);
		}
		h.closeWindows();
	}
}
