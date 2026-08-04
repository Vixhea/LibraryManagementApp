<h1 align="center">📚 Library Management App</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white"/>
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white"/>
  <img src="https://img.shields.io/badge/Architecture-MVVM-orange?style=for-the-badge"/>
  <img src="https://img.shields.io/badge/UI-Material%20Design%203-blue?style=for-the-badge&logo=material-design&logoColor=white"/>
  <img src="https://img.shields.io/badge/Status-Production%20Ready-brightgreen?style=for-the-badge"/>
</p>

<p align="center">
  A complete Android <strong>Library Management System</strong> built with <strong>Kotlin</strong>, following <strong>MVVM Architecture</strong> and <strong>Material Design 3</strong> guidelines.<br/>
  Manage books, users, and borrowing activities with role-based access for administrators and students.
</p>

---

## ✨ Features

### 👤 User Management
- ✅ User authentication with role-based access (Admin / Student)
- ✅ Session persistence across app restarts
- ✅ Secure logout with confirmation dialog

### 📚 Book Management
- ✅ View all books in a clean RecyclerView list
- ✅ Real-time search by title or author
- ✅ Filter by category and availability
- ✅ Sort by title (A–Z / Z–A) and author (A–Z / Z–A)
- ✅ Detailed book view
- ✅ Add / Edit / Delete books *(Admin only)*

### 🔄 Borrow & Return System
- ✅ Borrow books *(Students)*
- ✅ Return books with one tap
- ✅ 14-day borrow period with overdue detection
- ✅ Full borrow history per user
- ✅ Automatic availability status updates

### 📊 Dashboard
- ✅ Total, available, and borrowed book counts
- ✅ Quick action cards
- ✅ Role-based UI (Admin sees all records; Student sees their own)

### 🎨 UI / UX
- ✅ Material Design 3 components throughout
- ✅ Bottom navigation + Navigation Drawer
- ✅ Responsive layouts for all screen sizes
- ✅ Smooth transitions and intuitive navigation

---

## 🏗️ Architecture

This project follows **MVVM (Model-View-ViewModel)** with a clear separation of concerns:

```
com.library.management/
├── activities/          → UI layer (Activities)
├── fragments/           → UI layer (Fragments)
├── adapters/            → RecyclerView Adapters
├── viewmodels/          → Business logic & LiveData
├── models/              → Data entities (Book, User, BorrowRecord)
├── data/                → Repository (single source of truth)
└── utils/               → Utility helpers
```

```
┌─────────────┐     observes     ┌──────────────┐     fetches     ┌────────────┐
│  View       │ ─────────────▶  │  ViewModel   │ ──────────────▶ │ Repository │
│  (Activity/ │ ◀─────────────  │  (LiveData)  │ ◀────────────── │            │
│   Fragment) │    UI updates    └──────────────┘   data updates  └────────────┘
└─────────────┘
```

---

## 🛠️ Tech Stack

| Category | Technology |
|----------|-----------|
| Language | Kotlin |
| IDE | Android Studio |
| Architecture | MVVM |
| UI | Material Design 3 |
| State Management | ViewModel + LiveData |
| Lists | RecyclerView + Custom Adapters |
| Persistence | SharedPreferences + Gson |
| Build System | Gradle |

---

## 📂 Project Structure

```
LibraryManagementApp/
├── app/
│   └── src/main/
│       ├── java/com/library/management/
│       │   ├── activities/        # SplashActivity, LoginActivity, MainActivity,
│       │   │                      # BookDetailsActivity, AddEditBookActivity, BorrowReturnActivity
│       │   ├── fragments/         # DashboardFragment, BooksFragment,
│       │   │                      # BorrowFragment, ProfileFragment
│       │   ├── adapters/          # BookAdapter, BorrowRecordAdapter
│       │   ├── viewmodels/        # BookViewModel
│       │   ├── models/            # Book, User, BorrowRecord
│       │   ├── data/              # LibraryRepository (CRUD, Auth, Borrow)
│       │   └── utils/             # Helper utilities
│       └── res/
│           ├── layout/            # 14 XML layout files
│           ├── values/            # strings.xml, colors.xml, themes.xml
│           ├── menu/              # bottom_nav_menu.xml, drawer_menu.xml
│           └── drawable/          # Icons and assets
└── README.md
```

