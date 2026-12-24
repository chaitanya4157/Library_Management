package com.chaitanya.library.service;

import com.chaitanya.library.dto.BookRequest;
import com.chaitanya.library.entity.Book;
import com.chaitanya.library.exception.BusinessRuleException;
import com.chaitanya.library.exception.DuplicateResourceException;
import com.chaitanya.library.exception.ResourceNotFoundException;
import com.chaitanya.library.repository.BookRepository;
import com.chaitanya.library.repository.BorrowRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;
    @Mock
    private BorrowRecordRepository borrowRecordRepository;
    @InjectMocks
    private BookService bookService;

    @Test
    void addBook_success_setsAvailableCopiesEqualToTotal() {
        BookRequest request = new BookRequest("Effective Java", "Joshua Bloch", "9780134685991", 3);
        when(bookRepository.existsByIsbn("9780134685991")).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        Book saved = bookService.addBook(request);

        assertEquals(3, saved.getAvailableCopies());
        assertEquals("Effective Java", saved.getTitle());
    }

    @Test
    void addBook_duplicateIsbn_throwsException() {
        BookRequest request = new BookRequest("Effective Java", "Joshua Bloch", "9780134685991", 3);
        when(bookRepository.existsByIsbn("9780134685991")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> bookService.addBook(request));
        verify(bookRepository, never()).save(any());
    }

    @Test
    void getBook_notFound_throwsException() {
        when(bookRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> bookService.getBook(5L));
    }

    @Test
    void deleteBook_withBorrowHistory_throwsException() {
        Book book = new Book("Title", "Author", "123", 1);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(borrowRecordRepository.existsByBookId(1L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> bookService.deleteBook(1L));
        verify(bookRepository, never()).delete(any());
    }
}
