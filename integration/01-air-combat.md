# 공중 전투 연결하기

대상은 Shattered Pixel Dungeon 계열의 기본 Java 코드입니다. **`modding` 폴더를 복사하는 것만으로 기본 공격·이동·대기가 자동 연결되지는 않습니다.** 아래 위치를 자신의 버전에서 찾아 적용합니다.

이미 다른 공중 시스템이 있는 프로젝트라면 기존 공중 훅을 이 예제로 대체하거나 하나만 사용하세요. 두 시스템을 동시에 연결하면 피격·착지·마비 카운터가 중복될 수 있습니다. 이 공유본은 기존 모드와 클래스가 충돌하지 않도록 별도 `modding.aircombat` 패키지를 사용합니다.

## 1. 공통 import

아래 연결 코드가 필요한 파일에 추가합니다.

```java
import com.shatteredpixel.shatteredpixeldungeon.modding.aircombat.Aerial;
import com.shatteredpixel.shatteredpixeldungeon.modding.aircombat.AerialRecovery;
import com.shatteredpixel.shatteredpixeldungeon.modding.aircombat.AirCombat;
```

## 2. 공중 적 명중 보정 — Char.java

**Ctrl+F:** `public static boolean hit( Char attacker, Char defender, float accMulti, boolean magic )`

공격력과 회피력을 읽는 두 줄 다음에 추가합니다. 무조건 명중시키는 코드가 아닙니다. 기존 판정에 공격 명중치를 1.2배로 넘깁니다.

```java
float acuStat = attacker.attackSkill(defender);
float defStat = defender.defenseSkill(attacker);

if (defender.buff(Aerial.class) != null) {
    acuStat *= 1.2f;
}
```

투명화·기습 등 원작의 다른 명중 규칙은 그대로 남습니다.

### 다른 물리 공격도 ‘이번 행동에 맞음’으로 기록하려면

**Ctrl+F:** `enemy.damage( effectiveDamage, this );` — `Char.attack()` 내부입니다.

바로 다음에 추가합니다. 이 코드는 공중 콤보를 늘리거나 밀치지 않고 접촉만 기록합니다. 콤보 계산은 뒤의 일반 근접 훅이나 스킬 예제가 담당합니다.

```java
if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
        && enemy.isAlive()) {
    AirCombat.recordContact(enemy);
}
```

## 3. 공중 행동 정지와 회피를 함께 유지 — Mob.java

공중 상태는 `paralysed`를 1 증가시켜 몬스터의 행동을 막습니다. 원작은 `paralysed > 0`인 적의 회피를 0으로 처리할 수 있으므로, 공중으로 증가한 1만 예외 처리합니다.

**Ctrl+F:** `public int defenseSkill( Char enemy )`

그 안의 `!surprisedBy(enemy)`와 `paralysed`를 확인하는 분기를 다음 구조로 바꿉니다. 해당 버전에 있는 다른 직업·장비 보정은 유지하고 이 조건과 기본 회피 반환 부분만 합칩니다.

```java
int aerialLock = buff(Aerial.class) == null ? 0 : 1;
if (!surprisedBy(enemy)
        && paralysed <= aerialLock
        && !(alignment == Alignment.ALLY && enemy == Dungeon.hero)) {
    Aerial aerial = buff(Aerial.class);
    return aerial == null ? this.defenseSkill : aerial.bonusEvasion(this.defenseSkill);
} else {
    return 0;
}
```

**Ctrl+F:** `public boolean surprisedBy( Char enemy, boolean attacking )`

메서드 시작에 추가합니다.

```java
if (buff(Aerial.class) != null || buff(AerialRecovery.class) != null) {
    return false;
}
```

공중의 적을 미인지 상태라는 이유만으로 회피 0으로 처리하지 않도록 하는 연결입니다.

## 4. 기본 근접 공격 — Hero.java

**Ctrl+F:** `public void onAttackComplete()`

기본 공격을 실행하는 줄을 찾습니다. 기본 코드가 아래 형태라면:

```java
boolean hit = attack(attackTarget);
```

바로 뒤, `attackTarget = null;`보다 앞에 추가합니다.

```java
if (hit) {
    AirCombat.onHit(this, attackTarget, AirCombat.HitKind.NORMAL);
}
AirCombat.finishAction(this);
```

기존의 `spend(attackDelay())`, 투명화 해제, 타깃 초기화, `super.onAttackComplete()` 등은 지우지 않습니다.

이 코드는 기본 공격 한 행동을 한 번 집계합니다. 다단 무기에서 타격마다 콤보를 늘리고 싶다면 각각의 성공한 공격 뒤에 `onHit()`을 호출하고, **전체 타격이 끝난 뒤에만 `finishAction()`을 한 번** 호출합니다.

