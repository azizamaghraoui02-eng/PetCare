# PetCare

PetCare is a small Android application to keep the health record of pets
(dogs, cats and birds). It is written in **Java + XML** only (no Kotlin, no
Compose) and uses **only free and open-source libraries**:

- AndroidX / Material Components (Apache 2.0)
- Room (Apache 2.0) for the local database
- WorkManager (Apache 2.0) for the reminders
- Retrofit + Gson (Apache 2.0) for the web APIs
- Glide (Apache 2.0) to load the pet photos
- MPAndroidChart (Apache 2.0) for the weight chart
- Comic Neue font (SIL Open Font License)

There is **no Firebase, no Google Play Services and no API key**: the two web
services used (Dog CEO and Wikipedia) are free and public.

---

## 1. What the app does

1. **Account** – register and log in with an email and a password. The account
   is stored locally in a Room database. The password is never stored: only a
   PBKDF2 hash with a random salt is kept.
2. **Pets** – add, edit and delete pets (name, species, breed, birth date, sex,
   photo from the gallery). The list shows rounded cards; the details screen
   shows the age, the latest weight, the next vaccine and a colour badge
   (green = up to date, orange = vaccine due within 14 days, red = overdue).
3. **Health records** – four tabs on the pet details screen: vaccines, vet
   visits, medications and weight. One single form (`AddRecordActivity`) is
   reused for the four types.
4. **Weight chart** – a line chart of the weight records (MPAndroidChart).
5. **Reminders** – WorkManager checks every day (and each time the app is
   opened) for a vaccine due, a vet visit or the end of a medication in the
   next 7 days, and shows a notification.
6. **Breed information** – the dog breed list comes from the **Dog CEO** API
   (and is cached), a random photo of the breed also comes from Dog CEO, and
   the short description of the breed comes from **Wikipedia**.
7. **Dark / Light theme** – Light, Dark or Follow system, chosen in Settings
   and saved with `AppCompatDelegate.setDefaultNightMode`.
8. **Log out** – the session is removed and the notifications are cancelled.

The whole app explains itself in the code with short comments, because it is a
student project that will be defended orally.

---

## 2. How to build the APK

### With Android Studio

1. Open the folder `PetCare` in Android Studio.
2. Wait for the Gradle sync to finish (JDK 17 or newer).
3. Menu **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.
4. The APK is in `app/build/outputs/apk/debug/app-debug.apk`.

### With the command line

```bat
cd "C:\Users\DELL\Desktop\tp android\PetCare"
gradlew.bat assembleDebug
```

A ready-made copy is already available at:

```
release/PetCare-debug.apk
```

### Install it on a phone or emulator

```bat
adb install -r release/PetCare-debug.apk
```

Minimum Android version: **Android 7.0 (API 24)**. Target: API 37.

### Run the unit tests (PasswordHasher)

```bat
gradlew.bat testDebugUnitTest
```

They check that the same password + same salt gives the same hash, that a
different salt gives a different hash, and that a wrong password does not
verify.

---

## 3. Project structure

