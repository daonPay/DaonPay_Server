# DaonPay Server EC2 배포

PR에서 빌드와 테스트를 실행합니다. `main`에 코드가 들어오면 다시 빌드하고
테스트를 통과한 실행용 JAR를 같은 워크플로의 배포 작업에서 사용합니다.
EC2에서 서비스가 시작된 후 `GET /health`가 HTTP 200을 반환해야 배포에 성공합니다.
이 엔드포인트는 MySQL에서 `SELECT 1`을 실행합니다.

## EC2 초기 설정

1. systemd를 사용하는 Linux EC2에 Java 21(`/usr/bin/java`)과 curl을 설치합니다.
2. 서비스 전용 사용자 `daonpay`와 별도의 배포용 SSH 사용자를 만듭니다.
   배포 사용자에게 `/opt/daonpay`의 소유권을 부여하고 서비스 사용자가
   디렉터리에 접근해 JAR를 읽을 수 있도록 디렉터리 모드를 `0755`로 설정합니다.
3. `deploy/daonpay.service`를 root 소유의 `/etc/systemd/system/daonpay.service`에
   설치합니다. root만 읽을 수 있는 `/etc/daonpay/server.env`에 운영 설정을 입력합니다.

   ```dotenv
   SPRING_DATASOURCE_URL=jdbc:mysql://DB_HOST:3306/DB_NAME
   SPRING_DATASOURCE_USERNAME=DB_USER
   SPRING_DATASOURCE_PASSWORD=DB_PASSWORD
   JWT_SECRET=REPLACE_WITH_PRODUCTION_SECRET
   SPRING_JPA_HIBERNATE_DDL_AUTO=validate
   ```

   첫 배포 전에 운영 DB 스키마를 준비합니다. 이후에도 스키마 변경을 배포하기 전에
   기존·새 JAR가 사용할 수 있는 호환 스키마를 준비합니다. 롤백은 JAR를 복원합니다.
4. `visudo`로 해당 배포 사용자에게 이 서비스의 재시작과 중지만 허용합니다.
   아래의 `deployuser`를 실제 사용자명으로 바꿉니다.

   ```sudoers
   deployuser ALL=(root) NOPASSWD: /usr/bin/systemctl restart daonpay.service, /usr/bin/systemctl stop daonpay.service
   ```

5. `sudo systemctl daemon-reload`와 `sudo systemctl enable daonpay.service`를 실행합니다.
   서비스 시작은 첫 배포에서 이루어집니다.

## GitHub 초기 설정

`Settings → Environments → production`을 만들고 배포 브랜치를 `main`으로 제한합니다.
이 환경에 다음 Secrets를 등록합니다.

| Secret | 값 |
| --- | --- |
| `EC2_HOST` | 배포 러너에서 접근할 수 있는 EC2 DNS 이름 또는 IPv4 |
| `EC2_USER` | EC2 배포용 사용자 이름 |
| `EC2_SSH_KEY` | 배포 전용 SSH 개인 키 |
| `EC2_KNOWN_HOSTS` | 신뢰할 수 있는 경로로 EC2 호스트 키를 확인한 뒤 작성한 known_hosts 항목 |

EC2 보안 그룹의 SSH 인바운드는 배포 러너가 사용하는 네트워크로 제한합니다.
전용 러너를 사용할 경우 환경의 구성 변수 `EC2_RUNNER_LABEL`에 그 러너의 고유 라벨을 넣습니다.
러너에서 `bash`, `ssh`, `scp`, `gh`를 사용할 수 있어야 합니다.

`main` 브랜치 보호 규칙에서 PR 병합 전 `Build and test` 체크를 필수로 지정할 수 있습니다.
첫 배포 후 Actions의 `Deploy and verify EC2` 로그와 실제 서비스 URL을 확인합니다.
