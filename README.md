# Городские услуги - учебный проект

> **Дисциплина:** «Проектирование мобильных приложений». Магистратура РУТ (МИИТ).
>
> **Платформа:** Android, Kotlin, Jetpack Compose.

---

## О проекте

«Городские услуги» - это приложение, через которое житель обращается
в городские службы: убирают ли снег, чинят ли фонарь, вывозят ли мусор.
Пользователь входит по имени и паролю, выбирает услугу из каталога,
отправляет заявку с комментарием и адресом и следит за тем, как заявка
проходит по статусам: **Создана → Принята → В работе → Выполнена**.

[Архитектура, решения и проверка](docs/architecture.md)

Демо-доступ — `RUT` / `RUT`. Новая заявка сначала сохраняется на устройстве. Если сеть недоступна, отправка откладывается. Когда результат отправки неизвестен, проверьте историю перед ручным повтором. Сервер может уже принять обращение.

[Чат с исполнителем и подключение сервера](docs/chat.md)

## Что умеет

- Вход по имени и паролю, сессия сохраняется между запусками.
- Каталог услуг с категориями.
- Создание заявки с комментарием и адресом.
- История заявок со статусами и фильтром по статусу.
- Внутриприложные уведомления об изменении статусов.
- Чат по заявке с локальной историей и счётчиком непрочитанных сообщений.
- Room хранит заявки, уведомления и сообщения. DataStore хранит сессию.

---

## Как запустить

1. Установить **Android Studio**: https://developer.android.com/studio.
2. Выбрать JDK 21 и открыть каталог `city-services/`.
3. Дождаться синхронизации Gradle.
4. Выбрать эмулятор или физическое устройство.
5. Нажать ▶ Run.


## Проверка сборки

В корне проекта под Windows выполните `./gradlew.bat assembleDebug testDebugUnitTest lintDebug`. В Linux и macOS используйте `./gradlew assembleDebug testDebugUnitTest lintDebug`. Нужны Android SDK 37 и устройство с API 31 или выше для запуска приложения.

## Лицензия скриптов Gradle Wrapper

Из обоих скриптов удалены комментарии.

- `gradlew` — Copyright © 2015 the original authors.
- `gradlew.bat` — Copyright 2015 the original author or authors.

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

     https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.

SPDX-License-Identifier: Apache-2.0
