# MP와 HUD 연결하기

`modding/mana/ManaPool.java`와 `ManaBar.java`를 복사합니다. 전용 스프라이트, 직업, 스킬, 메이커 생성 클래스는 필요하지 않습니다. `ManaBar`는 기본 글꼴과 색상 사각형으로 그립니다.

## 1. Hero에 MP를 소유시키기

**Ctrl+F:** `public class Hero`

`actors/hero/Hero.java`의 필드 영역에 추가합니다.

```java
private static final String MOD_MANA = "mod_mana_pool";
private com.shatteredpixel.shatteredpixeldungeon.modding.mana.ManaPool manaPool =
        new com.shatteredpixel.shatteredpixeldungeon.modding.mana.ManaPool();

public com.shatteredpixel.shatteredpixeldungeon.modding.mana.ManaPool modMana() {
    return manaPool;
}
```

기본값은 최대 MP 100, 현재 MP 100, 실제 게임 시간 1턴당 1 회복입니다. 이 초기값들은 `ManaPool` 또는 캐릭터 초기화 코드에서 바꿀 수 있습니다.

## 2. 저장·불러오기

**Ctrl+F:** `storeInBundle` — Hero의 기존 메서드에 추가합니다. 기존 저장 코드는 유지합니다.

```java
bundle.put(MOD_MANA, manaPool);
```

**Ctrl+F:** `restoreFromBundle` — Hero의 기존 복원 메서드에서 `super.restoreFromBundle(bundle)` 이후에 추가합니다.

```java
com.watabou.utils.Bundlable savedMana = bundle.contains(MOD_MANA) ? bundle.get(MOD_MANA) : null;
manaPool = savedMana instanceof com.shatteredpixel.shatteredpixeldungeon.modding.mana.ManaPool
        ? (com.shatteredpixel.shatteredpixeldungeon.modding.mana.ManaPool)savedMana
        : new com.shatteredpixel.shatteredpixeldungeon.modding.mana.ManaPool();
```

MP 정보가 없는 옛 저장은 기본 100/100으로 시작합니다. 최대 MP·현재 MP·회복률 모두 저장되며 소수점도 보존합니다. 나중에 패키지나 클래스명을 바꾸면 기존 Bundle 클래스명에 대한 호환 처리는 별도로 해야 합니다.

## 3. 실제 소모 시간으로 회복시키기

**Ctrl+F:** `spendConstant` — `Hero.java`에 이미 override가 있다면 새 메서드를 중복 선언하지 말고 합칩니다. 없다면 다음 메서드를 추가합니다.

```java
@Override
public void spendConstant(float time) {
    float before = cooldown();
    super.spendConstant(time);
    float elapsedTurns = Math.max(0f, cooldown() - before);
    if (manaPool != null && elapsedTurns > 0f) {
        manaPool.recoverTime(elapsedTurns);
    }
}
```

원작의 시간 소모 경로는 `spend()`에서 상태에 따른 시간 배율을 적용한 뒤 `spendConstant()`로 내려옵니다. 이 한 곳에서 실제 증가량을 기록하면 빠른 이동·느려짐·0턴 행동에도 회복량을 맞출 수 있습니다.

- 0턴 행동: 회복 0.
- 0.25턴 행동: 회복률 1이라면 0.25 MP.
- 2턴 행동: 회복률 1이라면 2 MP.

**`spend()`와 `spendConstant()` 양쪽에 회복을 중복으로 넣지 않습니다.** 화면의 `update()`나 실제 초 단위로도 MP를 회복하지 않습니다. 특정 버프 중 자연 회복을 끄려면 이 회복 호출에 조건을 붙이거나 회복률을 설정합니다.

## 4. 스킬의 MP 지불

대상과 범위가 유효한지 확인한 뒤, 실제 시전이 성립하는 위치에서 사용합니다.

```java
if (!hero.modMana().trySpend(19.8f)) {
    com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("MP가 부족합니다.");
    return;
}
```

