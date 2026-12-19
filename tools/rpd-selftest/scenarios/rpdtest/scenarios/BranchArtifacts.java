package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import rpdtest.H;
import rpdtest.Scenario;

public class BranchArtifacts implements Scenario {
	public String describe() { return "神器全局去重，分支保持各自的抽取顺序，读档和遗骸也遵守限制"; }

	private List<Class<?>> drain() {
		List<Class<?>> order = new ArrayList<>();
		Artifact next;
		while ((next = Generator.randomArtifact()) != null) order.add(next.getClass());
		return order;
	}

	public void run(H h) {
		h.newGame(HeroClasses.HUNTRESS, "ZQWDTDTBN");
		List<Class<?>> main = new ArrayList<>();
		h.world("记录主线牌序，在苔藓洞窟获得炼金工具箱", () -> {
			Generator.fullReset();
			main.addAll(drain());
			h.require(main.contains(AlchemistsToolkit.class) && !main.contains(CloakOfShadows.class)
					&& new HashSet<>(main).size() == main.size(), "主线抽取无重复，不含职业专属披风");
			Generator.fullReset();
			Generator.ensureBranchState(Branches.MOSS);
			h.require(Generator.randomArtifact() instanceof AlchemistsToolkit, "反馈种子的苔藓首件为炼金工具箱");
			Generator.ensureBranchState(Branches.MAIN);
		});
		h.saveAndReload();
		h.world("读档后跳过已出现的神器，抽空时仍按原规则返回戒指", () -> {
			Bundle saved = new Bundle();
			Generator.storeInBundle(saved);
			h.check(!Generator.removeArtifact(AlchemistsToolkit.class), "遗骸不能重复取出支线神器");
			Generator.restoreFromBundle(saved);
			main.remove(AlchemistsToolkit.class);
			h.check(main.equals(drain()), "主线只跳过支线已出的神器，其他神器顺序不变");
			Generator.ensureBranchState(Branches.MINING);
			h.check(Generator.randomArtifact() == null, "新分支也没有剩余神器");
			h.check(Generator.randomUsingDefaults(Generator.Category.ARTIFACT) instanceof Ring, "默认生成耗尽后返回戒指");
			Generator.ensureBranchState(Branches.MOSS);
			h.check(Generator.randomArtifact() == null, "已访问分支也不能再出神器");
		});
		h.world("主线先出、恢复分支存档和开新局", () -> {
			Generator.fullReset();
			h.check(Generator.removeArtifact(AlchemistsToolkit.class), "主线遗骸首次可以出炼金工具箱");
			Bundle saved = new Bundle();
			Generator.storeInBundle(saved);
			Generator.restoreFromBundle(saved);
			Generator.ensureBranchState(Branches.MOSS);
			h.check(!drain().contains(AlchemistsToolkit.class), "支线跳过主线遗骸已出的神器");
			Generator.fullReset();
			Generator.ensureBranchState(Branches.MOSS);
			h.check(Generator.randomArtifact() instanceof AlchemistsToolkit, "上局掉落不影响新局");
			Generator.ensureBranchState(Branches.MAIN);
		});
	}
}
