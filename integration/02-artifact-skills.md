# 유물 → 스킬창 → 단축키 → 스킬 실행

## 흐름

```text
SkillArtifact.execute(hero, "SKILLS")
    → 장착/행동 가능 여부 확인
    → WndArtifactSkills
    → 버튼 클릭 또는 창 내부 KeyEvent
    → 슬롯 번호로 같은 selectSlot() 실행
    → ArtifactSkills.select()
    → 등록한 Skill.select()
    → 필요한 경우 GameScene.selectCell()
    → 대상 검증 → 실제 공격/효과 → 행동 완료와 턴 소모
```

버튼과 키보드가 같은 함수를 사용하므로 두 입력의 동작이 따로 어긋나지 않습니다. 키 입력을 `GameScene` 전체에 추가하는 방식은 사용하지 않았습니다.

## 1. 테스트 유물 지급

**Ctrl+F:** `initHero` — 보통 `actors/hero/HeroClass.java`의 시작 장비를 주는 위치입니다.

테스트할 캐릭터에게 지급하려면 그 초기화 분기에 추가합니다.

```java
new com.shatteredpixel.shatteredpixeldungeon.modding.skills.SkillArtifact()
        .collect(hero.belongings.backpack);
```

자동 장착은 포함하지 않았습니다. 인벤토리에서 장착한 다음 **스킬** 버튼을 눌러 확인합니다. 유물 클래스와 지급 코드만 추가해도 자연 드롭 목록에 등록되지는 않습니다. 자연 드롭은 자신의 `Generator.java` 유물 목록과 가중치에 별도로 추가합니다.

유물을 강화한 상태로 테스트하려면:

```java
com.shatteredpixel.shatteredpixeldungeon.modding.skills.SkillArtifact book =
        new com.shatteredpixel.shatteredpixeldungeon.modding.skills.SkillArtifact();
for (int i = 0; i < 4; i++) book.upgrade();
book.collect(hero.belongings.backpack);
```

유물의 장착·해제는 원작 `Artifact`를 상속해 처리합니다. 스킬창 외의 강화 재료, 추가 패시브, 충전 속도, 저주 시 별도 페널티는 이 예제에 없습니다. 스킬 사용은 장착과 행동 가능 여부를 검사하며, 저주를 스킬 사용 제한으로 삼으려면 `ArtifactSkills.canUse()`에 추가합니다.

## 2. 단축키와 슬롯

| 슬롯 | 키 | 화면 위치 | 기본 요구 유물 단계 | 제공 예제 |
|---:|---|---|---:|---|
| 0 | Q | 윗줄 1번째 | 0 | 인접 단타 |
| 1 | W | 윗줄 2번째 | 1 | 인접 2회 연타 |
| 2 | E | 윗줄 3번째 | 2 | 미등록 |
| 3 | R | 윗줄 4번째 | 3 | 미등록 |
| 4 | A | 아랫줄 1번째 | 0 | 인접 띄우기 |
| 5 | S | 아랫줄 2번째 | 0 | 미등록 |
| 6 | D | 아랫줄 3번째 | 0 | 미등록 |
| 7 | F | 아랫줄 4번째 | 0 | 미등록 |
| 8 | G | 아랫줄 5번째 | 0 | 미등록 |
| 9 | T | 윗줄 5번째 | 4 | 미등록 |

미등록 칸을 누르거나 미해금 스킬을 누르면 실행하지 않습니다. i 버튼을 누른 상태에서는 클릭/단축키로 설명만 확인합니다.

키 배치를 바꾸려면 `ArtifactSkills.java`에서 `LABELS`, `KEYS`, `REQUIRED`를 함께 수정합니다. 화면의 행/열 배치를 바꾸려면 `WndArtifactSkills` 생성자의 `column`, `row` 계산을 수정합니다.

## 3. 원하는 스킬 등록

**Ctrl+F:** `static {` — `ArtifactSkills.java`의 예제 등록 부분입니다.

예를 들어 S 슬롯에 자신의 시전 함수를 연결합니다. 아래 이름의 `cast()`는 설명용이며 자신의 실제 함수로 대체해야 합니다.

