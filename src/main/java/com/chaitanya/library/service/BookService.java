package com.chaitanya.library.service;

import com.chaitanya.library.dto.BookRequest;
import com.chaitanya.library.entity.Book;
import com.chaitanya.library.exception.BusinessRuleException;
import com.chaitanya.library.exception.DuplicateResourceException;
import com.chaitanya.library.exception.ResourceNotFoundException;
import com.chaitanya.library.repository.BookRepository;
import com.chaitanya.library.repository.BorrowRecordRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookService {

    private final BookRepository bookRepository;
    private final BorrowRecordRepository borrowRecordRepository;

    public BookService(BookRepository bookRepository, BorrowRecordRepository borrowRecordRepository) {
        this.bookRepository = bookRepository;
        this.borrowRecordRepository = borrowRecordRepository;
    }

    @Transactional
    public Book addBook(BookRequest request) {
        if (bookRepository.existsByIsbn(request.isbn())) {
            throw new DuplicateResourceException("Book with ISBN " + request.isbn() + " already exists");
        }
        Book book = new Book(request.title(), request.author(), request.isbn(), request.totalCopies());
        return bookRepository.save(book);
    }

    @Transactional(readOnly = true)
    public Page<Book> getBooks(String search, Pageable pageable) {
        if (search == null || search.isBlank()) {
            return bookRepository.findAll(pageable);
        }
        return bookRepository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(search, search, pageable);
    }

    @Transactional(readOnly = true)
    public Book getBook(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id " + id));
    }

    @Transactional
    public Book updateBook(Long id, BookRequest request) {
        Book book = getBook(id);

        if (!book.getIsbn().equals(request.isbn()) && bookRepository.existsByIsbn(request.isbn())) {
            throw new DuplicateResourceException("Book with ISBN " + request.isbn() + " already exists");
        }

        int borrowedNow = book.getTotalCopies() - book.getAvailableCopies();
        if (request.totalCopies() < borrowedNow) {
            throw new BusinessRuleException("Total copies cannot be less than copies currently borrowed (" + borrowedNow + ")");
        }

        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setIsbn(request.isbn());
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(request.totalCopies() - borrowedNow);
        return bookRepository.save(book);
    }

    @Transactional
    public void deleteBook(Long id) {
        Book book = getBook(id);
        if (borrowRecordRepository.existsByBookId(id)) {
            throw new BusinessRuleException("Cannot delete a book that has borrow history");
        }
        bookRepository.delete(book);
    }
}