```
PetCare/
├── app/src/main/
│   ├── java/com/example/petcare/
│   │   ├── PetCareApp.java                 Application: theme, channel, daily reminder
│   │   ├── data/
│   │   │   ├── AppDatabase.java            Room database (users, pets, records)
│   │   │   ├── User.java                   user table: email, hash, salt, iterations
│   │   │   ├── UserDao.java                queries on users
│   │   │   ├── Pet.java                    pet table (foreign key on user)
│   │   │   ├── PetDao.java                 pet queries, always filtered by userId
│   │   │   ├── Record.java                 one table for the 4 record types
│   │   │   └── RecordDao.java              record queries + JOIN on pets
│   │   ├── net/
│   │   │   ├── ApiClient.java              Retrofit: Dog CEO + Wikipedia, User-Agent
│   │   │   ├── DogCeoApi.java              two Dog CEO endpoints
│   │   │   ├── DogBreedsResponse.java      JSON model + flatten sub-breeds
│   │   │   ├── DogBreed.java / DogImageResponse.java
│   │   │   ├── WikipediaApi.java           page summary + title search
│   │   │   └── WikiSummary.java, WikiImage.java, WikiSearchResponse.java, WikiSearchPage.java
│   │   ├── ui/
│   │   │   ├── LoginActivity.java          login, lockout, progress bar
│   │   │   ├── RegisterActivity.java       register (validation + hashing)
│   │   │   ├── MainActivity.java           pet list, notifications permission
│   │   │   ├── AddEditPetActivity.java     add/edit pet form, breed suggestions
│   │   │   ├── PetDetailsActivity.java     summary, badge, tabs, breed card
│   │   │   ├── AddRecordActivity.java      one form for the 4 record types
│   │   │   ├── SettingsActivity.java       theme choice + logout
│   │   │   ├── adapter/                    PetAdapter, RecordAdapter, RecordPagerAdapter
│   │   │   └── fragment/                   RecordsFragment, WeightFragment
│   │   ├── util/
│   │   │   ├── PasswordHasher.java         PBKDF2 hashing and constant-time verify
│   │   │   ├── SessionManager.java         SharedPreferences: user id, theme, lockout
│   │   │   ├── Validators.java             empty/email/password rules
│   │   │   ├── DateUtils.java              ISO dates, age, "due in X days"
│   │   │   ├── PetUtils.java               species labels
│   │   │   ├── PhotoUtils.java             copy the gallery photo to internal storage
│   │   │   ├── DogBreedCache.java          caches the Dog CEO breed list
│   │   │   ├── AppExecutors.java           background thread for Room and hashing
│   │   │   └── Reminders.java              WorkManager scheduling + notification channel
│   │   └── worker/ReminderWorker.java      looks for records due in the next 7 days
│   └── res/
│       ├── layout/                         one XML per screen (+ items, fragments)
│       ├── values/ values-night/           colours and themes (light / dark)
│       ├── font/                           Comic Neue
│       ├── drawable/ mipmap*/              paw icon and launcher icon
│       └── arrays.xml                      cat breeds (25) and bird species (15)
└── release/PetCare-debug.apk               installable APK
```

### Short explanation of each class

| Class | Role |
|---|---|
| `PetCareApp` | Applies the saved theme, creates the notification channel and schedules the daily reminder when the app starts. |
| `AppDatabase` | The single Room database of the app (version 1). |
| `User` / `UserDao` | User table (`id`, `name`, `email`, `passwordHash`, `salt`, `iterations`) and its queries (`findByEmail`, `insert`, `findById`). |
| `Pet` / `PetDao` | Pet table with a foreign key on the user (`onDelete = CASCADE`); every query takes `userId` so a user can only see his own pets. |
| `Record` / `RecordDao` | One table for vaccines, visits, medications and weights (`type` column); queries take the `userId` through a JOIN with `pets`; deleting a pet deletes its records (CASCADE). |
| `ApiClient` | Builds the two Retrofit clients (Dog CEO, Wikipedia) with Gson and sends the User-Agent `PetCare/1.0 (student project)` (required by Wikipedia). |
| `DogCeoApi`, `DogBreedsResponse`, `DogBreed`, `DogImageResponse` | Dog CEO JSON: the breed list (map of breed → sub-breeds) and one random image. |
| `WikipediaApi`, `WikiSummary`, `WikiImage`, `WikiSearchResponse`, `WikiSearchPage` | Wikipedia REST JSON: page summary (title, extract, thumbnail) and title search used as fallback when the summary returns 404. |
| `LoginActivity` | Validates the fields, shows a progress bar, hashes on a background thread, shows the generic error, applies the 5-attempt / 30-second lock. |
| `RegisterActivity` | Validates the form (email format, password ≥ 8 with a letter and a digit, email not already used), creates the salt and the hash on a background thread. |
| `MainActivity` | Lists the pets in a RecyclerView, asks for the notification permission (Android 13+), opens Settings, re-checks the reminders in `onResume`. |
| `AddEditPetActivity` | Add/edit form (name, species, breed, birth date, sex, photo). For dogs the breed suggestions come from Dog CEO (cached), for cats/birds from `arrays.xml`. |
| `PetDetailsActivity` | Header with age / latest weight / next vaccine, colour badge, ViewPager2 with the four tabs, Wikipedia + Dog CEO breed card. |
| `AddRecordActivity` | One form reused for the four record types; fields appear/disappear depending on the type. |
| `SettingsActivity` | Light / Dark / Follow system (saved in SharedPreferences) and Log out (with a confirmation dialog). |
| `RecordsFragment` | One tab: lists the records of one type, add/edit/delete. |
| `WeightFragment` | The weight tab, including the MPAndroidChart line chart. |
| `PasswordHasher` | PBKDF2WithHmacSHA256, 600000 iterations, 256-bit key, 16 random bytes of salt per user, Base64 storage, `MessageDigest.isEqual` comparison. |
| `SessionManager` | SharedPreferences: **only the user id** (never the password or the hash), the theme mode and the lockout counters. |
| `DogBreedCache` | Saves the Dog CEO breed list in SharedPreferences after the first download, so the app works offline. |
| `Reminders` / `ReminderWorker` | Daily periodic work + one-shot check at app start; notifications for a vaccine due, a vet visit or the end of a medication in the next 7 days. |

