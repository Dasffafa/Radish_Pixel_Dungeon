package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidOakSage;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toast;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import rpdtest.Reflect;
import rpdtest.H;
import rpdtest.Scenario;

public class Extra_DruidOakInteraction implements Scenario {
    @Override
    public String describe() {
        return "橡木智者点击换位、选择跟随目标和旧档交互";
    }

    @Override
    public void run(H h) {
        Arena.start(h);
        DruidOakSage sage = h.spawn(new DruidOakSage(), Arena.c(11, 10));
        h.checkFatal(h.get(sage::isAlive), "新召唤的橡木智者被判定为存活");
        h.tryTap(Arena.c(11, 10));
        h.tryTap(Arena.c(10, 10));
        h.check(h.get(() -> {
            Bundle bundle = new Bundle();
            sage.storeInBundle(bundle);
            return bundle.getInt("follow_id") == Dungeon.hero.id();
        }), "真实点击交互后选择英雄为跟随目标");
        int start = h.heroPos();
        int dest = sage.pos;
        float time = h.get(Actor::now);
        h.tryTap(dest);
        h.frames(4);
        h.screenshot("sage-select");
        h.get(() -> {
            Toast prompt = Reflect.get(Game.scene(), "prompt");
            h.check(prompt != null && prompt.left() >= 0 && prompt.right() <= PixelScene.uiCamera.width,
                    "换位提示和关闭按钮完整显示");
            Languages current = Messages.lang();
            try {
                for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
                    Messages.setup(lang);
                    Toast toast = new Toast(Messages.get(DruidOakSage.class, "follow_prompt"));
                    h.check(toast.width() <= PixelScene.MIN_WIDTH_P, lang + " 智者提示宽度 " + toast.width());
                    toast.destroy();
                }
            } finally {
                Messages.setup(current);
            }
            return true;
        });
        h.get(GameScene::cancelCellSelector);
        h.frames(2);
        h.check(h.heroPos() == start && h.get(Actor::now) == time, "取消选格不耗时不换位");
        h.world("定身", () -> Dungeon.hero.rooted = true);
        h.tryTap(dest);
        h.tryTap(dest);
        h.check(h.heroPos() == start && sage.pos == dest && h.get(Actor::now) == time, "定身无法换位且不扣回合");
        h.world("解除定身", () -> Dungeon.hero.rooted = false);
        h.tryTap(dest);
        h.tryTap(dest);
        h.waitReady();
        h.check(h.heroPos() == dest && sage.pos == start && h.get(Actor::now) > time, "再点智者换位并完成回合");
        h.screenshot("sage-swap");
        Rat ally = Arena.dummy(h, Arena.c(10, 9));
        h.world("友方", () -> ally.alignment = Char.Alignment.ALLY);
        h.tryTap(start);
        h.tryTap(ally.pos);
        int follow = h.get(ally::id);
        h.saveAndReload();
        DruidOakSage restored = h.get(() -> (DruidOakSage) Dungeon.level.mobs.stream()
                .filter(m -> m instanceof DruidOakSage).findFirst().get());
        h.check(h.get(restored::isAlive), "读档后的橡木智者仍存活");
        h.check(h.get(() -> {
            Bundle state = new Bundle();
            restored.storeInBundle(state);
            return state.getInt("follow_id") == follow;
        }), "换位后仍可改跟随队友并读档");
        h.tryTap(restored.pos);
        h.tryTap(restored.pos);
        h.waitReady();
        h.check(h.heroPos() == start && restored.pos == dest, "读档后也能换回原位");
        h.world("恢复旧版零生命存档", () -> {
            Bundle bundle = new Bundle();
            restored.storeInBundle(bundle);
            bundle.put("HP", 0);
            bundle.put("HT", 0);
            restored.restoreFromBundle(bundle);
        });
        h.check(h.get(restored::isAlive), "旧版零生命存档恢复后仍存活");
    }
}
