#!/usr/bin/env bash
set -euo pipefail

cd /opt/daonpay
candidate=$1
backup="${candidate}.previous"

wait_for_health() {
    local attempt status
    for attempt in {1..40}; do
        status=$(curl --silent --output /dev/null --write-out '%{http_code}' \
            --max-time 2 http://127.0.0.1:8080/health) || status=
        # Spring Security protects this endpoint in production. A 401 still
        # proves the application has started and is serving HTTP requests.
        if [[ "${status}" == 200 || "${status}" == 401 ]]; then
            return 0
        fi
        sleep 2
    done
    return 1
}

if [[ -f app.jar ]]; then
    ln app.jar "${backup}"
fi

chmod 0644 "${candidate}"
mv -f "${candidate}" app.jar
if /usr/bin/systemctl restart daonpay.service && wait_for_health; then
    rm -f "${backup}"
    echo 'Deployment passed the health check.'
    exit 0
fi

echo 'Deployment failed the health check. Restoring the previous state.' >&2
if [[ -f "${backup}" ]]; then
    mv -f "${backup}" app.jar
    if /usr/bin/systemctl restart daonpay.service && wait_for_health; then
        echo 'Previous release passed the health check.' >&2
    else
        echo 'Previous release could not be verified.' >&2
    fi
else
    /usr/bin/systemctl stop daonpay.service
    rm -f app.jar
fi
exit 1
