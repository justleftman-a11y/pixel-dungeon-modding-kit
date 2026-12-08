# 선택형 MP 바 이미지

`interfaces/mp_bar.png`는 기존 모드에서 사용하던 MP 게이지 이미지입니다. 크기는 **128×20 픽셀**, 형식은 **RGBA PNG**이며 원본 파일을 변경하지 않고 포함했습니다.

**기본 `ManaBar.java`는 이미지 없이 동작합니다.** 이 파일을 넣는 것만으로 기본 HUD가 자동으로 이미지 방식으로 바뀌지는 않습니다. 다른 모드에서 이미지 방식의 HUD를 만들 때 선택해서 사용합니다.

## 게임에 복사할 위치

```text
optional-assets/interfaces/mp_bar.png
    → core/src/main/assets/interfaces/mp_bar.png
```

이미지를 읽는 게임 내부 경로는 `interfaces/mp_bar.png`입니다.

## 이미지 안의 영역

| HUD | 부분 | x | y | 폭 | 높이 |
|---|---|---:|---:|---:|---:|
| 작은 HUD | 배경 | 0 | 0 | 50 | 4 |
| 작은 HUD | 채움 | 0 | 4 | 50 | 4 |
| 큰 HUD | 배경 | 0 | 8 | 128 | 6 |
| 큰 HUD | 채움 | 0 | 14 | 128 | 6 |

## 이미지 방식으로 표시하는 예

아래는 별도의 이미지 HUD에 사용할 핵심 부분입니다. 기본 `ManaBar`에 그대로 추가하면 두 종류의 바가 함께 표시되므로, 기본 바를 유지할지 이미지 방식으로 교체할지 먼저 선택합니다.

```java
String path = "interfaces/mp_bar.png";
int barWidth = large ? 128 : 50;
int barHeight = large ? 6 : 4;
int row = large ? 8 : 0;
com.watabou.noosa.Image mpBack = new com.watabou.noosa.Image(path, 0, row, barWidth, barHeight);
com.watabou.noosa.Image mpFill = new com.watabou.noosa.Image(path, 0, row + barHeight, barWidth, barHeight);

// 자신이 만든 HUD/StatusPane 컴포넌트의 생성 위치에서 추가:
add(mpBack);
add(mpFill);
```

배치할 때 두 이미지의 x/y를 같게 두고, 매 갱신 시 현재 MP 비율을 채움 이미지에 적용합니다.

```java
// Hero에 modMana() 연결을 설치한 경우:
float ratio = Dungeon.hero.modMana().snapshot().ratio();
mpFill.scale.x = ratio;
mpFill.visible = ratio > 0;
```

`mpFill.scale.x`를 채움 비율로 사용하므로 이 값을 HUD 전체 확대 배율과 혼용하지 않습니다. 바의 좌표·원래 최대 폭·숫자 위치는 자신이 사용하는 작은/큰 HUD 레이아웃에 맞춥니다.

MP 모델·저장·회복·기본 이미지 없는 HUD의 연결 방법은 묶음의 `integration/03-mp-hud.md`를 참고하세요.