---

## 4. Security choices (also answered in the oral exam)

- **Hash, never encrypt.** A hash is one-way: even we cannot recover the
  password from the database. Encryption could be reversed with the key, so it
  is not used for passwords.
- **Salt.** 16 random bytes generated with `SecureRandom` for every user. Two
  users with the same password get different hashes, so precomputed tables
  (rainbow tables) are useless.
- **600000 iterations.** PBKDF2 repeats the HMAC 600000 times (OWASP
  recommendation): an attacker who tries passwords must pay this cost for
  every guess, while a normal login only takes a fraction of a second.
- **Constant-time comparison.** `MessageDigest.isEqual` compares all the bytes
  even after the first difference, so the response time does not reveal how
  many bytes of the hash were correct (`equals` stops at the first difference).
- **Clear the char[].** The typed password is kept in a `char[]` and filled
  with zeros after use, and `PBEKeySpec.clearPassword()` clears the copy used
  by PBKDF2.
- **Session.** After login, SharedPreferences stores only `user_id`. Every Room
  query filters on this id, so two accounts on the same phone never see each
  other's pets.
- **Generic error.** "Incorrect email or password" for both a wrong email and a
  wrong password, so an attacker cannot guess which emails exist.
- **Lockout.** 5 failed attempts block the form for 30 seconds.
- **`android:allowBackup="false"`** so the database is not copied to cloud
  backups. Nothing secret is ever written to Logcat.

---

## 5. The two web APIs

### Dog CEO (no key, MIT license)

- `GET https://dog.ceo/api/breeds/list/all` → map of breeds to sub-breeds, for
  example `{"message":{"bulldog":["boston","english"],...},"status":"success"}`.
  `DogBreedsResponse.flatten()` turns it into readable names such as
  "Boston bulldog".
- `GET https://dog.ceo/api/breed/{breed}/images/random` →
  `{"message":"https://images.dog.ceo/...jpg","status":"success"}`.
- The breed list is downloaded once and cached with `DogBreedCache`.

### Wikipedia REST (no key, CC BY-SA)

- `GET https://en.wikipedia.org/api/rest_v1/page/summary/{title}` →
  `{"title":"...","extract":"...","thumbnail":{"source":"..."},"type":"standard"}`
  plus the `User-Agent` header.
- If the page does not exist (404), or is a disambiguation page, the app first
  retries with the plain name (`{breed} dog`, then `{breed}`), then uses
  `GET https://en.wikipedia.org/w/rest.php/v1/search/title?q={name}&limit=1`
  and loads the summary of the first result.
- The card shows the credit "Source: Wikipedia (CC BY-SA)".

If there is no internet, the card shows a small message with a Retry button
and the rest of the app keeps working.

