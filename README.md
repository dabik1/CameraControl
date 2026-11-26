# 📹 Camera Control — Android-додаток

Android-додаток для Camera Control System v4.4.1 (міні веб-сервер воріт на NanoPi).
WebView з автологіном + віджет на робочий стіл з кнопками воріт.

Версія 1.1.0 (відновлена, з усіма виправленнями інтерфейсу).

## Можливості
- WebView з автологіном (логін/пароль з налаштувань, зашифровані AES-256)
- Self-signed SSL сертифікати
- Повноекранний режим, вихід кнопкою ❌ або «Назад»
- Тест підключення в налаштуваннях
- Віджет: «Відкрити камери» + кнопки воріт з сервера (`/api/buttons`), утримання 1.5 с

---

## 🚀 Варіант 1 — збірка в GitHub (без Android Studio, APK зберігається назавжди)

1. Створи приватний репозиторій на github.com (наприклад `CameraControl`).
2. Завантаж туди вміст цієї папки (**Add file → Upload files**, перетягни всі файли й папки, включно з `.github`).
   Або з ПК:
   ```bash
   git init && git add . && git commit -m "CameraControl 1.1.0"
   git branch -M main
   git remote add origin https://github.com/<логін>/CameraControl.git
   git push -u origin main
   ```
3. Відкрий вкладку **Actions**. Збірка «Build APK» запуститься сама (~5 хв).
4. Готовий APK: **Releases → CameraControl 1.1.0 → CameraControl-1.1.0.apk**.
   Його можна скачати прямо з телефону.

Повторно зібрати: **Actions → Build APK → Run workflow**.

> Якщо папка `.github` не завантажилась через веб (приховані папки), створи файл вручну:
> **Add file → Create new file**, ім'я `.github/workflows/build-apk.yml`, встав вміст із архіву.

## 🛠 Варіант 2 — Android Studio
1. `File → Open → CameraControl`, дочекатись Gradle Sync.
2. `Build → Build Bundle(s) / APK(s) → Build APK(s)`.
3. APK: `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📱 Встановлення
1. Встанови APK (дозволити встановлення з невідомих джерел).
2. При першому запуску відкриються налаштування: адреса `https://IP:порт`, логін, пароль.
3. «Тест підключення» → «Зберегти».
4. Віджет: довге натискання на робочий стіл → Віджети → Camera Control.
   Потім у налаштуваннях додатку «Оновити кнопки віджету».

## 🖥 Сервер
Для кнопок віджету потрібен `/api/buttons` на NanoPi — код у `server/api_endpoint.py`
(якщо вже додавав раніше — нічого робити не треба).

## Структура
```
app/src/main/java/ua/tehnodron/cameracontrol/
  PrefsManager.kt          налаштування (шифровані)
  ApiClient.kt             OkHttp, self-signed SSL, логін, команди
  MainActivity.kt          WebView + автологін + повний екран
  SettingsActivity.kt      екран налаштувань
  ConfirmActionActivity.kt утримання для активації
  GateWidgetProvider.kt    віджет
  GateWidgetService.kt     динамічні кнопки віджету
.github/workflows/build-apk.yml   автозбірка APK
server/api_endpoint.py            код для NanoPi
```

ТехноДрон © 2026 — https://tehnodron.in.ua
