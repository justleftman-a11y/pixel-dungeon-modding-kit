# 출처와 포함 파일

이 소스 묶음은 Shattered Pixel Dungeon 계열 로컬 모드의 공중 전투·유물 스킬창 구현을 바탕으로 정리한 재사용 예제입니다.

- Pixel Dungeon: Copyright (C) 2012–2015 Oleg Dolya.
- Shattered Pixel Dungeon: Copyright (C) 2014–2026 Evan Debenham.
- 원래 게임 소스에 표시된 라이선스는 GNU GPL version 3 or later입니다. 이 묶음의 Java 파일에도 `GPL-3.0-or-later` 표기를 사용했습니다.
- `LICENSE.txt`는 원래 프로젝트의 GNU GPL v3 전문을 그대로 복사한 파일입니다.

게임 엔진 전체와 기본 이미지 자체는 포함하지 않습니다. `Window`, `Artifact`, `Buff`, `Pushing`과 기본 아이콘 등의 API는 적용 대상 프로젝트에서 제공해야 합니다.

원작·다른 게임의 전용 캐릭터 이미지, 스킬 이미지, 음원, 영상 및 게임 실행 파일은 이 묶음에 포함하지 않았습니다.

선택형 리소스로 기존 범용 MP 게이지 이미지 `optional-assets/interfaces/mp_bar.png`를 추가했습니다. 원본 바이트를 그대로 복사했으며 기본 HUD의 이미지 의존성은 변경하지 않았습니다.
