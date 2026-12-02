# DaonPay Server EC2 배포

PR에서는 빌드·테스트만 실행합니다. `main`에 병합되면 GitHub Actions가 실행용 JAR를 만들고,
AWS Systems Manager(SSM)를 통해 EC2에 배포합니다. SSH 키와 TCP 22 포트는 배포에 사용하지 않습니다.

배포 성공 조건은 서비스 재시작 뒤 `GET /health`가 응답하는 것입니다. 현재 운영 보안 정책상
비로그인 요청은 HTTP 401을 반환하므로, 스크립트는 200 또는 401을 정상적인 기동 신호로 처리합니다.
실패하면 직전 JAR로 자동 복구를 시도합니다.

## AWS 구성

- 배포 파일 저장소: `daonpay-deploy-344286333295-ap-southeast-2` (비공개)
- 대상 EC2: `i-0541f600d3e518914` / Sydney(`ap-southeast-2`)
- EC2 역할 `DaonPayEc2SsmRole`: SSM 관리 및 배포 파일 읽기만 허용
- GitHub 역할 `DaonPayGitHubDeployRole`: 이 저장소의 `production` 환경만 OIDC로 맡을 수 있으며,
  배포 파일 업로드와 해당 EC2에 SSM 명령 전송만 허용

## EC2 준비

1. Java 21, curl, AWS CLI를 설치합니다.
2. `deploy/daonpay.service`를 `/etc/systemd/system/daonpay.service`에 설치합니다.
3. `/etc/daonpay/server.env`에 DB·JWT 운영 환경 변수를 저장합니다.
4. `sudo systemctl daemon-reload` 및 `sudo systemctl enable daonpay.service`를 실행합니다.

SSM 명령은 root로 실행되므로 별도 배포 사용자나 sudoers 규칙이 필요하지 않습니다.

## 동작

`main`으로 push되면 `Build and test` 후 `Deploy and verify EC2`가 실행됩니다.
PR은 병합하거나 배포하지 않습니다.
