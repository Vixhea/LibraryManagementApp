# Firebase Setup Guide — Library Management App

## 1. Create a Firebase Project

1. Go to [https://console.firebase.google.com](https://console.firebase.google.com)
2. Click **Add project** → give it a name → continue.

---

## 2. Register Your Android App

1. In your Firebase project, click **+ Add app** → choose the Android icon.
2. Enter the package name exactly: `com.library.management`
3. Click **Register app**.
4. **Download `google-services.json`** and copy it into the `app/` folder (replacing the placeholder).
5. Skip the "Add Firebase SDK" step — it's already done in `build.gradle`.

---

## 3. Enable Email/Password Authentication

1. In Firebase Console, go to **Authentication → Sign-in method**.
2. Click **Email/Password** → enable it → **Save**.

### Create Admin & Student Accounts

Go to **Authentication → Users → Add user** and create:

| Email | Password | Role |
|---|---|---|
| admin@library.com | admin123 | ADMIN |
| student@library.com | student123 | STUDENT |

Then open **Firestore → users** and add the matching documents:

```
users/{uid}
  userId:   "<same uid shown in Auth>"
  name:     "Admin User"
  email:    "admin@library.com"
  password: ""
  userType: "ADMIN"
  contact:  "1234567890"
```

> Tip: You can automate this by calling `repository.register(...)` from a one-time setup screen.

---

## 4. Create Firestore Database

1. Go to **Firestore Database → Create database**.
2. Start in **Production mode** (secure by default).
3. Choose a region close to your users.

### Firestore Security Rules

Paste these rules under **Firestore → Rules**:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Users can read their own profile; admins can read all
    match /users/{userId} {
      allow read: if request.auth != null &&
                     (request.auth.uid == userId ||
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.userType == "ADMIN");
      allow write: if request.auth != null &&
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.userType == "ADMIN";
    }

    // Any authenticated user can read books; only admins can write
    match /books/{bookId} {
      allow read:  if request.auth != null;
      allow write: if request.auth != null &&
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.userType == "ADMIN";
    }

    // Users can read their own borrow records; admins can read/write all
    match /borrowRecords/{recordId} {
      allow read: if request.auth != null &&
                     (resource.data.userId == request.auth.uid ||
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.userType == "ADMIN");
      allow write: if request.auth != null;
    }
  }
}
```

---

## 5. Build and Run

```bash
# Make sure google-services.json is in app/
./gradlew assembleDebug
```

### First Launch

On the very first login the app will call `seedDefaultDataIfEmpty()`, which
populates 7 sample books into Firestore automatically. This runs only once
(it checks whether the `books` collection is empty first).

---

## Data Model

| Collection | Document ID | Key fields |
|---|---|---|
| `users` | Firebase UID | userId, name, email, userType, contact |
| `books` | UUID string | bookId, title, author, category, isbn, quantity, availableQuantity |
| `borrowRecords` | UUID string | borrowId, bookId, userId, status, borrowDate, expectedReturnDate |

---

## What Changed vs. the Original

| Before (SharedPreferences) | After (Firebase) |
|---|---|
| Local-only data | Cloud data, shared across devices |
| No real authentication | Firebase Auth (email + password) |
| Passwords stored in plain text | Firebase Auth owns credentials |
| `LibraryRepository(context)` | `LibraryRepository.getInstance()` (no Context) |
| Synchronous calls | `suspend` functions + coroutines |
| No real-time updates | Firestore `addSnapshotListener` in BookViewModel |
