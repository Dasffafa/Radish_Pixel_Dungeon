package com.shatteredpixel.shatteredpixeldungeon.ui.changelist.rapd;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeInfo;
import com.watabou.noosa.Image;

import java.util.ArrayList;

public class RA_v0_9_X_Changes {

    public static void addAllChanges(ArrayList<ChangeInfo> changeInfos) {
        add_v09_0_Changes(changeInfos);
    }

    public static void add_v09_0_Changes(ArrayList<ChangeInfo> changeInfos) {
        ChangeInfo changes = new ChangeInfo("v0.9.0", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        changes = group(changeInfos, "highlights");
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGIC_PAPER), "painter", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.IMP_STATUE), "vault", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.GREATSHIELD), "forms", 2);
        entry(changes, Icons.get(Icons.COPY), "backup", 2);

        changes = group(changeInfos, "latest");
        entry(changes, new ItemSprite(ItemSpriteSheet.SPIRIT_BOW), "seeking", 4);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE), "trade", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.STONE_ENCHANT), "rim", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.MOSSY_CLUMP), "moss", 1);

        changes = group(changeInfos, "heroes");
        entry(changes, new ItemSprite(ItemSpriteSheet.MULTITOOL), "engineer", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.PULSE), "hacking", 3);
        entry(changes, Icons.get(Icons.TALENT), "jumble", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.ARTIFACT_SPELLBOOK), "spells", 2);

        changes = group(changeInfos, "gear");
        entry(changes, new ItemSprite(ItemSpriteSheet.SEAL), "seal", 4);
        entry(changes, new ItemSprite(ItemSpriteSheet.HOLY_DECREE), "combat", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CROSSBOW), "bows", 4);
        entry(changes, new ItemSprite(ItemSpriteSheet.MAGNETIC_CROWN), "utility", 2);

        changes = group(changeInfos, "foes");
        entry(changes, new ItemSprite(ItemSpriteSheet.BOMB), "convict", 3);
        entry(changes, new ItemSprite(ItemSpriteSheet.TENGU_BOMB), "wardens", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.CROWN), "kings", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.BONES), "monsters", 2);

        changes = group(changeInfos, "rules");
        entry(changes, new ItemSprite(ItemSpriteSheet.PHANTOM_MEAT), "wounds", 2);
        entry(changes, Icons.get(Icons.CHALLENGE_ON), "challenges", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.POTION_CRIMSON), "alchemy", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.WAND_BOMBWAVES), "damage", 2);

        changes = group(changeInfos, "interface");
        entry(changes, new ItemSprite(ItemSpriteSheet.RATION), "hunger", 2);
        entry(changes, Icons.get(Icons.PREFS), "controls", 2);
        entry(changes, Icons.get(Icons.JOURNAL), "journal", 2);
        entry(changes, Icons.get(Icons.INFO), "stats", 2);

        changes = group(changeInfos, "effects");
        entry(changes, new ItemSprite(ItemSpriteSheet.CARD_DRAWER), "cards", 1);
        entry(changes, new ItemSprite(ItemSpriteSheet.DART), "effects_shots", 2);
        entry(changes, new ItemSprite(ItemSpriteSheet.WATERSKIN), "world", 1);
        entry(changes, Icons.get(Icons.CHANGES), "language", 2);
    }

    private static ChangeInfo group(ArrayList<ChangeInfo> changeInfos, String key) {
        ChangeInfo changes = new ChangeInfo(Messages.get(ChangesScene.class, "rpd090_" + key), false, null);
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);
        return changes;
    }

    private static void entry(ChangeInfo group, Image icon, String key, int count) {
        String prefix = "rpd090_" + key;
        String[] pages = new String[count];
        for (int i = 0; i < count; i++) {
            pages[i] = Messages.get(ChangesScene.class, prefix + "_" + (i + 1));
        }
        group.addButton(new ChangeButton(icon, Messages.get(ChangesScene.class, prefix), pages));
    }
}
