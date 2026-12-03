#!/usr/bin/env python3
"""Check real Prometheus targets, Grafana provisioning and served Playground assets."""
import argparse
import base64
import json
import os
import time
import urllib.request
from smoke import SERVICES


def get(url, auth=False):
    request = urllib.request.Request(url)
    if auth:
        credentials = '{}:{}'.format(os.getenv('GRAFANA_USER', 'admin'), os.getenv('GRAFANA_PASSWORD', 'lab-local-only'))
        request.add_header('Authorization', 'Basic ' + base64.b64encode(credentials.encode()).decode())
    with urllib.request.urlopen(request, timeout=10) as response:
        return response.read().decode()


def check(expected):
    targets = json.loads(get('http://localhost:9090/api/v1/targets'))['data']['activeTargets']
    by_service = {target['labels']['service']: target for target in targets}
    assert set(SERVICES) <= set(by_service), set(by_service)
    for service in expected:
        assert by_service[service]['health'] == 'up', (service, by_service[service]['lastError'])
    for service in set(SERVICES) - expected:
        assert by_service[service]['health'] == 'down', (service, 'unexpectedly running')
    data = json.loads(get('http://localhost:3000/api/datasources/uid/prometheus', True))
    assert data['url'] == 'http://prometheus:9090'
    dashboard = json.loads(get('http://localhost:3000/api/dashboards/uid/jvm-lab', True))['dashboard']
    assert len(dashboard['panels']) >= 13
    assert {v['name'] for v in dashboard['templating']['list']} == {'service', 'framework', 'engine'}
    assert 'One contract. Nine servers.' in get('http://localhost:8090/')
    assert '/api/rest/delayed' in get('http://localhost:8090/')
    assert 'async function send(request)' in get('http://localhost:8090/app.js')
    assert 'text/html' not in get('http://localhost:8090/style.css')[:30]
    print('Infrastructure OK: nine configured targets; selected targets UP; provisioned datasource/dashboard; Playground assets')


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--services', required=True)
    args = parser.parse_args()
    expected = set(SERVICES) if args.services == 'all' else set(args.services.split(','))
    assert expected <= set(SERVICES)
    deadline = time.monotonic() + 120
    while True:
        try:
            check(expected)
            return
        except (AssertionError, OSError, KeyError) as error:
            if time.monotonic() >= deadline:
                raise
            time.sleep(2)


if __name__ == '__main__':
    main()
