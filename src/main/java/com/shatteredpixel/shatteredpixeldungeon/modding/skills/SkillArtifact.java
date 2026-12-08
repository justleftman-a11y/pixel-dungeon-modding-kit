/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.skills;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.ArrayList;

/** 원작 유물 장착/해제 구조를 사용하는 범용 스킬창 유물. 강화 재료와 충전은 모드에서 추가한다. */
public class SkillArtifact extends Artifact {
    public static final String AC_SKILLS = "SKILLS";
    { image = ItemSpriteSheet.ARTIFACT_TOME; defaultAction = AC_SKILLS; levelCap = 4; unique = true; bones = false; }

    @Override public String name() { return "기술의 서"; }
    @Override public String desc() { return "장착한 뒤 사용하면 기술창을 엽니다. 기술창에서 QWERT / ASDFG로 기술을 선택할 수 있습니다."; }
    @Override public String actionName(String action, Hero hero) {
        return AC_SKILLS.equals(action) ? "스킬" : super.actionName(action, hero);
    }
    @Override public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero); actions.add(AC_SKILLS); return actions;
    }
    @Override public void execute(Hero hero, String action) {
        super.execute(hero, action);
        if (!AC_SKILLS.equals(action)) return;
        if (hero != Dungeon.hero || !isEquipped(hero)) { GLog.w("유물을 장착해야 합니다."); return; }
        if (!hero.ready || !hero.isAlive() || hero.paralysed > 0) return;
        GameScene.show(new WndArtifactSkills(hero, this)); // 여는 것만으로는 턴을 소모하지 않는다.
    }
    @Override protected ArtifactBuff passiveBuff() { return new SkillBookBuff(); }
    public class SkillBookBuff extends ArtifactBuff {
        // 별도 패시브 없음. 기본 Buff.act()는 시간표에서 비활성화하며 장착 버프 자체는 유지한다.
    }
}
