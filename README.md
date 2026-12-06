##  실행 방법

테스트 계정은 환경 변수 설정을 통해 자동 생성할 수 있다.  
비밀번호는 README에 기재하지 않으며, 각자 환경 변수로 설정해야 한다.

### 환경 변수 설정

IntelliJ IDEA의 Run/Debug Configuration에서 Environment variables에 다음 값을 설정한다.

| 환경 변수 | 값 | 설명 |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `local` | 로컬 실행 프로필 활성화 |
| `APP_SEED_ACCOUNTS_ENABLED` | `true` | 테스트 계정 자동 생성 활성화 |
| `APP_SEED_ACCOUNTS_PASSWORD` | 각자 설정한 값 | 테스트 계정 공통 비밀번호 (12자 이상) |
| `APP_SEED_ACCOUNTS_ADMIN` | `true` | 관리자 계정 생성 활성화 (선택) |
| `JWT_SECRET` | 32바이트 이상 임의 문자열 | 운영 JWT 서명 키. 저장소에 넣지 말고 EC2 환경 변수로만 설정 |
| `DAONPAY_CORS_ALLOWED_ORIGINS` | `https://web.example.com` | 쉼표로 구분한 허용 프론트엔드 Origin. `*` 사용 금지 |
| `DAONPAY_SUPPORT_PROGRAMS_SEED_OFFICIAL` | `true` | 공식 지원사업 초기 데이터 4건을 최초 등록. 같은 이름은 건너뛰므로 재시작해도 중복 생성하지 않음 |

> 관리자 계정은 `local` 프로필에서 `APP_SEED_ACCOUNTS_ADMIN=true` 설정 시에만 생성된다.

### 생성되는 테스트 계정

| 로그인 ID | 역할 | 비고 |
|---|---|---|
| `test` | `GENERAL` | 회원가입 없이 사용 가능 |
| `general1~3@test.com` | `GENERAL` | 일반 사용자 계정 |
| `vulnerable1~3@test.com` | `VULNERABLE` | 취약 사용자 계정 |
| `admin1~3@test.com` | `ADMIN` | 관리자 계정 (관리자 생성 옵션 활성화 시) |

## 운영 배포와 보안

- `main` 브랜치 push는 GitHub Actions에서 테스트 후 AWS OIDC와 SSM으로 EC2를 배포한다. 장기 AWS Access Key는 사용하지 않는다.
- GitHub Repository Variables에 `AWS_REGION`, `AWS_ROLE_ARN`, `EC2_INSTANCE_ID`를 등록해야 자동 배포가 실행된다. 이 값들은 식별자이므로 Variables에, 비밀번호·토큰·JWT 키는 Secrets 또는 EC2의 권한 제한 환경 파일에 둔다.
- EC2에는 최소한 `JWT_SECRET`, `SPRING_JPA_HIBERNATE_DDL_AUTO=update`, 배포할 프론트 도메인이 정해진 뒤 `DAONPAY_CORS_ALLOWED_ORIGINS`를 설정한다. 공식 지원사업 초기 데이터를 넣을 때만 `DAONPAY_SUPPORT_PROGRAMS_SEED_OFFICIAL=true`로 배포한다.
- 배포 성공은 `GET /api/health`가 `{"status":"UP"}`을 반환할 때만 판정한다.
- GitHub Personal Access Token, `.env`, 개인 키 파일은 커밋하지 않는다. 이전에 화면에 노출된 토큰은 즉시 폐기하고, private 저장소 접근은 배포 키 또는 GitHub App으로 교체한다.

### 시연용 자동 위성 변화 감지

실제 위성 제공사 연동 전 시연에서는 아래 환경 변수를 켜면 서버가 준비된 전·후 위성 샘플을
2분마다 비교합니다. 변화가 큰 샘플이므로 `HIGH`가 반환되며, 해당 `region` 사용자에게는
알림이 한 시간에 한 번만 생성됩니다.

```bash
DAONPAY_DEMO_SATELLITE_ENABLED=true
DAONPAY_DEMO_SATELLITE_REGION=서울
DAONPAY_DEMO_SATELLITE_DISTRICT=시연지역
```