원래부터 띄우는 무기에는 해당 호출의 `NORMAL`을 `LAUNCH`로 바꾸면 됩니다. 별도의 스킬 공격은 아래 7번의 헬퍼로 연결하는 편이 단순합니다.

## 5. 이동·대기와 다른 행동 — Hero.java

### 이동

**Ctrl+F:** `sprite.move(pos, step);`

기본 이동에서 실제로 `move(step)`을 수행하는 성공 분기를 찾습니다. 이동 성공 뒤에 한 번 호출합니다.

```java
AirCombat.finishAction(this);
```

벽 때문에 실패한 이동이나 단순한 경로 탐색에는 넣지 않습니다. 여러 칸을 움직이는 하나의 스킬에서는 내부 이동마다 호출하지 않고 스킬 전체가 끝날 때 한 번 호출합니다.

### 대기

**Ctrl+F:** `public void rest( boolean fullRest )`

실제로 대기 시간을 소모하는 분기에서 기존 시간 소모 코드 바로 앞에 추가합니다.

```java
AirCombat.finishAction(this);
```

### 물약·식사·문 열기 등

그 행동도 미피격 행동으로 세려면, 행동이 성립한 완료 지점에서 같은 함수를 한 번 호출합니다. 취소/실패 분기에는 호출하지 않습니다.

**이 묶음의 샘플 스킬은 자체적으로 `finishAction()`을 호출합니다.** `Hero.spend()` 등 모든 행동을 포괄하는 훅을 따로 만들 경우에는 샘플의 호출과 중복되지 않도록 한쪽을 제거해야 합니다. 한 행동에서 두 번 호출하면 미피격 두 행동이 한 번에 쌓입니다.

## 6. 마비가 걸리면 공중을 해제 — Paralysis.java

**Ctrl+F:** `public boolean attachTo( Char target )`

`super.attachTo(target)`가 성공한 분기에서, 기존 `target.paralysed++` 앞에 추가합니다.

```java
Buff.detach(target, com.shatteredpixel.shatteredpixeldungeon.modding.aircombat.Aerial.class);
target.paralysed++; // 원래 있던 줄. 두 번 넣지 않습니다.
```

이때의 해제는 낙법 넉백 없이 지상 마비로 바꾸는 처리입니다. 일반 착지/낙법을 실행하려면 `Buff.detach()` 대신 해당 버프의 `land()`를 명시적으로 사용합니다.

## 7. 직접 만든 스킬에서 사용

### 명중하면 띄우기

```java
boolean hit = AirCombat.attack(hero, enemy, 1f, AirCombat.HitKind.LAUNCH);
AirCombat.finishAction(hero);
hero.spendAndNext(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK);
```

### 일반 타격과 공중 넉백

```java
AirCombat.attack(hero, enemy, 1f, AirCombat.HitKind.NORMAL);
AirCombat.finishAction(hero);
hero.spendAndNext(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK);
```

### 공중 콤보를 늘리거나 밀치지 않고 적중만 기록

```java
AirCombat.attack(hero, enemy, 1f, AirCombat.HitKind.CONTACT);
```

여러 타격을 넣는 스킬이라면 타격마다 `attack()`을 호출하고, 마지막에만 `finishAction()`과 시간 소모를 호출합니다. 빗나가면 해당 타격으로 공중 상태나 콤보가 추가되지 않습니다.

### 강제 착지

```java
Aerial aerial = enemy.buff(Aerial.class);
if (aerial != null) aerial.land();
```

4회 이상의 추가 공중 피격이 누적된 상태라면 주변 낙법 넉백도 발생합니다. 단순 상태 제거가 필요할 때는 `Buff.detach(enemy, Aerial.class)`를 사용합니다.

## 이동·저장 관련 메모

- 넉백은 `Pushing`으로 보이고, 도착 시 `Level.occupyCell()`을 호출합니다. 지형·함정·낭떠러지 처리는 자신의 엔진 설정을 따릅니다.
- 벽, 다른 캐릭터, 뿌리박힘, 고정형 속성, 대형 몬스터의 공간 제한을 검사합니다.
- 좌표의 x/y를 따로 검사하므로 좌우 끝에서 다음 줄로 넘어가는 현상을 막습니다.
- 저장 시 콤보 수, 미피격 누적, 현재 행동의 적중/밀침 여부가 보존됩니다. 나중에 Java 패키지나 클래스명을 바꾼다면 이전 저장 파일과의 클래스명 호환은 별도로 처리해야 합니다.
- `AerialRecovery`는 낙법 준비 표시입니다. 독립적인 기상 무적 시간이나 회복 효과는 포함하지 않습니다.