```java
register(5, new Skill() {
    @Override public String name() { return "나의 스킬"; }
    @Override public String description() { return "여기에 스킬 설명을 적습니다."; }
    @Override public void select(Hero hero, SkillArtifact artifact) {
        // 자신의 시전 함수 호출.
        // MySkills.cast(hero);
    }
});
```

이 블록을 클래스 밖에서 등록할 때는 `ArtifactSkills.register()`와 `ArtifactSkills.Skill`을 사용합니다. 등록은 한 번만 수행하면 됩니다. 이 등록부는 게임 저장 상태가 아니라 코드에 정의한 스킬 목록입니다.

## 4. 타깃이 필요한 스킬

실행 가능한 전체 예제는 `ArtifactSkills.MeleeSkill`입니다. 중요한 순서는 다음과 같습니다.

1. 창에서 해당 스킬을 쓸 수 있는지 검사합니다.
2. 스킬창을 먼저 `hide()`합니다.
3. `GameScene.selectCell(listener)`로 위치를 선택합니다.
4. 취소한 `cell == null`은 그대로 반환합니다.
5. 대상 위치·범위·시야·생존 상태·유물 장착 여부를 다시 검사합니다.
6. 사용이 성립한 뒤 `hero.busy()`로 중복 조작을 막습니다.
7. 공격 모션의 콜백에서 원래 명중 판정을 사용해 공격합니다.
8. 전체 공격이 끝나면 행동 완료와 시간 소모를 각각 한 번 처리합니다.

스킬창을 열었을 때는 장착되어 있었더라도 타깃 선택을 끝낼 때에는 상태가 달라질 수 있어, 콜백 안에서도 검사합니다. 다른 층으로 넘어간 경우에는 원래 층의 공격 콜백을 실행하지 않도록 층 객체도 확인합니다.

## 5. 턴·다단 공격·명중

```java
// 일반 명중치로 한 번 공격. 1f가 기본 명중 배율이다.
hero.attack(enemy, damageMultiplier, 0f, 1f);
```

이 묶음의 공중 예제는 위 호출을 감싼 `AirCombat.attack()`을 사용합니다. 원작의 일반적인 명중/회피 판정을 사용하며 무조건 명중시키는 수치는 넣지 않았습니다.

연타 예제는 각 타격을 독립적으로 판정하고, 전체가 끝날 때 `hero.spendAndNext(Actor.TICK)`을 한 번 호출합니다. 실제 사용이 성립했다면 모두 빗나가도 1턴입니다. 타깃 선택 취소나 범위 밖 선택은 턴을 쓰지 않습니다.

샘플에는 MP·무색 재료·쿨타임을 넣지 않았습니다. 추가하려면 대상을 검증한 뒤, `hero.busy()`로 확정하기 전에 자원을 검사·차감합니다. 단순히 창을 열거나 설명을 보거나 조준을 취소했을 때 차감하지 않도록 같은 위치에 모으는 편이 좋습니다.

## 6. 아이콘과 프레임

현재는 픽던 기본 `Icons.TARGET`을 참조합니다. 프레임 20×20 안에 기본 아이콘이 들어갑니다.

자신의 32×32 아이콘을 넣을 때는 버튼을 32×32로 늘리는 대신, 표시만 축소할 수 있습니다.

```java
com.watabou.noosa.Image icon = new com.watabou.noosa.Image("자신의_에셋_경로");
icon.scale.set(16f / icon.width, 16f / icon.height);
```

그 이미지를 `SkillButton`의 `super(...)`에 넘기면 됩니다. 원본 이미지가 32×32이고 렌더링이 16×16이면 모든 원본 픽셀이 보존되는 것은 아니므로, 작은 크기에서의 선명도는 실제 화면으로 확인하세요.

## 7. 입력 충돌

`WndArtifactSkills.onSignal()`은 등록된 열 개 키의 눌림 이벤트를 처리하고 `true`를 반환합니다. 그 외 입력은 `super.onSignal(event)`로 넘깁니다. `Window`는 열리고 닫힐 때 원래 키 리스너 관리를 수행합니다. 이 창이 닫힌 상태에서 열 개 키로 스킬을 바로 시전하는 기능은 별도 확장입니다.
