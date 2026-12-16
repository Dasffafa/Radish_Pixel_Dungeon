package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultTokenDoor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault.VaultFinalRoom;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultReward implements Scenario {
	public String describe() { return "宝库令牌门、最终守卫、普通奖励与商店"; }

	public void run(H h) {
		ImpVault.enter(h, "VAULT", 17);
		h.give(new DwarfToken().quantity(10));
		h.world("提交十枚徽记", () -> ((VaultTokenDoor) Dungeon.level.mobs.stream()
				.filter(VaultTokenDoor.class::isInstance).findFirst().get()).interact(Dungeon.hero));
		h.frames(4);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(DwarfToken.class) == null), "开门消耗徽记");
		h.world("进入最终房间", () -> {
			VaultFinalRoom room = ((VaultLevel)Dungeon.level).finalRoom();
			Dungeon.hero.pos = Dungeon.level.pointToCell(room.lockedDoor);
			room.processHeroStep(Dungeon.hero);
		});
		h.frames(5);
		h.check(h.get(() -> Dungeon.level.locked), "首领出现，封锁房间");
		h.world("击败最终守卫", () -> {
			VaultBossElemental boss = (VaultBossElemental) Dungeon.level.mobs.stream()
					.filter(VaultBossElemental.class::isInstance).findFirst().get();
			for (VaultBossElemental.ElementalForm form : VaultBossElemental.ElementalForm.values()) {
				if (form == VaultBossElemental.ElementalForm.UNSTABLE) continue;
				boss.setElementalForm(form);
				h.check(boss.curForm() == form, "切换形态 " + form);
			}
			boss.damage(DamageInfo.trueDamage(10000, Dungeon.hero));
		});
		h.frames(5);
		h.check(h.get(() -> !Dungeon.level.locked), "击败守卫后解锁");
		ImpVault.takeStatue(h);
		ImpVault.leave(h, h.give(new PotionOfHealing().quantity(3)));
		ImpVault.decide(h, 2);
		h.check(h.get(() -> Imp.Quest.pendingStatue), "可以稍后决定");
		ImpVault.decide(h, 0);
		h.check(h.get(() -> !Dungeon.hero.powerOfImp && Imp.Quest.earnedShop()
				&& Dungeon.hero.belongings.getItem(PotionOfHealing.class) != null
				&& Dungeon.hero.belongings.getItem(PotionOfHealing.class).quantity() == 1), "三瓶药剂只带走一瓶，履约开启商店");
		h.saveAndReload();
		h.check(h.get(() -> !Imp.Quest.pendingStatue && Imp.Quest.earnedShop()
				&& !Imp.Quest.resolveStatue(true)), "已领奖不可再杀小恶魔");
		ImpVault.verifyShop(h, true);
	}
}
