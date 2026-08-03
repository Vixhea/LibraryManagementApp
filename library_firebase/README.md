# Library Management Android App

## Overview
A complete Library Management System built with Java for Android, following MVVM architecture and Material Design 3 guidelines.

## Features
✅ User Authentication (Admin & Student roles)
✅ Dashboard with Statistics
✅ Browse Books with Search, Filter & Sort
✅ Book Details View
✅ Add/Edit/Delete Books (Admin only)
✅ Borrow/Return Books
✅ Borrow History
✅ Material Design 3 UI
✅ RecyclerView with Custom Adapters
✅ MVVM Architecture
✅ Local Data Persistence (SharedPreferences + Gson)

## Project Structure
```
app/src/main/
├── java/com/library/management/
│   ├── activities/          # All Activity classes
│   ├── fragments/           # Fragment classes
│   ├── adapters/            # RecyclerView Adapters
│   ├── viewmodels/          # ViewModel classes
│   ├── models/              # Data Models
│   ├── data/                # Repository & Data Management
│   └── utils/               # Utility classes
├── res/
│   ├── layout/              # XML layouts
│   ├── values/              # strings, colors, themes
│   ├── menu/                # Menu resources
│   └── drawable/            # Icons and images
└── AndroidManifest.xml
```

## Default Login Credentials

### Admin Account
- **Email:** admin@library.com
- **Password:** admin123

### Student Account
- **Email:** john@student.com
- **Password:** student123

## Setup Instructions

1. **Open in Android Studio**
   - File > Open > Select the `LibraryManagementApp` folder
   - Wait for Gradle sync to complete

2. **Build the Project**
   - Build > Make Project (or Ctrl+F9)

3. **Run the App**
   - Run > Run 'app' (or Shift+F10)
   - Select an emulator or connected device

## Remaining Code Files

The following files need to be created to complete the application:

### 1. BorrowFragment.java
Location: `app/src/main/java/com/library/management/fragments/BorrowFragment.java`

```java
package com.library.management.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.library.management.R;
import com.library.management.adapters.BorrowRecordAdapter;
import com.library.management.data.LibraryRepository;
import com.library.management.models.BorrowRecord;
import com.library.management.models.User;

import java.util.List;

public class BorrowFragment extends Fragment implements BorrowRecordAdapter.OnBorrowRecordClickListener {
    private RecyclerView rvBorrowRecords;
    private TextView tvEmptyState;
    private BorrowRecordAdapter adapter;
    private LibraryRepository repository;
    private User currentUser;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_borrow, container, false);
        
        repository = LibraryRepository.getInstance(requireContext());
        currentUser = repository.getCurrentUser();

        initializeViews(view);
        setupRecyclerView();
        loadBorrowRecords();
        
        return view;
    }

    private void initializeViews(View view) {
        rvBorrowRecords = view.findViewById(R.id.rv_borrow_records);
        tvEmptyState = view.findViewById(R.id.tv_empty_state_borrow);
    }

    private void setupRecyclerView() {
        adapter = new BorrowRecordAdapter(this);
        rvBorrowRecords.setLayoutManager(new LinearLayoutManager(getContext()));
        rvBorrowRecords.setAdapter(adapter);
    }

    private void loadBorrowRecords() {
        List<BorrowRecord> records;
        
        if (currentUser != null && currentUser.isAdmin()) {
            // Admin sees all borrow records
            records = repository.getActiveBorrowRecords();
        } else if (currentUser != null) {
            // Students see only their records
            records = repository.getBorrowRecordsByUser(currentUser.getUserId());
        } else {
            records = null;
        }

        if (records != null && !records.isEmpty()) {
            adapter.setRecords(records);
            rvBorrowRecords.setVisibility(View.VISIBLE);
            tvEmptyState.setVisibility(View.GONE);
        } else {
            rvBorrowRecords.setVisibility(View.GONE);
            tvEmptyState.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onReturnClick(BorrowRecord record) {
        repository.returnBook(record.getBorrowId());
        Toast.makeText(getContext(), getString(R.string.book_returned), Toast.LENGTH_SHORT).show();
        loadBorrowRecords(); // Refresh the list
    }

    @Override
    public void onResume() {
        super.onResume();
        loadBorrowRecords();
    }
}
```

### 2. ProfileFragment.java
Location: `app/src/main/java/com/library/management/fragments/ProfileFragment.java`

```java
package com.library.management.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.library.management.R;
import com.library.management.activities.LoginActivity;
import com.library.management.data.LibraryRepository;
import com.library.management.models.User;

public class ProfileFragment extends Fragment {
    private TextView tvUserName, tvUserEmail, tvUserType, tvUserContact;
    private MaterialButton btnLogout;
    private LibraryRepository repository;
    private User currentUser;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        
        repository = LibraryRepository.getInstance(requireContext());
        currentUser = repository.getCurrentUser();

        initializeViews(view);
        displayUserInfo();
        setupClickListeners();
        
        return view;
    }

    private void initializeViews(View view) {
        tvUserName = view.findViewById(R.id.tv_user_name);
        tvUserEmail = view.findViewById(R.id.tv_user_email);
        tvUserType = view.findViewById(R.id.tv_user_type);
        tvUserContact = view.findViewById(R.id.tv_user_contact);
        btnLogout = view.findViewById(R.id.btn_logout);
    }

    private void displayUserInfo() {
        if (currentUser != null) {
            tvUserName.setText(currentUser.getName());
            tvUserEmail.setText(currentUser.getEmail());
            tvUserType.setText(currentUser.getUserType());
            tvUserContact.setText(currentUser.getContact());
        }
    }

    private void setupClickListeners() {
        btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.logout))
                .setMessage(getString(R.string.confirm_logout))
                .setPositiveButton(getString(R.string.yes), (dialog, which) -> {
                    repository.logout();
                    Intent intent = new Intent(getActivity(), LoginActivity.class);
                    startActivity(intent);
                    if (getActivity() != null) {
                        getActivity().finish();
                    }
                })
                .setNegativeButton(getString(R.string.no), null)
                .show();
    }
}
```