`trySpend()`는 성공할 때만 차감하고 실패하면 값을 바꾸지 않습니다. 음수·NaN·무한대 비용은 예외로 거부합니다. `current()`를 정수로 바꿔 비교하지 마세요. 예를 들어 내부에 19.8 MP가 있을 때 19.8 MP 비용은 사용할 수 있어야 합니다.

기타 API:

```java
hero.modMana().recover(10);             // 직접 10 회복
hero.modMana().fill();                  // 가득 채우기
hero.modMana().setMaximum(150);         // 최대값 변경, 현재값은 새 최대 이하로 제한
hero.modMana().setRecoveryPerTurn(.5f); // 1턴당 0.5 회복
```

최대값을 올린다고 현재값까지 자동으로 채우지는 않습니다. 현재 MP가 최대값을 넘으면 제한합니다. 최대값 0도 지원합니다.

## 5. StatusPane에 바 붙이기

**Ctrl+F:** `private BitmapText hpText;` — `ui/StatusPane.java`의 필드에 추가합니다.

```java
private com.shatteredpixel.shatteredpixeldungeon.modding.mana.ManaBar manaBar;
```

**Ctrl+F:** `public StatusPane( boolean large )`

생성자에서 기존 HP·경험치·버튼 등의 생성이 끝난 뒤에 추가합니다. `PixelScene.pixelFont`가 초기화된 게임 화면에서 생성해야 합니다.

```java
manaBar = new com.shatteredpixel.shatteredpixeldungeon.modding.mana.ManaBar(
        () -> Dungeon.hero == null ? null : Dungeon.hero.modMana());
add(manaBar);
```

공급 함수에서 현재 `Dungeon.hero`를 다시 읽으므로, 새 게임이나 저장 불러오기 후 이전 영웅의 MP 객체를 계속 표시하지 않습니다.

**Ctrl+F:** `protected void layout()`

HP와 경험치 배치가 끝난 뒤, `counter.point(busy.center())`보다 앞에 넣는 기본 예입니다.

```java
if (manaBar != null) {
    manaBar.textScale(large ? .75f : .5f);
    manaBar.setRect(hp.x, hp.y + (large ? 9 : 5), large ? 128 : hp.width, large ? 6 : 4);

    // 큰 HUD는 원래 경험치 바와 겹칠 수 있으므로 아래쪽에 공간을 마련한다.
    if (large) {
        float shift = Math.max(0, manaBar.bottom() + 2 - exp.y);
        exp.y += shift;
        expText.y += shift;
        bg.size(bg.width(), Math.max(bg.height(), exp.y - y + exp.height() + 2));
        busy.y = y + bg.height() - 9;
    }
}
```

여기서 **`hp.width`는 원본 이미지 폭 필드**입니다. 체력 비율로 축소된 `hp.width()`를 쓰면 HP가 줄 때 MP 바까지 짧아질 수 있습니다. 다른 버전의 HUD는 고정 최대 폭 변수를 사용해도 됩니다.

위 코드는 4.0.2 계열의 필드 이름을 기준으로 한 배치 예입니다. 수정한 HUD에서는 경험치 바·초상화 클릭 영역·배경 높이와 겹치지 않게 좌표를 조정하세요. 원작 `status_pane.png` 자체를 바꿀 필요는 없습니다.

`ManaBar.update()`가 수치와 레이아웃을 갱신하므로 `StatusPane.update()`에서 또 갱신할 필요는 없습니다. `MP 25/100` 같은 글자는 정수로 표시하지만 게이지 폭은 소수점 비율을 반영합니다. 최대값만 바뀐 경우도 글자를 갱신합니다.

## 6. 다단 공격 모듈과 함께 쓰기

`SkillSequence.startIf()`의 지불 콜백에서 `trySpend()`를 호출할 수 있습니다. 자세한 예는 [다단 공격 문서](04-multi-hit.md)의 MP 결합 부분을 참고하세요. 두 모듈은 서로를 import하지 않으므로 따로 사용할 수 있습니다.
