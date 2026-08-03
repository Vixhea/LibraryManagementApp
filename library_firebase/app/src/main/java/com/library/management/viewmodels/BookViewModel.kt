package com.library.management.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.library.management.data.LibraryRepository
import com.library.management.models.Book
import kotlinx.coroutines.launch

class BookViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: LibraryRepository = LibraryRepository.getInstance()

    private val _booksLiveData  = MutableLiveData<List<Book>>()
    private val _errorLiveData  = MutableLiveData<String>()
    private val _loadingLiveData = MutableLiveData<Boolean>()

    val booksLiveData:   LiveData<List<Book>> = _booksLiveData
    val errorLiveData:   LiveData<String>     = _errorLiveData
    val loadingLiveData: LiveData<Boolean>    = _loadingLiveData

    // Firestore real-time listener (active while ViewModel is alive)
    private var booksListener: ListenerRegistration? = null

    init {
        attachRealtimeListener()
    }

    /** Attach a Firestore snapshot listener so the UI stays live automatically. */
    private fun attachRealtimeListener() {
        booksListener = repository.listenToBooks { books ->
            _booksLiveData.postValue(books)
        }
    }

    fun loadBooks() = viewModelScope.launch {
        _loadingLiveData.postValue(true)
        try {
            _booksLiveData.postValue(repository.getAllBooks())
        } catch (e: Exception) {
            _errorLiveData.postValue("Error loading books: ${e.message}")
        } finally {
            _loadingLiveData.postValue(false)
        }
    }

    fun searchBooks(query: String) = viewModelScope.launch {
        try {
            _booksLiveData.postValue(repository.searchBooks(query))
        } catch (e: Exception) {
            _errorLiveData.postValue("Error searching books: ${e.message}")
        }
    }

    fun addBook(book: Book) = viewModelScope.launch {
        try {
            repository.addBook(book)
            // Real-time listener will refresh the list automatically
        } catch (e: Exception) {
            _errorLiveData.postValue("Error adding book: ${e.message}")
        }
    }

    fun updateBook(book: Book) = viewModelScope.launch {
        try {
            repository.updateBook(book)
        } catch (e: Exception) {
            _errorLiveData.postValue("Error updating book: ${e.message}")
        }
    }

    fun deleteBook(bookId: String) = viewModelScope.launch {
        try {
            repository.deleteBook(bookId)
        } catch (e: Exception) {
            _errorLiveData.postValue("Error deleting book: ${e.message}")
        }
    }

    fun getBookById(bookId: String): Book? =
        _booksLiveData.value?.find { it.bookId == bookId }

    fun sortBooksByTitle(ascending: Boolean) {
        _booksLiveData.value?.let { books ->
            _booksLiveData.postValue(
                if (ascending) books.sortedBy { it.title?.lowercase() }
                else           books.sortedByDescending { it.title?.lowercase() }
            )
        }
    }

    fun sortBooksByAuthor(ascending: Boolean) {
        _booksLiveData.value?.let { books ->
            _booksLiveData.postValue(
                if (ascending) books.sortedBy { it.author?.lowercase() }
                else           books.sortedByDescending { it.author?.lowercase() }
            )
        }
    }

    fun filterByCategory(category: String?) {
        viewModelScope.launch {
            val all = repository.getAllBooks()
            _booksLiveData.postValue(
                if (category == null || category == "All") all
                else all.filter { it.category == category }
            )
        }
    }

    fun filterByAvailability(availableOnly: Boolean) {
        viewModelScope.launch {
            val all = repository.getAllBooks()
            _booksLiveData.postValue(
                if (!availableOnly) all else all.filter { it.isAvailable() }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        booksListener?.remove() // Clean up Firestore listener
    }
}