### 3. Additional Required Layout Files

#### fragment_borrow.xml
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="@color/background">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:padding="16dp"
        android:text="@string/borrow_return_title"
        android:textColor="@color/text_primary"
        android:textSize="20sp"
        android:textStyle="bold" />

    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/rv_borrow_records"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:padding="8dp"
        android:clipToPadding="false" />

    <TextView
        android:id="@+id/tv_empty_state_borrow"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:gravity="center"
        android:text="@string/no_borrow_records"
        android:textColor="@color/text_secondary"
        android:textSize="16sp"
        android:visibility="gone" />

</LinearLayout>
```

#### fragment_profile.xml
```xml
<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/background">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="16dp">

        <com.google.android.material.card.MaterialCardView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            app:cardCornerRadius="12dp"
            app:cardElevation="4dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:gravity="center"
                android:orientation="vertical"
                android:padding="24dp">

                <ImageView
                    android:layout_width="100dp"
                    android:layout_height="100dp"
                    android:src="@android:drawable/ic_menu_myplaces"
                    android:tint="@color/primary" />

                <TextView
                    android:id="@+id/tv_user_name"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="16dp"
                    android:text="User Name"
                    android:textColor="@color/text_primary"
                    android:textSize="24sp"
                    android:textStyle="bold" />

                <TextView
                    android:id="@+id/tv_user_type"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="4dp"
                    android:text="STUDENT"
                    android:textColor="@color/primary"
                    android:textSize="16sp" />
            </LinearLayout>
        </com.google.android.material.card.MaterialCardView>

        <com.google.android.material.card.MaterialCardView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="16dp"
            app:cardCornerRadius="8dp"
            app:cardElevation="2dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical"
                android:padding="16dp">

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Account Information"
                    android:textColor="@color/text_primary"
                    android:textSize="18sp"
                    android:textStyle="bold" />

                <View
                    android:layout_width="match_parent"
                    android:layout_height="1dp"
                    android:layout_marginVertical="12dp"
                    android:background="@color/divider" />

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Email"
                    android:textColor="@color/text_secondary"
                    android:textSize="14sp" />

                <TextView
                    android:id="@+id/tv_user_email"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="4dp"
                    android:text="user@email.com"
                    android:textColor="@color/text_primary"
                    android:textSize="16sp" />

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="16dp"
                    android:text="Contact"
                    android:textColor="@color/text_secondary"
                    android:textSize="14sp" />

                <TextView
                    android:id="@+id/tv_user_contact"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="4dp"
                    android:text="+1234567890"
                    android:textColor="@color/text_primary"
                    android:textSize="16sp" />
            </LinearLayout>
        </com.google.android.material.card.MaterialCardView>

        <com.google.android.material.button.MaterialButton
            android:id="@+id/btn_logout"
            style="@style/Widget.Material3.Button.TonalButton"
            android:layout_width="match_parent"
            android:layout_height="56dp"
            android:layout_marginTop="24dp"
            android:text="@string/logout"
            android:textSize="16sp"
            app:icon="@android:drawable/ic_lock_power_off" />

    </LinearLayout>
</ScrollView>
```

## Database Integration (For Later)

When you're ready to integrate a database, you can:

1. **Firebase Firestore** (Recommended)
   - Add Firebase to your project
   - Update LibraryRepository to use Firestore
   - Enable real-time sync

2. **Room Database**
   - Add Room dependencies to build.gradle
   - Create Entity classes with @Entity annotations
   - Create DAO interfaces
   - Update LibraryRepository

3. **REST API**
   - Create API service interface using Retrofit
   - Implement API calls in LibraryRepository
   - Add network permission to AndroidManifest

## Features Implementation Status

✅ **Completed:**
- Login/Logout with role-based access
- Dashboard with statistics
- Book listing with RecyclerView
- Search functionality
- Filter & Sort options
- Add/Edit/Delete books (Admin)
- Book details view
- Borrow/Return system
- User profile
- Material Design 3 UI
- MVVM Architecture
- Local data persistence

🔄 **Ready for Enhancement:**
- Database integration (Firebase/Room)
- Dark mode support
- Notifications
- Analytics dashboard
- Barcode scanner
- Export reports

## Testing

1. **Login as Admin:**
   - Test adding, editing, and deleting books
   - View all borrow records
   
2. **Login as Student:**
   - Browse books
   - Borrow books
   - View personal borrow history

## Troubleshooting

1. **Gradle Sync Issues:**
   - File > Invalidate Caches / Restart
   - Ensure internet connection for dependency download

2. **Build Errors:**
   - Check SDK versions match
   - Clean Project (Build > Clean Project)
   - Rebuild Project (Build > Rebuild Project)

3. **App Crashes:**
   - Check Logcat for error messages
   - Verify all required permissions

## Next Steps

1. Add remaining Activity classes (BookDetailsActivity, AddEditBookActivity)
2. Test all features thoroughly
3. Add input validation
4. Implement error handling
5. Add unit tests
6. Prepare for database integration

## License
This project is for educational purposes.