---

## 6. Likely oral exam questions (with answers)

**1. Why do you hash the password instead of encrypting it?**
A hash is one-way; nobody can reverse it, not even the developer. Encryption
needs a key, and whoever has the key can decrypt every password. For
passwords we only need to compare, never to read them again.

**2. What is a salt, and why one per user?**
A salt is a random value added to the password before hashing. With a unique
salt, two identical passwords give different hashes, so an attacker cannot
compare users and cannot reuse a precomputed table.

**3. Why 600000 iterations?**
PBKDF2 is deliberately slow. 600000 iterations make a brute-force attack very
expensive, while a single login is still fast. OWASP recommends 600000 for
PBKDF2-HMAC-SHA256.

**4. Why `MessageDigest.isEqual` and not `equals`?**
`isEqual` compares the whole array in constant time; `equals` stops at the
first different byte, and that timing difference can leak information about the
hash.

**5. How does the session work?**
After a successful login we store only the user id in SharedPreferences. On
start-up, if the id is missing we go to the login screen. Every database query
uses this id (`WHERE userId = :userId`), so each account only sees its own
pets. Logout removes the id and cancels the notifications.

**6. What is Room and why not plain SQLite?**
Room is an Android library on top of SQLite. It generates the SQL from the
DAO annotations, checks the queries at compile time, and handles the
foreign-key CASCADE. It is still SQLite under the hood.

**7. Why do your queries run on a background thread?**
Database access is slow and would freeze the UI. The app uses `AppExecutors`
for Room and for the 600000-iteration hash; only the result is posted back to
the main thread.

**8. What does the Dog CEO JSON look like, and how does Retrofit map it?**
`GET /api/breeds/list/all` returns `{"message": {"breed": ["sub-breed", ...]}, "status": "success"}`.
Retrofit uses Gson to fill the fields of a small Java class with the same
names (`message`, `status`), through the interface `DogCeoApi`. The random
image endpoint returns `{"message": "https://...", "status": "success"}`.

**9. How does the Wikipedia fallback work?**
The summary endpoint returns HTTP 404 when the title does not exist. The app
then tries `{breed} + species` ("Labrador dog"), then the plain name
("Afghan Hound"), then the title search endpoint; the summary of the first
search result is displayed. This is why "Labrador" shows Labrador Retriever
and not the Canadian region.

**10. How does WorkManager schedule the reminders?**
A `PeriodicWorkRequest` of 1 day (enqueued with `KEEP`) runs
`ReminderWorker`. It is also run once each time the app opens. The worker
looks for vaccines/visits/medications due in the next 7 days and posts a
notification with a stable id. `POST_NOTIFICATIONS` is requested at runtime
on Android 13+. Because WorkManager work is persisted, the reminder survives
a phone restart.

**11. How do you support dark mode?**
Colours are defined in `values/colors.xml` and `values-night/colors.xml`; the
layouts use theme attributes (`?attr/colorOnSurface`...). `SettingsActivity`
saves the choice and calls `AppCompatDelegate.setDefaultNightMode(...)`; the
activities are recreated and Android picks the right resources.

**12. Why is `android:allowBackup="false"`?**
The database contains personal information. With backup disabled, Android
does not copy it to Google cloud backups.

---

## 7. Git history

Each feature is one small commit, as required:

```
Set up PetCare project with Comic Neue theme, blue-pink palette and paw launcher icon
Add login and register screens with input validation
Add PasswordHasher with PBKDF2, random salts and unit tests
Add Room database, PBKDF2 authentication and persistent session
Add pet management: add/edit form, photo, pets list and deletion
Add pet details screen with vaccine, visit and medication records
Add weight tracking with MPAndroidChart line chart
Add Dog CEO API for dog breeds and cached breed list
Add Wikipedia breed information card with Dog CEO photos
Add WorkManager reminders with notification permission
Add settings screen with theme choice and logout
Polish breed lookup for cats and birds and fix breed field height
```

The project is ready to push to GitHub as soon as the remote repository URL is
provided.
