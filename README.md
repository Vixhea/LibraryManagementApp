# 📚 Library Management Android App

A complete Android Library Management System built with **Kotlin** using **MVVM Architecture** and **Material Design 3**.

This application helps manage books, users, and borrowing activities with separate access roles for administrators and students.

---

# ✨ Features

## 👤 User Management
✅ User authentication  
✅ Admin and Student role-based access  
✅ Session persistence  
✅ Secure logout  

## 📚 Book Management
✅ View all books  
✅ Search books in real-time  
✅ Filter by category  
✅ Filter by availability  
✅ Sort books by title and author  
✅ View book details  
✅ Add new books (Admin)  
✅ Edit books (Admin)  
✅ Delete books (Admin)  

## 🔄 Borrow & Return System
✅ Borrow books  
✅ Return books  
✅ Borrow history  
✅ Overdue detection  
✅ Automatic availability updates  

## 📊 Dashboard
✅ Total books statistics  
✅ Available books count  
✅ Borrowed books count  
✅ Quick action buttons  
✅ Role-based dashboard

## 🎨 UI/UX
✅ Material Design 3  
✅ RecyclerView with custom adapters  
✅ Bottom navigation  
✅ Navigation drawer  
✅ Responsive layout  
✅ Modern Android interface  

---

# 🏗️ Architecture

The project follows **MVVM (Model-View-ViewModel)** architecture.


Model
└── Book, User, BorrowRecord

View
└── Activities & Fragments

ViewModel
└── Handles UI data and business logic

Repository
└── Manages application data


---

# 🛠️ Technologies Used

- Kotlin
- Android Studio
- Material Design 3
- MVVM Architecture
- ViewModel
- LiveData
- RecyclerView
- SharedPreferences
- Gson
- Gradle

---

# 📱 Application Screens

(Add screenshots here)

Example:

- Login Screen
- Dashboard
- Book List
- Book Details
- Borrow History
- Profile

---

# 🔑 Demo Accounts

## Admin Account


Email: admin@library.com
Password: admin123


## Student Account


Email: john@student.com
Password: student123


---

# 🚀 Installation

### 1. Clone Repository

```bash
git clone https://github.com/Vixhea/LibraryManagementApp.git
2. Open Project

Open the project in Android Studio.

3. Sync Gradle

Wait for Gradle dependencies to finish downloading.

4. Run Application

Run the app on:

Android Emulator
Physical Android Device
💾 Data Storage

Currently the application uses:

✅ SharedPreferences
✅ Gson for data serialization

The architecture can be extended to support:

Firebase Firestore
Room Database
REST API
🔮 Future Improvements
Cloud database integration
Push notifications
Dark mode
Barcode scanning
Online book synchronization
Analytics dashboard
📌 Project Status

✅ Completed
✅ Fully Functional
✅ Ready for Demonstration
✅ Portfolio Project

📄 License

This project is developed for educational purposes.


This length is more suitable for your GitHub because your app is not a small practice project — it has **17 Kotlin files, 19 XML files, MVVM, CRUD, authentication, and borrowing features**. A detailed README makes the project look much more professional.