---

## 🚀 Getting Started

### Prerequisites
- Android Studio **Hedgehog (2023.1.1)** or later
- Android SDK **API 21+** (Android 5.0 Lollipop)
- Kotlin **1.9+**

### Installation

**1. Clone the repository**
```bash
git clone https://github.com/Vixhea/LibraryManagementApp.git
```

**2. Open in Android Studio**
```
File → Open → Select the cloned folder
```

**3. Sync Gradle**
```
Wait for Gradle sync to complete (requires internet connection)
```

**4. Run the app**
```
Run → Run 'app'  (Shift + F10)
Select an Emulator or a connected Android device
```

---

## 🔑 Demo Accounts

| Role | Email | Password |
|------|-------|----------|
| 🔴 Admin | admin@library.com | admin123 |
| 🟢 Student | john@student.com | student123 |

> **Admin** can add, edit, and delete books and view all borrow records.  
> **Student** can browse books, borrow/return, and view their own borrow history.

---

## 📦 Pre-loaded Sample Data

The app ships with **8 sample books** across multiple genres:

| # | Title | Author | Genre |
|---|-------|--------|-------|
| 1 | The Great Gatsby | F. Scott Fitzgerald | Fiction |
| 2 | To Kill a Mockingbird | Harper Lee | Fiction |
| 3 | 1984 | George Orwell | Science Fiction |
| 4 | Pride and Prejudice | Jane Austen | Romance |
| 5 | The Catcher in the Rye | J.D. Salinger | Fiction |
| 6 | Harry Potter | J.K. Rowling | Fantasy |
| 7 | The Hobbit | J.R.R. Tolkien | Fantasy |
| 8 | Introduction to Algorithms | Thomas H. Cormen | Computer Science |

---

## 💾 Data Storage

The app currently uses **local persistence**:
- `SharedPreferences` for session and settings
- `Gson` for serializing/deserializing model objects

The architecture is designed to be easily extended to:
- 🔥 **Firebase Firestore** *(recommended)*
- 🗄️ **Room Database**
- 🌐 **REST API** via Retrofit

---

## 🔮 Roadmap

- [ ] Cloud database integration (Firebase Firestore)
- [ ] Push notifications for overdue books
- [ ] Dark mode support
- [ ] ISBN barcode scanning
- [ ] Analytics dashboard for Admin
- [ ] Export borrow reports as PDF
- [ ] Unit & integration tests

---

## 🎨 Design Patterns Used

| Pattern | Usage |
|---------|-------|
| MVVM | Overall architecture |
| Repository | Data access abstraction |
| Singleton | LibraryRepository instance |
| Observer | LiveData observation |
| ViewHolder | RecyclerView optimization |
| Builder | AlertDialog creation |

---

## 🛡️ Security

- ✅ Role-based access control (Admin / Student)
- ✅ Session management with auto-login
- ✅ Password field with visibility toggle
- ✅ Input validation on all forms

---

## 🐛 Troubleshooting

| Problem | Solution |
|---------|----------|
| Gradle sync fails | Check internet connection; `File → Invalidate Caches / Restart` |
| Build errors | `Build → Clean Project`, then `Build → Rebuild Project` |
| App crashes | Check Logcat for error details; verify SDK version matches `build.gradle` |
| Emulator lag | Increase RAM allocation in AVD Manager |

---

## 📄 License

This project is developed for **educational purposes**.  
Feel free to fork, study, and build upon it.

---

## 🙋 Author

**Vixhea**  
🔗 GitHub: [@Vixhea](https://github.com/Vixhea)  
📌 Repository: [LibraryManagementApp](https://github.com/Vixhea/LibraryManagementApp)

---

<p align="center">Made with ❤️ using Kotlin &amp; Material Design 3</p>