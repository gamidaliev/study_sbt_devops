# ДЗ №5. Перенос приложения из Docker Compose в Kubernetes

Nginx проксирует запросы к HTTP API на Go. Приложение из ветки `hw3` записывает и читает сообщения в PostgreSQL. В Kubernetes каждый компонент запущен отдельным Deployment. Nginx обращается к приложению через Service `app`, приложение обращается к базе через Service `db`. Данные PostgreSQL хранятся на PersistentVolumeClaim `pgdata`.

## Запуск

Понадобятся Git, работающий Docker с Linux-контейнерами, Minikube и kubectl. Все команды выполняются из корня репозитория после клонирования.

```sh
git clone --branch hw5 https://github.com/gamidaliev/study_sbt_devops.git
cd study_sbt_devops
```

**Linux с Ansible.** Плейбук создаёт локальный кластер с профилем `hw5`, собирает образ внутри Minikube, подготавливает пароль, применяет манифесты и ожидает готовности всех трёх компонентов.

```sh
ansible-playbook -i localhost, deploy.yml
```

**Windows с PowerShell.** Те же действия можно выполнить напрямую.

```powershell
minikube start -p hw5 --driver=docker
minikube -p hw5 image build -t study-sbt-devops:hw5 .
if (!(Test-Path k8s/db.env)) {
    "password=$([guid]::NewGuid().ToString('N'))" | Set-Content k8s/db.env -Encoding ascii
}
kubectl --context hw5 apply -k k8s
kubectl --context hw5 rollout status deployment/db --timeout=5m
kubectl --context hw5 rollout status deployment/app --timeout=5m
kubectl --context hw5 rollout status deployment/nginx --timeout=5m
```

Kustomize создаёт Secret из локального файла `k8s/db.env` и ConfigMap из конфигурации Nginx. Сохраняйте файл пароля, пока используете этот том PostgreSQL.

## Проверка

Проверьте, что у всех трёх Pod в столбце `READY` указано `1/1`, а у PVC — статус `Bound`. Затем откройте доступ к Nginx и оставьте команду перенаправления порта работающей.

```sh
kubectl --context hw5 get pods,svc,pvc
kubectl --context hw5 port-forward service/nginx 8080:80
```

Во втором окне PowerShell выполните запросы. В Linux используйте `curl` вместо `curl.exe`.

```powershell
curl.exe -i http://127.0.0.1:8080/health
curl.exe -i --data-raw "hello-from-kubernetes" http://127.0.0.1:8080/messages
curl.exe -i http://127.0.0.1:8080/messages
```

Ожидаемый результат: `/health` возвращает HTTP 200 и `{"db":"UP","status":"UP"}`. POST возвращает HTTP 201 с идентификатором нового сообщения. В ответе на GET видно сообщение с тем же идентификатором и текстом.

## Результаты запуска в Minikube

Все три пода готовы (`1/1`, `Running`), том `pgdata` объёмом 1 GiB подключён (`Bound`).

![Состояние подов, сервисов и тома PostgreSQL](screenshots/cluster-status.webp)

Через Nginx запрос к `/health` вернул HTTP 200 и подтвердил доступность PostgreSQL. POST `/messages` вернул HTTP 201 и создал сообщение `hello-from-kubernetes` с `id=1`. Последующий GET вернул ту же запись.

![Ответы API при проверке состояния, записи и чтении сообщения](screenshots/http-requests.webp)

## Остановка

Завершите перенаправление порта сочетанием Ctrl+C. Для остановки кластера с сохранением данных выполните `minikube stop -p hw5`. Для полного удаления лабораторного кластера вместе с данными выполните `minikube delete -p hw5`.
