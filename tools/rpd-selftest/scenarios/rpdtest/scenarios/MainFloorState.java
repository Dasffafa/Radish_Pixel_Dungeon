package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.HellFiend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.SewerRabbit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.BeaconOfReturning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import java.io.IOException;
import java.util.Collections;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MainFloorState implements Scenario {
	@Override public String describe() {
		return "新旧布局切换时的遗骸、任务奖励、探索评分与升天支线保护";
	}

	private static void writeBones(int depth, FloorLayout layout) {
		Bundle bones = new Bundle();
		bones.put("level", depth);
		if (depth > 0) bones.put("hero_class", "WARRIOR");
		if (layout != null) layout.store(bones);
		try {
			FileUtils.bundleToFile("bones.dat", bones);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
		Reflect.setStatic(Bones.class, "depth", -1);
	}

	private static Bundle quests(boolean rewards) {
		Bundle root = new Bundle();
		for (String quest : new String[]{"sadGhost", "blacksmith"}) {
			Bundle node = new Bundle();
			node.put("spawned", true);
			if (rewards) {
				node.put("enchant", new Blazing());
				node.put("glyph", new Flow());
				if (quest.equals("blacksmith")) node.put("smith_rewards", Collections.singletonList(new Shortsword()));
			}
			root.put(quest, node);
		}
		return root;
	}

	@Override public void run(H h) {
		Arena.start(h);
		BeaconOfReturning beacon = h.give(new BeaconOfReturning());
		h.world("旧空遗骸，跨布局拾取与重启", () -> {
			Dungeon.branchId = Branches.MAIN;
			Dungeon.depth = 1;
			writeBones(0, null);
			h.check(Bones.get() == null, "旧空记录跳过，不把层号零套用到新布局");
			writeBones(5, null);
			Dungeon.depth = 5;
			h.check(Bones.get() == null, "旧五层的遗骸不出现在新五层");
			Dungeon.depth = 6;
			h.check(Bones.get() != null, "旧五层首领的遗骸出现在新六层");
			Dungeon.depth = 7;
			h.check(Bones.get() == null, "已领取后再次查询");
			Reflect.setStatic(Bones.class, "depth", -1);
			h.check(Bones.get() == null, "清除缓存，重读空文件");
			writeBones(29, FloorLayout.EXPANDED);
			Dungeon.layout = FloorLayout.CLASSIC;
			Dungeon.depth = 24;
			h.check(Bones.get() != null, "新增普通楼遗骸落在旧区末普通楼");
			for (FloorLayout layout : FloorLayout.values()) {
				Dungeon.layout = layout;
				Statistics.floorsExplored.clear();
				for (int d = 1; d < layout.last; d++) {
					if (!layout.boss(d)) Statistics.floorsExplored.put(d, true);
				}
				Rankings.INSTANCE.calculateScore();
				h.check(Statistics.exploreScore == 20000, "满探索仍为两万 " + layout);
				Statistics.floorsExplored.put(1, false);
				Rankings.INSTANCE.calculateScore();
				h.check(Statistics.exploreScore == (layout == FloorLayout.CLASSIC ? 19000 : 19200), "漏探一层 " + layout);
			}
			Dungeon.layout = FloorLayout.EXPANDED;
			Dungeon.depth = 14;
			beacon.returnBranchId = Branches.MINING;
			beacon.returnDepth = 1;
			beacon.returnPos = Dungeon.hero.pos;
			Reflect.call(beacon, "returnBeacon", new Class<?>[]{Hero.class}, Dungeon.hero);
			h.check(Dungeon.hero.belongings.contains(beacon), "不能绕过闸门使用信标返回矿洞一层");
			Statistics.highestAscent = 9;
			AscensionChallenge ascent = Buff.affect(Dungeon.hero, AscensionChallenge.class);
			Dungeon.branchId = Branches.CONVICT;
			Dungeon.depth = 1;
			ascent.onLevelSwitch();
			h.check(Statistics.highestAscent == 9 && Dungeon.hero.buff(Healing.class) == null,
					"重犯支线不能抢占升天纪录或领取休整");
			Dungeon.branchId = Branches.MAIN;
			Dungeon.depth = 6;
			ascent.onLevelSwitch();
			h.check(Statistics.highestAscent == 6 && Dungeon.hero.buff(Healing.class) != null, "返回主线正常触发");
			h.check(AscensionChallenge.statModifier(new SewerRabbit()) > 1f
					&& AscensionChallenge.statModifier(new HellFiend()) > 1f, "扩展怪物参与升天");
			Dungeon.depth = 1;
		});
		h.world("连续读取带有和不带有可选奖励的存档，再次保存", () -> {
			Bundle rich = quests(true);
			Bundle plain = quests(false);
			Ghost.Quest.restoreFromBundle(rich);
			Blacksmith.Quest.restoreFromBundle(rich);
			h.check(Ghost.Quest.enchant instanceof Blazing && Ghost.Quest.glyph instanceof Flow
					&& Blacksmith.Quest.smithEnchant instanceof Blazing && Blacksmith.Quest.smithGlyph instanceof Flow
					&& Blacksmith.Quest.smithRewards.size() == 1, "有奖励档完整恢复");
			Ghost.Quest.restoreFromBundle(plain);
			Blacksmith.Quest.restoreFromBundle(plain);
			h.check(Ghost.Quest.enchant == null && Ghost.Quest.glyph == null
					&& Blacksmith.Quest.smithEnchant == null && Blacksmith.Quest.smithGlyph == null
					&& Blacksmith.Quest.smithRewards == null, "无奖励档不继承其他档物品");
			Bundle saved = new Bundle();
			Ghost.Quest.storeInBundle(saved);
			Blacksmith.Quest.storeInBundle(saved);
			h.check(!saved.getBundle("sadGhost").contains("enchant")
					&& !saved.getBundle("blacksmith").contains("smith_rewards"), "重存没有写回上一个档的奖励");
		});
	}
}
